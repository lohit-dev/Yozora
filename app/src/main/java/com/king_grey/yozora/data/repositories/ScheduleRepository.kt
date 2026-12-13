package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.AiringEpisode
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * What airs on each given day, in airing order. Like Home, the saved answer for the same days comes first and the fresh
 * one follows; [refresh] skips both caches. Fails with an IOException only when there is no saved answer and no connection.
 */
interface ScheduleRepository {
    /** Every day in [days] is a key, empty when nothing airs. One request covers the whole range. */
    fun episodesIn(days: List<LocalDate>, refresh: Boolean = false): Flow<Map<LocalDate, List<AiringEpisode>>>

    fun episodesOn(date: LocalDate, refresh: Boolean = false): Flow<List<AiringEpisode>> =
        episodesIn(listOf(date), refresh).map { it[date].orEmpty() }
}
