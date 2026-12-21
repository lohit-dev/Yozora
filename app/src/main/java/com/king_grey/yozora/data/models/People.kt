package com.king_grey.yozora.data.models

/** A character or a voice actor, as a row shows them. */
data class Person(val id: Long, val name: String, val image: String?)

/** One character of a show with the people who voice them in each language (null when AniList lists none). */
data class CastEntry(val character: Person, val role: String?, val japanese: Person?, val english: Person?)

/** One page of a show's whole cast; [total] is how many characters the show has, [title] is the show's name. */
data class CastPage(val title: String, val total: Int, val items: List<CastEntry>, val hasNext: Boolean)

/** A character's own page. Facts AniList does not know are null and are left out of the card. */
data class CharacterDetails(
    val id: Long,
    val name: String,
    val native: String?,
    val image: String?,
    /** "Main character", "Supporting character"... from the show they are most known for. */
    val role: String?,
    /** Label and value pairs for the facts card: age, birthday, gender, blood type, favourites. */
    val facts: List<Pair<FactKind, String>>,
    val about: String,
    val japanese: Person?,
    val english: Person?,
    val appearsIn: List<HomeTitle>,
)

enum class FactKind { Age, Birthday, Gender, BloodType, Favorites }

/** A voice actor's own page. [subtitle] is "Japanese · born Dec 3, 1988" as far as AniList says. */
data class ActorDetails(
    val id: Long,
    val name: String,
    val native: String?,
    val image: String?,
    val language: String?,
    val born: String?,
    val total: Int,
    val roles: List<VoiceRole>,
    /** More roles wait on the next page. */
    val hasNext: Boolean = false,
)

/** One part an actor played: [character] in the show [title]. */
data class VoiceRole(val character: Person, val titleId: Long, val title: String, val cover: String) {
    /** One part of one show; what lists key on. */
    val key: String get() = "$titleId-${character.id}"
}

/** Someone the signed-in user follows on AniList who has a show on their list. */
data class Friend(
    val id: Long,
    val name: String,
    val avatar: String?,
    val status: WatchStatus? = null,
    /** What they rated it, 0 to 10; null when they have not scored it. */
    val score: Double? = null,
    val progress: Int = 0,
)
