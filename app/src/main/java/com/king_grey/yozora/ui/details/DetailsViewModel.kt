@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.king_grey.yozora.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.AiringState
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.repositories.AccountRepository
import com.king_grey.yozora.data.repositories.DetailsRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
import com.king_grey.yozora.data.repositories.SettingsRepository
import com.king_grey.yozora.navigation.Routes
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What the details screen draws. [entry] is this show on the user's list, null when it is not on it (or nobody is
 * signed in, [signedIn]). [saving] is a change on its way to AniList; [saveFailed] is one that did not get there.
 */
data class DetailsUiState(
    val fetch: Fetch<TitleDetails> = Fetch(),
    val entry: LibraryEntry? = null,
    val signedIn: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    /** The user's setting: tint this page with the poster's colours. */
    val posterColors: Boolean = true,
    /** Followed users who have this show on their list; empty when signed out or when AniList cannot say. */
    val friends: List<Friend> = emptyList(),
)

/** One show's page: the show itself, where it stands on the user's list, and changing that. The id comes from the route. */
@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val details: DetailsRepository,
    accounts: AccountRepository,
    private val library: LibraryRepository,
    private val clock: Clock,
    settings: SettingsRepository,
) : ViewModel() {

    val id: Long = savedState.get<Long>(Routes.TitleArg) ?: 0L
    private val pulls = RefreshRequests()
    private val saving = MutableStateFlow(false)
    private val saveFailed = MutableStateFlow(false)

    private val show: Flow<Fetch<TitleDetails>> = pulls.fetch { refresh -> flow { emit(details.details(id, refresh)) } }

    /** The list is a bonus here: when it cannot be read the page still shows the show, just as if it were not on it. */
    private val onList: Flow<LibraryEntry?> = library.entries()
        .map { list -> list.firstOrNull { it.id == id } }
        .catch { error -> if (error is IOException) emit(null) else throw error }

    /** A bonus like the list: asked once per sign-in, and a failure just leaves the cell out. */
    private val friends: Flow<List<Friend>> = accounts.account
        .map { it?.id }
        .distinctUntilChanged()
        .transformLatest { userId ->
            emit(emptyList())
            if (userId != null) {
                try {
                    // AniList counts the viewer among the people they follow; the user knows their own rating.
                    emit(details.friends(id).filter { it.id != userId })
                } catch (_: IOException) {
                    // Left out; the facts card is complete without it.
                }
            }
        }

    val state: StateFlow<DetailsUiState> = combine(
        combine(show, onList, accounts.account) { fetch, entry, account ->
            Triple(fetch, entry, account)
        },
        combine(saving, saveFailed, settings.settings.map { it.posterColors }) { saving, failed, posterColors ->
            Triple(saving, failed, posterColors)
        },
        friends,
    ) { (fetch, entry, account), (saving, failed, posterColors), friends ->
        DetailsUiState(
            fetch = fetch,
            entry = entry,
            signedIn = account != null,
            saving = saving,
            saveFailed = failed,
            posterColors = posterColors,
            friends = friends,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailsUiState())

    /** Asks AniList again, for the retry button. */
    fun retry() {
        pulls.request()
    }

    /** Puts the show on the list as [status], at [progress] episodes, with [score] (0 to 10) if the user gave one. [onSaved] runs once AniList has it. */
    fun save(details: TitleDetails, status: WatchStatus, progress: Int, score: Double?, onSaved: () -> Unit) {
        change(onSaved) {
            library.save(
                LibraryEntry(
                    id = details.id,
                    title = details.title,
                    cover = details.cover,
                    status = status,
                    airing = when (details.status) {
                        TitleStatus.Releasing, TitleStatus.Hiatus -> AiringState.Airing
                        TitleStatus.NotYetReleased -> AiringState.Upcoming
                        else -> AiringState.Finished
                    },
                    progress = progress,
                    episodes = details.episodes,
                    score = score,
                    updatedAt = clock.instant(),
                    genres = details.genres,
                    episodeMinutes = details.episodeMinutes,
                ),
            )
        }
    }

    fun remove(onRemoved: () -> Unit) {
        change(onRemoved) { library.remove(id) }
    }

    fun dismissError() {
        saveFailed.value = false
    }

    private fun change(onDone: () -> Unit, action: suspend () -> Unit) {
        if (saving.value) return
        viewModelScope.launch {
            saving.value = true
            saveFailed.value = false
            try {
                action()
                onDone()
            } catch (_: IOException) {
                saveFailed.value = true
            } finally {
                saving.value = false
            }
        }
    }
}
