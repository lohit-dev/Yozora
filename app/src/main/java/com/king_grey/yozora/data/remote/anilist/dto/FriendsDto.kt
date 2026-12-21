package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of FriendsQuery. */
@Serializable
class FriendsResponse(@SerialName("Page") val page: FriendsPage = FriendsPage())

@Serializable
class FriendsPage(val pageInfo: PageInfo = PageInfo(), val mediaList: List<FriendEntry> = emptyList())

@Serializable
class FriendEntry(
    val status: String? = null,
    val score: Double? = null,
    val progress: Int? = null,
    val user: Viewer? = null,
)
