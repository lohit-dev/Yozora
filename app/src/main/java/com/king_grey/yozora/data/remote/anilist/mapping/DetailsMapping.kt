package com.king_grey.yozora.data.remote.anilist.mapping

import com.king_grey.yozora.data.models.CastMember
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.NextEpisode
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.models.StreamingEpisode
import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.data.models.Trailer
import com.king_grey.yozora.data.models.WatchLink
import com.king_grey.yozora.data.remote.anilist.dto.CharacterEdge
import com.king_grey.yozora.data.remote.anilist.dto.DetailsMedia
import com.king_grey.yozora.data.remote.anilist.dto.RelationEdge
import java.time.Instant
import java.util.Locale

/** Null when the show has no title at all, which would leave nothing to put at the top of the screen. */
fun DetailsMedia.toDetails(): TitleDetails? {
    val name = title.display ?: return null
    return TitleDetails(
        id = id,
        title = name,
        cover = coverImage?.poster().orEmpty(),
        status = when (status) {
            "RELEASING" -> TitleStatus.Releasing
            "FINISHED" -> TitleStatus.Finished
            "NOT_YET_RELEASED" -> TitleStatus.NotYetReleased
            "CANCELLED" -> TitleStatus.Cancelled
            "HIATUS" -> TitleStatus.Hiatus
            else -> null
        },
        score = averageScore?.let { it / 10.0 },
        year = seasonYear,
        format = format?.toFormatLabel(),
        episodeMinutes = duration,
        episodes = episodes,
        genres = genres,
        synopsis = description.toPlainText(),
        studio = studios?.nodes?.firstNotNullOfOrNull { it.name },
        source = source?.toSentence(),
        next = nextAiringEpisode?.takeIf { it.episode > 0 && it.airingAt > 0 }
            ?.let { NextEpisode(it.episode, Instant.ofEpochSecond(it.airingAt)) },
        trailer = trailer?.let { t -> t.toUrl()?.let { url -> Trailer(url, t.thumbnail ?: t.fallbackThumbnail(), t.toEmbedUrl()) } },
        watch = externalLinks
            .filter { it.type == "STREAMING" && it.isDisabled != true }
            .mapNotNull { link -> WatchLink(link.site ?: return@mapNotNull null, link.url ?: return@mapNotNull null) }
            .distinctBy { it.site },
        // Episode 1 first, whatever order the sites listed them in; one that carries no number keeps its place at the end.
        episodeList = streamingEpisodes.mapNotNull { episode ->
            StreamingEpisode(episode.title ?: return@mapNotNull null, episode.thumbnail, episode.url ?: return@mapNotNull null, episode.site)
        }.sortedBy { episodeNumber(it.title) ?: Int.MAX_VALUE },
        shareUrl = siteUrl,
        cast = characters?.edges.orEmpty().mapNotNull { it.toCastMember() },
        related = relations?.edges.orEmpty().toRelated(),
        similar = recommendations?.nodes.orEmpty().toRecommended(owned = emptySet()),
        names = (listOfNotNull(title.english, title.romaji) + synonyms).map(String::trim).filter(String::isNotEmpty).distinct(),
    )
}

/** A character and the first voice actor listed for them; null when AniList gave the character no name. */
internal fun CharacterEdge.toCastMember(): CastMember? {
    val character = node?.name?.userPreferred ?: return null
    val actor = voiceActors.firstOrNull { it.name?.userPreferred != null }
    return CastMember(
        name = character,
        image = node.image?.large,
        role = role?.toSentence(),
        voice = actor?.name?.userPreferred,
        characterId = node.id,
    )
}

private val EpisodeWord = Regex("""episode\s+(\d+)""", RegexOption.IGNORE_CASE)

private fun episodeNumber(title: String): Int? = EpisodeWord.find(title)?.groupValues?.get(1)?.toIntOrNull()

private fun com.king_grey.yozora.data.remote.anilist.dto.TrailerDto.fallbackThumbnail(): String? =
    if (site.equals("youtube", ignoreCase = true) && id != null) "https://img.youtube.com/vi/$id/hqdefault.jpg" else null

/** Anime only, the story order first (prequel, sequel, parent) and the rest after; each says how it relates: "Sequel · TV". */
internal fun List<RelationEdge>.toRelated(): List<HomeTitle> = mapNotNull { edge ->
    val node = edge.node?.takeIf { it.type == "ANIME" } ?: return@mapNotNull null
    val name = node.title.display ?: return@mapNotNull null
    val relation = edge.relationType?.toSentence()
    val meta = listOfNotNull(relation, node.format?.toFormatLabel()).joinToString(" · ")
    edge.relationType to HomeTitle(node.id, name, node.coverImage?.poster().orEmpty(), meta)
}.sortedBy { (type, _) -> RelationOrder.indexOf(type).let { if (it < 0) RelationOrder.size else it } }
    .map { it.second }
    .distinctBy { it.id }

private val RelationOrder = listOf("PREQUEL", "SEQUEL", "PARENT", "SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "CHARACTER", "OTHER")

/** The player page of the site, to show inside the app instead of handing the link away. */
private fun com.king_grey.yozora.data.remote.anilist.dto.TrailerDto.toEmbedUrl(): String? {
    val key = id ?: return null
    return when (site?.lowercase(Locale.ROOT)) {
        "youtube" -> "https://www.youtube.com/embed/$key?autoplay=1&playsinline=1&rel=0&fs=0"
        "dailymotion" -> "https://www.dailymotion.com/embed/video/$key?autoplay=1"
        else -> null
    }
}

private fun com.king_grey.yozora.data.remote.anilist.dto.TrailerDto.toUrl(): String? {
    val key = id ?: return null
    return when (site?.lowercase(Locale.ROOT)) {
        "youtube" -> "https://www.youtube.com/watch?v=$key"
        "dailymotion" -> "https://www.dailymotion.com/video/$key"
        else -> null
    }
}

private fun String.toFormatLabel(): String = when (this) {
    "TV" -> "TV"
    "TV_SHORT" -> "TV short"
    "MOVIE" -> "Movie"
    "OVA", "ONA" -> this
    else -> toSentence()
}

/** "LIGHT_NOVEL" -> "Light novel". */
fun String.toSentence(): String =
    lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar { it.titlecase(Locale.ROOT) }

private val Tag = Regex("<[^>]+>")
private val LineBreak = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val BlankRuns = Regex("\n{3,}")

/** AniList descriptions come with HTML bits (<br>, <i>) even when asked for plain text; this keeps the words and the paragraphs. */
fun String?.toPlainText(): String = (this ?: return "")
    .replace(LineBreak, "\n")
    .replace(Tag, "")
    .replace("&quot;", "\"")
    .replace("&#039;", "'")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&amp;", "&")
    .replace(BlankRuns, "\n\n")
    .trim()
