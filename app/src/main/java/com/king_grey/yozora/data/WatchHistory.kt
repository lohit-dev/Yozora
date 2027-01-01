package com.king_grey.yozora.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * One show as last played on this phone. [key] is where [PlaybackPositions] keeps the second it was left at.
 * [titleId] and [cover] are AniList's, known when the show was opened from its title page.
 */
@Serializable
data class WatchedEpisode(
    val key: String,
    val showTitle: String,
    val episodeTitle: String,
    val number: Int,
    val thumbnail: String? = null,
    val sourceId: String = "",
    val showUrl: String = "",
    val episodeUrl: String = "",
    /** What finds the show again in its source. */
    val query: String = "",
    val titleId: Long? = null,
    val cover: String? = null,
    val downloadId: String? = null,
    /** Which of the source's streams was played: its kind, server and resolution. */
    val stream: String? = null,
    val at: Long,
) {
    /** One row per show, whichever source or copy it was played from. */
    val show: String get() = titleId?.toString() ?: showTitle.trim().lowercase()
}

/** What has been watched here, newest first. Separate from the AniList lists, which this never changes. */
@Singleton
class WatchHistory @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.getSharedPreferences("watch_history", Context.MODE_PRIVATE)
    private val serializer = ListSerializer(WatchedEpisode.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    private val mutableItems = MutableStateFlow(
        store.getString(Key, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }.orEmpty(),
    )
    val items: StateFlow<List<WatchedEpisode>> = mutableItems.asStateFlow()

    private val hiddenStore = context.getSharedPreferences("continue_hidden", Context.MODE_PRIVATE)
    private val mutableHidden = MutableStateFlow(readHidden())

    /** Shows taken off Continue watching, by AniList id, with when. Watching one again brings it back. */
    val hidden: StateFlow<Map<Long, Long>> = mutableHidden.asStateFlow()

    fun hide(titleId: Long) {
        hiddenStore.edit { putLong(titleId.toString(), System.currentTimeMillis()) }
        mutableHidden.value = readHidden()
    }

    private fun readHidden(): Map<Long, Long> = hiddenStore.all.entries.mapNotNull { (id, at) ->
        id.toLongOrNull()?.let { it to (at as? Long ?: return@mapNotNull null) }
    }.toMap()

    fun record(entry: WatchedEpisode) = save(listOf(entry) + mutableItems.value.filterNot { it.show == entry.show })

    fun remove(entry: WatchedEpisode) = save(mutableItems.value.filterNot { it.show == entry.show })

    fun restore(entry: WatchedEpisode) =
        save((mutableItems.value.filterNot { it.show == entry.show } + entry).sortedByDescending { it.at })

    fun clear() = save(emptyList())

    private fun save(next: List<WatchedEpisode>) {
        mutableItems.value = next.take(Limit)
        store.edit { putString(Key, json.encodeToString(serializer, mutableItems.value)) }
    }

    private companion object {
        const val Key = "items"
        const val Limit = 100
    }
}
