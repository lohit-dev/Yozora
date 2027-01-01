package com.king_grey.yozora.data.repositories

import android.util.Log
import com.king_grey.yozora.data.remote.getJson
import com.king_grey.yozora.data.remote.tmdb.TmdbIds
import com.king_grey.yozora.data.remote.tmdb.TmdbImages
import com.king_grey.yozora.data.remote.tmdb.bestLogo
import com.king_grey.yozora.data.remote.tmdb.mediaType
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.nullable
import okhttp3.OkHttpClient
import okhttp3.Request

/** TMDB's API Read Access Token; blank turns logos off. */
class TmdbConfig(val token: String)

/** TMDB has the logos but not AniList's ids, so arm.haglund.dev is asked which TMDB entry a show is first. */
@Singleton
class TmdbLogoRepository @Inject constructor(
    private val http: OkHttpClient,
    private val json: Json,
    private val config: TmdbConfig,
) : LogoRepository {

    /** By AniList id. An empty string is a show known to have no logo; failures are not kept. */
    private val cache = ConcurrentHashMap<Long, String>()

    override suspend fun logo(id: Long, format: String?): String? {
        if (config.token.isBlank()) return null
        cache[id]?.let { return it.ifEmpty { null } }
        return try {
            withTimeoutOrNull(Wait) {
                val logo = fetch(id, format)
                cache[id] = logo.orEmpty()
                logo
            }
        } catch (e: IOException) {
            Log.w("TmdbLogos", "No logo for show $id", e)
            null
        }
    }

    private suspend fun fetch(id: Long, format: String?): String? {
        val mapping = Request.Builder()
            .url("https://arm.haglund.dev/api/v2/ids?source=anilist&id=$id&include=themoviedb,themoviedb-season")
            .build()
        val ids = http.getJson(mapping, json, TmdbIds.serializer().nullable) ?: return null
        val tmdbId = ids.themoviedb ?: return null
        val images = Request.Builder()
            .url("https://api.themoviedb.org/3/${ids.mediaType(format)}/$tmdbId/images?include_image_language=en,null,ja")
            .header("Authorization", "Bearer ${config.token}")
            .build()
        return http.getJson(images, json, TmdbImages.serializer())?.bestLogo()
    }

    private companion object {
        val Wait = 3.seconds
    }
}
