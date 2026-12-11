package com.king_grey.yozora.ui.library

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.UnderlineTabs
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.library.components.AddAnimeFab
import com.king_grey.yozora.ui.library.components.LibraryHeader
import com.king_grey.yozora.ui.library.components.SortRow
import com.king_grey.yozora.ui.library.components.StatusChips
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme
import java.util.Locale

private const val TabLists = 0
private const val TabHistory = 1

/**
 * Library tab: the user's lists as a poster grid. The whole screen is one lazy grid, so the header,
 * chips and posters scroll together; changing the chip or sort animates posters into place.
 */
@Composable
fun LibraryScreen(
    onOpenTitle: (Long) -> Unit,
    onAddAnime: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LibraryContent(
        state = state,
        onSelectStatus = viewModel::selectStatus,
        onSelectSort = viewModel::selectSort,
        onOpenTitle = onOpenTitle,
        onAddAnime = onAddAnime,
        modifier = modifier,
    )
}

@Composable
internal fun LibraryContent(
    state: LibraryUiState,
    onSelectStatus: (WatchStatus) -> Unit,
    onSelectSort: (LibrarySort) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onAddAnime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    var tab by rememberSaveable { mutableIntStateOf(TabLists) }
    val gridState = rememberLazyGridState()
    val tabLabels = listOf(
        stringResource(R.string.library_tab_lists),
        stringResource(R.string.library_tab_history),
        stringResource(R.string.library_tab_downloads),
    )

    Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = MinColumns(minCellWidth = 150.dp),
            state = gridState,
            modifier = Modifier.contentWidth(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            // One item so the gaps match the design exactly: 14 under the title, 14 under the tabs, 18 under the chips, 14 above the grid.
            fullWidth("header") {
                Column {
                    LibraryHeader(state.syncedMinutesAgo)
                    UnderlineTabs(tabLabels, tab, onSelect = { tab = it }, modifier = Modifier.padding(top = 14.dp))
                    if (tab == TabLists) {
                        StatusChips(state.status, state.counts, onSelectStatus, Modifier.padding(top = 14.dp))
                        SortRow(
                            sort = state.sort,
                            onSortChange = onSelectSort,
                            onFilter = { /* The filters sheet comes with its own screen. */ },
                            modifier = Modifier.padding(top = 18.dp, bottom = 14.dp),
                        )
                    }
                }
            }

            if (tab != TabLists) {
                fullWidth("soon") {
                    EmptyState(
                        title = stringResource(R.string.library_nothing_title),
                        body = stringResource(if (tab == TabHistory) R.string.library_history_empty else R.string.library_downloads_empty),
                        modifier = Modifier.padding(top = 80.dp),
                    )
                }
            } else {
                if (state.entries.isEmpty()) {
                    fullWidth("empty") {
                        EmptyState(
                            title = stringResource(R.string.library_nothing_title),
                            body = stringResource(R.string.library_nothing_body),
                            modifier = Modifier.padding(top = 60.dp),
                        )
                    }
                } else {
                    items(state.entries, key = { it.id }) { entry ->
                        PosterCard(
                            cover = entry.cover,
                            title = entry.title,
                            meta = entry.meta(),
                            badge = entry.badge(),
                            onClick = { onOpenTitle(entry.id) },
                            // The 20 dp between poster rows lives on the card, so the header can set its own gaps.
                            modifier = Modifier.padding(bottom = 20.dp).animateItem(
                                fadeInSpec = tween(Motion.Medium, easing = Motion.Standard),
                                placementSpec = tween(Motion.Medium, easing = Motion.Standard),
                                fadeOutSpec = tween(Motion.Short),
                            ),
                        )
                    }
                }
            }
        }

        // Only a completely empty library gets the button; an empty list tab just says so.
        if (state.total == 0 && tab == TabLists) {
            AddAnimeFab(
                onClick = onAddAnime,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }
}

private fun LazyGridScope.fullWidth(
    key: String,
    content: @Composable () -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

/** "E7 / 170", or "E1090" while the total is unknown. */
@Composable
private fun LibraryEntry.badge(): String =
    if (episodes != null) stringResource(R.string.badge_progress, progress, episodes) else stringResource(R.string.badge_progress_open, progress)

/** "Airing · 8.6", or just "Airing" when there is no score. */
@Composable
private fun LibraryEntry.meta(): String {
    val state = stringResource(airing.label())
    return if (score != null) stringResource(R.string.poster_meta, state, String.format(Locale.getDefault(), "%.1f", score)) else state
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun LibraryEmptyPreview() {
    YozoraTheme { LibraryContent(LibraryUiState(), {}, {}, {}, {}) }
}
