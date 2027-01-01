package com.king_grey.yozora.data.remote

import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** One GET that answers with JSON. Null when the server has nothing there (404); any other failure is an [IOException]. */
suspend fun <T> OkHttpClient.getJson(request: Request, json: Json, serializer: KSerializer<T>): T? =
    suspendCancellableCoroutine { continuation ->
        val call = newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)

            override fun onResponse(call: Call, response: Response) {
                try {
                    continuation.resume(response.use { it.decode(json, serializer) })
                } catch (e: IOException) {
                    continuation.resumeWithException(e)
                } catch (e: SerializationException) {
                    continuation.resumeWithException(IOException("Unreadable reply from ${request.url.host}", e))
                }
            }
        })
    }

private fun <T> Response.decode(json: Json, serializer: KSerializer<T>): T? {
    if (code == 404) return null
    if (!isSuccessful) throw IOException("${request.url.host} replied $code")
    return json.decodeFromString(serializer, body.string())
}
