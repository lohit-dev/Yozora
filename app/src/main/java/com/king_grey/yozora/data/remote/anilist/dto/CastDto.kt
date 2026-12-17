package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of CastQuery. */
@Serializable
class CastResponse(@SerialName("Media") val media: CastMedia? = null)

@Serializable
class CastMedia(val characters: CastConnection? = null)

@Serializable
class CastConnection(val pageInfo: PageInfo = PageInfo(), val edges: List<CharacterEdge> = emptyList())
