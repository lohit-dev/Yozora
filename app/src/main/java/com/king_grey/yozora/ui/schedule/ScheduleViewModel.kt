package com.king_grey.yozora.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.repositories.ScheduleRepository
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What the Schedule screen draws. */
data class ScheduleUiState(
    val today: LocalDate,
    val days: List<LocalDate>,
    val selected: LocalDate,
    val episodes: List<AiringEpisode> = emptyList(),
    /** Ids of episodes whose reminder is on, after the user's taps are applied. */
    val reminders: Set<Long> = emptySet(),
)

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

    /** The day the user tapped, or null to follow today. */
    private val picked = MutableStateFlow<LocalDate?>(null)

    /** Taps on the bell: episode id to the new state. Wins over the saved state. */
    private val reminderTaps = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

    private val selectedEpisodes: Flow<Pair<LocalDate, List<AiringEpisode>>> =
        combine(today, picked) { current, tapped -> tapped ?: current }
            .distinctUntilChanged()
            .flatMapLatest { day -> repository.episodesOn(day).map { day to it } }

    val state: StateFlow<ScheduleUiState> = combine(today, selectedEpisodes, reminderTaps) { current, (day, episodes), taps ->
        ScheduleUiState(
            today = current,
            days = weekContaining(current, firstDayOfWeek),
            selected = day,
            episodes = episodes,
            reminders = episodes.filter { taps[it.id] ?: it.reminder }.mapTo(HashSet()) { it.id },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalDate.now(clock).let { ScheduleUiState(today = it, days = weekContaining(it, firstDayOfWeek), selected = it) },
    )

    fun selectDay(day: LocalDate) {
        picked.value = day
    }

    fun toggleReminder(episode: AiringEpisode) {
        reminderTaps.update { taps ->
            val current = taps[episode.id] ?: episode.reminder
            taps + (episode.id to !current)
        }
    }
}
