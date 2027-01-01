package com.king_grey.yozora.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * A Material 3 Expressive media slider: the played part ripples while the video runs, then straightens and thickens
 * under the finger. [onScrub] reports the finger, [onScrubEnd] is where to seek.
 */
@Composable
internal fun SeekBar(
    fraction: Float,
    buffered: Float,
    playing: Boolean,
    scrubbing: Boolean,
    label: String,
    onScrub: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
    /** Off while the screen is locked: the slider still shows where the video is, but a finger does nothing to it. */
    enabled: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current
    val scrub by rememberUpdatedState(onScrub)
    val end by rememberUpdatedState(onScrubEnd)
    val wave by animateFloatAsState(if (playing && !scrubbing && !reduceMotion) 1f else 0f, tween(300), label = "wave")
    val thickness by animateDpAsState(if (scrubbing) 10.dp else 4.dp, label = "thickness")
    val phase by rememberInfiniteTransition(label = "seek").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Canvas(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                if (enabled) setProgress { end(it.coerceIn(0f, 1f)); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var at = (down.position.x / size.width).coerceIn(0f, 1f)
                    scrub(at)
                    down.consume()
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        at = (change.position.x / size.width).coerceIn(0f, 1f)
                        scrub(at)
                        change.consume()
                    }
                    end(at)
                }
            },
    ) {
        val y = size.height / 2
        // The handle stays inside the slider at both ends, so it never sticks out past the times below.
        val halfHandle = 2.dp.toPx()
        val x = halfHandle + (size.width - 2 * halfHandle) * fraction.coerceIn(0f, 1f)
        val stroke = thickness.toPx()
        val gap = 6.dp.toPx()
        val restStart = (x + gap).coerceAtMost(size.width)

        fun line(from: Float, to: Float, alpha: Float) {
            if (to <= from) return
            drawLine(OnVideo.copy(alpha = alpha), Offset(from, y), Offset(to, y), stroke, StrokeCap.Round)
        }
        line(restStart, size.width, 0.24f)
        line(restStart, size.width * buffered.coerceIn(0f, 1f), 0.28f)

        val playedEnd = x - gap
        if (playedEnd > 0f) {
            val height = 3.dp.toPx() * wave
            val length = 36.dp.toPx()
            val path = Path()
            var px = 0f
            path.moveTo(0f, y + height * sin(-phase))
            while (px < playedEnd) {
                px = (px + 3f).coerceAtMost(playedEnd)
                path.lineTo(px, y + height * sin(px / length * (2 * PI).toFloat() - phase))
            }
            drawPath(path, OnVideo, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        // The upright handle of the M3 slider.
        val handle = Size(halfHandle * 2, (if (scrubbing) 30.dp else 20.dp).toPx())
        drawRoundRect(OnVideo, Offset(x - handle.width / 2, y - handle.height / 2), handle, CornerRadius(handle.width / 2))
        drawCircle(OnVideo, 2.dp.toPx(), Offset(size.width - 2.dp.toPx(), y))
    }
}
