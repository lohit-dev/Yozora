package com.king_grey.yozora.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.platform.LocalFocusManager
import com.king_grey.yozora.ui.components.clearFocusOnScroll
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.LocalSharedTransitionScope
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.PagerTabs
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.pagerBackGesture
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.YozoraPullToRefresh
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.library.components.AddAnimeFab
import com.king_grey.yozora.ui.library.components.LibrarySkeleton
import com.king_grey.yozora.ui.library.components.LibrarySearchBar
import com.king_grey.yozora.ui.library.components.LibraryTopBar
import com.king_grey.yozora.ui.library.components.StatusChips
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme
import kotlin.time.Duration.Companion.milliseconds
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
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    downloads: List<AnimeDownloadRecord> = emptyList(),
    onPlayDownload: (AnimeDownloadRecord) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryContent(
        state = state,
        onSelectStatus = viewModel::selectStatus,
        onSelectSort = viewModel::selectSort,
        onSearch = viewModel::search,
        currentQuery = viewModel::currentQuery,
        onOpenTitle = onOpenTitle,
        onAddAnime = onAddAnime,
        onSignIn = onSignIn,
        onRefresh = viewModel::refresh,
        downloads = downloads,
        onPlayDownload = onPlayDownload,
        onRemoveDownload = onRemoveDownload,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun LibraryContent(
    state: LibraryUiState,
    onSelectStatus: (WatchStatus) -> Unit,
    onSelectSort: (LibrarySort) -> Unit,
    onSearch: (String) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onAddAnime: () -> Unit,
    onSignIn: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    currentQuery: () -> String = { state.query },
    downloads: List<AnimeDownloadRecord> = emptyList(),
    onPlayDownload: (AnimeDownloadRecord) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {},
) {
    val c = Yozora.colors
    val pagerState = rememberPagerState(pageCount = { PageCount })
    val scope = rememberCoroutineScope()
    // True for the first moments only: the staggered reveal plays then, and never again as rows scroll in.
    // Saved with the screen, like its scroll position: coming back to the tab must not play the entrance again.
    var intro by rememberSaveable { mutableStateOf(true) }
    // The reveal starts when the posters can first appear, not when the screen opens, so slow data still staggers in.
    LaunchedEffect(state.loaded) {
        if (state.loaded) {
            delay(IntroMillis.milliseconds)
            intro = false
        }
    }
    val tabLabels = listOf(
        stringResource(R.string.library_tab_lists),
        stringResource(R.string.library_tab_history),
        stringResource(R.string.library_tab_downloads),
    )

    // The title bar leaves as the list scrolls up and comes back on the first scroll down; the tabs stay put.
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Search looks through the user's own lists, right here: the bar takes the title bar's place, and closing it clears the filter.
    var searching by rememberSaveable { mutableStateOf(false) }
    val closeSearch = {
        searching = false
        onSearch("")
    }
    BackHandler(enabled = searching, onBack = closeSearch)

    Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.contentWidth(max = 900.dp).fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection).clearFocusOnScroll(LocalFocusManager.current)) {
            Enter(delayMs = 0, enabled = intro, modifier = Modifier) {
                // The search action shares its bounds with the field, so it grows into place instead of being replaced.
                AnimatedContent(
                    targetState = searching,
                    transitionSpec = {
                        (fadeIn(tween(Motion.Medium, delayMillis = 40, easing = Motion.Standard)) + slideInVertically(tween(Motion.Medium, easing = Motion.Standard)) { it / 10 }) togetherWith
                            fadeOut(tween(Motion.Short, easing = Motion.Accelerate))
                    },
                    label = "librarySearch",
                ) { open ->
                    val searchBounds = LocalSharedTransitionScope.current?.let { sharedScope ->
                        with(sharedScope) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "library-search-field"),
                                animatedVisibilityScope = this@AnimatedContent,
                                boundsTransform = { _, _ -> tween(Motion.Medium, easing = Motion.Standard) },
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                            )
                        }
                    } ?: Modifier
                    if (open) {
                        LibrarySearchBar(
                            query = state.query,
                            latest = currentQuery,
                            onQueryChange = onSearch,
                            onClose = closeSearch,
                            fieldModifier = searchBounds,
                        )
                    } else {
                        LibraryTopBar(
                            sort = state.sort,
                            onSortChange = onSelectSort,
                            onSearch = { searching = true },
                            searchModifier = searchBounds,
                            scrollBehavior = scrollBehavior,
                        )
                    }
                }
            }
            Enter(delayMs = 60, enabled = intro, modifier = Modifier.padding(start = Space.Page, end = Space.Page, top = 14.dp)) {
                PagerTabs(
                    labels = tabLabels,
                    position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                )
            }

            HorizontalPager(
                state = pagerState,
                key = { it },
                modifier = Modifier.weight(1f).pagerBackGesture(pagerState, homePage = PageLists),
            ) { page ->
                when (page) {
                    PageLists -> Crossfade(
                        targetState = state.loaded,
                        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
                        label = "libraryLoaded",
                    ) { loaded ->
                        if (!loaded) {
                            LibrarySkeleton()
                        } else {
                            YozoraPullToRefresh(refreshing = state.refreshing, onRefresh = onRefresh) {
                                ListsPage(
                                    state = state,
                                    intro = intro,
                                    onSelectStatus = onSelectStatus,
                                    onOpenTitle = onOpenTitle,
                                    onSignIn = onSignIn,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                    }
                    PageHistory -> EmptyState(
                        title = stringResource(R.string.library_nothing_title),
                        body = stringResource(R.string.library_history_empty),
                        modifier = Modifier.padding(top = 80.dp),
                    )
                    else -> DownloadsPage(downloads, onPlayDownload, onRemoveDownload)
                }
            }
        }

        // Only a completely empty library gets the button; an empty list just says so.
        if (state.signedIn && state.loaded && !state.failed && state.total == 0 && pagerState.currentPage == PageLists) {
            AddAnimeFab(
                onClick = onAddAnime,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }
}

@Composable
private fun DownloadsPage(
    downloads: List<AnimeDownloadRecord>,
    onPlay: (AnimeDownloadRecord) -> Unit,
    onRemove: (String) -> Unit,
) {
    if (downloads.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.library_nothing_title),
            body = stringResource(R.string.library_downloads_empty),
            modifier = Modifier.padding(top = 80.dp),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(downloads, key = AnimeDownloadRecord::id) { item ->
            val status = when (item.state) {
                Download.STATE_COMPLETED -> stringResource(R.string.downloads_done)
                Download.STATE_DOWNLOADING -> stringResource(R.string.downloads_progress, item.percent.toInt().coerceIn(0, 100))
                Download.STATE_QUEUED, Download.STATE_RESTARTING -> stringResource(R.string.downloads_queued)
                Download.STATE_FAILED -> item.error ?: stringResource(R.string.downloads_failed)
                else -> stringResource(R.string.downloads_paused)
            }
            Surface(
                onClick = { if (item.completed) onPlay(item) },
                enabled = item.completed,
                color = com.king_grey.yozora.ui.theme.Yozora.colors.surface,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${item.metadata.showTitle} · ${item.metadata.episodeTitle}", color = com.king_grey.yozora.ui.theme.Yozora.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${item.metadata.sourceName} · ${item.metadata.video.quality} · $status", style = MaterialTheme.typography.bodySmall, color = com.king_grey.yozora.ui.theme.Yozora.colors.text2)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (item.completed) TextButton(onClick = { onPlay(item) }) { Text(stringResource(R.string.downloads_play)) }
                    TextButton(onClick = { onRemove(item.id) }) { Text(stringResource(R.string.downloads_remove), color = com.king_grey.yozora.ui.theme.Yozora.colors.err) }
                }
            }
        }
    }
}

@Composable
private fun ListsPage(
    state: LibraryUiState,
    intro: Boolean,
    onSelectStatus: (WatchStatus) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyVerticalGrid(
        columns = MinColumns(minCellWidth = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 14.dp, bottom = Space.ScreenBottom),
        horizontalArrangement = Arrangement.spacedBy(Space.Gap),
        verticalArrangement = Arrangement.Top,
    ) {
        if (!state.signedIn && state.loaded) {
            fullWidth("signIn") {
                Column(Modifier.padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    EmptyState(
                        title = stringResource(R.string.library_signin_title),
                        body = stringResource(R.string.library_signin_body),
                    )
                    PillButton(
                        label = stringResource(R.string.onboarding_continue),
                        onClick = onSignIn,
                        filled = true,
                        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 320.dp),
                        leadingIcon = R.drawable.ic_profile,
                    )
                }
            }
            return@LazyVerticalGrid
        }

        // A search reaches every list, so the list chips would be a second, conflicting filter.
        if (state.query.isBlank()) {
            fullWidth("chips") {
                StatusChips(state.status, state.counts, onSelectStatus, Modifier.padding(bottom = 18.dp))
            }
        }

        if (state.failed) {
            fullWidth("failed") {
                EmptyState(
                    title = stringResource(R.string.library_error_title),
                    body = stringResource(R.string.library_error_body),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = onRetry,
                    modifier = Modifier.padding(top = 60.dp),
                )
            }
        } else if (state.loaded && state.entries.isEmpty()) {
            fullWidth("empty") {
                EmptyState(
                    title = stringResource(R.string.library_nothing_title),
                    body = stringResource(R.string.library_nothing_body),
                    modifier = Modifier.padding(top = 60.dp),
                )
            }
        } else {
            itemsIndexed(state.entries, key = { _, entry -> entry.id }, contentType = { _, _ -> "libraryEntry" }) { index, entry ->
                Enter(
                    delayMs = Motion.stagger(index),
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
    val locale = LocalLocale.current.platformLocale
    return if (score != null) stringResource(R.string.poster_meta, state, String.format(locale, "%.1f", score)) else state
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun LibraryEmptyPreview() {
    YozoraTheme { LibraryContent(LibraryUiState(loaded = true), {}, {}, {}, {}, {}, {}, {}) }
}
