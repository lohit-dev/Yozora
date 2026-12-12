package com.king_grey.yozora.data.models

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySortTest {

    private fun entry(id: Long, title: String, score: Double?, updated: Long) = LibraryEntry(
        id = id, title = title, cover = "", status = WatchStatus.Watching, airing = AiringState.Airing,
        progress = 1, episodes = 12, score = score, updatedAt = Instant.ofEpochSecond(updated),
    )

    private val list = listOf(
        entry(1, "bleach", 7.0, updated = 10),
        entry(2, "Akira", null, updated = 30),
        entry(3, "Clannad", 9.0, updated = 20),
    )

    @Test
    fun recentlyUpdatedPutsNewestFirst() {
        assertEquals(listOf(2L, 3L, 1L), list.sortedBy(LibrarySort.RecentlyUpdated).map { it.id })
    }

    @Test
    fun titleIgnoresCase() {
        assertEquals(listOf("Akira", "bleach", "Clannad"), list.sortedBy(LibrarySort.Title).map { it.title })
    }

    @Test
    fun scoreIsHighestFirstAndUnscoredLast() {
        assertEquals(listOf(3L, 1L, 2L), list.sortedBy(LibrarySort.Score).map { it.id })
    }
}
