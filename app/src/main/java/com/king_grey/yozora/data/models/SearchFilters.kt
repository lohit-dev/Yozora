package com.king_grey.yozora.data.models

import java.time.LocalDate

/** The kinds of release the Format control offers. [api] is what AniList's `format_in` takes. */
enum class SearchFormat(val label: String, val api: List<String>) {
    Tv("TV", listOf("TV")),
    Movie("Movie", listOf("MOVIE")),
    Ova("OVA", listOf("OVA", "ONA")),
    Short("Short", listOf("TV_SHORT")),
}

/** Everything the Filters sheet can narrow a search by. Empty means no narrowing at all. */
data class SearchFilters(
    val genres: Set<String> = emptySet(),
    val season: Season? = null,
    val format: SearchFormat? = null,
    /** First airing year, inclusive on both ends; null is any year. */
    val years: IntRange? = null,
    /** Null is "best match" while text is typed and "most popular" when it is not. */
    val sort: CatalogSort? = null,
) {
    /** How many of the filters narrow the search; the sort only orders it. */
    val count: Int get() = genres.size + (if (season != null) 1 else 0) + (if (format != null) 1 else 0) + (if (years != null) 1 else 0)

    val active: Boolean get() = count > 0

    companion object {
        const val FirstYear = 1990

        /** The last year offered: next year's shows are announced early. */
        val LastYear: Int get() = LocalDate.now().year + 1

        /** AniList's genres. */
        val AllGenres = listOf(
            "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy", "Horror", "Mahou Shoujo", "Mecha",
            "Music", "Mystery", "Psychological", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller",
        )
    }
}
