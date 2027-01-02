package com.king_grey.yozora.ui.library

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.media3.exoplayer.offline.Download
import com.king_grey.yozora.data.WatchedEpisode
import com.king_grey.yozora.ui.components.ConfirmDialog
import com.king_grey.yozora.ui.library.components.LibraryAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.downloads.DownloadActions
import com.king_grey.yozora.ui.downloads.DownloadList
import com.king_grey.yozora.data.models.LibraryEntry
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
internal const val PageHistory = 1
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
    onPauseDownload: (String, Boolean) -> Unit = { _, _ -> },
    onRetryDownload: (AnimeDownloadRecord) -> Unit = {},
    onDownloadSettings: () -> Unit = {},
    onUndoRemoveDownload: (String) -> Unit = {},
    onRemoveAllDownloads: () -> Unit = {},
    onResume: (WatchedEpisode, () -> Unit) -> Unit = { _, done -> done() },
    /** A tab to jump to, for a link from elsewhere; null leaves the one the user was on. */
    openPage: Int? = null,
    onPageOpened: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    LibraryContent(
        state = state,
        onSelectStatus = viewModel::selectStatus,
        onSearch = viewModel::search,
        currentQuery = viewModel::currentQuery,
        onOpenTitle = onOpenTitle,
        onAddAnime = onAddAnime,
        onSignIn = onSignIn,
        onRefresh = viewModel::refresh,
        downloads = downloads,
        onPlayDownload = onPlayDownload,
        onRemoveDownload = onRemoveDownload,
        onPauseDownload = onPauseDownload,
        onRetryDownload = onRetryDownload,
        onDownloadSettings = onDownloadSettings,
        onUndoRemoveDownload = onUndoRemoveDownload,
        onRemoveAllDownloads = onRemoveAllDownloads,
        history = history,
        onResume = onResume,
        onRemoveHistory = viewModel::removeHistory,
        onRestoreHistory = viewModel::restoreHistory,
        onClearHistory = viewModel::clearHistory,
        openPage = openPage,
        onPageOpened = onPageOpened,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun LibraryContent(
    state: LibraryUiState,
    onSelectStatus: (WatchStatus) -> Unit,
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
    onPauseDownload: (String, Boolean) -> Unit = { _, _ -> },
    onRetryDownload: (AnimeDownloadRecord) -> Unit = {},
    onDownloadSettings: () -> Unit = {},
    onUndoRemoveDownload: (String) -> Unit = {},
    onRemoveAllDownloads: () -> Unit = {},
    history: List<WatchedEpisode> = emptyList(),
    onResume: (WatchedEpisode, () -> Unit) -> Unit = { _, done -> done() },
    onRemoveHistory: (WatchedEpisode) -> Unit = {},
    openPage: Int? = null,
    onPageOpened: () -> Unit = {},
    onRestoreHistory: (WatchedEpisode) -> Unit = {},
    onClearHistory: () -> Unit = {},
) {
    val c = Yozora.colors
    val pagerState = rememberPagerState(pageCount = { PageCount })
    LaunchedEffect(openPage) {
        if (openPage != null) {
            pagerState.scrollToPage(openPage)
            onPageOpened()
        }
    }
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
    val focus = LocalFocusManager.current
    // A tap on nothing in particular puts the keyboard away, and the empty field with it.
    val dismissSearch by rememberUpdatedState {
        if (searching) {
            focus.clearFocus()
            if (state.query.isBlank()) closeSearch()
        }
    }

    // The search looks through whichever tab is showing.
    val query = state.query.trim()
    val shownDownloads = if (query.isEmpty()) downloads else downloads.filter { it.metadata.showTitle.contains(query, ignoreCase = true) }
    val shownHistory = if (query.isEmpty()) history else history.filter { it.showTitle.contains(query, ignoreCase = true) }

    // Each list keeps its own place, so looking at one does not move another.
    val grids = WatchStatus.entries.associateWith { key(it) { rememberLazyGridState() } }

    val snackbar = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.action_undo)
    val removedDownload = stringResource(R.string.download_removed)
    val removedHistory = stringResource(R.string.history_removed)
    fun offerUndo(message: String, undo: () -> Unit) {
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val result = snackbar.showSnackbar(message, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmRemoveAll by rememberSaveable { mutableStateOf(false) }
    val active = downloads.filter { !it.completed }
    val running = active.filter { it.state != Download.STATE_STOPPED && it.state != Download.STATE_FAILED }
    val paused = active.filter { it.state == Download.STATE_STOPPED }
    val actions = when (pagerState.currentPage) {
        PageLists -> if (state.signedIn) listOf(LibraryAction(stringResource(R.string.library_sync), R.drawable.ic_retry, onRefresh)) else emptyList()
        PageHistory -> if (history.isEmpty()) {
            emptyList()
        } else {
            listOf(LibraryAction(stringResource(R.string.history_clear), R.drawable.ic_trash) { confirmClear = true })
        }
        else -> buildList {
            if (running.isNotEmpty()) {
                add(LibraryAction(stringResource(R.string.download_pause_all), R.drawable.ic_pause) { running.forEach { onPauseDownload(it.id, true) } })
            } else if (paused.isNotEmpty()) {
                add(LibraryAction(stringResource(R.string.download_resume_all), R.drawable.ic_play) { paused.forEach { onPauseDownload(it.id, false) } })
            }
            add(LibraryAction(stringResource(R.string.download_settings), R.drawable.ic_settings, onDownloadSettings))
            if (downloads.isNotEmpty()) {
                add(LibraryAction(stringResource(R.string.downloads_remove_all), R.drawable.ic_trash) { confirmRemoveAll = true })
            }
        }
    }

    Box(
        modifier.fillMaxSize().background(c.bg).statusBarsPadding().pointerInput(Unit) { detectTapGestures { dismissSearch() } },
        contentAlignment = Alignment.TopCenter,
    ) {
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
                            fieldModifier = searchBounds,
                        )
                    } else {
                        LibraryTopBar(
                            actions = actions,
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
                    onSelect = {
                        dismissSearch()
                        scope.launch { pagerState.animateScrollToPage(it) }
                    },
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
                                    grid = grids.getValue(state.status),
                                    intro = intro,
                                    onSelectStatus = onSelectStatus,
                                    onOpenTitle = onOpenTitle,
                                    onSignIn = onSignIn,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                    }
                    PageHistory -> if (shownHistory.isEmpty()) {
                        EmptyState(
                            title = stringResource(R.string.library_nothing_title),
                            body = stringResource(R.string.library_history_empty),
                            modifier = Modifier.padding(top = 80.dp),
                        )
                    } else {
                        HistoryPage(shownHistory, onResume) { entry ->
                            onRemoveHistory(entry)
                            offerUndo(removedHistory) { onRestoreHistory(entry) }
                        }
                    }
                    else -> DownloadsPage(
                        shownDownloads,
                        DownloadActions(
                            onPlayDownload,
                            { id ->
                                onRemoveDownload(id)
                                offerUndo(removedDownload) { onUndoRemoveDownload(id) }
                            },
                            onPauseDownload,
                            onRetryDownload,
                        ),
                    )
                }
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))

        // Only a completely empty library gets the button; an empty list just says so.
        if (state.signedIn && state.loaded && !state.failed && state.total == 0 && pagerState.currentPage == PageLists) {
            AddAnimeFab(
                onClick = onAddAnime,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.history_clear_title),
            confirm = stringResource(R.string.history_clear),
            onConfirm = onClearHistory,
            onDismiss = { confirmClear = false },
        )
    }
    if (confirmRemoveAll) {
        ConfirmDialog(
            title = stringResource(R.string.downloads_confirm_title),
            confirm = stringResource(R.string.downloads_confirm),
            onConfirm = onRemoveAllDownloads,
            onDismiss = { confirmRemoveAll = false },
        )
    }
}

@Composable
private fun DownloadsPage(downloads: List<AnimeDownloadRecord>, actions: DownloadActions) {
    if (downloads.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.library_nothing_title),
            body = stringResource(R.string.library_downloads_empty),
            modifier = Modifier.padding(top = 80.dp),
        )
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        DownloadList(downloads, actions)
    }
}

@Composable
private fun ListsPage(
    state: LibraryUiState,
    grid: LazyGridState,
    intro: Boolean,
    onSelectStatus: (WatchStatus) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyVerticalGrid(
        state = grid,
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
                        titleLines = 2,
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
    YozoraTheme { LibraryContent(LibraryUiState(loaded = true), {}, {}, {}, {}, {}, {}) }
}
