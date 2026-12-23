package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.settings.components.SettingsPage

/** Nothing sends notifications yet, so this is the design's filters over an honest empty list. */
@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val filters = listOf(
        R.string.notifications_all, R.string.notifications_episodes,
        R.string.notifications_seasons, R.string.notifications_reminders,
    )
    SettingsPage(stringResource(R.string.notifications_title), onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEachIndexed { index, label ->
                YozoraFilterChip(stringResource(label), index == filter, onClick = { filter = index })
            }
        }
        EmptyState(
            title = stringResource(R.string.notifications_empty),
            body = stringResource(R.string.notifications_empty_note),
            modifier = Modifier.padding(top = 96.dp),
        )
    }
}
