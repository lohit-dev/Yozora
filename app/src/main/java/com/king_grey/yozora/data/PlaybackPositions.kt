package com.king_grey.yozora.data

import android.content.Context
import androidx.core.content.edit

/** Where each episode was left, kept on the phone so it survives closing the app. */
object PlaybackPositions {
    private fun store(context: Context) = context.getSharedPreferences("playback_positions", Context.MODE_PRIVATE)

    private fun read(context: Context, key: String): Pair<Long, Long>? {
        val parts = store(context).getString(key, null)?.split(',') ?: return null
        val position = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val duration = parts.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0 } ?: return null
        return position to duration
    }

    /** How far into the episode, 0 to 1; zero when never played. */
    fun fraction(context: Context, key: String): Float =
        read(context, key)?.let { (position, duration) -> (position.toFloat() / duration).coerceIn(0f, 1f) } ?: 0f

    /** Where to start: the saved second, or the beginning when it was barely started or all but finished. */
    fun resume(context: Context, key: String): Long {
        val (position, duration) = read(context, key) ?: return 0L
        return if (position < 10_000L || position > duration * 0.95f) 0L else position
    }

    fun save(context: Context, key: String, position: Long, duration: Long) {
        if (duration <= 0) return
        store(context).edit { putString(key, "$position,$duration") }
    }
}
