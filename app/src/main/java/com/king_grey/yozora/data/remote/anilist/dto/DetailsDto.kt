package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The reply of DetailsQuery. */
@Serializable
class DetailsResponse(@SerialName("Media") val media: DetailsMedia)

@Serializable
class DetailsMedia(
    val id: Long = 0,
    val format: String? = null,
    val status: String? = null,
    val episodes: Int? = null,
    val duration: Int? = null,
    val source: String? = null,
    val seasonYear: Int? = null,
    /** 0 to 100. */
    val averageScore: Int? = null,
    val genres: List<String> = emptyList(),
    val description: String? = null,
    val siteUrl: String? = null,
    val title: MediaTitle = MediaTitle(),
    val synonyms: List<String> = emptyList(),
    val coverImage: MediaCover? = null,
    val nextAiringEpisode: NextAiringDto? = null,
    val studios: StudioNodes? = null,
    val trailer: TrailerDto? = null,
    val externalLinks: List<ExternalLinkDto> = emptyList(),
    val streamingEpisodes: List<StreamingEpisodeDto> = emptyList(),
    val relations: RelationEdges? = null,
    val characters: CharacterEdges? = null,
    val recommendations: RecommendationNodes? = null,
)

/** [airingAt] is in seconds since the epoch. */
@Serializable
class NextAiringDto(val episode: Int = 0, val airingAt: Long = 0)

@Serializable
class StudioNodes(val nodes: List<StudioDto> = emptyList())

@Serializable
class StudioDto(val name: String? = null)

@Serializable
class TrailerDto(val id: String? = null, val site: String? = null, val thumbnail: String? = null)

@Serializable
class ExternalLinkDto(
    val url: String? = null,
    val site: String? = null,
    val type: String? = null,
    val isDisabled: Boolean? = null,
)

@Serializable
class StreamingEpisodeDto(
    val title: String? = null,
    val thumbnail: String? = null,
    val url: String? = null,
    val site: String? = null,
)

@Serializable
class CharacterEdges(val edges: List<CharacterEdge> = emptyList())

@Serializable
class CharacterEdge(
    val role: String? = null,
    val node: CharacterNode? = null,
    val voiceActors: List<VoiceActorDto> = emptyList(),
)

@Serializable
class CharacterNode(val id: Long = 0, val name: PersonName? = null, val image: MediaCover? = null)

@Serializable
class VoiceActorDto(val id: Long = 0, val name: PersonName? = null, val image: MediaCover? = null)

@Serializable
class PersonName(val userPreferred: String? = null, val full: String? = null, val native: String? = null)

@Serializable
class RelationEdges(val edges: List<RelationEdge> = emptyList())

@Serializable
class RelationEdge(val relationType: String? = null, val node: RelationNode? = null)

/** [type] is ANIME or MANGA: only anime has a page here. */
@Serializable
class RelationNode(
    val id: Long = 0,
    val type: String? = null,
    val format: String? = null,
    val title: MediaTitle = MediaTitle(),
    val coverImage: MediaCover? = null,
)

/** The reply of SimilarQuery. */
@Serializable
class SimilarResponse(@SerialName("Media") val media: SimilarMedia)

@Serializable
class SimilarMedia(val genres: List<String> = emptyList(), val recommendations: SimilarRecommendations? = null)

@Serializable
class SimilarRecommendations(val pageInfo: PageInfo = PageInfo(), val nodes: List<RecommendationNode> = emptyList())
