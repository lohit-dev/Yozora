package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Motion
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Fades and rises [content] into place after [delayMs]. Stagger several to reveal a screen in order. */
@Composable
fun Enter(
    delayMs: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.milliseconds)
        progress.animateTo(1f, tween(Motion.Long, easing = Motion.Decelerate))
    }
    // Reading progress inside graphicsLayer skips recomposition while it animates.
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 24.dp.toPx()
        },
    ) {
        content()
    }
}
