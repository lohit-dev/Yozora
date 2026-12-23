package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.LocalReduceMotion
import com.king_grey.yozora.ui.theme.Motion
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Fades and rises [content] into place after [delayMs] (use [Motion.stagger] for the delay of the nth of a group).
 * With [enabled] false the content is simply there: lists pass false once their first reveal is over,
 * so rows scrolled in later do not replay it. [fade] false moves it without fading, for content that sits on
 * something already fading in (a skeleton cross-fading to the real screen).
 */
@Composable
fun Enter(
    delayMs: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fade: Boolean = true,
    rise: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    val animate = enabled && !LocalReduceMotion.current
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMs.milliseconds)
            progress.animateTo(1f, tween(Motion.Enter, easing = Motion.Decelerate))
        }
    }
    // Reading progress inside graphicsLayer skips recomposition while it animates.
    Box(
        modifier.graphicsLayer {
            if (fade) alpha = progress.value
            translationY = (1f - progress.value) * rise.toPx()
        },
    ) {
        content()
    }
}
