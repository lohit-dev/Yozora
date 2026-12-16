package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of ContinueArtQuery. */
@Serializable
class ContinueArtResponse(@SerialName("Page") val page: ContinueArtPage)

@Serializable
class ContinueArtPage(val media: List<ContinueArtMedia> = emptyList())

@Serializable
class ContinueArtMedia(
    val id: Long = 0,
    val bannerImage: String? = null,
    val streamingEpisodes: List<StreamingEpisodeDto> = emptyList(),
)
