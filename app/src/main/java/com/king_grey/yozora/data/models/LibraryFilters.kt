package com.king_grey.yozora.data.models

enum class Genre { Action, Fantasy, Adventure, Comedy, Drama, Romance, SciFi }

enum class Season { Winter, Spring, Summer, Autumn }

enum class MediaFormat { Tv, Movie, Ova, Short }

/** The years the filter slider covers. Picking all of them means "any year". */
val FilterYears: IntRange = 2000..2026

/**
 * What the Library filters sheet edits. An empty group matches everything, so the default
 * value is "no filter". Within a group any pick matches (Action or Comedy); groups combine with AND.
 */
data class LibraryFilters(
    val genres: Set<Genre> = emptySet(),
    val seasons: Set<Season> = emptySet(),
    val format: MediaFormat? = null,
    val years: IntRange = FilterYears,
) {
    /** How many groups are narrowing the list. Shown on the filter button. */
    val activeCount: Int
        get() = listOf(genres.isNotEmpty(), seasons.isNotEmpty(), format != null, years != FilterYears).count { it }

    val isActive: Boolean get() = activeCount > 0

    fun matches(entry: LibraryEntry): Boolean =
        (genres.isEmpty() || entry.genres.any { it in genres }) &&
            (seasons.isEmpty() || entry.season in seasons) &&
            (format == null || entry.format == format) &&
            entry.year in years
}
