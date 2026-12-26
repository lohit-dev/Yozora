package com.king_grey.yozora.data.remote.anilist.mapping

import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.remote.anilist.dto.AiringSlot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * [this] grouped by the local day each slot airs on, earliest first. Every day in [days] is a key,
 * so a day with nothing on is an empty list. Adult titles and slots with no title are left out.
 */
fun List<AiringSlot>.groupedByDay(days: List<LocalDate>, zone: ZoneId): Map<LocalDate, List<AiringEpisode>> {
    val byDay = mapNotNull { it.toEpisode() }
        .sortedBy { it.airsAt }
        .groupBy { it.airsAt.atZone(zone).toLocalDate() }
    return days.associateWith { byDay[it].orEmpty() }
}

/** The same slots as a flat list, with the same ones left out. */
fun List<AiringSlot>.toEpisodes(): List<AiringEpisode> = mapNotNull { it.toEpisode() }

private fun AiringSlot.toEpisode(): AiringEpisode? {
    val media = media?.takeUnless { it.isAdult } ?: return null
    val title = media.title.display ?: return null
    return AiringEpisode(
        id = id,
        titleId = media.id,
        title = title,
        cover = media.coverImage?.poster().orEmpty(),
        episode = episode,
        airsAt = Instant.ofEpochSecond(airingAt),
        reminder = false,
    )
}
