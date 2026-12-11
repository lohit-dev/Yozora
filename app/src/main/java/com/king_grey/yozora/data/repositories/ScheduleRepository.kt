package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.AiringEpisode
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** What airs on a given day, in airing order. Sample data now; AniList airing schedule later. */
interface ScheduleRepository {
    fun episodesOn(date: LocalDate): Flow<List<AiringEpisode>>
}
