package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

private val LocalShimmer = compositionLocalOf<State<Float>?> { null }

private const val ShimmerMillis = 1_600

/**
 * Wrap a whole skeleton screen in this: one clock drives the shimmer of every placeholder inside it, so the light
 * sweeps across all of them together instead of each box pulsing on its own. With animations turned off in system
 * settings the clock does not run and the placeholders simply stay still.
 */
@Composable
fun ShimmerHost(content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ShimmerMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerPhase",
    )
    CompositionLocalProvider(LocalShimmer provides phase, content = content)
}

/**
 * A placeholder in the shape of the thing that will replace it: [shape] on the raised surface colour with a soft band
 * of light passing over it. The phase is read while drawing, so the sweep never recomposes anything.
 */
@Composable
fun Modifier.skeleton(shape: Shape = RoundedCornerShape(8.dp)): Modifier {
    val c = Yozora.colors
    val phase = LocalShimmer.current
    val light = c.text.copy(alpha = 0.07f)
    return this
        .clip(shape)
        .background(c.surface2)
        .drawWithContent {
            drawContent()
            val p = phase?.value ?: return@drawWithContent
            val band = size.width * 0.6f
            val start = -band + (size.width + band) * p
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, light, Color.Transparent), startX = start, endX = start + band))
        }
}

/** A rounded bar, the stand-in for a line of text. */
@Composable
fun SkeletonLine(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    Box(modifier.width(width).height(height).skeleton(RoundedCornerShape(height / 2f)))
}

/** A filled circle, the stand-in for an avatar or a round button. */
@Composable
fun SkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.width(size).height(size).skeleton(CircleShape))
}
