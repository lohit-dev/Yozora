package com.king_grey.yozora.data.remote.anilist.mapping

import com.king_grey.yozora.data.models.Featured
import com.king_grey.yozora.data.models.GenreTile
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.remote.anilist.dto.BrowseMedia
import com.king_grey.yozora.data.remote.anilist.dto.MediaPage
import com.king_grey.yozora.data.remote.anilist.dto.RecommendationNode
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Home's public shelves, as AniList sent them. */
class Browse(
    val trending: List<BrowseMedia>,
    val top: List<BrowseMedia>,
    val popular: List<BrowseMedia>,
    val seasonCover: String,
    val genres: List<GenreTile>,
)

/** Splits the aliased reply of BrowseQuery. [genres] are the names used to build the query, in order. */
fun JsonObject.toBrowse(json: Json, genres: List<String>): Browse {
    fun page(key: String): MediaPage = json.decodeFromJsonElement(MediaPage.serializer(), getValue(key))
    val season = page("season")
    val usedCovers = HashSet<String>()
    return Browse(
        trending = page("trending").media,
        top = page("top").media,
        popular = page("popular").media,
        // The banner card is wide, so wide art comes first; a poster cut down to that shape shows only its middle.
        seasonCover = season.media.firstNotNullOfOrNull { it.bannerImage }
            ?: season.media.firstOrNull()?.coverImage?.extraLarge.orEmpty(),
        genres = genres.mapIndexedNotNull { i, name ->
            // The first of its posters no tile has yet.
            val cover = page("g$i").media.mapNotNull { it.coverImage?.extraLarge }.firstOrNull { usedCovers.add(it) }
                ?: return@mapIndexedNotNull null
            GenreTile(name, cover)
        },
    )
}

/** "Action · 8.7", "Movie · 8.8", or whichever half exists. Null when the show has no title. */
fun BrowseMedia.toHomeTitle(): HomeTitle? {
    val name = title.display ?: return null
    val kind = if (format == "MOVIE") "Movie" else genres.firstOrNull()
    val score = averageScore?.let { String.format(Locale.ROOT, "%.1f", it / 10.0) }
    return HomeTitle(id, name, coverImage?.poster().orEmpty(), listOfNotNull(kind, score).joinToString(" · "))
}

/** A search result: "TV · 8.7", the kind of release first, as the design's grid has it. */
fun BrowseMedia.toResultTitle(): HomeTitle? {
    val name = title.display ?: return null
    val kind = when (format) {
        "TV" -> "TV"
        "MOVIE" -> "Movie"
        "TV_SHORT" -> "Short"
        null -> null
        else -> format
    }
    val score = averageScore?.let { String.format(Locale.ROOT, "%.1f", it / 10.0) }
    return HomeTitle(id, name, coverImage?.poster().orEmpty(), listOfNotNull(kind, score).joinToString(" · "))
}

/** A featured pick for the hero carousel. */
fun BrowseMedia.toFeatured(): Featured? {
    val name = title.display ?: return null
    return Featured(id, name, coverImage?.poster().orEmpty(), genres, duration)
}

/** Recommendations the community rated up, without the shows the user already has. */
fun List<RecommendationNode>.toRecommended(owned: Set<Long>): List<HomeTitle> = this
    .filter { (it.rating ?: 0) > 0 }
    .mapNotNull { it.mediaRecommendation }
    .filterNot { it.id in owned }
    .mapNotNull { it.toHomeTitle() }

fun LibraryEntry.toContinueEntry() = ContinueEntry(
    id = id,
    title = title,
    cover = cover,
    episode = progress + 1,
    episodeMinutes = episodeMinutes,
    progress = if (episodes != null && episodes > 0) (progress.toFloat() / episodes).coerceIn(0f, 1f) else 0f,
)

private val EpisodeNumber = Regex("""episode\s+(\d+)""", RegexOption.IGNORE_CASE)

/** The picture of [episode] that a streaming site lists, else the show's banner, else null (the poster then stands in). */
fun com.king_grey.yozora.data.remote.anilist.dto.ContinueArtMedia.stillFor(episode: Int): String? {
    val exact = streamingEpisodes.firstOrNull { listed ->
        listed.thumbnail != null && EpisodeNumber.find(listed.title.orEmpty())?.groupValues?.get(1)?.toIntOrNull() == episode
    }
    return exact?.thumbnail ?: bannerImage
}
