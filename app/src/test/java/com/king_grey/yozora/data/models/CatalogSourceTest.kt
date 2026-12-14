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
    fun rankedListsAreRowsAndTheRestAreGrids() {
        assertTrue(CatalogSource.Trending.ranked)
        assertTrue(CatalogSource.TopRated.ranked)
        assertFalse(CatalogSource.CurrentSeason.ranked)
        assertFalse(CatalogSource.Genre("Action").ranked)
    }

    @Test
    fun theDefaultOrderIsOneOfTheChipsOfItsOwnList() {
        listOf(CatalogSource.Trending, CatalogSource.Popular, CatalogSource.TopRated, CatalogSource.CurrentSeason, CatalogSource.Genre("Action"))
            .forEach { assertTrue(it.defaultSort in it.sorts) }
    }
}
