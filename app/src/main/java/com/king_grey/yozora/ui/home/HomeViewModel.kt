package com.king_grey.yozora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.data.repositories.AccountRepository
import com.king_grey.yozora.data.repositories.HomeRepository
import com.king_grey.yozora.data.repositories.ScheduleRepository
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * What Home draws. [feed] is null until the first load, or when it failed ([failed]); [airingToday] is the day's
 * episodes, capped so the shelf stays short; [avatar] is the signed-in user's picture, null when there is none.
 */
data class HomeUiState(
    val feed: HomeFeed? = null,
    val failed: Boolean = false,
    val avatar: String? = null,
    val airingToday: List<AiringEpisode> = emptyList(),
    val now: Instant = Instant.EPOCH,
    /** True while a pull to refresh is waiting for its answer. */
    val refreshing: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    home: HomeRepository,
    accounts: AccountRepository,
    schedule: ScheduleRepository,
    private val clock: Clock,
) : ViewModel() {

    val zone: ZoneId = clock.zone

    /** Ticks once a minute: Home only shows "in 02:45", so a second-by-second clock would be wasted work. */
    private val now: Flow<Instant> = flow {
        while (true) {
            val instant = clock.instant()
            emit(instant)
            delay((60_000 - instant.toEpochMilli() % 60_000).milliseconds)
        }
    }

    private val pulls = RefreshRequests()

    private val airingToday: Flow<List<AiringEpisode>> = now
        .map { it.atZone(zone).toLocalDate() }
        .distinctUntilChanged()
        .flatMapLatest { day -> pulls.fetch { refresh -> schedule.episodesOn(day, refresh) } }
        // The airing rows are a bonus: without them Home still shows everything else.
        .map { fetch -> fetch.value.orEmpty().take(AiringLimit) }

    private val feed: Flow<Fetch<HomeFeed>> = pulls.fetch { refresh -> home.feed(refresh) }

    val state: StateFlow<HomeUiState> = combine(feed, airingToday, now, accounts.account) { feed, airing, now, account ->
        HomeUiState(
            feed = feed.value,
            failed = feed.failed,
            avatar = account?.avatar,
            airingToday = airing,
            now = now,
            refreshing = feed.refreshing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Pull to refresh: asks AniList again, ignoring the saved feed. */
    fun refresh() {
        pulls.request()
    }

    private companion object {
        const val AiringLimit = 12
    }
}
