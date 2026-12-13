package com.king_grey.yozora.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.repositories.ScheduleRepository
import com.king_grey.yozora.utils.weekContaining
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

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
    private val clock: Clock,
) : ViewModel() {

    private val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek

    val zone: ZoneId = clock.zone

    /** The current instant, ticking on every whole second. Screens read it in the smallest composable that shows a time. */
    val now: StateFlow<Instant> = flow {
        while (true) {
            val instant = clock.instant()
            emit(instant)
            delay(1_000 - instant.toEpochMilli() % 1_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), clock.instant())

    /** Today's date. It moves on at midnight, so a screen left open overnight does not keep showing yesterday. */
    private val today: Flow<LocalDate> = now
        .map { it.atZone(zone).toLocalDate() }
        .distinctUntilChanged()

    /** Taps on the bell: episode id to the new state. Wins over the saved state. */
    private val reminderTaps = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

    /** Every day of the current week with its episodes, or null when AniList cannot be reached. A new week replaces it at midnight. */
    private val refreshes = MutableStateFlow(0)
    private val refreshing = MutableStateFlow(false)
    @Volatile private var hasWeek = false

    private val week: Flow<Week?> = combine(
        today.map { weekContaining(it, firstDayOfWeek) }.distinctUntilChanged(),
        refreshes,
    ) { days, refresh -> days to refresh }
        .flatMapLatest { (days, refresh) ->
            repository.episodesIn(days, refresh > 0)
                .map<Week, Week?> { it }
                .onStart { refreshing.value = refresh > 0 }
                .onEach { if (it != null) hasWeek = true }
                // A failed refresh keeps the week on screen; only a first load with no answer is a failure.
                .catch { if (it is IOException) { if (!hasWeek) emit(null) } else throw it }
                .onCompletion { cause -> if (cause == null) refreshing.value = false }
        }

    val state: StateFlow<ScheduleUiState> = combine(today, week, reminderTaps, refreshing) { current, byDay, taps, refreshing ->
        if (byDay == null) {
            ScheduleUiState(today = current, days = weekContaining(current, firstDayOfWeek), loaded = true, failed = true)
        } else {
            ScheduleUiState(
                today = current,
                days = byDay.keys.toList(),
                episodes = byDay,
                reminders = byDay.values.flatten().filter { taps[it.id] ?: it.reminder }.mapTo(HashSet()) { it.id },
                loaded = true,
                refreshing = refreshing,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalDate.now(clock).let { ScheduleUiState(today = it, days = weekContaining(it, firstDayOfWeek)) },
    )

    /** Pull to refresh: asks AniList again, ignoring the saved week. */
    fun refresh() {
        refreshes.update { it + 1 }
    }

    fun toggleReminder(episode: AiringEpisode) {
        reminderTaps.update { taps ->
            val current = taps[episode.id] ?: episode.reminder
            taps + (episode.id to !current)
        }
    }
}
