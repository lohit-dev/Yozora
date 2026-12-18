package com.king_grey.yozora.ui.cast

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.CastEntry
import com.king_grey.yozora.data.repositories.DetailsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Cast screen draws: [loading] is the first page, [loadingMore] a later one; [moreFailed] keeps the list. */
data class CastUiState(
    val title: String = "",
    /** How many characters the show has, as AniList counts them. */
    val total: Int = 0,
    val items: List<CastEntry> = emptyList(),
    val hasNext: Boolean = false,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val failed: Boolean = false,
    val moreFailed: Boolean = false,
)

/** A show's whole cast, page by page: the first page at once, the next when the list is scrolled near its end. */
@HiltViewModel
class CastViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val details: DetailsRepository,
) : ViewModel() {

    private val id: Long = savedState.get<Long>("id") ?: 0L
    private val _state = MutableStateFlow(CastUiState())
    val state: StateFlow<CastUiState> = _state.asStateFlow()

    private var nextPage = 1
    private var job: Job? = null

    init {
        load()
    }

    /** The list is near its end, or the user tapped Try again. */
    fun loadMore() {
        val now = _state.value
        if (job?.isActive == true || !(now.hasNext || now.failed || now.moreFailed)) return
        load()
    }

    private fun load() {
        job = viewModelScope.launch {
            _state.update { it.copy(loading = it.items.isEmpty(), loadingMore = it.items.isNotEmpty(), failed = false, moreFailed = false) }
            try {
                val page = details.cast(id, nextPage)
                nextPage++
                _state.update { now ->
                    // The same character can come on two pages when the order shifts between requests.
                    val seen = now.items.mapTo(HashSet()) { it.character.id }
                    now.copy(
                        title = page.title,
                        total = page.total,
                        items = now.items + page.items.filter { it.character.id !in seen },
                        hasNext = page.hasNext,
                        loading = false,
                        loadingMore = false,
                    )
                }
            } catch (_: IOException) {
                _state.update { if (it.items.isEmpty()) it.copy(loading = false, failed = true) else it.copy(loadingMore = false, moreFailed = true) }
            }
        }
    }
}
