package com.king_grey.yozora.data.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSourceTest {
    @Test
    fun everySourceSurvivesBeingPutInARouteAndReadBack() {
        listOf(
            CatalogSource.Trending,
            CatalogSource.Popular,
            CatalogSource.TopRated,
            CatalogSource.CurrentSeason,
            CatalogSource.Genre("Slice of Life"),
        ).forEach { assertEquals(it, CatalogSource.parse(it.key)) }
    }

    @Test
    fun anUnknownOrMissingKeyFallsBackToTrending() {
        assertEquals(CatalogSource.Trending, CatalogSource.parse(null))
        assertEquals(CatalogSource.Trending, CatalogSource.parse("nonsense"))
    }

    @Test
    fun onlySeasonAndGenreListsCanBeReordered() {
        assertTrue(CatalogSource.CurrentSeason.sortable)
        assertTrue(CatalogSource.Genre("Action").sortable)
        assertFalse(CatalogSource.Trending.sortable)
        assertFalse(CatalogSource.TopRated.sortable)
    }
}
