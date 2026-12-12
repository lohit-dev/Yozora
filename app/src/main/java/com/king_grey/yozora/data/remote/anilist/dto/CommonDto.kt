package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.Serializable

@Serializable
class PageInfo(val hasNextPage: Boolean = false, val total: Int = 0)

@Serializable
class MediaTitle(val romaji: String? = null, val english: String? = null) {
    /** English when AniList has one, otherwise the romaji title. */
    val display: String? get() = english ?: romaji
}

/** [large] is the poster, [extraLarge] the sharp one for the hero and banners. */
@Serializable
class MediaCover(val large: String? = null, val extraLarge: String? = null)
