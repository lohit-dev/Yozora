package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.local.SnapshotStore
import com.king_grey.yozora.data.models.CatalogPage
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.models.StudioHit
import com.king_grey.yozora.data.remote.anilist.dto.StudioMediaResponse
import com.king_grey.yozora.data.remote.anilist.dto.StudioSearchResponse
import com.king_grey.yozora.data.remote.anilist.queries.StudioMediaQuery
import com.king_grey.yozora.data.remote.anilist.queries.StudioSearchQuery
import com.king_grey.yozora.data.models.Toggle
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import java.time.Duration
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
    private val snapshots: SnapshotStore,
    private val settings: SettingsRepository,
) : CatalogRepository {

    /** Leaving AniList's isAdult out returns both kinds. */
    private suspend fun adultAllowed(): Boolean = settings.settings.first().isOn(Toggle.Adult)

    override suspend fun page(source: CatalogSource, sort: CatalogSort?, page: Int, familyOnly: Boolean): CatalogPage {
        if (source is CatalogSource.Studio) return studioPage(source, sort, page)
        val today = LocalDate.now(clock)
        val adult = !familyOnly && adultAllowed()
        val variables = buildJsonObject {
            put("page", page)
            if (!adult) put("isAdult", false)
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
                is CatalogSource.Studio, CatalogSource.Trending, CatalogSource.Popular, CatalogSource.TopRated -> Unit
            }
        }
        val reply = client.query(CatalogQuery, variables, CatalogResponse.serializer()).page
        return CatalogPage(
            items = reply.media.mapNotNull { it.toHomeTitle() },
            hasNext = reply.pageInfo.hasNextPage,
            total = reply.pageInfo.total,
        )
    }

    private suspend fun studioPage(source: CatalogSource.Studio, sort: CatalogSort?, page: Int): CatalogPage {
        val variables = buildJsonObject {
            put("id", source.id)
            put("page", page)
            putJsonArray("sort") { add((sort ?: source.defaultSort).apiName) }
        }
        val reply = client.query(StudioMediaQuery, variables, StudioMediaResponse.serializer()).studio.media
        return CatalogPage(reply.nodes.mapNotNull { it.toHomeTitle() }, reply.pageInfo.hasNextPage, reply.pageInfo.total)
    }

    override suspend fun searchStudios(text: String): List<StudioHit> {
        val variables = buildJsonObject { put("search", text) }
        return client.query(StudioSearchQuery, variables, StudioSearchResponse.serializer()).page.studios.map { StudioHit(it.id, it.name) }
    }

    override suspend fun genreCovers(genres: List<String>): Map<String, String> {
        // Genres and their best posters hardly ever change, so they are kept for a month and shown at once. One lookup
        // fills every genre, so the full list and the few on Search's start page share a single saved answer.
        val saved = snapshots.read(CoversKey, CoversSerializer, CoversMaxAge)?.value.orEmpty()
        if (genres.all { it in saved }) return genres.associateWith { saved.getValue(it) }
        val fresh = try {
            fetchAllCovers(SearchFilters.AllGenres.union(genres).toList())
        } catch (e: IOException) {
            // Offline: whatever was saved, however old, beats plain tiles.
            val old = snapshots.read(CoversKey, CoversSerializer, Duration.ofDays(3650))?.value.orEmpty()
            if (old.isEmpty()) throw e
            return genres.mapNotNull { g -> old[g]?.let { g to it } }.toMap()
        }
        snapshots.write(CoversKey, CoversSerializer, saved + fresh)
        return genres.mapNotNull { g -> fresh[g]?.let { g to it } }.toMap()
    }

    /** Six genres to a request, side by side: one request for all eighteen is more than AniList will answer at once. */
    private suspend fun fetchAllCovers(genres: List<String>): Map<String, String> {
        val parts = coroutineScope {
            genres.chunked(CoversPerRequest).map { chunk ->
                async { try { fetchCovers(chunk) } catch (_: IOException) { null } }
            }.awaitAll()
        }
        if (parts.all { it == null }) throw IOException("No genre covers")
        val candidates = parts.filterNotNull().fold(emptyMap<String, List<String>>()) { all, part -> all + part }
        // Popular shows have many genres, so the same poster tops several. Each genre takes its best one that no
        // other has, across every request; one left with none stays plain rather than repeat a picture.
        val used = HashSet<String>()
        return buildMap {
            genres.forEach { genre ->
                candidates[genre].orEmpty().firstOrNull { used.add(it) }?.let { put(genre, it) }
            }
        }
    }

    /** The posters of each genre's most popular shows, best first. */
    private suspend fun fetchCovers(genres: List<String>): Map<String, List<String>> {
        // One request, one aliased lookup per genre: g0, g1, ...
        val query = genres.withIndex().joinToString(prefix = "query {\n", postfix = "\n}", separator = "\n") { (i, genre) ->
            "g$i: Page(perPage: $CoverChoices) { media(type: ANIME, isAdult: false, genre: \"$genre\", sort: POPULARITY_DESC) { coverImage { large extraLarge } } }"
        }
        val reply = client.query(query, JsonObject(emptyMap()), MapSerializer(String.serializer(), CoverPage.serializer()))
        return genres.withIndex().associate { (i, genre) ->
            genre to reply["g$i"]?.media.orEmpty().mapNotNull { it.coverImage?.poster() }
        }
    }

    override suspend fun search(text: String, filters: SearchFilters, page: Int): CatalogPage {
        val first = searchOnce(text, filters, page)
        if (page != 1 || first.items.size >= FewResults) return first
        // "rezero" finds one show where "re:zero" finds many: AniList matches whole words, and titles spell the word in
        // pieces. So a single run-together word is also tried split in two, keeping only titles that contain it.
        val word = compact(text)
        if (text.any { it.isWhitespace() } || word.length !in 4..16 || word != text.lowercase(Locale.ROOT)) return first
        val more = coroutineScope {
            (2..word.length - 2).map { cut ->
                async {
                    try {
                        searchOnce(word.substring(0, cut) + " " + word.substring(cut), filters, 1).items.filter { compact(it.title).contains(word) }
                    } catch (_: IOException) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
        val merged = (first.items + more).distinctBy { it.id }
        return CatalogPage(merged, first.hasNext, maxOf(first.total, merged.size))
    }

    /** Lower case letters and digits only: "Re:ZERO -Starting Life" and "rezero" meet in the middle. */
    private fun compact(text: String): String = text.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    private suspend fun searchOnce(text: String, filters: SearchFilters, page: Int): CatalogPage {
        val adult = adultAllowed()
        val variables = buildJsonObject {
            put("page", page)
            if (!adult) put("isAdult", false)
            if (text.isNotBlank()) put("search", text)
            if (filters.genres.isNotEmpty()) putJsonArray("genres") { filters.genres.forEach { add(it) } }
            filters.season?.let { put("season", it.apiName) }
            filters.status?.let { put("status", it.api) }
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

        /** A search with fewer matches than this is also tried with the word split. */
        const val FewResults = 8
        const val CoversPerRequest = 6
        const val CoverChoices = 20
        const val CoversKey = "genre-covers-2"
        val CoversMaxAge: Duration = Duration.ofDays(30)
        val CoversSerializer = MapSerializer(String.serializer(), String.serializer())
    }
}
