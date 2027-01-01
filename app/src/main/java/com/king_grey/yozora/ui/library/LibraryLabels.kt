package com.king_grey.yozora.ui.library

import androidx.annotation.StringRes
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus

@StringRes
internal fun WatchStatus.label(): Int = when (this) {
    WatchStatus.Watching -> R.string.status_watching
    WatchStatus.Rewatching -> R.string.status_rewatching
    WatchStatus.Planning -> R.string.status_planning
    WatchStatus.Completed -> R.string.status_completed
    WatchStatus.Paused -> R.string.status_paused
    WatchStatus.Dropped -> R.string.status_dropped
}

@StringRes
internal fun AiringState.label(): Int = when (this) {
    AiringState.Airing -> R.string.airing_airing
    AiringState.Finished -> R.string.airing_finished
    AiringState.Upcoming -> R.string.airing_upcoming
}

@StringRes
internal fun LibrarySort.label(): Int = when (this) {
    LibrarySort.RecentlyUpdated -> R.string.sort_recent
    LibrarySort.Title -> R.string.sort_title
    LibrarySort.Score -> R.string.sort_score
}
