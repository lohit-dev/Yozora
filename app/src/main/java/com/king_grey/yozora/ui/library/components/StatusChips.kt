package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.library.label

/** One chip per list with its count. Scrolls sideways when the screen is too narrow for all four. */
@Composable
fun StatusChips(
    selected: WatchStatus,
    counts: Map<WatchStatus, Int>,
    onSelect: (WatchStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WatchStatus.entries.forEach { status ->
            YozoraFilterChip(
                label = stringResource(status.label()),
                selected = status == selected,
                onClick = { onSelect(status) },
                count = counts[status]?.takeIf { it > 0 },
            )
        }
    }
}
