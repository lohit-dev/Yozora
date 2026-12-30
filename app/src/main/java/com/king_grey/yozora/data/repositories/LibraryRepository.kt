package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.LibraryEntry
import kotlinx.coroutines.flow.Flow

/** What watching an episode changed on the user's list. */
data class WatchUpdate(val episode: Int, val completed: Boolean)

/**
 * The user's lists, empty when nobody is signed in. The saved copy comes first when there is one and the fresh one
 * follows; [refresh] skips both caches. Fails with an IOException only when there is no saved copy and no connection.
 */
interface LibraryRepository {
    fun entries(refresh: Boolean = false): Flow<List<LibraryEntry>>

    /** One answer for whoever is signed in now, then done: for callers that need the list once, not a stream. */
    suspend fun current(refresh: Boolean = false): List<LibraryEntry>

    /**
     * Puts [entry] on the signed-in user's AniList list, or replaces what is there. Every screen showing the lists
     * updates at once. Fails with an IOException when AniList cannot be reached or nobody is signed in.
     */
    suspend fun save(entry: LibraryEntry)

    /**
     * Moves the signed-in user's list on after [episode] of the show with [id] was watched: adds the show if it is
     * not there, never takes progress back, and marks it completed on the last episode. Null when nothing changed.
     */
    suspend fun watched(id: Long, episode: Int): WatchUpdate?

    /** Takes the show with [id] off the signed-in user's list; a show that is not on it is already done. */
    suspend fun remove(id: Long)
}
