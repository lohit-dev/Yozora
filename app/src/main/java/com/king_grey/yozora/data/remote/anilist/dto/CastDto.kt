package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of CastQuery. */
@Serializable
class CastResponse(@SerialName("Media") val media: CastMedia? = null)

@Serializable
class CastMedia(val title: MediaTitle = MediaTitle(), val characters: CastConnection? = null)

@Serializable
class CastConnection(val pageInfo: PageInfo = PageInfo(), val edges: List<CastEdge> = emptyList())

/** [jp] and [en] are the same field asked twice, by language. */
@Serializable
class CastEdge(
    val role: String? = null,
    val node: CharacterNode? = null,
    val jp: List<VoiceActorDto> = emptyList(),
    val en: List<VoiceActorDto> = emptyList(),
)

/** The reply of CharacterQuery. */
@Serializable
class CharacterResponse(@SerialName("Character") val character: CharacterFull? = null)

@Serializable
class CharacterFull(
    val id: Long = 0,
    val name: PersonName? = null,
    val image: MediaCover? = null,
    val description: String? = null,
    val age: String? = null,
    val gender: String? = null,
    val bloodType: String? = null,
    val favourites: Int? = null,
    val dateOfBirth: FuzzyDate? = null,
    val media: CharacterMediaEdges? = null,
)

@Serializable
class FuzzyDate(val year: Int? = null, val month: Int? = null, val day: Int? = null)

@Serializable
class CharacterMediaEdges(val edges: List<CharacterMediaEdge> = emptyList())

@Serializable
class CharacterMediaEdge(
    val characterRole: String? = null,
    val node: BrowseMedia? = null,
    val jp: List<VoiceActorDto> = emptyList(),
    val en: List<VoiceActorDto> = emptyList(),
)

/** The reply of StaffQuery. */
@Serializable
class StaffResponse(@SerialName("Staff") val staff: StaffFull? = null)

@Serializable
class StaffFull(
    val id: Long = 0,
    val name: PersonName? = null,
    val image: MediaCover? = null,
    val languageV2: String? = null,
    val dateOfBirth: FuzzyDate? = null,
    val characterMedia: StaffRoles? = null,
)

@Serializable
class StaffRoles(val pageInfo: PageInfo = PageInfo(), val edges: List<StaffRoleEdge> = emptyList())

@Serializable
class StaffRoleEdge(val characters: List<CharacterNode> = emptyList(), val node: BrowseMedia? = null)
