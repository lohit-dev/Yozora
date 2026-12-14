package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.AniListException
import com.king_grey.yozora.data.remote.anilist.dto.DetailsResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toDetails
import com.king_grey.yozora.data.remote.anilist.queries.DetailsQuery
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Singleton
class AniListDetailsRepository @Inject constructor(
    private val client: AniListClient,
    private val clock: Clock,
) : DetailsRepository {

    private class Cached(val at: Instant, val details: TitleDetails)

    /** The 32 shows opened most recently, least recent dropped first. */
    private val cache = object : LinkedHashMap<Long, Cached>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Cached>) = size > MaxCached
    }

    override suspend fun details(id: Long, refresh: Boolean): TitleDetails {
        val now = clock.instant()
        if (!refresh) {
            synchronized(cache) { cache[id] }?.takeIf { Duration.between(it.at, now) < Fresh }?.let { return it.details }
        }
        val reply = client.query(DetailsQuery, buildJsonObject { put("id", id) }, DetailsResponse.serializer())
        val details = reply.media.toDetails() ?: throw AniListException("AniList has no title for show $id")
        synchronized(cache) { cache[id] = Cached(now, details) }
        return details
    }

    private companion object {
        const val MaxCached = 32
        val Fresh: Duration = Duration.ofMinutes(10)
    }
}
