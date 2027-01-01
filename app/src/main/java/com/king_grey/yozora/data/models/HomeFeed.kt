package com.king_grey.yozora.data.models

import kotlinx.serialization.Serializable

/** A show on one of Home's poster shelves. [meta] is the quiet second line ("Action · 8.7"). */
@Serializable
data class HomeTitle(
    val id: Long,
    val title: String,
    val cover: String,
    val meta: String,
)

/** A trending show. [change] is how many places it moved since yesterday (positive is up); AniList does not say, so it stays 0. */
@Serializable
data class RankedTitle(
    val title: HomeTitle,
    val rank: Int,
    val change: Int = 0,
)

/** Something the user is part way through: [episode] is the next one to watch, [progress] is 0..1 of the series. */
@Serializable
data class ContinueEntry(
    val id: Long,
    val title: String,
    val cover: String,
    val episode: Int,
    val episodeMinutes: Int?,
    val progress: Float,
    /** A wide picture of the episode (or the show) to use in place of the poster; null when there is none. */
    val still: String? = null,
    /** Stopped part way through [episode] on this phone. */
    val resuming: Boolean = false,
)

/** One page of the hero carousel: a featured pick, never something the user is watching (that has its own shelf). */
@Serializable
data class Featured(
    val id: Long,
    val title: String,
    val cover: String,
    val genres: List<String>,
    val episodeMinutes: Int?,
    /** The title as artwork, to draw in place of [title]; null when there is none. */
    val logo: String? = null,
)

/** The seasonal banner. */
@Serializable
data class SeasonSpotlight(
    val season: Season,
    val year: Int,
    val seriesCount: Int,
    val cover: String,
)

@Serializable
data class GenreTile(
    val name: String,
    val cover: String,
)

/**
 * Everything Home draws that is not tied to the clock. [continueWatching] is empty when nobody is signed in.
 * [recommendedFor] is the show the [recommended] shelf is based on, or null when it is just what is popular.
 */
@Serializable
data class HomeFeed(
    val heroes: List<Featured>,
    val continueWatching: List<ContinueEntry>,
    val trending: List<RankedTitle>,
    val recommendedFor: String?,
    val recommended: List<HomeTitle>,
    val season: SeasonSpotlight,
    val genres: List<GenreTile>,
    val topRated: List<HomeTitle>,
)
