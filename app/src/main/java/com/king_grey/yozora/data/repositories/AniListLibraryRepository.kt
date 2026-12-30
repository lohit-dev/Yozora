package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.remote.anilist.dto.ProgressResponse
import com.king_grey.yozora.data.remote.anilist.queries.ProgressQuery
import com.king_grey.yozora.data.remote.anilist.queries.SaveProgressMutation
import com.king_grey.yozora.data.remote.anilist.mapping.toWatchStatus
import com.king_grey.yozora.data.remote.anilist.mapping.toAiringState
import com.king_grey.yozora.data.local.SnapshotStore
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.AniListException
import com.king_grey.yozora.data.remote.anilist.dto.DeleteEntryResponse
import com.king_grey.yozora.data.remote.anilist.dto.EntryIdResponse
import com.king_grey.yozora.data.remote.anilist.dto.LibraryResponse
import com.king_grey.yozora.data.remote.anilist.dto.SaveEntryResponse
import com.king_grey.yozora.data.remote.anilist.mapping.toApiName
import com.king_grey.yozora.data.remote.anilist.mapping.toEntries
import com.king_grey.yozora.data.remote.anilist.queries.DeleteEntryMutation
import com.king_grey.yozora.data.remote.anilist.queries.EntryIdQuery
import com.king_grey.yozora.data.remote.anilist.queries.LibraryQuery
import com.king_grey.yozora.data.remote.anilist.queries.SaveEntryMutation
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The signed-in user's AniList lists, empty when nobody is signed in. All lists come in one query
 * (more only past 500 titles) and are kept for [Ttl], so Library and Home share the request.
 */
@Singleton
class AniListLibraryRepository @Inject constructor(
    private val client: AniListClient,
    private val accounts: AccountRepository,
    private val store: SnapshotStore,
    private val clock: Clock,
) : LibraryRepository {

    private class Cached(val userId: Long, val entries: List<LibraryEntry>, val fetchedAt: Instant)

    private var cached: Cached? = null
    private val lock = Mutex()

    /** Counts the changes made in this app, so whoever shows the lists reads them again. */
    private val changes = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun entries(refresh: Boolean): Flow<List<LibraryEntry>> {
        // Only the first answer skips the caches: a change made in the app is already in them.
        var skipCaches = refresh
        return accounts.account.combine(changes) { account, _ -> account }.flatMapLatest { account ->
            val skip = skipCaches
            skipCaches = false
            if (account == null) flowOf(emptyList()) else flow {
                val key = "library_${account.id}"
                var shown = false
                if (!skip) {
                    store.read(key, Saved)?.let { emit(it.value); shown = true }
                }
                val fresh = try {
                    fetch(account.id, skip)
                } catch (e: IOException) {
                    // The saved copy on screen beats an error; with none, the error is the answer.
                    if (shown) return@flow else throw e
                }
                emit(fresh)
            }
        }
    }

    override suspend fun save(entry: LibraryEntry) {
        val account = accounts.account.first() ?: throw AniListException("Not signed in")
        client.query(
            query = SaveEntryMutation,
            variables = buildJsonObject {
                put("mediaId", entry.id)
                put("status", entry.status.toApiName())
                put("progress", entry.progress)
                put("scoreRaw", ((entry.score ?: 0.0) * 10).roundToInt())
            },
            serializer = SaveEntryResponse.serializer(),
            authorized = true,
        )
        change(account.id) { list -> list.filterNot { it.id == entry.id } + entry }
    }

    override suspend fun watched(id: Long, episode: Int): WatchUpdate? {
        val account = accounts.account.first() ?: return null
        if (episode <= 0) return null
        val media = client.query(
            query = ProgressQuery,
            variables = buildJsonObject { put("mediaId", id) },
            serializer = ProgressResponse.serializer(),
            authorized = true,
        ).media
        val total = media.episodes
        // A source that numbers episodes across seasons would otherwise finish the wrong one.
        if (total != null && episode > total) return null
        val entry = media.mediaListEntry
        // Watching a finished show again is not progress.
        if (entry?.status == "COMPLETED") return null
        val before = entry?.progress ?: 0
        val progress = maxOf(before, episode)
        val completed = total != null && progress >= total
        if (progress == before && !completed) return null
        val status = when {
            completed -> "COMPLETED"
            entry?.status == "REPEATING" -> "REPEATING"
            else -> "CURRENT"
        }
        client.query(
            query = SaveProgressMutation,
            variables = buildJsonObject {
                put("mediaId", id)
                put("status", status)
                put("progress", progress)
            },
            serializer = SaveEntryResponse.serializer(),
            authorized = true,
        )
        val title = media.title.display
        if (title != null) {
            val saved = LibraryEntry(
                id = id,
                title = title,
                cover = media.coverImage?.poster().orEmpty(),
                status = status.toWatchStatus(),
                airing = media.status.toAiringState(),
                progress = progress,
                episodes = total,
                score = entry?.score?.takeIf { it > 0 },
                updatedAt = clock.instant(),
                genres = media.genres,
                episodeMinutes = media.duration,
            )
            change(account.id) { list -> list.filterNot { it.id == id } + saved }
        }
        return WatchUpdate(progress, completed)
    }

    override suspend fun remove(id: Long) {
        val account = accounts.account.first() ?: throw AniListException("Not signed in")
        val entryId = client.query(
            query = EntryIdQuery,
            variables = buildJsonObject { put("mediaId", id) },
            serializer = EntryIdResponse.serializer(),
            authorized = true,
        ).media.mediaListEntry?.id
        if (entryId != null) {
            client.query(
                query = DeleteEntryMutation,
                variables = buildJsonObject { put("id", entryId) },
                serializer = DeleteEntryResponse.serializer(),
                authorized = true,
            )
        }
        change(account.id) { list -> list.filterNot { it.id == id } }
    }

    /** Applies a change AniList has accepted to the copies kept here, then tells everyone showing the lists. */
    private suspend fun change(userId: Long, edit: (List<LibraryEntry>) -> List<LibraryEntry>) {
        val updated = lock.withLock {
            edit(load(userId, refresh = false)).also { cached = Cached(userId, it, clock.instant()) }
        }
        store.write("library_$userId", Saved, updated)
        changes.update { it + 1 }
    }

    override suspend fun current(refresh: Boolean): List<LibraryEntry> {
        val account = accounts.account.first() ?: return emptyList()
        return fetch(account.id, refresh)
    }

    private suspend fun fetch(userId: Long, refresh: Boolean): List<LibraryEntry> =
        lock.withLock { load(userId, refresh) }.also { store.write("library_$userId", Saved, it) }

    private suspend fun load(userId: Long, refresh: Boolean): List<LibraryEntry> {
        cached?.takeIf { !refresh && it.userId == userId && Duration.between(it.fetchedAt, clock.instant()) < Ttl }?.let { return it.entries }
        val entries = ArrayList<LibraryEntry>()
        var chunk = 1
        do {
            val collection = client.query(
                query = LibraryQuery,
                variables = buildJsonObject {
                    put("userId", userId)
                    put("chunk", chunk)
                },
                serializer = LibraryResponse.serializer(),
                authorized = true,
            ).collection
            entries += collection.toEntries()
            chunk++
        } while (collection.hasNextChunk && chunk <= MaxChunks)
        return entries.also { cached = Cached(userId, it, clock.instant()) }
    }

    private companion object {
        val Saved = ListSerializer(LibraryEntry.serializer())
        val Ttl: Duration = Duration.ofMinutes(5)
        const val MaxChunks = 10
    }
}
