package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.AiringEpisode
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What airs on each given day, in airing order. Fails with an IOException when AniList cannot be reached. */
interface ScheduleRepository {
    /** Every day in [days] is a key, empty when nothing airs. One request covers the whole range. */
    fun episodesIn(days: List<LocalDate>): Flow<Map<LocalDate, List<AiringEpisode>>>

    fun episodesOn(date: LocalDate): Flow<List<AiringEpisode>> = episodesIn(listOf(date)).map { it[date].orEmpty() }
}
