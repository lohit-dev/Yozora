package com.king_grey.yozora.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.StudioHit
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.repositories.CatalogRepository
import com.king_grey.yozora.data.repositories.SettingsRepository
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    /** How many shows match; 0 until the first page is in. */
    val total: Int = 0,
    /** What is offered while nothing is typed. */
    val recent: List<String> = emptyList(),
    val trending: List<HomeTitle> = emptyList(),
    val trendingLoading: Boolean = true,
    val genreCovers: Map<String, String> = emptyMap(),
    /** This season's most popular shows. */
    val airing: List<HomeTitle> = emptyList(),
    val popular: List<HomeTitle> = emptyList(),
    val filters: SearchFilters = SearchFilters(),
    /** The Studios chip is on: the field looks for studios, and [studios] is what it found. */
    val studioMode: Boolean = false,
    val studios: List<StudioHit> = emptyList(),
)

/** The genres with a tile on the idle screen. */
val SearchGenres = listOf("Action", "Romance", "Mystery", "Sci-Fi", "Fantasy", "Comedy")

private data class Browse(
    val trending: List<HomeTitle> = emptyList(),
    val covers: Map<String, String> = emptyMap(),
    val airing: List<HomeTitle> = emptyList(),
    val popular: List<HomeTitle> = emptyList(),
    val trendingLoading: Boolean = true,
)

/**
 * Searches AniList as the user types, without a request for every letter: a search starts once typing has paused for
 * [DebounceMillis], an unchanged text starts nothing, and a newer text cancels the one still being fetched (flatMapLatest),
 * so an old answer can never replace a newer one. Results come page by page like See all.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val typed = MutableStateFlow("")
    private val filters = MutableStateFlow(SearchFilters())
    private val studioMode = MutableStateFlow(false)
    private val browse = MutableStateFlow(Browse())
    private val asks = Channel<Unit>(Channel.CONFLATED)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val settled: Flow<SearchUiState> = combine(
        typed.debounce { text -> if (text.isBlank()) 0L else DebounceMillis }.map { it.trim() }.distinctUntilChanged(),
        filters,
        studioMode,
        // Turning 18+ on or off searches again.
        settings.settings.map { it.isOn(Toggle.Adult) }.distinctUntilChanged(),
    ) { text, filters, studios, adult -> Triple(text, filters, studios) to adult }
        .distinctUntilChanged()
        .flatMapLatest { (search, _) ->
            val (text, filters, studios) = search
            when {
                studios -> studioResults(text)
                text.isEmpty() && !filters.active -> flowOf(SearchUiState())
                else -> pages(text, filters)
            }
        }

    val state: StateFlow<SearchUiState> = combine(typed, settled, settings.recentSearches, browse, filters) { typed, settled, recent, browse, filters ->
        settled.copy(
            query = typed,
            filters = filters,
            recent = recent,
            trending = browse.trending,
            trendingLoading = browse.trendingLoading,
            genreCovers = browse.covers,
            airing = browse.airing,
            popular = browse.popular,
        )
        // Lazily, not WhileSubscribed: stopping while a title is open would reload from page 1 and lose the place.
    }.stateIn(viewModelScope, SharingStarted.Lazily, SearchUiState())

    init {
        // The idle screen's extras are a bonus: when they cannot be fetched it is just the field and the recent searches.
        // This view model lives as long as the tab's entry does, so these run once however often the tab is opened.
        viewModelScope.launch {
            val trending = shelf(CatalogSource.Trending).take(TrendingRows)
            browse.update { it.copy(trending = trending, trendingLoading = false) }
        }
        viewModelScope.launch {
            val airing = shelf(CatalogSource.CurrentSeason)
            browse.update { it.copy(airing = airing) }
        }
        viewModelScope.launch {
            val popular = shelf(CatalogSource.Popular)
            browse.update { it.copy(popular = popular) }
        }
        viewModelScope.launch {
            val covers = try {
                catalog.genreCovers(SearchGenres)
            } catch (_: IOException) {
                emptyMap()
            }
            browse.update { it.copy(covers = covers) }
        }
    }

    private suspend fun shelf(source: CatalogSource): List<HomeTitle> = try {
        // The start page stays clean: nothing there was asked for.
        catalog.page(source, null, 1, familyOnly = true).items
    } catch (_: IOException) {
        emptyList()
    }

    /** The user asked for these results (keyboard Search) or opened one: it is kept in the recent searches. */
    fun commit() {
        val text = typed.value
        viewModelScope.launch { settings.addRecentSearch(text) }
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearRecentSearches() }
    }

    fun onQueryChange(text: String) {
        typed.value = text
    }

    /** What is in the field right now. Unlike [state] it never lags, so the field can check itself against it. */
    fun currentQuery(): String = typed.value

    fun setFilters(next: SearchFilters) {
        filters.value = next
    }

    fun setStudioMode(on: Boolean) {
        studioMode.value = on
    }

    private fun studioResults(text: String): Flow<SearchUiState> = flow {
        if (text.isEmpty()) {
            emit(SearchUiState(idle = false, studioMode = true))
            return@flow
        }
        emit(SearchUiState(idle = false, studioMode = true, loading = true))
        emit(
            try {
                SearchUiState(idle = false, studioMode = true, studios = catalog.searchStudios(text))
            } catch (_: IOException) {
                SearchUiState(idle = false, studioMode = true, failed = true)
            },
        )
    }

    /** How many shows [candidate] filters would find for what is typed now, for the sheet's button; null when it cannot be told. */
    suspend fun count(candidate: SearchFilters): Int? = try {
        catalog.search(typed.value.trim(), candidate, 1).total
    } catch (_: IOException) {
        null
    }

    /** The list is near its end, or the user tapped Try again. */
    fun loadMore() {
        asks.trySend(Unit)
    }

    private fun pages(text: String, filters: SearchFilters): Flow<SearchUiState> = flow {
        asks.tryReceive() // an ask left over from the previous search means nothing for this one
        var items = emptyList<HomeTitle>()
        var next = 1
        var state = SearchUiState(idle = false, loading = true)
        emit(state)
        while (true) {
            state = try {
                val page = catalog.search(text, filters, next)
                next++
                val seen = items.mapTo(HashSet()) { it.id }
                items = items + page.items.filter { it.id !in seen }
                state.copy(items = items, total = page.total, hasNext = page.hasNext, loading = false, loadingMore = false, failed = false, moreFailed = false)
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
        const val TrendingRows = 3
    }
}
