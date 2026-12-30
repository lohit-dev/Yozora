package com.king_grey.yozora.data.remote.anilist.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SaveEntryResponse(@SerialName("SaveMediaListEntry") val saved: EntryId)

@Serializable
class EntryId(val id: Long = 0)

@Serializable
class EntryIdResponse(@SerialName("Media") val media: MediaEntry)

@Serializable
class MediaEntry(val mediaListEntry: EntryId? = null)

@Serializable
class DeleteEntryResponse(@SerialName("DeleteMediaListEntry") val deleted: Deleted)

@Serializable
class Deleted(val deleted: Boolean = false)

@Serializable
class ProgressResponse(@SerialName("Media") val media: ProgressMedia)

@Serializable
class ProgressMedia(
    val id: Long,
    val status: String? = null,
    val episodes: Int? = null,
    val duration: Int? = null,
    val genres: List<String> = emptyList(),
    val title: MediaTitle = MediaTitle(),
    val coverImage: MediaCover? = null,
    val mediaListEntry: ProgressEntry? = null,
)

@Serializable
class ProgressEntry(val status: String, val progress: Int = 0, val score: Double = 0.0)
