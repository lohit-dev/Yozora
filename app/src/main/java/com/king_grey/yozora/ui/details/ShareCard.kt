package com.king_grey.yozora.ui.details

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.drawable.toBitmap
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.TitleDetails
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CardWidth = 1080
private const val CardHeight = 1350
private const val Margin = 72f
private const val PosterCorner = 36f
private const val PageColor = 0xFF0B0B0A.toInt()
private const val Light = 0xFFF4F4EF.toInt()
private const val Quiet = 0xFFB4B4AE.toInt()

/**
 * A picture of a show to send instead of a bare title: its poster, whole, over a blur of its own colours, then the title and
 * one line of facts, with the app's name at the foot. It is drawn with the canvas rather
 * than composed, so it comes out the same size on every phone. Returns the PNG in the cache's `share` folder (what
 * `file_paths.xml` exposes), or null if it could not be made, in which case the caller shares the link alone.
 */
suspend fun shareCardFile(context: Context, details: TitleDetails): File? = withContext(Dispatchers.IO) {
    try {
        val poster = loadBitmap(context, details.cover)
        val card = draw(context, details, poster)
        val folder = File(context.cacheDir, "share").apply { mkdirs() }
        File(folder, "yozora-${details.id}.png").also { file ->
            file.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

internal suspend fun loadBitmap(context: Context, url: String): Bitmap? {
    if (url.isEmpty()) return null
    // Software bitmap: a hardware one cannot be drawn into a canvas on a bitmap.
    val request = ImageRequest.Builder(context).data(url).allowHardware(false).build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return result.image.asDrawable(context.resources).toBitmap()
}

private fun draw(context: Context, details: TitleDetails, poster: Bitmap?): Bitmap {
    val bitmap = Bitmap.createBitmap(CardWidth, CardHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(PageColor)
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    if (poster != null) {
        // The backdrop is the poster itself, shrunk to a few pixels and stretched back: a blur that keeps its colours,
        // so every card looks like the show it is for. A dark wash on top keeps the white text readable.
        val tiny = Bitmap.createScaledBitmap(poster, 12, 18, true)
        canvas.drawBitmap(tiny, null, Rect(0, 0, CardWidth, CardHeight), smooth)
    }
    val wash = Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, CardHeight.toFloat(), intArrayOf(0x990B0B0A.toInt(), 0xD90B0B0A.toInt(), PageColor), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, CardWidth.toFloat(), CardHeight.toFloat(), wash)

    // The poster, whole and upright (2:3), with rounded corners and a soft shadow, centred in the upper part.
    val posterWidth = 520f
    val posterHeight = 780f
    val frame = RectF((CardWidth - posterWidth) / 2f, 110f, (CardWidth + posterWidth) / 2f, 110f + posterHeight)
    canvas.drawRoundRect(
        frame, PosterCorner, PosterCorner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt(); setShadowLayer(60f, 0f, 24f, 0x99000000.toInt()) },
    )
    if (poster != null) {
        val scale = maxOf(posterWidth / poster.width, posterHeight / poster.height)
        val sw = (posterWidth / scale).toInt()
        val sh = (posterHeight / scale).toInt()
        val left = (poster.width - sw) / 2
        val top = (poster.height - sh) / 2
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(frame, PosterCorner, PosterCorner, Path.Direction.CW) })
        canvas.drawBitmap(poster, Rect(left, top, left + sw, top + sh), frame, smooth)
        canvas.restore()
    }

    // Title, then one quiet line: rating, year, kind of show and genres.
    val textWidth = (CardWidth - 2 * Margin).toInt()
    val title = layout(details.title, textSize = 64f, color = Light, bold = true, width = textWidth, lines = 2, align = Layout.Alignment.ALIGN_CENTER)
    val facts = layout(
        listOfNotNull(
            details.score?.let { "\u2605 " + String.format(Locale.ROOT, "%.1f", it) },
            details.year?.toString(),
            details.format,
            details.genres.take(2).joinToString(", ").ifEmpty { null },
        ).joinToString("  \u00B7  "),
        textSize = 34f, color = Quiet, bold = false, width = textWidth, lines = 1, align = Layout.Alignment.ALIGN_CENTER,
    )
    var y = frame.bottom + 64f
    for ((block, gap) in listOf(title to 22f, facts to 0f)) {
        canvas.save()
        canvas.translate(Margin, y)
        block.draw(canvas)
        canvas.restore()
        y += block.height + gap
    }

    // The app's name at the foot, small: where the card came from, not an advert.
    val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Quiet
        textSize = 30f
        letterSpacing = 0.12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(context.getString(R.string.share_card_brand).uppercase(Locale.ROOT), CardWidth / 2f, CardHeight - 72f, brand)
    return bitmap
}

private fun layout(
    text: String, textSize: Float, color: Int, bold: Boolean, width: Int, lines: Int, spacing: Float = 1f,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
): StaticLayout {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(align)
        .setMaxLines(lines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .setLineSpacing(0f, spacing)
        .build()
}
