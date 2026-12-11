package com.king_grey.yozora.ui.library

import androidx.annotation.StringRes
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.Genre
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.MediaFormat
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.models.WatchStatus

@StringRes
internal fun WatchStatus.label(): Int = when (this) {
    WatchStatus.Watching -> R.string.status_watching
    WatchStatus.Planning -> R.string.status_planning
    WatchStatus.Completed -> R.string.status_completed
    WatchStatus.Paused -> R.string.status_paused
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

@StringRes
internal fun Genre.label(): Int = when (this) {
    Genre.Action -> R.string.genre_action
    Genre.Fantasy -> R.string.genre_fantasy
    Genre.Adventure -> R.string.genre_adventure
    Genre.Comedy -> R.string.genre_comedy
    Genre.Drama -> R.string.genre_drama
    Genre.Romance -> R.string.genre_romance
    Genre.SciFi -> R.string.genre_scifi
}

@StringRes
internal fun Season.label(): Int = when (this) {
    Season.Winter -> R.string.season_winter
    Season.Spring -> R.string.season_spring
    Season.Summer -> R.string.season_summer
    Season.Autumn -> R.string.season_autumn
}

@StringRes
internal fun MediaFormat.label(): Int = when (this) {
    MediaFormat.Tv -> R.string.format_tv
    MediaFormat.Movie -> R.string.format_movie
    MediaFormat.Ova -> R.string.format_ova
    MediaFormat.Short -> R.string.format_short
}
