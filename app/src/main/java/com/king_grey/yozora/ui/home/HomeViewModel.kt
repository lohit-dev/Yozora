package com.king_grey.yozora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.data.repositories.HomeRepository
import com.king_grey.yozora.data.repositories.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What Home draws. [feed] is null until the first load; [airingToday] is the first few episodes of the day. */
data class HomeUiState(
    val feed: HomeFeed? = null,
    val airingToday: List<AiringEpisode> = emptyList(),
    val now: Instant = Instant.EPOCH,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    home: HomeRepository,
    schedule: ScheduleRepository,
    private val clock: Clock,
) : ViewModel() {

    val zone: ZoneId = clock.zone

    /** Ticks once a minute: Home only shows "in 02:45", so a second-by-second clock would be wasted work. */
    private val now: Flow<Instant> = flow {
        while (true) {
            val instant = clock.instant()
            emit(instant)
            delay(60_000 - instant.toEpochMilli() % 60_000)
        }
    }

    private val airingToday: Flow<List<AiringEpisode>> = now
        .map { it.atZone(zone).toLocalDate() }
        .distinctUntilChanged()
        .flatMapLatest { schedule.episodesOn(it) }
        .map { it.take(AiringRows) }

    val state: StateFlow<HomeUiState> = combine(home.feed(), airingToday, now) { feed, airing, now ->
        HomeUiState(feed = feed, airingToday = airing, now = now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private companion object {
        const val AiringRows = 3
    }
}
