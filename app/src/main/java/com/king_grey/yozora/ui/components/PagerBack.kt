package com.king_grey.yozora.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/**
 * Back for a pager: while it is on any page but [homePage], Back goes to [homePage] with [animateTo] instead of leaving
 * the screen. On [homePage] the handler switches itself off, so Back reaches the navigation as usual.
 * Predictive back is off for the app, so this is a plain press: no shrinking preview while the gesture is held.
 */
@Composable
fun Modifier.pagerBackGesture(
    state: PagerState,
    homePage: Int,
    animateTo: suspend PagerState.(Int) -> Unit = { animateScrollToPage(it) },
): Modifier {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = state.currentPage != homePage) {
        scope.launch { state.animateTo(homePage) }
    }
    return this
}
