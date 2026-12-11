package com.king_grey.yozora.data.models

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFiltersTest {

    private fun entry(id: Long, genres: Set<Genre>, season: Season, format: MediaFormat, year: Int) = LibraryEntry(
        id = id, title = "t$id", cover = 0, status = WatchStatus.Watching, airing = AiringState.Finished,
        progress = 1, episodes = 12, score = null, updatedAt = Instant.EPOCH,
        genres = genres, season = season, format = format, year = year,
    )

    private val list = listOf(
        entry(1, setOf(Genre.Action, Genre.Fantasy), Season.Spring, MediaFormat.Tv, 2019),
        entry(2, setOf(Genre.Romance), Season.Summer, MediaFormat.Movie, 2016),
        entry(3, setOf(Genre.Comedy), Season.Autumn, MediaFormat.Tv, 2009),
    )

    private fun LibraryFilters.ids() = list.filter(::matches).map { it.id }

    @Test
    fun defaultFiltersMatchEverything() {
        assertFalse(LibraryFilters().isActive)
        assertEquals(listOf(1L, 2L, 3L), LibraryFilters().ids())
    }

    @Test
    fun anyPickedGenreMatches() {
        assertEquals(listOf(1L, 3L), LibraryFilters(genres = setOf(Genre.Action, Genre.Comedy)).ids())
    }

    @Test
    fun groupsCombineWithAnd() {
        assertEquals(listOf(3L), LibraryFilters(format = MediaFormat.Tv, seasons = setOf(Season.Autumn)).ids())
    }

    @Test
    fun yearRangeIsInclusive() {
        assertEquals(listOf(1L, 2L), LibraryFilters(years = 2016..2019).ids())
    }

    @Test
    fun activeCountCountsGroups() {
        val filters = LibraryFilters(genres = setOf(Genre.Drama, Genre.Action), format = MediaFormat.Ova)
        assertEquals(2, filters.activeCount)
        assertTrue(filters.isActive)
    }
}
