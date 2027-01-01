package com.king_grey.yozora.data.remote.aniskip

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of AniList's idMal lookup: AniSkip knows shows by their MyAnimeList id. */
@Serializable
class MalIdResponse(@SerialName("Media") val media: MalIdMedia)

@Serializable
class MalIdMedia(val idMal: Long? = null)

@Serializable
class SkipTimesResponse(val results: List<SkipTimeDto> = emptyList())

@Serializable
class SkipTimeDto(val interval: SkipIntervalDto, val skipType: String)

/** Seconds from the start of the episode. */
@Serializable
class SkipIntervalDto(val startTime: Double, val endTime: Double)
