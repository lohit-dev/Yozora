package com.king_grey.yozora.data.downloads

import android.content.Context
import android.os.SystemClock
import androidx.core.content.edit
import com.king_grey.yozora.data.remote.anilist.AniListClient
import com.king_grey.yozora.data.remote.anilist.AniListException
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val ReleaseQuery = $$"""
query Release($id: Int, $search: String) {
  Media(id: $id, search: $search, type: ANIME) {
    id format startDate { year month day }
    relations { edges { relationType(version: 2) node { id type } } }
  }
}
"""

@Serializable
private class ReleaseResponse(@kotlinx.serialization.SerialName("Media") val media: Media? = null)

@Serializable
private class Media(val id: Long, val format: String? = null, val startDate: Date? = null, val relations: Edges? = null)

@Serializable
private class Date(val year: Int? = null, val month: Int? = null, val day: Int? = null)

@Serializable
private class Edges(val edges: List<Edge> = emptyList())

@Serializable
private class Edge(val relationType: String? = null, val node: Node? = null)

@Serializable
private class Node(val id: Long, val type: String? = null)

/** Relations that keep two shows in one franchise. A shared character or a manga source does not. */
private val SameFranchise = setOf("PREQUEL", "SEQUEL", "PARENT", "SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "COMPILATION", "CONTAINS")

private const val RetryMillis = 60_000L

/** Release dates of downloaded shows, asked of AniList once and kept. */
@Singleton
class ReleaseStore @Inject constructor(
    @ApplicationContext context: Context,
    private val client: AniListClient,
) {
    private val saved = context.getSharedPreferences("release_info", Context.MODE_PRIVATE)
    private val failedAt = HashMap<String, Long>()

    private fun keyOf(show: AnimeDownloadMetadata): String = show.titleId?.toString() ?: "name:${show.showTitle.lowercase()}"

    fun of(show: AnimeDownloadMetadata): ReleaseInfo? {
        val text = saved.getString(keyOf(show), null) ?: return null
        return runCatching { Json.decodeFromString(ReleaseInfo.serializer(), text) }.getOrNull()
    }

    /** One entry for each show that has not been looked up yet. */
    fun missing(shows: List<AnimeDownloadMetadata>): List<AnimeDownloadMetadata> {
        val now = SystemClock.elapsedRealtime()
        return shows.distinctBy(::keyOf).filter { show ->
            val key = keyOf(show)
            !saved.contains(key) && failedAt[key].let { it == null || now - it > RetryMillis }
        }
    }

    /** True when something new was saved. A show that could not be reached is tried again later. */
    suspend fun fetch(shows: List<AnimeDownloadMetadata>): Boolean = withContext(Dispatchers.IO) {
        var found = false
        for (show in shows) {
            val key = keyOf(show)
            try {
                val variables = buildJsonObject {
                    val id = show.titleId
                    if (id != null) put("id", id) else put("search", show.showTitle)
                }
                save(key, client.query(ReleaseQuery, variables, ReleaseResponse.serializer()).media.toInfo())
                found = true
            } catch (e: AniListException) {
                if (e.message.orEmpty().startsWith("Not Found")) {
                    save(key, ReleaseInfo())
                } else {
                    failedAt[key] = SystemClock.elapsedRealtime()
                }
            }
        }
        found
    }

    private fun save(key: String, info: ReleaseInfo) {
        saved.edit { putString(key, Json.encodeToString(ReleaseInfo.serializer(), info)) }
    }

    private fun Media?.toInfo(): ReleaseInfo {
        if (this == null) return ReleaseInfo()
        return ReleaseInfo(
            id = id,
            date = startDate?.let { start -> start.year?.let { it * 10_000 + (start.month ?: 0) * 100 + (start.day ?: 0) } },
            family = relations?.edges.orEmpty()
                .filter { it.relationType in SameFranchise && it.node?.type == "ANIME" }
                .mapNotNull { it.node?.id },
            movie = format == "MOVIE",
        )
    }
}
