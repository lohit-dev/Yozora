package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.CatalogPage
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.SearchFilters

/** The long lists behind "See all". Pages start at 1; fails with an IOException when AniList cannot be reached. */
interface CatalogRepository {
    /** [sort] overrides the order the [source] has by default (only offered for lists the user may reorder). */
    suspend fun page(source: CatalogSource, sort: CatalogSort?, page: Int): CatalogPage

    /** Shows matching [text], best match first. Pages start at 1. */
    suspend fun search(text: String, filters: SearchFilters, page: Int): CatalogPage

    /** The picture of the most popular show in each of [genres], for the genre tiles; a genre with none is left out. */
    suspend fun genreCovers(genres: List<String>): Map<String, String>
}
