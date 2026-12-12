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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    val total: Int = 0,
    val signedIn: Boolean = false,
    val loaded: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: LibraryRepository,
    accounts: AccountRepository,
) : ViewModel() {

    private val status = MutableStateFlow(WatchStatus.Watching)
    private val sort = MutableStateFlow(LibrarySort.RecentlyUpdated)

    /** The user's titles, or null when AniList cannot be reached. */
    private val entries: Flow<List<LibraryEntry>?> = repository.entries()
        .map<List<LibraryEntry>, List<LibraryEntry>?> { it }
        .catch { if (it is IOException) emit(null) else throw it }

    val state: StateFlow<LibraryUiState> = combine(entries, accounts.account, status, sort) { all, account, status, sort ->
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
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectStatus(value: WatchStatus) {
        status.value = value
    }

    fun selectSort(value: LibrarySort) {
        sort.value = value
    }
}
