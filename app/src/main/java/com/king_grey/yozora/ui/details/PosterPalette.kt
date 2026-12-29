package com.king_grey.yozora.ui.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import com.king_grey.yozora.ui.theme.LocalYozoraColors
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The page and the main button of a details screen, taken from the show's poster. */
data class PosterTint(val page: Color, val button: Color, val surface: Color, val surface2: Color)

private const val Sample = 24
private const val Hues = 12

/**
 * The colour the poster is mostly "about": its pixels vote for one of twelve hues, each vote weighted by how colourful
 * and how bright the pixel is, so a big dark or grey area does not outvote the colour a person sees. Null for a poster
 * with no colour to speak of (black and white), which keeps the app's own theme.
 *
 * [pixels] are ARGB ints, as from [Bitmap.getPixels].
 */
internal fun posterTint(pixels: IntArray): PosterTint? {
    val votes = DoubleArray(Hues)
    val hueSum = DoubleArray(Hues)
    for (argb in pixels) {
        if ((argb ushr 24) < 128) continue
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val high = max(r, max(g, b))
        val low = min(r, min(g, b))
        val saturation = if (high == 0f) 0f else (high - low) / high
        // Near-grey and near-black pixels say nothing about colour.
        if (saturation < 0.2f || high < 0.2f) continue
        val delta = high - low
        var hue = when (high) {
            r -> ((g - b) / delta) % 6f
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        } * 60f
        if (hue < 0f) hue += 360f
        val bucket = (hue / (360f / Hues)).toInt().coerceIn(0, Hues - 1)
        val weight = (saturation * high).toDouble()
        votes[bucket] += weight
        hueSum[bucket] += weight * hue
    }
    val winner = votes.indices.maxByOrNull { votes[it] } ?: return null
    // Less than a tenth of the pixels' worth of colour: not enough to colour a page.
    if (votes[winner] < pixels.size * 0.03) return null
    val hue = (hueSum[winner] / votes[winner]).toFloat()
    return PosterTint(
        // Kept close to the app's own near-black: a whisper of the poster's hue, not a wash.
        page = Color.hsv(hue, 0.28f, 0.095f),
        button = Color.hsv(hue, 0.12f, 0.96f),
        // Cards and chips sit one and two steps above the page, in the same hue, so nothing stays the theme's neutral grey.
        surface = Color.hsv(hue, 0.24f, 0.14f),
        surface2 = Color.hsv(hue, 0.22f, 0.2f),
    )
}

/** Reads the poster once, small, off the main thread. */
internal suspend fun posterTint(context: Context, url: String): PosterTint? = withContext(Dispatchers.Default) {
    val bitmap = loadBitmap(context, url) ?: return@withContext null
    val small = Bitmap.createScaledBitmap(bitmap, Sample, Sample, true)
    val pixels = IntArray(Sample * Sample)
    small.getPixels(pixels, 0, Sample, 0, 0, Sample, Sample)
    posterTint(pixels)
}

/** The tint for [url] while [enabled]; null until it is known, when it is off, and for a poster with no colour. */
@Composable
internal fun rememberPosterTint(url: String?, enabled: Boolean): PosterTint? {
    val context = LocalContext.current
    val tint by produceState<PosterTint?>(null, url, enabled) {
        value = if (enabled && !url.isNullOrEmpty()) {
            try {
                posterTint(context, url)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }
    return tint
}

/** Gives [content] the colours of a show's details screen, for the pages and sheets opened from it. */
@Composable
internal fun PosterTheme(url: String?, enabled: Boolean, content: @Composable () -> Unit) {
    val c = Yozora.colors
    val tint = rememberPosterTint(url, enabled && c.bg.luminance() < 0.3f)
    val page by animateColorAsState(tint?.page ?: c.bg, tween(Motion.Medium), label = "posterPage")
    val button by animateColorAsState(tint?.button ?: c.btn, tween(Motion.Medium), label = "posterButton")
    val surface by animateColorAsState(tint?.surface ?: c.surface, tween(Motion.Medium), label = "posterSurface")
    val surface2 by animateColorAsState(tint?.surface2 ?: c.surface2, tween(Motion.Medium), label = "posterSurface2")
    CompositionLocalProvider(
        LocalYozoraColors provides c.copy(bg = page, surface = surface, surface2 = surface2, btn = button),
        content = content,
    )
}
