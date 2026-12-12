package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class LibraryResponse(@SerialName("MediaListCollection") val collection: ListCollection)

@Serializable
class ListCollection(
    val hasNextChunk: Boolean = false,
    val lists: List<ListGroup> = emptyList(),
)

/** One of the user's lists. Custom lists repeat titles that are already on a status list. */
@Serializable
class ListGroup(
    val isCustomList: Boolean = false,
    val entries: List<ListEntry> = emptyList(),
)

/** [score] is 0 when the user has not scored the title; [updatedAt] is epoch seconds. */
@Serializable
class ListEntry(
    val status: String,
    val progress: Int = 0,
    val score: Double = 0.0,
    val updatedAt: Long = 0,
    val media: ListMedia,
)

@Serializable
class ListMedia(
    val id: Long,
    val status: String? = null,
    val episodes: Int? = null,
    val duration: Int? = null,
    val genres: List<String> = emptyList(),
    val title: MediaTitle = MediaTitle(),
    val coverImage: MediaCover? = null,
)
