package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class ScheduleResponse(@SerialName("Page") val page: SchedulePage)

@Serializable
class SchedulePage(
    val pageInfo: PageInfo,
    val airingSchedules: List<AiringSlot>,
)

/** One episode airing at [airingAt] (epoch seconds). */
@Serializable
class AiringSlot(
    val id: Long,
    val episode: Int,
    val airingAt: Long,
    val media: Media? = null,
)

@Serializable
class Media(
    val id: Long,
    val isAdult: Boolean = false,
    val title: MediaTitle = MediaTitle(),
    val coverImage: MediaCover? = null,
)
