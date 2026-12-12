package com.king_grey.yozora.data.models

/** The signed-in AniList user. [avatar] is an image URL, or null when the profile has none. */
data class Account(
    val id: Long,
    val name: String,
    val avatar: String?,
)
