package com.king_grey.yozora.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A saved value and when it was saved. */
class Snapshot<T>(val value: T, val savedAt: Instant)

/**
 * The last good answer for each feed (Home, the week's schedule, the library), kept as JSON in the cache folder.
 *
 * Screens show the snapshot straight away and the network answer replaces it when it arrives, and with no connection
 * the snapshot is all there is. Nothing here is queried or joined, so a file per feed is enough; if the app ever
 * needs to search or edit data offline (downloads, history), that is the time for Room.
 *
 * A file that cannot be read (half-written, from an older version of a model) counts as missing.
 */
@Singleton
class SnapshotStore @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json,
) {
    private val dir = File(context.cacheDir, "snapshots")

    suspend fun <T> read(key: String, serializer: KSerializer<T>, maxAge: Duration = MaxAge): Snapshot<T>? =
        withContext(Dispatchers.IO) {
            val file = file(key)
            if (!file.exists()) return@withContext null
            val savedAt = Instant.ofEpochMilli(file.lastModified())
            if (Duration.between(savedAt, Instant.now()) > maxAge) return@withContext null
            try {
                Snapshot(json.decodeFromString(serializer, file.readText()), savedAt)
            } catch (_: SerializationException) {
                null
            } catch (_: IOException) {
                null
            }
        }

    suspend fun <T> write(key: String, serializer: KSerializer<T>, value: T) {
        withContext(Dispatchers.IO) {
            try {
                dir.mkdirs()
                // Written beside the target and renamed, so a read never sees half a file.
                val temp = File(dir, "$key.tmp")
                temp.writeText(json.encodeToString(serializer, value))
                temp.renameTo(file(key))
            } catch (_: IOException) {
                // A snapshot is a convenience; failing to save one must never fail the screen.
            }
        }
    }

    /** Drops every snapshot whose key starts with [prefix] (a signed-out user's lists, say). */
    suspend fun clear(prefix: String = "") {
        withContext(Dispatchers.IO) {
            dir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        }
    }

    private fun file(key: String) = File(dir, "$key.json")

    private companion object {
        val MaxAge: Duration = Duration.ofDays(7)
    }
}
