package com.king_grey.yozora.data

import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.SearchFormat
import com.king_grey.yozora.data.models.Season
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFiltersTest {
    @Test
    fun noFiltersIsNotActive() {
        assertFalse(SearchFilters().active)
        assertEquals(0, SearchFilters().count)
    }

    @Test
    fun sortAloneDoesNotCountAsAFilter() {
        assertFalse(SearchFilters(sort = CatalogSort.TopRated).active)
    }

    @Test
    fun countAddsEveryNarrowing() {
        val filters = SearchFilters(
            genres = setOf("Action", "Fantasy"),
            season = Season.Fall,
            format = SearchFormat.Tv,
            years = 2018..2026,
        )
        assertTrue(filters.active)
        assertEquals(5, filters.count)
    }
}
