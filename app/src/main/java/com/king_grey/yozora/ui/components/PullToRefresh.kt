package com.king_grey.yozora.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.king_grey.yozora.ui.theme.Yozora
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/**
 * Material 3 Expressive's pull to refresh, with its shape-changing indicator, in Yozora's colours. The indicator follows the finger with the stock rubber band
 * (the further you pull, the less it moves) and settles in a spring when released.
 * [belowStatusBar] is for screens that draw behind the status bar, so the indicator is not hidden under the clock.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YozoraPullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    belowStatusBar: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = Yozora.colors
    val state = rememberPullToRefreshState()
    val haptics = LocalHapticFeedback.current
    // One tick when the pull passes the point where letting go will refresh: the finger feels the threshold.
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }
            .distinctUntilChanged()
            .filter { it }
            .collect { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = state,
                isRefreshing = refreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(if (belowStatusBar) Modifier.statusBarsPadding() else Modifier),
                containerColor = c.surface2,
                color = c.text,
            )
        },
        content = content,
    )
}
