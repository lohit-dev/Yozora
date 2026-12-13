package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Motion

/**
 * Fades a horizontal list into its edges wherever more of it is out of sight, so a cut-off poster reads as
 * "this goes on" (closure) instead of looking clipped. An edge with nothing beyond it stays sharp, and each fade
 * eases in and out as the list is scrolled to or from that end.
 */
@Composable
fun Modifier.fadeEdges(state: LazyListState, width: Dp = 28.dp): Modifier {
    // Both fades are read only while drawing, so a shelf scrolling to or from its end never recomposes.
    val start = animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "fadeStart",
    )
    val end = animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "fadeEnd",
    )
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = width.toPx()
            val start = start.value
            val end = end.value
            if (start > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black.copy(alpha = 1f - start), Color.Black),
                        startX = 0f,
                        endX = w,
                    ),
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (end > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black, Color.Black.copy(alpha = 1f - end)),
                        startX = size.width - w,
                        endX = size.width,
                    ),
                    topLeft = Offset(size.width - w, 0f),
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}
