package com.king_grey.yozora.ui.schedule

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.YozoraPullToRefresh
import com.king_grey.yozora.ui.components.pagerBackGesture
import com.king_grey.yozora.ui.schedule.components.EpisodeRowsSkeleton
import com.king_grey.yozora.ui.schedule.components.EpisodeRow
import com.king_grey.yozora.ui.schedule.components.WeekStrip
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private val MonthYear = DateTimeFormatter.ofPattern("MMM yyyy")

/** How long the first reveal lasts; rows that scroll in after it just appear. */
private const val IntroMillis = 900L

/**
 * Airing tab: a swipeable pager with one page per day of the week, a day strip whose pill follows
 * the swipe, and live countdowns and reminder bells on every row.
 */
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

    Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        // A new week (midnight on the last day) starts a fresh pager on today.
        key(state.days.first()) {
            WeekPager(
                state = state,
                now = now,
                zone = viewModel.zone,
                onToggleReminder = viewModel::toggleReminder,
                onRefresh = viewModel::refresh,
                onOpenTitle = onOpenTitle,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekPager(
    state: ScheduleUiState,
    now: State<Instant>,
    zone: ZoneId,
    onToggleReminder: (AiringEpisode) -> Unit,
    onRefresh: () -> Unit,
    onOpenTitle: (Long) -> Unit,
) {
    val c = Yozora.colors
    val scope = rememberCoroutineScope()
    val startPage = state.days.indexOf(state.today).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { state.days.size })
    var intro by remember { mutableStateOf(true) }
    // The reveal starts when the rows can first appear, not when the screen opens, so slow data still staggers in.
    LaunchedEffect(state.loaded) {
        if (state.loaded) {
            delay(IntroMillis.milliseconds)
            intro = false
        }
    }
    val selected = state.days[pagerState.currentPage.coerceIn(state.days.indices)]

    // Same behaviour as Library: the title bar leaves as a day scrolls up and returns on the first scroll down.
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Column(Modifier.contentWidth().fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
        Enter(delayMs = 0, enabled = intro, modifier = Modifier.padding(top = 8.dp)) {
            TopAppBar(
                // The bar insets its content 16 dp; 4 dp more on the title and 16 dp at the end of the month line them up with the 20 dp margin.
                title = { Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 4.dp)) },
                actions = {
                    AnimatedContent(targetState = MonthYear.format(selected), label = "month") { month ->
                        Text(month, style = MaterialTheme.typography.bodyMedium, color = c.text2, modifier = Modifier.padding(end = 16.dp))
                    }
                },
                scrollBehavior = scrollBehavior,
                expandedHeight = 48.dp,
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = c.text,
                    actionIconContentColor = c.text,
                ),
                modifier = Modifier.graphicsLayer { alpha = 1f - scrollBehavior.state.collapsedFraction },
            )
        }
        Enter(delayMs = 60, enabled = intro, modifier = Modifier.padding(start = Space.Page, end = Space.Page, top = 14.dp)) {
            WeekStrip(
                days = state.days,
                position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                onSelect = { page -> scope.launch { pagerState.goToDay(page) } },
            )
        }
        HorizontalPager(
            state = pagerState,
            // Back from another day returns to today before it leaves the tab.
            modifier = Modifier.weight(1f).pagerBackGesture(pagerState, homePage = startPage, animateTo = { goToDay(it) }),
            // The neighbouring day is composed ahead of the swipe, so its rows are ready when it slides in.
            beyondViewportPageCount = 1,
        ) { page ->
            val day = state.days[page]
            DayPage(
                day = day,
                today = state.today,
                episodes = state.episodes[day].orEmpty(),
                loaded = state.loaded,
                failed = state.failed,
                reminders = state.reminders,
                now = now,
                zone = zone,
                intro = intro && page == startPage,
                refreshing = state.refreshing,
                onRefresh = onRefresh,
                onToggleReminder = onToggleReminder,
                onOpenTitle = onOpenTitle,
            )
        }
    }
}

@Composable
private fun DayPage(
    day: LocalDate,
    today: LocalDate,
    episodes: List<AiringEpisode>,
    loaded: Boolean,
    failed: Boolean,
    reminders: Set<Long>,
    now: State<Instant>,
    zone: ZoneId,
    intro: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onToggleReminder: (AiringEpisode) -> Unit,
    onOpenTitle: (Long) -> Unit,
) {
    val nextUp = remember(episodes) {
        derivedStateOf { episodes.firstOrNull { it.airsAt > now.value }?.id }
    }
    Crossfade(
        targetState = loaded,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "dayLoaded",
    ) { isLoaded ->
        if (!isLoaded) {
            // Same insets and header as the real list, so the rows only fill in.
            Column(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 18.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    SkeletonLine(width = 110.dp, height = 18.dp)
                    SkeletonLine(width = 64.dp, height = 13.dp)
                }
                EpisodeRowsSkeleton()
            }
        } else {
            YozoraPullToRefresh(refreshing = refreshing, onRefresh = onRefresh) {
                DayList(day, today, episodes, failed, reminders, now, nextUp, zone, intro, onToggleReminder, onOpenTitle)
            }
        }
    }
}

@Composable
private fun DayList(
    day: LocalDate,
    today: LocalDate,
    episodes: List<AiringEpisode>,
    failed: Boolean,
    reminders: Set<Long>,
    now: State<Instant>,
    nextUp: State<Long?>,
    zone: ZoneId,
    intro: Boolean,
    onToggleReminder: (AiringEpisode) -> Unit,
    onOpenTitle: (Long) -> Unit,
) {
    val c = Yozora.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // 10 dp each side plus the 10 dp inside each row gives the 20 dp page margin, with room for the row's highlight.
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 24.dp),
    ) {
        item(key = "section") {
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Baseline aligned: the small count sits on the same line as the day name.
                Text(
                    text = dayLabel(day, today),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = pluralStringResource(R.plurals.schedule_episode_count, episodes.size, episodes.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text2,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        if (episodes.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(if (failed) R.string.schedule_error_title else R.string.schedule_empty_title),
                    body = stringResource(if (failed) R.string.schedule_error_body else R.string.schedule_empty_body),
                    modifier = Modifier.padding(top = 60.dp),
                )
            }
        }
        itemsIndexed(episodes, key = { _, episode -> episode.id }, contentType = { _, _ -> "episode" }) { index, episode ->
            Enter(delayMs = Motion.stagger(index), enabled = intro) {
                EpisodeRow(
                    episode = episode,
                    zone = zone,
                    now = now,
                    nextUp = nextUp,
                    reminded = episode.id in reminders,
                    onToggleReminder = { onToggleReminder(episode) },
                    onClick = { onOpenTitle(episode.titleId) },
                )
            }
        }
    }
}

/**
 * Animates to [page], but only ever across one page. A longer jump (Monday to Saturday) first lands
 * next to the target without animation, so the days in between are never composed and scrolled through.
 */
private suspend fun PagerState.goToDay(page: Int) {
    val distance = page - currentPage
    if (distance == 0) return
    if (abs(distance) > 1) scrollToPage(page - distance.sign)
    animateScrollToPage(page)
}

/** "Today", "Tomorrow", "Yesterday", otherwise the weekday ("Wednesday"). */
@Composable
private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.schedule_today)
    today.plusDays(1) -> stringResource(R.string.schedule_tomorrow)
    today.minusDays(1) -> stringResource(R.string.schedule_yesterday)
    else -> day.dayOfWeek.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale)
}
