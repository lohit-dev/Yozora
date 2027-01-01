package com.king_grey.yozora.data.remote.anilist.dto

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.TitleLanguage
import kotlinx.serialization.Serializable

@Serializable
class PageInfo(val hasNextPage: Boolean = false, val total: Int = 0)

@Serializable
class MediaTitle(val romaji: String? = null, val english: String? = null) {
    /** The language picked in Settings when AniList has it, otherwise the other one. */
    val display: String?
        get() = if (CurrentSettings.value.titleLanguage == TitleLanguage.Romaji) romaji ?: english else english ?: romaji
}

/** AniList's cover sizes: [large] is about 230 px wide, [extraLarge] about 460 px. */
@Serializable
class MediaCover(val large: String? = null, val extraLarge: String? = null) {
    /** The sharpest one there is, so posters stay crisp on shelves, grids and the hero. */
    fun poster(): String? = extraLarge ?: large
}
