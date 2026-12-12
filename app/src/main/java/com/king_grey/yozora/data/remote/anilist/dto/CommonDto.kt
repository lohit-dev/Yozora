package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.Serializable

@Serializable
class PageInfo(val hasNextPage: Boolean = false, val total: Int = 0)

@Serializable
class MediaTitle(val romaji: String? = null, val english: String? = null) {
    /** English when AniList has one, otherwise the romaji title. */
    val display: String? get() = english ?: romaji
}

/** AniList's cover sizes: [large] is about 230 px wide, [extraLarge] about 460 px. */
@Serializable
class MediaCover(val large: String? = null, val extraLarge: String? = null) {
    /** The sharpest one there is, so posters stay crisp on shelves, grids and the hero. */
    fun poster(): String? = extraLarge ?: large
}
