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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.king_grey.yozora.data.models.LibraryFilters
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.library.components.AddAnimeFab
import com.king_grey.yozora.ui.library.components.LibraryFiltersSheet
import com.king_grey.yozora.ui.library.components.LibraryHeader
import com.king_grey.yozora.ui.library.components.SortRow
import com.king_grey.yozora.ui.library.components.StatusChips
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PageLists = 0
private const val PageHistory = 1
private const val PageCount = 3

/** How long the first reveal lasts; rows that scroll in after it just appear. */
private const val IntroMillis = 900L

/**
 * Library tab: Lists, History and Downloads as pages of a swipeable pager under Material 3 tabs.
 * The Lists page is a poster grid with status chips, a sort menu and a filters sheet.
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
        onApplyFilters = viewModel::applyFilters,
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
    onApplyFilters: (LibraryFilters) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onAddAnime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val pagerState = rememberPagerState(pageCount = { PageCount })
    val scope = rememberCoroutineScope()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    // True for the first moments only: the staggered reveal plays then, and never again as rows scroll in.
    var intro by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(IntroMillis)
        intro = false
    }
    val tabLabels = listOf(
        stringResource(R.string.library_tab_lists),
        stringResource(R.string.library_tab_history),
        stringResource(R.string.library_tab_downloads),
    )

    Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.contentWidth(max = 900.dp).fillMaxSize()) {
            Enter(delayMs = 0, enabled = intro, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)) {
                LibraryHeader(state.syncedMinutesAgo)
            }
            Enter(delayMs = 60, enabled = intro, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                PrimaryTabRow(selectedTabIndex = pagerState.currentPage, contentColor = c.text) {
                    tabLabels.forEachIndexed { index, label ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            selectedContentColor = c.text,
                            unselectedContentColor = c.text2,
                            text = { Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1) },
                        )
                    }
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    PageLists -> ListsPage(
                        state = state,
                        intro = intro,
                        onSelectStatus = onSelectStatus,
                        onSelectSort = onSelectSort,
                        onOpenFilters = { showFilters = true },
                        onOpenTitle = onOpenTitle,
                    )
                    else -> EmptyState(
                        title = stringResource(R.string.library_nothing_title),
                        body = stringResource(if (page == PageHistory) R.string.library_history_empty else R.string.library_downloads_empty),
                        modifier = Modifier.padding(top = 80.dp),
                    )
                }
            }
        }

        // Only a completely empty library gets the button; an empty list just says so.
        if (state.total == 0 && pagerState.currentPage == PageLists) {
            AddAnimeFab(
                onClick = onAddAnime,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }

    if (showFilters) {
        LibraryFiltersSheet(
            filters = state.filters,
            candidates = state.inStatus,
            onApply = onApplyFilters,
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun ListsPage(
    state: LibraryUiState,
    intro: Boolean,
    onSelectStatus: (WatchStatus) -> Unit,
    onSelectSort: (LibrarySort) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenTitle: (Long) -> Unit,
) {
    LazyVerticalGrid(
        columns = MinColumns(minCellWidth = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        fullWidth("chips") {
            StatusChips(state.status, state.counts, onSelectStatus)
        }
        fullWidth("sort") {
            SortRow(
                sort = state.sort,
                onSortChange = onSelectSort,
                activeFilters = state.filters.activeCount,
                onFilter = onOpenFilters,
                modifier = Modifier.padding(top = 18.dp, bottom = 14.dp),
            )
        }

        if (state.entries.isEmpty()) {
            fullWidth("empty") {
                val filtered = state.total > 0 && state.filters.isActive
                EmptyState(
                    title = stringResource(if (filtered) R.string.library_no_matches_title else R.string.library_nothing_title),
                    body = stringResource(if (filtered) R.string.library_no_matches_body else R.string.library_nothing_body),
                    modifier = Modifier.padding(top = 60.dp),
                )
            }
        } else {
            itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                Enter(
                    delayMs = 120 + index.coerceAtMost(10) * 45,
                    enabled = intro,
                    // The 20 dp between poster rows lives on the card, so the chips and sort row can set their own gaps.
                    modifier = Modifier.padding(bottom = 20.dp).animateItem(
                        fadeInSpec = tween(Motion.Medium, easing = Motion.Standard),
                        placementSpec = tween(Motion.Medium, easing = Motion.Standard),
                        fadeOutSpec = tween(Motion.Short),
                    ),
                ) {
                    PosterCard(
                        cover = entry.cover,
                        title = entry.title,
                        meta = entry.meta(),
                        badge = entry.badge(),
                        onClick = { onOpenTitle(entry.id) },
                    )
                }
            }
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
    YozoraTheme { LibraryContent(LibraryUiState(), {}, {}, {}, {}, {}) }
}
