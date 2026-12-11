package com.king_grey.yozora.data.models

import androidx.annotation.DrawableRes
import java.time.Instant

/** Which of the user's lists a title is on. */
enum class WatchStatus { Watching, Planning, Completed, Paused }

/** Where the show itself is in its run. */
enum class AiringState { Airing, Finished, Upcoming }

/**
 * One title on the user's list.
 *
 * [cover] is a bundled stand-in; it becomes an image URL once AniList is connected.
 * [episodes] is null while the total is unknown (long-running shows).
 */
data class LibraryEntry(
    val id: Long,
    val title: String,
    @DrawableRes val cover: Int,
    val status: WatchStatus,
    val airing: AiringState,
    val progress: Int,
    val episodes: Int?,
    val score: Double?,
    val updatedAt: Instant,
    val genres: Set<Genre> = emptySet(),
    val season: Season = Season.Spring,
    val format: MediaFormat = MediaFormat.Tv,
    /** Year the show first aired. */
    val year: Int = 2020,
)

/** How the Library grid is ordered. */
enum class LibrarySort { RecentlyUpdated, Title, Score }

/** [this] ordered by [sort]. Unscored titles go last when sorting by score. */
fun List<LibraryEntry>.sortedBy(sort: LibrarySort): List<LibraryEntry> = when (sort) {
    LibrarySort.RecentlyUpdated -> sortedByDescending { it.updatedAt }
    LibrarySort.Title -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    LibrarySort.Score -> sortedWith(compareByDescending<LibraryEntry> { it.score != null }.thenByDescending { it.score })
}
