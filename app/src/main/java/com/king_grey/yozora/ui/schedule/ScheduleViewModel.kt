package com.king_grey.yozora.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.repositories.ScheduleRepository
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import com.king_grey.yozora.utils.weekContaining
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.king_grey.yozora.data.repositories.NotificationRepository
import com.king_grey.yozora.notifications.NotificationScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What the Schedule screen draws: the whole week at once, one page per day.
 * [loaded] is false until the first real data arrives, so no page flashes "Nothing airing".
 */
data class ScheduleUiState(
    val today: LocalDate,
    val days: List<LocalDate>,
    val episodes: Map<LocalDate, List<AiringEpisode>> = emptyMap(),
    /** Ids of episodes whose reminder is on, after the user's taps are applied. */
    val reminders: Set<Long> = emptySet(),
    val pendingReminders: Set<Long> = emptySet(),
    val loaded: Boolean = false,
    /** True when AniList could not be reached, so an empty day must not claim that nothing airs. */
    val failed: Boolean = false,
    /** True while a pull to refresh is waiting for its answer. */
    val refreshing: Boolean = false,
)

private typealias Week = Map<LocalDate, List<AiringEpisode>>

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduleViewModel @Inject constructor(
    repository: ScheduleRepository,
    private val notifications: NotificationRepository,
    private val scheduler: NotificationScheduler,
    private val clock: Clock,
) : ViewModel() {

    private val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek

    val zone: ZoneId = clock.zone

    /** The current instant, ticking on every whole second. Screens read it in the smallest composable that shows a time. */
    val now: StateFlow<Instant> = flow {
        while (true) {
            val instant = clock.instant()
            emit(instant)
            delay((1_000 - instant.toEpochMilli() % 1_000).milliseconds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), clock.instant())

    /** Today's date. It moves on at midnight, so a screen left open overnight does not keep showing yesterday. */
    private val today: Flow<LocalDate> = now
        .map { it.atZone(zone).toLocalDate() }
        .distinctUntilChanged()

    /** Airing slots with a reminder set. */
    private val reminders: Flow<Set<Long>> = notifications.reminders.map { it.keys }

    private val pulls = RefreshRequests()
    private val pendingReminders = MutableStateFlow<Set<Long>>(emptySet())

    /** Every day of the current week with its episodes. A new week replaces it at midnight. */
    private val week: Flow<Fetch<Week>> = today
        .map { weekContaining(it, firstDayOfWeek) }
        .distinctUntilChanged()
        .flatMapLatest { days -> pulls.fetch { refresh -> repository.episodesIn(days, refresh) } }

    val state: StateFlow<ScheduleUiState> = combine(today, week, reminders, pendingReminders) { current, week, reminded, pending ->
        val byDay = week.value
        when {
            byDay != null -> ScheduleUiState(
                today = current,
                days = byDay.keys.toList(),
                episodes = byDay,
                reminders = reminded,
                pendingReminders = pending,
                loaded = true,
                refreshing = week.refreshing,
            )
            week.failed -> ScheduleUiState(today = current, days = weekContaining(current, firstDayOfWeek), loaded = true, failed = true)
            else -> ScheduleUiState(today = current, days = weekContaining(current, firstDayOfWeek))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalDate.now(clock).let { ScheduleUiState(today = it, days = weekContaining(it, firstDayOfWeek)) },
    )

    /** Pull to refresh: asks AniList again, ignoring the saved week. */
    fun refresh() {
        pulls.request()
    }

    fun toggleReminder(episode: AiringEpisode): Boolean {
        if (episode.id in pendingReminders.value) return false
        pendingReminders.value = pendingReminders.value + episode.id
        viewModelScope.launch {
            try {
                if (episode.id in notifications.reminders.first()) {
                    notifications.removeReminder(episode.id)
                    scheduler.cancel(episode.id)
                } else if (episode.airsAt.isAfter(clock.instant())) {
                    notifications.setReminder(episode)
                    scheduler.schedule(episode)
                }
            } finally {
                pendingReminders.value = pendingReminders.value - episode.id
            }
        }
        return true
    }
}
