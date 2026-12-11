package com.king_grey.yozora.ui.schedule

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.schedule.components.EpisodeRow
import com.king_grey.yozora.ui.schedule.components.WeekStrip
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MonthYear = DateTimeFormatter.ofPattern("MMM yyyy")

/** Airing tab: pick a day in the week strip, see what airs, with live countdowns and reminder bells. */
@Composable
fun ScheduleScreen(
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val c = Yozora.colors
    val state by viewModel.state.collectAsState()
    // Kept as State (no "by") so only the countdown lines read it, not this whole screen.
    val now = viewModel.now.collectAsState()
    val nextUp = remember(state.episodes) {
        derivedStateOf { state.episodes.firstOrNull { it.airsAt > now.value }?.id }
    }

    Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contentWidth().fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineLarge, color = c.text)
                    Text(
                        text = MonthYear.format(state.selected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                    )
                }
            }
            item(key = "week") {
                WeekStrip(state.days, state.selected, viewModel::selectDay, Modifier.padding(top = 18.dp))
            }
            item(key = "section") {
                Row(
                    Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Baseline aligned: the small count sits on the same line as the day name.
                    Text(
                        text = dayLabel(state.selected, state.today),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.text,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Text(
                        text = pluralStringResource(R.plurals.schedule_episode_count, state.episodes.size, state.episodes.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            if (state.episodes.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.schedule_empty_title),
                        body = stringResource(R.string.schedule_empty_body),
                        modifier = Modifier.padding(top = 60.dp),
                    )
                }
            }
            items(state.episodes, key = { it.id }) { episode ->
                EpisodeRow(
                    episode = episode,
                    zone = viewModel.zone,
                    now = now,
                    nextUp = nextUp,
                    reminded = episode.id in state.reminders,
                    onToggleReminder = { viewModel.toggleReminder(episode) },
                    onClick = { onOpenTitle(episode.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(Motion.Medium, easing = Motion.Standard),
                        placementSpec = tween(Motion.Medium, easing = Motion.Standard),
                        fadeOutSpec = tween(Motion.Short),
                    ),
                )
            }
        }
    }
}

/** "Today", "Tomorrow", "Yesterday", otherwise the weekday ("Wednesday"). */
@Composable
private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.schedule_today)
    today.plusDays(1) -> stringResource(R.string.schedule_tomorrow)
    today.minusDays(1) -> stringResource(R.string.schedule_yesterday)
    else -> day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
}
