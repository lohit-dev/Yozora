package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A page of shows; Home's queries use one alias per page, so each alias decodes to this. */
@Serializable
class MediaPage(
    val pageInfo: PageInfo = PageInfo(),
    val media: List<BrowseMedia> = emptyList(),
)

@Serializable
class BrowseMedia(
    val id: Long = 0,
    val format: String? = null,
    /** 0 to 100. */
    val averageScore: Int? = null,
    val duration: Int? = null,
    val genres: List<String> = emptyList(),
    val title: MediaTitle = MediaTitle(),
    val coverImage: MediaCover? = null,
)

@Serializable
class RecommendationsResponse(@SerialName("Media") val media: RecommendedFrom)

@Serializable
class RecommendedFrom(val recommendations: RecommendationNodes)

@Serializable
class RecommendationNodes(val nodes: List<RecommendationNode> = emptyList())

@Serializable
class RecommendationNode(
    val rating: Int? = null,
    val mediaRecommendation: BrowseMedia? = null,
)

/** The reply of CatalogQuery: a single `Page`. */
@Serializable
class CatalogResponse(@SerialName("Page") val page: MediaPage)
