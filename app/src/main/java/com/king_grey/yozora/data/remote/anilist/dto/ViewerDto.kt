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
