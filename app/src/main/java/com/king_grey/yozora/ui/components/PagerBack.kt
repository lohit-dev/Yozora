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
import androidx.compose.ui.unit.dp

/** How far the pager slides toward the page it is going back to when the gesture is held all the way across. */
private val BackNudge = 24.dp

/**
 * Predictive back for a pager: while it is on any page but [homePage], Back goes to [homePage] instead of leaving the
 * screen. The pager slides a little toward the page it is going back to as the gesture is dragged (never a scale around its centre) and springs back if the gesture is let go, and on release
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
        // Going back to an earlier page, the content moves right (toward where that page comes from), otherwise left.
        val toward = if (homePage < state.currentPage) 1f else -1f
        translationX = toward * BackNudge.toPx() * progress
    }
}
