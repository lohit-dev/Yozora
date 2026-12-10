package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.king_grey.yozora.ui.theme.Motion

/**
 * The small press-in every tappable does. Pass [interactionSource] to `clickable`/`selectable`
 * and put [modifier] on the visuals that should shrink.
 *
 * The scale is read inside graphicsLayer, so pressing never recomposes anything.
 */
@Stable
class PressScale internal constructor(
    val interactionSource: MutableInteractionSource,
    private val scale: State<Float>,
) {
    val modifier: Modifier = Modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
fun rememberPressScale(pressedScale: Float = 0.97f): PressScale {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "pressScale",
    )
    return remember(interaction, scale) { PressScale(interaction, scale) }
}
