package com.king_grey.yozora.data.remote.anilist

import com.king_grey.yozora.data.local.AccountStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

private const val Endpoint = "https://graphql.anilist.co"
private val JsonMedia = "application/json".toMediaType()

/** AniList answers 200 with `data`, or with `errors` (and sometimes both). */
@Serializable
private class Envelope<T>(val data: T? = null, val errors: List<GraphQlError>? = null)

@Serializable
private class GraphQlError(val message: String = "")

/**
 * The only place that talks to AniList: one POST endpoint, JSON in and out.
 * A 429 is retried once when AniList asks for a short wait; anything else surfaces as [AniListException].
 */
@Singleton
class AniListClient @Inject constructor(
    private val http: OkHttpClient,
    private val json: Json,
    private val accounts: AccountStore,
) {
    /** With [authorized] the saved access token is sent along; without a token that fails right away. */
    suspend fun <T> query(
        query: String,
        variables: JsonObject,
        serializer: KSerializer<T>,
        authorized: Boolean = false
    ): T {
        val body = buildJsonObject {
            put("query", query)
            put("variables", variables)
        }.toString().toRequestBody(JsonMedia)
        val request =
            Request.Builder().url(Endpoint).post(body).header("Accept", "application/json").apply {
                if (authorized) {
                    val token = accounts.token.first() ?: throw AniListException("Not signed in")
                    header("Authorization", "Bearer $token")
                }
            }.build()

        var response = http.newCall(request).await()
        val retryAfter = response.takeIf { it.code == 429 }?.header("Retry-After")?.toLongOrNull()
        if (retryAfter != null && retryAfter <= MaxRetrySeconds) {
            response.close()
            delay((retryAfter * 1_000).milliseconds)
            response = http.newCall(request).await()
        }
        return response.use { decode(it, serializer) }
    }

    private fun <T> decode(response: Response, serializer: KSerializer<T>): T {
        val text = response.body.string()
        if (response.code == 429) {
            throw AniListException(
                "Too many requests",
                retryAfterSeconds = response.header("Retry-After")?.toLongOrNull()
            )
        }
        // AniList puts GraphQL errors in a 4xx body, so read the body before judging the status.
        val envelope = try {
            json.decodeFromString(Envelope.serializer(serializer), text)
        } catch (e: Exception) {
            if (!response.isSuccessful) throw AniListException(
                "AniList replied ${response.code}",
                cause = e
            )
            throw AniListException("Unreadable reply from AniList", cause = e)
        }
        envelope.errors?.takeIf { it.isNotEmpty() }
            ?.let { throw AniListException(it.first().message) }
        return envelope.data
            ?: throw AniListException("AniList replied ${response.code} with no data")
    }

    private companion object {
        const val MaxRetrySeconds = 10L
    }
}

private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) = continuation.resume(response)
        override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(
            AniListException(
                "No connection to AniList",
                cause = e
            )
        )
    })
    continuation.invokeOnCancellation { cancel() }
}
