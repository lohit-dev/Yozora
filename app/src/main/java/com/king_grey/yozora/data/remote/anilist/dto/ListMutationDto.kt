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
