package com.king_grey.yozora.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.models.sortedBy
import com.king_grey.yozora.data.repositories.AccountRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * What the Library screen draws. [entries] is already filtered to [status] and ordered by [sort].
 * [loaded] is false until the first answer, so no empty or sign-in message flashes first;
 * [failed] means AniList could not be reached.
 */
data class LibraryUiState(
    val status: WatchStatus = WatchStatus.Watching,
    val sort: LibrarySort = LibrarySort.RecentlyUpdated,
    val entries: List<LibraryEntry> = emptyList(),
    val counts: Map<WatchStatus, Int> = emptyMap(),
    val total: Int = 0,
    val signedIn: Boolean = false,
    val loaded: Boolean = false,
    val failed: Boolean = false,
    /** True while a pull to refresh is waiting for its answer. */
    val refreshing: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: LibraryRepository,
    accounts: AccountRepository,
) : ViewModel() {

    private val status = MutableStateFlow(WatchStatus.Watching)
    private val sort = MutableStateFlow(LibrarySort.RecentlyUpdated)

    private val refreshes = MutableStateFlow(0)
    private val refreshing = MutableStateFlow(false)
    @Volatile private var hasEntries = false

    /** The user's titles, or null when AniList cannot be reached and nothing was ever loaded. */
    private val entries: Flow<List<LibraryEntry>?> = refreshes.flatMapLatest { refresh ->
        repository.entries(refresh > 0)
            .map<List<LibraryEntry>, List<LibraryEntry>?> { it }
            .onStart { refreshing.value = refresh > 0 }
            .onEach { if (it != null) hasEntries = true }
            .catch { if (it is IOException) { if (!hasEntries) emit(null) } else throw it }
            .onCompletion { cause -> if (cause == null) refreshing.value = false }
    }

    val state: StateFlow<LibraryUiState> = combine(entries, accounts.account, status, sort, refreshing) { all, account, status, sort, refreshing ->
        if (all == null) {
            LibraryUiState(status = status, sort = sort, signedIn = account != null, loaded = true, failed = true)
        } else {
            LibraryUiState(
                status = status,
                sort = sort,
                entries = all.filter { it.status == status }.sortedBy(sort),
                counts = all.groupingBy { it.status }.eachCount(),
                total = all.size,
                signedIn = account != null,
                loaded = true,
                refreshing = refreshing,
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    /** Pull to refresh: asks AniList again, ignoring the saved lists. */
    fun refresh() {
        refreshes.update { it + 1 }
    }

    fun selectStatus(value: WatchStatus) {
        status.value = value
    }

    fun selectSort(value: LibrarySort) {
        sort.value = value
    }
}
