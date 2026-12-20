package com.king_grey.yozora.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.models.sortedBy
import com.king_grey.yozora.data.repositories.AccountRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
import com.king_grey.yozora.utils.Fetch
import com.king_grey.yozora.utils.RefreshRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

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
    /** What the user typed in the library search; while it is not blank, [entries] are every list's matches. */
    val query: String = "",
    val total: Int = 0,
    val signedIn: Boolean = false,
    val loaded: Boolean = false,
    val failed: Boolean = false,
    /** True while a pull to refresh is waiting for its answer. */
    val refreshing: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: LibraryRepository,
    accounts: AccountRepository,
) : ViewModel() {

    private val status = MutableStateFlow(WatchStatus.Watching)
    private val sort = MutableStateFlow(LibrarySort.RecentlyUpdated)
    private val query = MutableStateFlow("")

    /** What is filtered by: the typing, after a short pause (cleared at once), so a fast typist filters the lists once. */
    @OptIn(FlowPreview::class)
    private val typed: Flow<String> = query.debounce { if (it.isEmpty()) 0L else 150L }

    private val pulls = RefreshRequests()

    /** The user's titles: loading, loaded, or failed with nothing to show. */
    private val entries: Flow<Fetch<List<LibraryEntry>>> = pulls.fetch { refresh -> repository.entries(refresh) }

    val state: StateFlow<LibraryUiState> = combine(entries, accounts.account, status, sort, typed) { fetch, account, status, sort, query ->
        val all = fetch.value
        when {
            all != null -> LibraryUiState(
                status = status,
                sort = sort,
                entries = (if (query.isBlank()) all.filter { it.status == status } else all.filter { it.title.contains(query.trim(), ignoreCase = true) }).sortedBy(sort),
                query = query,
                counts = all.groupingBy { it.status }.eachCount(),
                total = all.size,
                signedIn = account != null,
                loaded = true,
                refreshing = fetch.refreshing,
            )
            fetch.failed -> LibraryUiState(status = status, sort = sort, signedIn = account != null, loaded = true, failed = true)
            else -> LibraryUiState(status = status, sort = sort, signedIn = account != null)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    /** Pull to refresh: asks AniList again, ignoring the saved lists. */
    fun refresh() {
        pulls.request()
    }

    fun selectStatus(value: WatchStatus) {
        status.value = value
    }

    fun search(value: String) {
        query.value = value
    }

    /** The text as typed right now, which the field checks its own copy against. */
    fun currentQuery(): String = query.value

    fun selectSort(value: LibrarySort) {
        sort.value = value
    }
}
