package com.king_grey.yozora.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.repositories.CatalogRepository
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The cover each genre's tile shows. Tiles are usable without them, so a failed lookup only leaves them plain. */
@HiltViewModel
class GenresViewModel @Inject constructor(private val catalog: CatalogRepository) : ViewModel() {
    private val _covers = MutableStateFlow<Map<String, String>>(emptyMap())
    val covers: StateFlow<Map<String, String>> = _covers

    init {
        viewModelScope.launch {
            _covers.value = try {
                catalog.genreCovers(SearchFilters.AllGenres)
            } catch (_: IOException) {
                emptyMap()
            }
        }
    }
}

/** Every genre as a tile, like Search's "Browse by genre" without the cut-off; a tile opens that genre's list. */
@Composable
fun GenresScreen(
    onBack: () -> Unit,
    onOpenGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GenresViewModel = hiltViewModel(),
) {
    val c = Yozora.colors
    val covers by viewModel.covers.collectAsStateWithLifecycle()
    val grid = rememberLazyGridState()
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Row(
            Modifier.contentWidth(max = 900.dp).padding(horizontal = Space.Page, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SurfaceIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack, size = 44.dp, iconSize = 24.dp)
            Text(
                stringResource(R.string.genres_title),
                style = MaterialTheme.typography.headlineSmall,
                color = c.text,
                modifier = Modifier.semantics { heading() },
            )
        }
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.contentWidth(max = 900.dp).weight(1f).fadeTop(grid),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 8.dp, bottom = Space.ScreenBottom),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(SearchFilters.AllGenres, key = { it }, contentType = { "genre" }) { genre ->
                GenreTile(genre, covers[genre], { onOpenGenre(genre) })
            }
        }
    }
}
