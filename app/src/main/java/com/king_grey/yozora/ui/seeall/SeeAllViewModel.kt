package com.king_grey.yozora.ui.seeall

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.repositories.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/**
 * What a See all page draws.
 * [loading] is the first page (a skeleton), [loadingMore] a later one (a spinner under the list);
 * [failed] is "nothing to show", [moreFailed] "the next page did not come" (the list stays).
 */
data class SeeAllUiState(
    val source: CatalogSource,
    val sort: CatalogSort? = null,
    val items: List<HomeTitle> = emptyList(),
    val total: Int = 0,
    val hasNext: Boolean = false,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val failed: Boolean = false,
    val moreFailed: Boolean = false,
)

/**
 * One list, loaded page by page. The whole screen is a single flow: it fetches page 1, then waits for [loadMore]
 * (the list scrolled near its end, or a retry) before fetching the next. Changing the order restarts it from page 1.
 */
@HiltViewModel
class SeeAllViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val catalog: CatalogRepository,
) : ViewModel() {

    val source: CatalogSource = CatalogSource.parse(savedState.get<String>("source"))

    private val sort = MutableStateFlow<CatalogSort?>(null)

    /** One pending ask for the next page; asking twice before it is served is the same as asking once. */
    private val asks = Channel<Unit>(Channel.CONFLATED)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<SeeAllUiState> = sort
        .flatMapLatest { pages(it) }
        // Lazily, not WhileSubscribed: stopping while a title is open would reload from page 1 and lose the place.
        .stateIn(viewModelScope, SharingStarted.Lazily, SeeAllUiState(source))

    fun selectSort(value: CatalogSort) {
        if (sort.value != value) sort.value = value
    }

    /** The list is near its end, or the user tapped Try again. */
    fun loadMore() {
        asks.trySend(Unit)
    }

    /** What each order has loaded, so switching chips back and forth neither fetches again nor loses the place. */
    private val kept = mutableMapOf<CatalogSort?, Pair<SeeAllUiState, Int>>()

    private fun pages(sort: CatalogSort?): Flow<SeeAllUiState> = flow {
        asks.tryReceive() // an ask left over from the previous order means nothing for this one
        val old = kept[sort]
        var items = old?.first?.items.orEmpty()
        var next = old?.second ?: 1
        var state = old?.first ?: SeeAllUiState(source, sort)
        emit(state)
        var waiting = old != null
        while (true) {
            if (waiting) {
                do {
                    asks.receive()
                } while (!(state.hasNext || state.failed || state.moreFailed))
                state = state.copy(loading = items.isEmpty(), loadingMore = items.isNotEmpty(), failed = false, moreFailed = false)
                emit(state)
            }
            waiting = true
            state = try {
                val page = catalog.page(source, sort, next)
                next++
                // AniList can repeat a title across pages when the ranking shifts between requests.
                val seen = items.mapTo(HashSet()) { it.id }
                items = items + page.items.filter { it.id !in seen }
                state.copy(items = items, total = page.total, hasNext = page.hasNext, loading = false, loadingMore = false, failed = false, moreFailed = false)
            } catch (_: IOException) {
                if (items.isEmpty()) state.copy(loading = false, failed = true) else state.copy(loadingMore = false, moreFailed = true)
            }
            if (!state.failed && !state.moreFailed) kept[sort] = state to next
            emit(state)
            asks.tryReceive() // asked for while this page was loading: the list has grown since
        }
    }
}
