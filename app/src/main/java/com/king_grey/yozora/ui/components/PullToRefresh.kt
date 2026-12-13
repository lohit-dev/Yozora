package com.king_grey.yozora.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Material 3's pull to refresh in Yozora's colours. The indicator follows the finger with the stock rubber band
 * (the further you pull, the less it moves) and settles in a spring when released.
 * [belowStatusBar] is for screens that draw behind the status bar, so the indicator is not hidden under the clock.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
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
