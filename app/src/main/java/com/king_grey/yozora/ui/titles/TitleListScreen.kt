package com.king_grey.yozora.ui.titles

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

data class TitleListState(val items: List<HomeTitle> = emptyList(), val loading: Boolean = true, val failed: Boolean = false)

/** One shelf, whole. It asks for the same show or character the shelf came from, so the grid is the shelf with nothing cut. */
@HiltViewModel
class TitleListViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val details: DetailsRepository,
) : ViewModel() {
    val kind: TitleList = TitleList.parse(savedState.get<String>("kind"))
    private val id: Long = savedState.get<Long>("id") ?: 0L

    private val _state = MutableStateFlow(TitleListState())
    val state: StateFlow<TitleListState> = _state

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
                TitleListState(items, loading = false)
            } catch (_: IOException) {
                TitleListState(loading = false, failed = true)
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
                if (state.items.isNotEmpty()) {
                    Text(pluralStringResource(R.plurals.title_list_count, state.items.size, state.items.size), style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
            }
        }
        Crossfade(targetState = state, modifier = Modifier.weight(1f), animationSpec = tween(Motion.Medium, easing = Motion.Standard), label = "titleList") { shown ->
            when {
                shown.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = c.text2, strokeWidth = 2.dp)
                }
                shown.failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                    items(shown.items, key = { it.id }, contentType = { "title" }) { item ->
                        PosterCard(cover = item.cover, title = item.title, meta = item.meta, onClick = { onOpenTitle(item.id) })
                    }
                }
            }
        }
    }
}
