package com.king_grey.yozora.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.core.graphics.createBitmap

/**
 * Decodes the bundled stand-in posters off the main thread and keeps them in memory, so scrolling
 * a grid never decodes on the UI thread. This goes away when covers come from AniList (an image
 * loader will do the same job).
 */
object PosterBitmaps {
    // The stand-in posters are 1900x400 (about 3 MB each) and Home shows 20 or so, so a small cache re-decodes
    // them over and over while scrolling. A fifth of the heap keeps them all.
    private val CacheBytes = (Runtime.getRuntime().maxMemory() / 5).toInt()

    private val cache = object : LruCache<Int, ImageBitmap>(CacheBytes) {
        override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
    }

    fun peek(@DrawableRes id: Int): ImageBitmap? = cache[id]

    @SuppressLint("ResourceType")
    suspend fun load(context: Context, @DrawableRes id: Int): ImageBitmap =
        cache[id] ?: withContext(Dispatchers.Default) {
            val bitmap = try {
                BitmapFactory.decodeStream(context.resources.openRawResource(id))
                    ?: BitmapFactory.decodeResource(context.resources, id)
            } catch (_: Exception) {
                null
            } ?: createBitmap(1, 1)

            bitmap.asImageBitmap().also { cache.put(id, it) }
        }
}

/** The poster for [id], or null while it decodes. A cache hit is returned on the first frame. */
@Composable
fun rememberPosterBitmap(@DrawableRes id: Int): State<ImageBitmap?> {
    val context = LocalContext.current.applicationContext
    return produceState(initialValue = PosterBitmaps.peek(id), key1 = id) {
        value = PosterBitmaps.load(context, id)
    }
}
