package com.king_grey.yozora.data.models

import java.time.Instant
import kotlinx.serialization.Serializable

/** Which of the user's lists a title is on. */
enum class WatchStatus { Watching, Rewatching, Planning, Completed, Paused, Dropped }

/** Where the show itself is in its run. */
enum class AiringState { Airing, Finished, Upcoming }

/**
 * One title on the user's list.
 *
 * [id] is the show's AniList id. [cover] is an image URL. [episodes] is null while the total is unknown
 * (long-running shows), and [episodeMinutes] while the length of an episode is.
 */
@Serializable
data class LibraryEntry(
    val id: Long,
    val title: String,
    val cover: String,
    val status: WatchStatus,
    val airing: AiringState,
    val progress: Int,
    val episodes: Int?,
    val score: Double?,
    @Serializable(with = InstantAsMillis::class) val updatedAt: Instant,
    val genres: List<String> = emptyList(),
    val episodeMinutes: Int? = null,
)

/** How the Library grid is ordered. */
enum class LibrarySort { RecentlyUpdated, Title, Score }

/** [this] ordered by [sort]. Unscored titles go last when sorting by score. */
fun List<LibraryEntry>.sortedBy(sort: LibrarySort): List<LibraryEntry> = when (sort) {
    LibrarySort.RecentlyUpdated -> sortedByDescending { it.updatedAt }
    LibrarySort.Title -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    LibrarySort.Score -> sortedWith(compareByDescending<LibraryEntry> { it.score != null }.thenByDescending { it.score })
}
