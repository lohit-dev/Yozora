package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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

/** Tappable with the same press-in as everything else and no ripple, for banners and tiles that are one big button. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, role: Role = Role.Button): Modifier {
    val press = rememberPressScale()
    return this
        .then(press.modifier)
        .clickable(interactionSource = press.interactionSource, indication = null, role = role, onClick = onClick)
}
