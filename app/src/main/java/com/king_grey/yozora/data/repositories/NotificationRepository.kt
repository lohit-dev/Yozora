package com.king_grey.yozora.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.models.unseenNotifications
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.notificationStore: DataStore<Preferences> by preferencesDataStore(name = "notifications")

/** Keeps the reminders the user set, the notifications list and when AniList was last checked. */
@Singleton
class NotificationRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json,
) {
    private val store = context.applicationContext.notificationStore

    private val data = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    /** Newest first. */
    val feed: Flow<List<AppNotification>> = data.map { it.feed() }

    /** Episodes with a reminder set, by airing slot id. */
    val reminders: Flow<Map<Long, AiringEpisode>> = data.map { prefs -> prefs.reminders().associateBy { it.id } }

    /** Adds what is not listed yet and returns just those. */
    suspend fun add(items: List<AppNotification>): List<AppNotification> {
        var added = emptyList<AppNotification>()
        store.edit { prefs ->
            val current = prefs.feed()
            added = unseenNotifications(current, items)
            val all = (added + current).sortedByDescending { it.at }.take(MaxFeed)
            prefs[Feed] = json.encodeToString(ListSerializer(AppNotification.serializer()), all)
        }
        return added
    }

    /** Sets a reminder, or replaces the one for the same slot. */
    suspend fun setReminder(episode: AiringEpisode) {
        store.edit { prefs ->
            prefs.putReminders(prefs.reminders().filterNot { it.id == episode.id } + episode)
        }
    }

    suspend fun removeReminder(id: Long) {
        store.edit { prefs -> prefs.putReminders(prefs.reminders().filterNot { it.id == id }) }
    }

    suspend fun lastCheck(): Instant? = data.first()[LastCheck]?.let(Instant::ofEpochMilli)

    suspend fun setLastCheck(at: Instant) {
        store.edit { it[LastCheck] = at.toEpochMilli() }
    }

    // An entry written by an older version must not crash the app: start the list again.
    private fun Preferences.feed(): List<AppNotification> = this[Feed]?.let {
        runCatching { json.decodeFromString(ListSerializer(AppNotification.serializer()), it) }.getOrNull()
    }.orEmpty()

    private fun Preferences.reminders(): List<AiringEpisode> = this[Reminders]?.let {
        runCatching { json.decodeFromString(ListSerializer(AiringEpisode.serializer()), it) }.getOrNull()
    }.orEmpty()

    private fun androidx.datastore.preferences.core.MutablePreferences.putReminders(episodes: List<AiringEpisode>) {
        this[Reminders] = json.encodeToString(ListSerializer(AiringEpisode.serializer()), episodes)
    }

    private companion object {
        val Feed = stringPreferencesKey("feed")
        val Reminders = stringPreferencesKey("reminders")
        val LastCheck = longPreferencesKey("last_check")
        const val MaxFeed = 50
    }
}
