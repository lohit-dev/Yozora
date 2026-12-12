package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.dto.AiringSlot
import com.king_grey.yozora.data.remote.anilist.dto.ScheduleResponse
import com.king_grey.yozora.data.remote.anilist.mapping.groupedByDay
import com.king_grey.yozora.data.remote.anilist.queries.ScheduleQuery
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The airing schedule from AniList. A range of days is one query (paged 50 slots at a time),
 * and each day is kept for [Ttl], so Home's "today" and the Schedule week share their requests.
 */
@Singleton
class AniListScheduleRepository @Inject constructor(
    private val client: AniListClient,
    private val clock: Clock,
) : ScheduleRepository {

    private class Cached(val episodes: List<AiringEpisode>, val fetchedAt: Instant)

    private val cache = HashMap<LocalDate, Cached>()
    private val lock = Mutex()

    override fun episodesIn(days: List<LocalDate>): Flow<Map<LocalDate, List<AiringEpisode>>> = flow {
        emit(lock.withLock { load(days) })
    }

    private suspend fun load(days: List<LocalDate>): Map<LocalDate, List<AiringEpisode>> {
        val now = clock.instant()
        val stale = days.filter { day -> cache[day]?.let { Duration.between(it.fetchedAt, now) < Ttl } != true }
        if (stale.isNotEmpty()) {
            // One request for the span of what is missing; every day inside it is stored, not only the stale ones.
            val first = stale.min()
            val span = List((stale.max().toEpochDay() - first.toEpochDay()).toInt() + 1) { first.plusDays(it.toLong()) }
            fetch(span).forEach { (day, episodes) -> cache[day] = Cached(episodes, now) }
        }
        return days.associateWith { cache.getValue(it).episodes }
    }

    private suspend fun fetch(days: List<LocalDate>): Map<LocalDate, List<AiringEpisode>> {
        val zone = clock.zone
        val from = days.first().atStartOfDay(zone).toEpochSecond() - 1
        val to = days.last().plusDays(1).atStartOfDay(zone).toEpochSecond()
        val slots = ArrayList<AiringSlot>()
        var page = 1
        do {
            val response = client.query(
                query = ScheduleQuery,
                variables = buildJsonObject {
                    put("from", from)
                    put("to", to)
                    put("page", page)
                },
                serializer = ScheduleResponse.serializer(),
            ).page
            slots += response.airingSchedules
            page++
        } while (response.pageInfo.hasNextPage && page <= MaxPages)
        return slots.groupedByDay(days, zone)
    }

    private companion object {
        val Ttl: Duration = Duration.ofMinutes(15)
        const val MaxPages = 10
    }
}
