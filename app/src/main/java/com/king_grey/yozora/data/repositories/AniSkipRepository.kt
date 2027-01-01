package com.king_grey.yozora.data.repositories

import android.util.Log
import com.king_grey.yozora.data.models.SkipSegment
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.queries.MalIdQuery
import com.king_grey.yozora.data.remote.aniskip.MalIdResponse
import com.king_grey.yozora.data.remote.aniskip.SkipTimesResponse
import com.king_grey.yozora.data.remote.aniskip.toSegments
import com.king_grey.yozora.data.remote.getJson
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class AniSkipRepository @Inject constructor(
    private val client: AniListClient,
    private val http: OkHttpClient,
    private val json: Json,
) : SkipRepository {

    private val malIds = ConcurrentHashMap<Long, Long>()

    override suspend fun segments(titleId: Long, episode: Int, durationMs: Long): List<SkipSegment> {
        if (episode < 1 || durationMs <= 0) return emptyList()
        return try {
            val malId = malId(titleId) ?: return emptyList()
            // The length makes AniSkip leave out timings made on a different cut of the episode.
            val request = Request.Builder()
                .url(
                    "https://api.aniskip.com/v2/skip-times/$malId/$episode" +
                        "?types=op&types=ed&episodeLength=${durationMs / 1000.0}",
                )
                .build()
            http.getJson(request, json, SkipTimesResponse.serializer())?.toSegments().orEmpty()
        } catch (e: IOException) {
            Log.w("AniSkip", "No skip times for show $titleId episode $episode", e)
            emptyList()
        }
    }

    private suspend fun malId(titleId: Long): Long? {
        malIds[titleId]?.let { return it }
        val reply = client.query(MalIdQuery, buildJsonObject { put("id", titleId) }, MalIdResponse.serializer())
        val malId = reply.media.idMal ?: return null
        malIds[titleId] = malId
        return malId
    }
}
