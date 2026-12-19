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
 * A [ranked] list shows its order as numbers (rows); the others are poster grids. Every list offers [sorts] as chips.
 */
sealed interface CatalogSource {
    val key: String
    val defaultSort: CatalogSort
    val ranked: Boolean get() = true
    val sorts: List<CatalogSort> get() = RankedSorts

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
        override val ranked = false
        override val sorts = GridSorts
    }

    data class Genre(val name: String) : CatalogSource {
        override val key = "genre:$name"
        override val defaultSort = CatalogSort.Popular
        override val ranked = false
        override val sorts = GridSorts
    }

    /** Everything a studio made, most popular first. */
    data class Studio(val id: Long, val name: String) : CatalogSource {
        override val key = "studio:$id:$name"
        override val defaultSort = CatalogSort.Popular
        override val ranked = false
        override val sorts = GridSorts
    }

    companion object {
        /** What a ranked list can be ordered by: the three the app already has shelves for. */
        val RankedSorts = listOf(CatalogSort.Trending, CatalogSort.Popular, CatalogSort.TopRated)

        /** What a grid can be ordered by, as in the Genre design. */
        val GridSorts = listOf(CatalogSort.Popular, CatalogSort.TopRated, CatalogSort.New, CatalogSort.Title)

        /** The inverse of [key]; anything unknown falls back to Trending so a stale link never crashes. */
        fun parse(key: String?): CatalogSource = when {
            key == null -> Trending
            key == Popular.key -> Popular
            key == TopRated.key -> TopRated
            key == CurrentSeason.key -> CurrentSeason
            key.startsWith("genre:") -> Genre(key.removePrefix("genre:"))
            key.startsWith("studio:") -> key.removePrefix("studio:").split(':', limit = 2).let { (id, name) -> Studio(id.toLongOrNull() ?: 0L, name) }
            else -> Trending
        }
    }
}

/** A studio found by name. */
data class StudioHit(val id: Long, val name: String)

/** One page of a See all list. [total] is how many titles the whole list has. */
data class CatalogPage(val items: List<HomeTitle>, val hasNext: Boolean, val total: Int)
