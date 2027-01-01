package com.king_grey.yozora.ui.home

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.repositories.NotificationRepository
import com.king_grey.yozora.notifications.NotificationScheduler
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.data.WatchHistory
import com.king_grey.yozora.data.WatchedEpisode
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.remote.anilist.mapping.toContinueEntry
import com.king_grey.yozora.data.repositories.LibraryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
    /** The AniList "Watching" list, reordered and moved on by what has been played on this phone since. */
    val continueWatching: List<ContinueEntry> = emptyList(),
    /** Episodes with a reminder set. */
    val reminders: Set<Long> = emptySet(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    home: HomeRepository,
    accounts: AccountRepository,
    schedule: ScheduleRepository,
    library: LibraryRepository,
    private val history: WatchHistory,
    private val notifications: NotificationRepository,
    private val scheduler: NotificationScheduler,
    private val clock: Clock,
    @ApplicationContext private val context: Context,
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

    private val entries: Flow<List<LibraryEntry>> = pulls.fetch { refresh -> library.entries(refresh) }
        .map { fetch -> fetch.value.orEmpty() }

    private val watching: Flow<Triple<List<LibraryEntry>, List<WatchedEpisode>, Map<Long, Long>>> =
        combine(entries, history.items, history.hidden) { list, watched, hidden -> Triple(list, watched, hidden) }

    private val pendingReminders = mutableSetOf<Long>()

    private val page: Flow<HomeUiState> = combine(feed, airingToday, now, accounts.account, watching) { feed, airing, now, account, (list, watched, hidden) ->
        HomeUiState(
            feed = feed.value,
            failed = feed.failed,
            avatar = account?.avatar,
            airingToday = airing,
            now = now,
            refreshing = feed.refreshing,
            continueWatching = continueWatching(list, watched, feed.value?.continueWatching.orEmpty(), hidden),
        )
    }

    val state: StateFlow<HomeUiState> = combine(page, notifications.reminders) { page, reminders ->
        page.copy(reminders = reminders.keys)
    }.stateIn(viewModelScope, SharingStarted.Lazily, HomeUiState())

    /** Whichever was touched last comes first, whether that was on AniList or here. */
    private fun continueWatching(
        list: List<LibraryEntry>,
        watched: List<WatchedEpisode>,
        saved: List<ContinueEntry>,
        hidden: Map<Long, Long>,
    ): List<ContinueEntry> {
        val byId = list.associateBy { it.id }
        val stills = saved.associateBy { it.id }
        val found = linkedMapOf<Long, Pair<Long, ContinueEntry>>()
        list.filter { it.status == WatchStatus.Watching || it.status == WatchStatus.Rewatching }.forEach { entry ->
            val next = entry.toContinueEntry()
            val still = stills[entry.id]?.takeIf { it.episode == next.episode }?.still
            found[entry.id] = entry.updatedAt.toEpochMilli() to next.copy(still = still ?: stills[entry.id]?.still)
        }
        // Signed out, or before the list has arrived, the saved shelf stands in.
        if (list.isEmpty()) saved.forEach { found[it.id] = 0L to it }
        for (local in watched) {
            val id = local.titleId ?: continue
            val entry = byId[id]
            val old = found[id]
            if (old != null && old.first > local.at) continue
            val fraction = PlaybackPositions.fraction(context, local.key)
            val finished = fraction > CurrentSettings.value.watchedAt.fraction
            val episode = if (finished) local.number + 1 else local.number
            val total = entry?.episodes
            if (total != null && episode > total) {
                found.remove(id)
                continue
            }
            val cover = entry?.cover ?: old?.second?.cover ?: local.cover ?: continue
            found[id] = local.at to ContinueEntry(
                id = id,
                title = entry?.title ?: local.showTitle,
                cover = cover,
                episode = episode,
                episodeMinutes = entry?.episodeMinutes,
                progress = if (finished) old?.second?.progress ?: 0f else fraction,
                still = if (finished) stills[id]?.still else local.thumbnail?.takeIf(String::isNotBlank) ?: stills[id]?.still,
                resuming = !finished && fraction > 0f,
            )
        }
        // Taken off by hand, and not watched since.
        hidden.forEach { (id, at) -> if (found[id]?.let { it.first <= at } == true) found.remove(id) }
        return found.values.sortedByDescending { it.first }.map { it.second }.take(ContinueLimit)
    }

    fun removeFromContinue(titleId: Long) = history.hide(titleId)

    fun toggleReminder(episode: AiringEpisode) {
        if (!pendingReminders.add(episode.id)) return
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
                pendingReminders.remove(episode.id)
            }
        }
    }

    /** Pull to refresh: asks AniList again, ignoring the saved feed. */
    fun refresh() {
        pulls.request()
    }

    private companion object {
        const val AiringLimit = 12
        const val ContinueLimit = 12
    }
}
