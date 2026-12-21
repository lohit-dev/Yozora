package com.king_grey.yozora.data.remote.anilist.mapping

import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.CastEntry
import com.king_grey.yozora.data.models.CastPage
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.FactKind
import com.king_grey.yozora.data.models.Person
import com.king_grey.yozora.data.models.VoiceRole
import com.king_grey.yozora.data.remote.anilist.dto.CastResponse
import com.king_grey.yozora.data.remote.anilist.dto.CharacterFull
import com.king_grey.yozora.data.remote.anilist.dto.CharacterNode
import com.king_grey.yozora.data.remote.anilist.dto.FuzzyDate
import com.king_grey.yozora.data.remote.anilist.dto.StaffFull
import com.king_grey.yozora.data.remote.anilist.dto.VoiceActorDto
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private fun VoiceActorDto.toPerson(): Person? {
    val label = name?.userPreferred ?: return null
    return Person(id, label, image?.large)
}

private fun CharacterNode.toPerson(): Person? {
    val label = name?.userPreferred ?: return null
    return Person(id, label, image?.large)
}

private fun List<VoiceActorDto>.firstPerson(): Person? = firstNotNullOfOrNull { it.toPerson() }

fun CastResponse.toCastPage(): CastPage {
    val show = media?.title?.display.orEmpty()
    val characters = media?.characters ?: return CastPage(show, 0, emptyList(), hasNext = false)
    val items = characters.edges.mapNotNull { edge ->
        val character = edge.node?.toPerson() ?: return@mapNotNull null
        CastEntry(character, edge.role?.toSentence(), edge.jp.firstPerson(), edge.en.firstPerson())
    }
    return CastPage(show, characters.pageInfo.total, items, characters.pageInfo.hasNextPage)
}

/** "Main character", "Supporting character", "Background character". */
private fun String.toRoleLabel(): String = when (this) {
    "MAIN" -> "Main character"
    "SUPPORTING" -> "Supporting character"
    else -> "Background character"
}

/** "March 20" from a date with no year; null when AniList has no month and day. */
private fun FuzzyDate.toDayMonth(): String? {
    val m = month ?: return null
    val d = day ?: return null
    return Month.of(m.coerceIn(1, 12)).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + d
}

/** "Dec 3, 1988"; the year is left off when AniList has none. */
private fun FuzzyDate.toBorn(): String? {
    val m = month ?: return year?.toString()
    val d = day ?: return year?.toString()
    val label = Month.of(m.coerceIn(1, 12)).getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + d
    return if (year != null) "$label, $year" else label
}

private val Spoiler = Regex("""~!.*?!~""", RegexOption.DOT_MATCHES_ALL)
private val Emphasis = Regex("""(__|\*\*|~~)""")

/** AniList character text is markdown with spoiler marks; spoilers go, the rest is plain words. */
internal fun String?.toCharacterText(): String = (this ?: return "")
    .replace(Spoiler, "")
    .replace(Emphasis, "")
    .toPlainText()

fun CharacterFull.toCharacter(): CharacterDetails? {
    val label = name?.full ?: return null
    val edges = media?.edges.orEmpty()
    val first = edges.firstOrNull()
    val facts = buildList {
        age?.takeIf { it.isNotBlank() }?.let { add(FactKind.Age to it) }
        dateOfBirth?.toDayMonth()?.let { add(FactKind.Birthday to it) }
        gender?.takeIf { it.isNotBlank() }?.let { add(FactKind.Gender to it) }
        bloodType?.takeIf { it.isNotBlank() }?.let { add(FactKind.BloodType to it) }
        favourites?.takeIf { it > 0 }?.let { add(FactKind.Favorites to it.toString()) }
    }
    return CharacterDetails(
        id = id,
        name = label,
        native = name.native?.takeIf { it.isNotBlank() },
        image = image?.large,
        role = first?.characterRole?.toRoleLabel(),
        facts = facts,
        about = description.toCharacterText(),
        japanese = edges.firstNotNullOfOrNull { it.jp.firstPerson() },
        english = edges.firstNotNullOfOrNull { it.en.firstPerson() },
        appearsIn = edges.mapNotNull { it.node?.toHomeTitle() },
    )
}

fun StaffFull.toActor(): ActorDetails? {
    val label = name?.full ?: return null
    val roles = characterMedia?.edges.orEmpty().mapNotNull { edge ->
        val show = edge.node?.takeIf { it.type == null || it.type == "ANIME" } ?: return@mapNotNull null
        val title = show.title.display ?: return@mapNotNull null
        val character = edge.characters.firstNotNullOfOrNull { it.toPerson() } ?: return@mapNotNull null
        VoiceRole(character, show.id, title, show.coverImage?.poster().orEmpty())
    }.distinctBy { it.key }
    return ActorDetails(
        id = id,
        name = label,
        native = name.native?.takeIf { it.isNotBlank() },
        image = image?.large,
        language = languageV2?.takeIf { it.isNotBlank() },
        born = dateOfBirth?.toBorn(),
        total = characterMedia?.pageInfo?.total ?: roles.size,
        roles = roles,
        hasNext = characterMedia?.pageInfo?.hasNextPage == true,
    )
}
