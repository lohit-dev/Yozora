package com.king_grey.yozora.ui.details

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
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
private const val CardHeight = 1440
private const val Margin = 72f
private const val PageColor = 0xFF0B0B0A.toInt()
private const val Light = 0xFFF4F4EF.toInt()
private const val Quiet = 0xFFB4B4AE.toInt()

/**
 * A picture of a show to send instead of a bare title: the artwork filling the top, the title, how it is rated and a line
 * of its story over the dark page colour, and a "Watch on Yozora" button at the foot. It is drawn with the canvas rather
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

    // Artwork, cropped to fill the upper two thirds, dissolving into the page colour.
    val artHeight = 1040
    if (poster != null) {
        val scale = maxOf(CardWidth / poster.width.toFloat(), artHeight / poster.height.toFloat())
        val sw = (CardWidth / scale).toInt()
        val sh = (artHeight / scale).toInt()
        val left = (poster.width - sw) / 2
        val top = 0
        canvas.drawBitmap(poster, Rect(left, top, left + sw, top + sh), Rect(0, 0, CardWidth, artHeight), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    val fade = Paint().apply {
        shader = LinearGradient(0f, 420f, 0f, artHeight.toFloat(), intArrayOf(0x000B0B0A, 0xE60B0B0A.toInt(), PageColor), floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 420f, CardWidth.toFloat(), artHeight.toFloat(), fade)

    // The name of the app, top left, and the rating, top right.
    val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Light
        textSize = 40f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(8f, 0f, 2f, 0x99000000.toInt())
    }
    canvas.drawText(context.getString(R.string.share_card_brand), Margin, 120f, brand)
    details.score?.let { score ->
        val label = "★ " + String.format(Locale.ROOT, "%.1f", score)
        val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = PageColor; textSize = 40f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val width = ink.measureText(label)
        val pill = RectF(CardWidth - Margin - width - 56f, 72f, CardWidth - Margin, 144f)
        canvas.drawRoundRect(pill, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Light })
        canvas.drawText(label, pill.left + 28f, pill.centerY() + 14f, ink)
    }

    // Title, facts and the start of the story, ending where the button begins.
    val textWidth = (CardWidth - 2 * Margin).toInt()
    val title = layout(details.title, textSize = 92f, color = Light, bold = true, width = textWidth, lines = 3)
    val facts = layout(
        listOfNotNull(details.year?.toString(), details.format, details.genres.take(2).joinToString(", ").ifEmpty { null }).joinToString(" · "),
        textSize = 38f, color = Quiet, bold = false, width = textWidth, lines = 1,
    )
    val story = layout(details.synopsis.lineSequence().firstOrNull().orEmpty(), textSize = 34f, color = Quiet, bold = false, width = textWidth, lines = 3, spacing = 1.2f)
    val ctaTop = CardHeight - Margin - 112f
    var y = ctaTop - 44f - story.height - 18f - facts.height - 20f - title.height
    for ((block, gap) in listOf(title to 20f, facts to 18f, story to 0f)) {
        canvas.save()
        canvas.translate(Margin, y)
        block.draw(canvas)
        canvas.restore()
        y += block.height + gap
    }

    // The button the card is for.
    val button = RectF(Margin, ctaTop, CardWidth - Margin, ctaTop + 112f)
    canvas.drawRoundRect(button, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Light })
    val cta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = PageColor; textSize = 42f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER }
    canvas.drawText(context.getString(R.string.share_card_cta), button.centerX(), button.centerY() + 15f, cta)
    return bitmap
}

private fun layout(text: String, textSize: Float, color: Int, bold: Boolean, width: Int, lines: Int, spacing: Float = 1f): StaticLayout {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setMaxLines(lines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .setLineSpacing(0f, spacing)
        .build()
}
