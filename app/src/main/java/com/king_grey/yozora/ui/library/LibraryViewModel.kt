package com.king_grey.yozora.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.models.sortedBy
import com.king_grey.yozora.data.repositories.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** What the Library screen draws. [entries] is already filtered to [status] and ordered by [sort]. */
data class LibraryUiState(
    val status: WatchStatus = WatchStatus.Watching,
    val sort: LibrarySort = LibrarySort.RecentlyUpdated,
    val entries: List<LibraryEntry> = emptyList(),
    val counts: Map<WatchStatus, Int> = emptyMap(),
    val total: Int = 0,
    /** Minutes since the last AniList sync. */
    val syncedMinutesAgo: Int = 2,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: LibraryRepository,
) : ViewModel() {

    private val status = MutableStateFlow(WatchStatus.Watching)
    private val sort = MutableStateFlow(LibrarySort.RecentlyUpdated)

    val state: StateFlow<LibraryUiState> = combine(repository.entries(), status, sort) { all, status, sort ->
        LibraryUiState(
            status = status,
            sort = sort,
            entries = all.filter { it.status == status }.sortedBy(sort),
            counts = all.groupingBy { it.status }.eachCount(),
            total = all.size,
        )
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
