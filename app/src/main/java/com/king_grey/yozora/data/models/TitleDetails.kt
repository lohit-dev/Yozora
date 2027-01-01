package com.king_grey.yozora.data.models

import java.time.Instant

/** Where a show is in its run. */
enum class TitleStatus { Releasing, Finished, NotYetReleased, Cancelled, Hiatus }

/** The episode AniList expects next, and when. */
data class NextEpisode(val number: Int, val airsAt: Instant)

/** A character with the person who voices them in Japanese. [role] is "Main" or "Supporting"; [voice] may be missing. */
data class CastMember(
    val name: String,
    val image: String?,
    val role: String?,
    val voice: String?,
    /** Opens the character's page; 0 when AniList did not say. */
    val characterId: Long = 0,
)

/** A place to watch the show: [site] is its name ("Crunchyroll"), [url] opens it. */
data class WatchLink(val site: String, val url: String)

/** One episode a streaming site lists for the show, with its own picture when it has one. */
data class StreamingEpisode(val title: String, val thumbnail: String?, val url: String, val site: String?)

/** A trailer on a site this app can hand to the system to play, with its picture when the site has one. */
data class Trailer(val url: String, val thumbnail: String? = null, val embed: String? = null)

/** Everything the details screen shows about one show. A field AniList does not know is null, and its row is left out. */
data class TitleDetails(
    val id: Long,
    val title: String,
    val cover: String,
    val status: TitleStatus?,
    /** 0 to 10. */
    val score: Double?,
    val year: Int?,
    /** "TV", "Movie", "OVA"... */
    val format: String?,
    val episodeMinutes: Int?,
    val episodes: Int?,
    val genres: List<String>,
    /** Plain text, paragraphs split by a blank line. Empty when AniList has none. */
    val synopsis: String,
    val studio: String?,
    val source: String?,
    val next: NextEpisode?,
    val trailer: Trailer?,
    val watch: List<WatchLink>,
    val episodeList: List<StreamingEpisode>,
    val shareUrl: String?,
    val cast: List<CastMember>,
    /** Sequels, prequels and the like, each with how it relates in its [HomeTitle.meta]. */
    val related: List<HomeTitle>,
    val similar: List<HomeTitle>,
    /** Every name the show goes by, for sources that list it under another. */
    val names: List<String> = emptyList(),
    /** The title as artwork, to draw in place of [title]; null when there is none. */
    val logo: String? = null,
)
