package com.king_grey.yozora.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** How far the pager shrinks when the back gesture is held all the way across. */
private const val BackShrink = 0.06f

/**
 * Predictive back for a pager: while it is on any page but [homePage], Back goes to [homePage] instead of leaving the
 * screen. The pager shrinks a little as the gesture is dragged and springs back if the gesture is let go, and on release
 * it moves with [animateTo]. On [homePage] the handler switches itself off, so Back reaches the navigation as usual.
 */
@Composable
fun Modifier.pagerBackGesture(
    state: PagerState,
    homePage: Int,
    animateTo: suspend PagerState.(Int) -> Unit = { animateScrollToPage(it) },
): Modifier {
    var progress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = state.currentPage != homePage) { events ->
        try {
            events.collect { progress = it.progress }
            progress = 0f
            state.animateTo(homePage)
        } finally {
            progress = 0f
        }
    }
    return graphicsLayer {
        val scale = 1f - BackShrink * progress
        scaleX = scale
        scaleY = scale
    }
}
