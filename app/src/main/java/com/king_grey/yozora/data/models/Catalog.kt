package com.king_grey.yozora.data.models

/** How a list on a See all page is ordered. [apiName] is AniList's `MediaSort`. */
enum class CatalogSort(val apiName: String) {
    Trending("TRENDING_DESC"),
    Popular("POPULARITY_DESC"),
    TopRated("SCORE_DESC"),
    New("START_DATE_DESC"),
    Title("TITLE_ROMAJI"),
}

/**
 * Which long list a See all page shows. [key] is how it travels through navigation and back.
 * [sortable] lists let the user pick the order; the others are defined by their order (Trending, Top rated).
 */
sealed interface CatalogSource {
    val key: String
    val defaultSort: CatalogSort
    val sortable: Boolean get() = false

    /** What AniList calls trending right now. */
    data object Trending : CatalogSource {
        override val key = "trending"
        override val defaultSort = CatalogSort.Trending
    }

    data object Popular : CatalogSource {
        override val key = "popular"
        override val defaultSort = CatalogSort.Popular
    }

    /** Best scored, among shows enough people have rated for the score to mean something. */
    data object TopRated : CatalogSource {
        override val key = "top"
        override val defaultSort = CatalogSort.TopRated
    }

    /** Everything airing in the current season. */
    data object CurrentSeason : CatalogSource {
        override val key = "season"
        override val defaultSort = CatalogSort.Popular
        override val sortable = true
    }

    data class Genre(val name: String) : CatalogSource {
        override val key = "genre:$name"
        override val defaultSort = CatalogSort.Popular
        override val sortable = true
    }

    companion object {
        /** The inverse of [key]; anything unknown falls back to Trending so a stale link never crashes. */
        fun parse(key: String?): CatalogSource = when {
            key == null -> Trending
            key == Popular.key -> Popular
            key == TopRated.key -> TopRated
            key == CurrentSeason.key -> CurrentSeason
            key.startsWith("genre:") -> Genre(key.removePrefix("genre:"))
            else -> Trending
        }
    }
}

/** One page of a See all list. [total] is how many titles the whole list has. */
data class CatalogPage(val items: List<HomeTitle>, val hasNext: Boolean, val total: Int)
