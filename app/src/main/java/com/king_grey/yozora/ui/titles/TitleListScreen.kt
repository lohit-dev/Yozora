package com.king_grey.yozora.ui.titles

import com.king_grey.yozora.data.repositories.CatalogRepository
import com.king_grey.yozora.data.models.CatalogSource
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.repositories.DetailsRepository
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Which of a show's, or a character's, shelves a "See all" opens. [key] is how it travels through navigation. */
enum class TitleList(val key: String) {
    /** The sequels, prequels and the like of a show. */
    Related("related"),

    /** What other people who liked a show also liked. */
    Similar("similar"),

    /** The shows a character is in. */
    Appears("appears");

    companion object {
        fun parse(key: String?): TitleList = entries.firstOrNull { it.key == key } ?: Related
    }
}

data class TitleListState(
    val items: List<HomeTitle> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    /** "More like this" goes on; the other shelves are whole. */
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val moreFailed: Boolean = false,
)

/**
 * One shelf, whole. "More like this" then keeps going: further recommendations, and once AniList has no more,
 * popular shows of the same genre.
 */
@HiltViewModel
class TitleListViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val details: DetailsRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    val kind: TitleList = TitleList.parse(savedState.get<String>("kind"))
    private val id: Long = savedState.get<Long>("id") ?: 0L

    private val _state = MutableStateFlow(TitleListState())
    val state: StateFlow<TitleListState> = _state

    private var recommendationPage = 1
    private var genrePage = 1
    private var genre: String? = null
    /** Set once recommendations have run out. */
    private var byGenre = false

    init {
        load()
    }

    fun load() {
        _state.value = TitleListState()
        viewModelScope.launch {
            _state.value = try {
                val items = when (kind) {
                    TitleList.Related -> details.details(id).related
                    TitleList.Similar -> details.details(id).similar
                    TitleList.Appears -> details.character(id).appearsIn
                }
                TitleListState(items, loading = false, hasMore = kind == TitleList.Similar)
            } catch (_: IOException) {
                TitleListState(loading = false, failed = true)
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (!current.hasMore || current.loadingMore) return
        _state.value = current.copy(loadingMore = true, moreFailed = false)
        viewModelScope.launch {
            _state.value = try {
                val seen = current.items.mapTo(hashSetOf(id)) { it.id }
                var fresh = emptyList<HomeTitle>()
                var more = true
                // A page of nothing new is not the end: ask for the next, a few times over.
                var tries = 0
                while (fresh.isEmpty() && more && tries < 5) {
                    tries++
                    val items = if (!byGenre) {
                        val page = details.similar(id, recommendationPage)
                        recommendationPage++
                        genre = page.genres.firstOrNull()
                        if (!page.hasNext) byGenre = true
                        more = page.hasNext || genre != null
                        page.items
                    } else {
                        val name = genre
                        if (name == null) {
                            more = false
                            emptyList()
                        } else {
                            val page = catalog.page(CatalogSource.Genre(name), null, genrePage)
                            genrePage++
                            more = page.hasNext
                            page.items
                        }
                    }
                    fresh = items.filter { seen.add(it.id) }
                }
                current.copy(items = current.items + fresh, hasMore = more, loadingMore = false, moreFailed = false)
            } catch (_: IOException) {
                current.copy(loadingMore = false, moreFailed = true)
            }
        }
    }
}

@Composable
fun TitleListScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TitleListViewModel = hiltViewModel(),
) {
    val c = Yozora.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    val grid = rememberLazyGridState()
    val title = stringResource(
        when (viewModel.kind) {
            TitleList.Related -> R.string.details_related
            TitleList.Similar -> R.string.details_similar
            TitleList.Appears -> R.string.character_appears_in
        },
    )
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Row(
            Modifier.contentWidth(max = 900.dp).padding(horizontal = Space.Page, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SurfaceIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack, size = 44.dp, iconSize = 24.dp)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
                if (state.items.isNotEmpty() && viewModel.kind != TitleList.Similar) {
                    Text(pluralStringResource(R.plurals.title_list_count, state.items.size, state.items.size), style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
            }
        }
        // Asks for the next page a couple of rows before the end.
        val nearEnd by remember {
            derivedStateOf {
                val info = grid.layoutInfo
                (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 9
            }
        }
        LaunchedEffect(nearEnd, state.items.size, state.hasMore) {
            if (nearEnd && state.hasMore && !state.moreFailed && !state.loading) viewModel.loadMore()
        }
        // Faded between states of the page, not on every page of results, which would start the grid again.
        Crossfade(targetState = state.loading to state.failed, modifier = Modifier.weight(1f), animationSpec = tween(Motion.Medium, easing = Motion.Standard), label = "titleList") { (loading, failed) ->
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = c.text2, strokeWidth = 2.dp)
                }
                failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.search_error_title),
                        body = stringResource(R.string.see_all_error_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = viewModel::load,
                    )
                }
                else -> LazyVerticalGrid(
                    state = grid,
                    columns = MinColumns(104.dp),
                    modifier = Modifier.contentWidth(max = 900.dp).fillMaxSize().fadeTop(grid),
                    contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 8.dp, bottom = Space.ScreenBottom),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(state.items, key = { it.id }, contentType = { "title" }) { item ->
                        PosterCard(cover = item.cover, title = item.title, meta = item.meta, onClick = { onOpenTitle(item.id) }, titleLines = 2)
                    }
                    if (state.loadingMore || state.moreFailed) {
                        item(key = "footer", span = { GridItemSpan(maxLineSpan) }, contentType = "footer") {
                            Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                                if (state.moreFailed) {
                                    TextButton(onClick = viewModel::loadMore) {
                                        Text(stringResource(R.string.see_all_more_failed), style = MaterialTheme.typography.labelLarge, color = c.text)
                                    }
                                } else {
                                    CircularProgressIndicator(Modifier.size(24.dp), color = c.text2, strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
