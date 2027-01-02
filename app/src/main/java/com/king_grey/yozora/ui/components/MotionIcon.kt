package com.king_grey.yozora.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.sin

/** How many times the control around an icon has been tapped. An icon moves each time this goes up. */
val LocalIconTaps = compositionLocalOf { 0 }

/** Counts the taps on a control without taking them: put [modifier] on it and hand [count] to its icons. */
@Stable
class IconTaps {
    var count by mutableIntStateOf(0)
        private set

    val modifier: Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // A finger that turns into a scroll cancels, so dragging over a row does not set its icon off.
            // Looked at on the way down the tree, before a button's own tap handling uses the up up.
            if (waitForUpOrCancellation(PointerEventPass.Initial) != null) count++
        }
    }
}

@Composable
fun rememberIconTaps(): IconTaps = remember { IconTaps() }

/**
 * For a control that is not an [IconButton]: put the modifier this hands out on the control, and the icons inside
 * move when it is tapped. It adds no layout of its own, so row and box modifiers on the control still work.
 */
@Composable
fun IconMoves(content: @Composable (Modifier) -> Unit) {
    val taps = rememberIconTaps()
    CompositionLocalProvider(LocalIconTaps provides taps.count) { content(taps.modifier) }
}

/** Material's [IconButton], whose icons move when it is tapped. */
@Composable
fun MotionIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    val taps = rememberIconTaps()
    CompositionLocalProvider(LocalIconTaps provides taps.count) {
        IconButton(
            onClick = onClick,
            modifier = modifier.then(taps.modifier),
            enabled = enabled,
            colors = colors,
            content = content,
        )
    }
}

/**
 * The app's icon. It turns into the next one when [icon] changes ([MorphIcon]), and when the control around it is
 * tapped it makes the move that suits what it stands for: the bin shakes, the bell rings, the arrow drops.
 */
@Composable
fun MotionIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
) {
    val taps = LocalIconTaps.current
    val first = remember { taps }
    val still = LocalReduceMotion.current
    // Runs from 0 to 1 once for each tap; 0 and 1 both leave the icon as drawn.
    val run = remember { Animatable(0f) }
    LaunchedEffect(taps) {
        if (taps == first || still) return@LaunchedEffect
        run.snapTo(0f)
        run.animateTo(1f, keyframes { durationMillis = 520; 1f at 520 })
    }
    val move = moveFor(icon)
    Box(modifier.graphicsLayer { perform(move, run.value) }) {
        MorphIcon(icon, contentDescription, size = size, tint = tint)
    }
}

/** The shape of a tap's motion over its run. */
private enum class IconMove {
    Pop, Nudge, NudgeBack, Squash, WindBack, WindOn, Swing, QuarterTurn, Shake, Drop, Ring, Gear, FullTurn, Hop, Spin,
}

/** Draws [move] as it stands [t] of the way through; at either end the icon is left alone. */
private fun GraphicsLayerScope.perform(move: IconMove, t: Float) {
    if (t <= 0f || t >= 1f) return
    // Out, back past rest, a smaller swing, home.
    val kick = damped(t)
    // One smooth swell and return.
    val swell = sin(t * PI).toFloat()
    val eased = LinearOutSlowInEasing.transform(t)
    when (move) {
        IconMove.Pop -> {
            scaleX = 1f + 0.18f * kick
            scaleY = 1f + 0.18f * kick
        }
        IconMove.Nudge -> translationX = 3.dp.toPx() * kick
        IconMove.NudgeBack -> translationX = -3.dp.toPx() * kick
        IconMove.Squash -> {
            scaleY = 1f + 0.14f * kick
            scaleX = 1f - 0.14f * kick
        }
        IconMove.WindBack -> rotationZ = -55f * kick
        IconMove.WindOn -> rotationZ = 55f * kick
        IconMove.Swing -> {
            transformOrigin = TransformOrigin(0.4f, 0.4f)
            rotationZ = -20f * kick
        }
        IconMove.QuarterTurn -> rotationZ = 90f * eased
        IconMove.Shake -> rotationZ = 16f * sin(t * 5 * PI).toFloat() * (1f - t)
        IconMove.Drop -> translationY = 4.dp.toPx() * kick
        IconMove.Ring -> {
            transformOrigin = TransformOrigin(0.5f, 0.1f)
            rotationZ = 22f * sin(t * 4 * PI).toFloat() * (1f - t)
        }
        IconMove.Gear -> rotationZ = 60f * eased
        IconMove.FullTurn -> rotationZ = 360f * eased
        IconMove.Hop -> {
            transformOrigin = TransformOrigin(0.5f, 1f)
            translationY = -3.dp.toPx() * kick.coerceAtLeast(0f)
            scaleY = 1f + 0.08f * kick
        }
        IconMove.Spin -> {
            rotationZ = 72f * eased
            scaleX = 1f + 0.22f * swell
            scaleY = 1f + 0.22f * swell
        }
    }
}

private fun damped(t: Float): Float = when {
    t < 0.3f -> t / 0.3f
    t < 0.58f -> 1f - (t - 0.3f) / 0.28f * 1.5f
    t < 0.8f -> -0.5f + (t - 0.58f) / 0.22f * 0.68f
    else -> 0.18f * (1f - (t - 0.8f) / 0.2f)
}

private fun moveFor(@DrawableRes icon: Int): IconMove = when (icon) {
    R.drawable.ic_play, R.drawable.ic_skip, R.drawable.ic_next, R.drawable.ic_share, R.drawable.ic_link -> IconMove.Nudge
    R.drawable.ic_back -> IconMove.NudgeBack
    R.drawable.ic_pause, R.drawable.ic_audio -> IconMove.Squash
    R.drawable.ic_replay10 -> IconMove.WindBack
    R.drawable.ic_forward10 -> IconMove.WindOn
    R.drawable.ic_search -> IconMove.Swing
    R.drawable.ic_close, R.drawable.ic_plus -> IconMove.QuarterTurn
    R.drawable.ic_trash, R.drawable.ic_lock, R.drawable.ic_broom -> IconMove.Shake
    R.drawable.ic_download, R.drawable.ic_queued, R.drawable.ic_sort -> IconMove.Drop
    R.drawable.ic_bell -> IconMove.Ring
    R.drawable.ic_settings -> IconMove.Gear
    R.drawable.ic_retry -> IconMove.FullTurn
    R.drawable.ic_unlock, R.drawable.ic_home, R.drawable.ic_bookmark, R.drawable.ic_profile -> IconMove.Hop
    R.drawable.ic_star -> IconMove.Spin
    else -> IconMove.Pop
}
