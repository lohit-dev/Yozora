package com.king_grey.yozora.data.models

import androidx.annotation.DrawableRes

/** A show on one of Home's poster shelves. [meta] is the quiet second line ("Action · 8.7"). */
data class HomeTitle(
    val id: Long,
    val title: String,
    @DrawableRes val cover: Int,
    val meta: String,
)

/** A trending show: [change] is how many places it moved since yesterday (positive is up). */
data class RankedTitle(
    val title: HomeTitle,
    val rank: Int,
    val change: Int,
)

/** Something the user is part way through. [season] is null for long runners numbered by episode alone. */
data class ContinueEntry(
    val id: Long,
    val title: String,
    @DrawableRes val cover: Int,
    val season: Int?,
    val episode: Int,
    val minutesLeft: Int,
    /** 0..1 of the episode watched. */
    val progress: Float,
    val genres: List<String> = emptyList(),
)

/** The seasonal banner. */
data class SeasonSpotlight(
    val name: String,
    val seriesCount: Int,
    @DrawableRes val cover: Int,
)

data class GenreTile(
    val name: String,
    @DrawableRes val cover: Int,
)

/** Everything Home draws that is not tied to the clock. The first of [continueWatching] is also the hero. */
data class HomeFeed(
    val continueWatching: List<ContinueEntry>,
    val trending: List<RankedTitle>,
    /** Title the [recommended] shelf is based on. */
    val becauseYouWatched: String,
    val recommended: List<HomeTitle>,
    val season: SeasonSpotlight,
    val genres: List<GenreTile>,
    val topRated: List<HomeTitle>,
)
