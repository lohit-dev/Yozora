package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.LibraryEntry
import kotlinx.coroutines.flow.Flow

/** The user's lists. Backed by sample data now; AniList later without touching any screen. */
interface LibraryRepository {
    fun entries(): Flow<List<LibraryEntry>>
}
