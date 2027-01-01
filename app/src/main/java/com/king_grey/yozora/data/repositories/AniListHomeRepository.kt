package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.local.SnapshotStore
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.RankedTitle
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.data.models.SeasonSpotlight
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.AniListException
import com.king_grey.yozora.data.remote.anilist.dto.ContinueArtMedia
import com.king_grey.yozora.data.remote.anilist.dto.ContinueArtResponse
import com.king_grey.yozora.data.remote.anilist.dto.RecommendationsResponse
import com.king_grey.yozora.data.remote.anilist.mapping.Browse
import com.king_grey.yozora.data.remote.anilist.mapping.toBrowse
import com.king_grey.yozora.data.remote.anilist.mapping.toContinueEntry
import com.king_grey.yozora.data.remote.anilist.mapping.toFeatured
import com.king_grey.yozora.data.remote.anilist.mapping.toHomeTitle
import com.king_grey.yozora.data.remote.anilist.mapping.stillFor
import com.king_grey.yozora.data.remote.anilist.mapping.toRecommended
import com.king_grey.yozora.data.remote.anilist.queries.BrowseQuery
import com.king_grey.yozora.data.remote.anilist.queries.ContinueArtQuery
import com.king_grey.yozora.data.remote.anilist.queries.HomeGenres
import com.king_grey.yozora.data.remote.anilist.queries.RecommendationsQuery
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Home from AniList: the public shelves in one request (kept for [Ttl]) and, when signed in, the user's own
 * Continue watching from their library plus recommendations based on what they watched last.
 * The personal parts are optional: if they cannot be fetched Home still shows the public ones.
 */
@Singleton
class AniListHomeRepository @Inject constructor(
    private val client: AniListClient,
    private val json: Json,
    private val accounts: AccountRepository,
    private val library: LibraryRepository,
    private val store: SnapshotStore,
    private val logos: LogoRepository,
    private val clock: Clock,
) : HomeRepository {

    private class CachedBrowse(val browse: Browse, val fetchedAt: Instant)

    private var browseCache: CachedBrowse? = null
    private val browseLock = Mutex()
    private val recommendationCache = HashMap<Long, List<HomeTitle>>()

    /** Starts over when the user signs in or out. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun feed(refresh: Boolean): Flow<HomeFeed> = accounts.account.flatMapLatest { account ->
        flow {
            val key = "home_${account?.id ?: 0}"
            var shown = false
            if (!refresh) {
                store.read(key, HomeFeed.serializer())?.let { emit(it.value); shown = true }
            }
            val fresh = try {
                load(refresh).also { store.write(key, HomeFeed.serializer(), it) }
            } catch (e: IOException) {
                // The saved feed on screen beats an error; with none, the error is the answer.
                if (shown) return@flow else throw e
            }
            emit(fresh)
        }
    }

    private suspend fun load(refresh: Boolean): HomeFeed {
        if (refresh) recommendationCache.clear()
        val browse = browse(refresh)
        val entries = optional { library.current(refresh) }.orEmpty()

        val watching = entries
            .filter { it.status == WatchStatus.Watching || it.status == WatchStatus.Rewatching }
            .sortedByDescending { it.updatedAt }
            .take(MaxContinue)
        // Wide pictures for the shelf; without them (or offline) the cards simply keep their posters.
        val art = optional { continueArt(watching.map { it.id }) }.orEmpty()
        val trending = browse.trending.mapNotNull { it.toHomeTitle() }
            .mapIndexed { i, title -> RankedTitle(title, rank = i + 1) }
        // A different handful each time Home loads, from what is popular, not from what the user is watching.
        val pool = (browse.trending + browse.popular + browse.top).distinctBy { it.id }
        val picks = pool
            .mapNotNull { it.toFeatured() }
            .filter { it.cover.isNotEmpty() }
            .shuffled()
            .take(HeroCount)
            .ifEmpty { throw AniListException("AniList returned no titles for the hero") }
        val formats = pool.associate { it.id to it.format }
        val heroes = coroutineScope {
            picks.map { hero -> async { hero.copy(logo = logos.logo(hero.id, formats[hero.id])) } }.awaitAll()
        }

        // Based on the show the user touched last, never on one they have not started.
        val seed = entries
            .filter { it.status != WatchStatus.Planning && it.status != WatchStatus.Paused && it.status != WatchStatus.Dropped }
            .maxByOrNull { it.updatedAt }
        val recommended =
            seed?.let { recommendationsFor(it, owned = entries.mapTo(HashSet()) { e -> e.id }) }
                .orEmpty()

        val today = LocalDate.now(clock)
        return HomeFeed(
            heroes = heroes,
            continueWatching = watching.map { entry ->
                entry.toContinueEntry().let { next -> next.copy(still = art[entry.id]?.stillFor(next.episode)) }
            },
            trending = trending,
            recommendedFor = seed?.title.takeIf { recommended.isNotEmpty() },
            recommended = recommended.ifEmpty { browse.popular.mapNotNull { it.toHomeTitle() } },
            season = SeasonSpotlight(
                Season.of(today),
                seasonYear(today),
                browse.seasonCount,
                browse.seasonCover
            ),
            genres = browse.genres,
            topRated = browse.top.mapNotNull { it.toHomeTitle() },
        )
    }

    private suspend fun browse(refresh: Boolean): Browse = browseLock.withLock {
        browseCache?.takeIf { !refresh && Duration.between(it.fetchedAt, clock.instant()) < Ttl }
            ?.let { return it.browse }
        val today = LocalDate.now(clock)
        val reply = client.query(
            query = BrowseQuery,
            variables = buildJsonObject {
                put("season", Season.of(today).apiName)
                put("year", seasonYear(today))
            },
            serializer = JsonObject.serializer(),
        )
        reply.toBrowse(json, HomeGenres).also { browseCache = CachedBrowse(it, clock.instant()) }
    }

    private suspend fun recommendationsFor(seed: LibraryEntry, owned: Set<Long>): List<HomeTitle> {
        recommendationCache[seed.id]?.let { return it }
        val nodes = optional {
            client.query(
                query = RecommendationsQuery,
                variables = buildJsonObject { put("id", seed.id) },
                serializer = RecommendationsResponse.serializer(),
            ).media.recommendations.nodes
        } ?: return emptyList()
        return nodes.toRecommended(owned).also { recommendationCache[seed.id] = it }
    }

    private suspend fun continueArt(ids: List<Long>): Map<Long, ContinueArtMedia> {
        if (ids.isEmpty()) return emptyMap()
        val reply = client.query(
            query = ContinueArtQuery,
            variables = buildJsonObject { put("ids", JsonArray(ids.map { JsonPrimitive(it) })) },
            serializer = ContinueArtResponse.serializer(),
        )
        return reply.page.media.associateBy { it.id }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    }

    /** AniList's seasons are calendar quarters, so the season's year is the calendar year. */
    private fun seasonYear(date: LocalDate): Int = date.year

    private companion object {
        val Ttl: Duration = Duration.ofMinutes(15)
        const val MaxContinue = 8
        const val HeroCount = 5
    }
}
