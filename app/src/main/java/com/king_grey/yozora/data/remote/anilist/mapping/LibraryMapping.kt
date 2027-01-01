package com.king_grey.yozora.data.remote.anilist.mapping

import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.remote.anilist.dto.ListCollection
import com.king_grey.yozora.data.remote.anilist.dto.ListEntry
import java.time.Instant

/** Every title on the user's status lists, once. Custom lists only repeat them. */
fun ListCollection.toEntries(): List<LibraryEntry> = lists
    .filterNot { it.isCustomList }
    .flatMap { group -> group.entries.mapNotNull { it.toEntry() } }

private fun ListEntry.toEntry(): LibraryEntry? {
    val title = media.title.display ?: return null
    return LibraryEntry(
        id = media.id,
        title = title,
        cover = media.coverImage?.poster().orEmpty(),
        status = status.toWatchStatus(),
        airing = media.status.toAiringState(),
        progress = progress,
        episodes = media.episodes,
        // AniList stores 0 for "not scored".
        score = score.takeIf { it > 0 },
        updatedAt = Instant.ofEpochSecond(updatedAt),
        genres = media.genres,
        episodeMinutes = media.duration,
    )
}

/** AniList calls rewatching "repeating". */
internal fun String.toWatchStatus(): WatchStatus = when (this) {
    "REPEATING" -> WatchStatus.Rewatching
    "PLANNING" -> WatchStatus.Planning
    "COMPLETED" -> WatchStatus.Completed
    "PAUSED" -> WatchStatus.Paused
    "DROPPED" -> WatchStatus.Dropped
    else -> WatchStatus.Watching
}

/** What AniList calls each list: its "current" is our Watching. */
fun WatchStatus.toApiName(): String = when (this) {
    WatchStatus.Watching -> "CURRENT"
    WatchStatus.Rewatching -> "REPEATING"
    WatchStatus.Planning -> "PLANNING"
    WatchStatus.Completed -> "COMPLETED"
    WatchStatus.Paused -> "PAUSED"
    WatchStatus.Dropped -> "DROPPED"
}

/** A show on hiatus is still on the air. */
internal fun String?.toAiringState(): AiringState = when (this) {
    "NOT_YET_RELEASED" -> AiringState.Upcoming
    "RELEASING", "HIATUS" -> AiringState.Airing
    else -> AiringState.Finished
}
