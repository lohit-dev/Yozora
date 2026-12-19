package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.CatalogPage
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.dto.CatalogResponse
import com.king_grey.yozora.data.remote.anilist.dto.CoverPage
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonObject
import com.king_grey.yozora.data.remote.anilist.mapping.toHomeTitle
import com.king_grey.yozora.data.remote.anilist.mapping.toResultTitle
import com.king_grey.yozora.data.remote.anilist.queries.CatalogQuery
import com.king_grey.yozora.data.remote.anilist.queries.SearchQuery
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

@Singleton
class AniListCatalogRepository @Inject constructor(
    private val client: AniListClient,
    private val clock: Clock,
) : CatalogRepository {

    override suspend fun page(source: CatalogSource, sort: CatalogSort?, page: Int): CatalogPage {
        val today = LocalDate.now(clock)
        val variables = buildJsonObject {
            put("page", page)
            val order = sort ?: source.defaultSort
            putJsonArray("sort") { add(order.apiName) }
            // A score means little with a handful of votes, so "top rated" only counts shows enough people have rated.
            if (order == CatalogSort.TopRated) put("minPopularity", MinPopularityForTopRated)
            when (source) {
                is CatalogSource.Genre -> put("genre", source.name)
                CatalogSource.CurrentSeason -> {
                    put("season", Season.of(today).apiName)
                    put("year", today.year)
                }
                CatalogSource.Trending, CatalogSource.Popular, CatalogSource.TopRated -> Unit
            }
        }
        val reply = client.query(CatalogQuery, variables, CatalogResponse.serializer()).page
        return CatalogPage(
            items = reply.media.mapNotNull { it.toHomeTitle() },
            hasNext = reply.pageInfo.hasNextPage,
            total = reply.pageInfo.total,
        )
    }

    override suspend fun genreCovers(genres: List<String>): Map<String, String> {
        // One request, one aliased lookup per genre: g0, g1, ...
        val query = genres.withIndex().joinToString(prefix = "query {\n", postfix = "\n}", separator = "\n") { (i, genre) ->
            "g$i: Page(perPage: 6) { media(type: ANIME, isAdult: false, genre: \"$genre\", sort: POPULARITY_DESC) { coverImage { large extraLarge } } }"
        }
        val reply = client.query(query, JsonObject(emptyMap()), MapSerializer(String.serializer(), CoverPage.serializer()))
        // Popular shows have many genres, so the same poster tops several; each genre takes its best one not used yet.
        val used = HashSet<String>()
        return buildMap {
            genres.forEachIndexed { i, genre ->
                val covers = reply["g$i"]?.media.orEmpty().mapNotNull { it.coverImage?.poster() }
                (covers.firstOrNull { it !in used } ?: covers.firstOrNull())?.let {
                    used += it
                    put(genre, it)
                }
            }
        }
    }

    override suspend fun search(text: String, filters: SearchFilters, page: Int): CatalogPage {
        val variables = buildJsonObject {
            put("page", page)
            if (text.isNotBlank()) put("search", text)
            if (filters.genres.isNotEmpty()) putJsonArray("genres") { filters.genres.forEach { add(it) } }
            filters.season?.let { put("season", it.apiName) }
            filters.format?.let { format -> putJsonArray("formats") { format.api.forEach { add(it) } } }
            filters.years?.let { years ->
                // AniList dates are YYYYMMDD numbers; the bounds are exclusive, so step one day outside the years.
                put("from", years.first * 10_000 - 1)
                put("to", years.last * 10_000 + 1232)
            }
            val order = filters.sort ?: if (text.isBlank()) CatalogSort.Popular else null
            putJsonArray("sort") { add(order?.apiName ?: "SEARCH_MATCH") }
            if (order == CatalogSort.TopRated) put("minPopularity", MinPopularityForTopRated)
        }
        val reply = client.query(SearchQuery, variables, CatalogResponse.serializer()).page
        return CatalogPage(
            items = reply.media.mapNotNull { it.toResultTitle() },
            hasNext = reply.pageInfo.hasNextPage,
            total = reply.pageInfo.total,
        )
    }

    private companion object {
        /** Same bar as Home's Top rated shelf, so the page opens with the shelf's own first titles. */
        const val MinPopularityForTopRated = 100_000
    }
}
