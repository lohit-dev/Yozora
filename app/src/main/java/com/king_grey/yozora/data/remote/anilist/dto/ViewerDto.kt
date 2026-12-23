package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class ViewerResponse(@SerialName("Viewer") val viewer: Viewer)

@Serializable
class Viewer(
    val id: Long,
    val name: String,
    val avatar: Avatar? = null,
)

@Serializable
class Avatar(val large: String? = null)

@Serializable
class ViewerStatsResponse(@SerialName("Viewer") val viewer: StatsViewer)

@Serializable
class StatsViewer(val statistics: Statistics)

@Serializable
class Statistics(val anime: AnimeStatistics)

@Serializable
class AnimeStatistics(
    val count: Int = 0,
    val minutesWatched: Long = 0,
    val statuses: List<StatusCount>? = null,
)

@Serializable
class StatusCount(val status: String? = null, val count: Int = 0)
