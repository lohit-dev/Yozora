package com.king_grey.yozora.ui.settings

import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.models.NotificationKind
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.pressable
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.SettingsPage
import com.king_grey.yozora.ui.theme.Yozora

/** What has aired and what the user asked to be reminded of, newest first. */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val filters = listOf(
        R.string.notifications_all to null,
        R.string.notifications_episodes to NotificationKind.Episode,
        R.string.notifications_seasons to NotificationKind.Season,
        R.string.notifications_reminders to NotificationKind.Reminder,
    )
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    // Checked again on every return, so coming back from the system settings updates the screen.
    LifecycleResumeEffect(Unit) {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }

    SettingsPage(stringResource(R.string.notifications_title), onBack) {
        if (!allowed) {
            SettingsGroup {
                LinkRow(
                    stringResource(R.string.notifications_blocked),
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                    note = stringResource(R.string.notifications_blocked_note),
                    icon = R.drawable.ic_bell,
                )
            }
        }
        if (allowed) {
            val sample = stringResource(R.string.notifications_test_title)
            SettingsGroup {
                LinkRow(
                    stringResource(R.string.notifications_test),
                    onClick = { viewModel.sendTest(sample) },
                    note = stringResource(R.string.notifications_test_note),
                    icon = R.drawable.ic_bell,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEachIndexed { index, (label, _) ->
                YozoraFilterChip(stringResource(label), index == filter, onClick = { filter = index })
            }
        }
        val all = feed ?: return@SettingsPage
        val kind = filters[filter].second
        val shown = if (kind == null) all else all.filter { it.kind == kind }
        if (shown.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.notifications_empty),
                body = stringResource(R.string.notifications_empty_note),
                modifier = Modifier.padding(top = 96.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                shown.forEach { NotificationRow(it) { onOpenTitle(it.titleId) } }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: AppNotification, onClick: () -> Unit) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().pressable(onClick),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(url = item.cover, radius = 12.dp, modifier = Modifier.size(width = 52.dp, height = 76.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.notification_aired, item.episode), style = MaterialTheme.typography.bodySmall, color = c.text2)
            Text(
                DateUtils.getRelativeTimeSpanString(item.at.toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
            )
        }
    }
}
