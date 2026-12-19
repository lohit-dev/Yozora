package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class StudioSearchResponse(@SerialName("Page") val page: StudioSearchPage)

@Serializable
class StudioSearchPage(val studios: List<StudioNameDto> = emptyList())

@Serializable
class StudioNameDto(val id: Long, val name: String)

@Serializable
class StudioMediaResponse(@SerialName("Studio") val studio: StudioMediaDto)

@Serializable
class StudioMediaDto(val media: StudioMediaConnection)

@Serializable
class StudioMediaConnection(val pageInfo: PageInfo = PageInfo(), val nodes: List<BrowseMedia> = emptyList())
