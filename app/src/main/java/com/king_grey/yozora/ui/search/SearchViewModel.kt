package com.king_grey.yozora.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.repositories.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * What the Search tab draws. [query] is exactly what is in the field (it must not lag behind typing); the rest is about
 * the search that has settled. Idle means nothing is being searched for, so the screen offers genres to browse instead.
 */
data class SearchUiState(
    val query: String = "",
    val idle: Boolean = true,
    val items: List<HomeTitle> = emptyList(),
    val hasNext: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val failed: Boolean = false,
    val moreFailed: Boolean = false,
)

/**
 * Searches AniList as the user types, without a request for every letter: a search starts once typing has paused for
 * [DebounceMillis], an unchanged text starts nothing, and a newer text cancels the one still being fetched (flatMapLatest),
 * so an old answer can never replace a newer one. Results come page by page like See all.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val catalog: CatalogRepository,
) : ViewModel() {

    private val typed = MutableStateFlow("")
    private val asks = Channel<Unit>(Channel.CONFLATED)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val settled: Flow<SearchUiState> = typed
        .debounce { text -> if (text.isBlank()) 0L else DebounceMillis }
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { text -> if (text.isEmpty()) flowOf(SearchUiState()) else pages(text) }

    val state: StateFlow<SearchUiState> = combine(typed, settled) { typed, settled -> settled.copy(query = typed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChange(text: String) {
        typed.value = text
    }

    /** The list is near its end, or the user tapped Try again. */
    fun loadMore() {
        asks.trySend(Unit)
    }

    private fun pages(text: String): Flow<SearchUiState> = flow {
        asks.tryReceive() // an ask left over from the previous search means nothing for this one
        var items = emptyList<HomeTitle>()
        var next = 1
        var state = SearchUiState(idle = false, loading = true)
        emit(state)
        while (true) {
            state = try {
                val page = catalog.search(text, next)
                next++
                val seen = items.mapTo(HashSet()) { it.id }
                items = items + page.items.filter { it.id !in seen }
                state.copy(items = items, hasNext = page.hasNext, loading = false, loadingMore = false, failed = false, moreFailed = false)
            } catch (_: IOException) {
                if (items.isEmpty()) state.copy(loading = false, failed = true) else state.copy(loadingMore = false, moreFailed = true)
            }
            emit(state)
            asks.tryReceive()
            do {
                asks.receive()
            } while (!(state.hasNext || state.failed || state.moreFailed))
            state = state.copy(loading = items.isEmpty(), loadingMore = items.isNotEmpty(), failed = false, moreFailed = false)
            emit(state)
        }
    }

    private companion object {
        /** Long enough that typing a word is one search, short enough that results feel like they follow the keys. */
        const val DebounceMillis = 350L
    }
}
