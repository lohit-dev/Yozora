package com.king_grey.yozora.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.king_grey.yozora.ui.sources.AnimePlayerScreen
import com.king_grey.yozora.ui.sources.AnimeSourcesViewModel
import com.king_grey.yozora.ui.sources.CatalogLinkScreen
import com.king_grey.yozora.ui.sources.CatalogInstallScreen
import com.king_grey.yozora.ui.sources.JellyfinSetupScreen
import com.king_grey.yozora.ui.sources.SourceDetailsScreen
import com.king_grey.yozora.ui.sources.SourceShowScreen
import com.king_grey.yozora.ui.sources.SourceVideosScreen
import com.king_grey.yozora.ui.sources.SourcesScreen
import com.king_grey.yozora.ui.sources.sendToExternalDownloader

/** The sources screens, backed by installed anime extensions and configured extension repositories. */
fun NavGraphBuilder.sourcesGraph(
    viewModel: AnimeSourcesViewModel,
    go: (String) -> Unit,
    back: () -> Unit,
) {
    detail(Routes.Sources) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        SourcesScreen(
            sources = state.sources,
            repositories = state.repositories,
            onBack = back,
            onOpenSource = { go(Routes.sourceDetails(it)) },
            onEnabledChange = viewModel::setEnabled,
            onMove = viewModel::move,
            onAddCatalog = { go(Routes.CatalogLink) },
            onAddJellyfin = { go(Routes.JellyfinSetup) },
            onOpenRepository = { go(Routes.catalogInstall(it)) },
        )
    }
    detail(Routes.SourceDetails) { entry ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        val source = state.sources.firstOrNull { it.id == entry.arguments?.getString(Routes.SourceArg) }
            ?: return@detail
        val leave = {
            viewModel.cancelSourceFetch(source.id)
            back()
        }
        BackHandler { leave() }
        SourceDetailsScreen(
            source = source,
            onBack = leave,
            onRefresh = { viewModel.refreshSource(source.id) },
            onEnabledChange = { viewModel.setEnabled(source.id, it) },
            onOpenTitles = { viewModel.search(source.id, source.query) },
            onOpenShow = { showId ->
                viewModel.loadEpisodes(source.id, showId) { go(Routes.sourceShow(source.id, showId)) }
            },
            onRemove = {
                back()
                viewModel.removeSource(source.id)
            },
            searchQuery = source.query,
            searchLoading = source.searching,
            searchError = source.error,
            onSearchQueryChange = { viewModel.updateQuery(source.id, it) },
            onSearch = { viewModel.search(source.id, source.query) },
        )
    }
    composable(
        route = Routes.CatalogLink,
        arguments = listOf(navArgument(Routes.CatalogUrlArg) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }),
        enterTransition = { NavTransitions.DetailEnter },
        popEnterTransition = { NavTransitions.DetailPopEnter },
        popExitTransition = { NavTransitions.DetailPopExit },
    ) { entry ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        var url by rememberSaveable(entry.id) {
            mutableStateOf(entry.arguments?.getString(Routes.CatalogUrlArg).orEmpty())
        }
        LaunchedEffect(entry.id) {
            if (url.isNotBlank() && state.catalogPreviewUrl != url.trim()) {
                viewModel.checkRepository(url)
            }
        }
        val preview = state.catalogPreview.takeIf { state.catalogPreviewUrl == url.trim() }
        val alreadyAdded = state.repositories.any { it.indexUrl == url.trim() }
        CatalogLinkScreen(
            url = url,
            preview = preview,
            busy = state.catalogBusy,
            installingPackage = state.installingPackage,
            error = state.error,
            alreadyAdded = alreadyAdded,
            onUrlChange = {
                url = it
                viewModel.clearCatalogPreview()
            },
            onCheck = { viewModel.checkRepository(url) },
            onInstall = viewModel::install,
            onAdd = { viewModel.addCheckedRepository(back) },
            onBack = back,
        )
    }
    composable(
        route = Routes.CatalogInstall,
        arguments = listOf(navArgument(Routes.CatalogUrlArg) { type = NavType.StringType }),
        enterTransition = { NavTransitions.DetailEnter },
        popEnterTransition = { NavTransitions.DetailPopEnter },
        popExitTransition = { NavTransitions.DetailPopExit },
    ) { entry ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        val url = entry.arguments?.getString(Routes.CatalogUrlArg).orEmpty()
        LaunchedEffect(url) {
            if (url.isNotBlank() && state.catalogPreviewUrl != url) viewModel.checkRepository(url)
        }
        CatalogInstallScreen(
            url = url,
            preview = state.catalogPreview.takeIf { state.catalogPreviewUrl == url },
            loading = state.catalogBusy,
            installingPackage = state.installingPackage,
            error = state.error,
            onRefresh = { viewModel.checkRepository(url) },
            onInstall = viewModel::install,
            onBack = back,
        )
    }
    detail(Routes.JellyfinSetup) {
        JellyfinSetupScreen(onBack = back)
    }
    detail(Routes.SourceShow) { entry ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        val sourceId = entry.arguments?.getString(Routes.SourceArg).orEmpty()
        val showId = entry.arguments?.getString(Routes.ShowArg).orEmpty()
        val leave = {
            viewModel.cancelSourceFetch(sourceId)
            back()
        }
        BackHandler { leave() }
        var selected by rememberSaveable(sourceId, showId) { mutableStateOf(sourceId) }
        val having = state.sources.filter { source ->
            source.enabled && source.shows.any { it.id == showId && it.episodes.isNotEmpty() }
        }
        val current = having.firstOrNull { it.id == selected } ?: having.firstOrNull()
        val show = current?.shows?.firstOrNull { it.id == showId }
        if (current == null || show == null) {
            LaunchedEffect(Unit) { back() }
            return@detail
        }
        SourceShowScreen(
            show = show,
            sources = having,
            selectedSource = current.id,
            loading = state.busy,
            error = state.error,
            onSelectSource = { selected = it },
            onPlay = { source, episode -> viewModel.loadVideos(source, episode) { go(Routes.SourceVideos) } },
            onBack = leave,
        )
    }
    detail(Routes.SourceVideos) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val context = LocalContext.current
        SourceVideosScreen(
            title = state.resolvedTitle ?: "Video sources",
            videos = state.videos,
            loading = state.busy,
            error = state.error,
            onBack = back,
            onDownload = viewModel::downloadVideo,
            onExternalDownload = { video ->
                sendToExternalDownloader(context, state.resolvedTitle ?: "Anime", video)
            },
            onSelect = { video ->
                viewModel.selectVideo(video)
                go(Routes.AnimePlayer)
            },
        )
    }
    detail(Routes.AnimePlayer) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val video = state.selectedVideo
        if (video == null) {
            LaunchedEffect(Unit) { back() }
            return@detail
        }
        // A download plays on its own: no episode list or other qualities to offer.
        val online = state.selectedDownloadId == null
        val show = state.sources.firstOrNull { online && it.id == state.resolvedSourceId }
            ?.shows?.firstOrNull { show -> show.episodes.any { it.url == state.resolvedEpisode } }
        var asked by remember { mutableStateOf(false) }
        AnimePlayerScreen(
            video = video,
            title = state.resolvedTitle ?: "Anime",
            onBack = back,
            showTitle = state.resolvedShowTitle?.takeIf { it != state.resolvedTitle },
            videos = if (online) state.videos else emptyList(),
            onSelectVideo = viewModel::selectVideo,
            episodes = show?.episodes.orEmpty(),
            currentEpisode = if (online) state.resolvedEpisode else state.selectedDownloadId,
            onPlayEpisode = { episode ->
                val sourceId = state.resolvedSourceId ?: return@AnimePlayerScreen
                asked = true
                viewModel.loadVideos(sourceId, episode) {
                    val videos = viewModel.state.value.videos
                    // Stay on the same server and quality where the next episode has it.
                    val pick = videos.firstOrNull { it.serverName == video.serverName && it.quality == video.quality }
                        ?: videos.firstOrNull()
                    pick?.let(viewModel::selectVideo)
                }
            },
            loadingEpisode = asked && state.busy,
            episodeError = state.error.takeIf { asked && !state.busy },
            downloadId = state.selectedDownloadId,
        )
    }
}

/** A screen that opens with the same motion as the other settings pages. */
private fun NavGraphBuilder.detail(route: String, content: @Composable (NavBackStackEntry) -> Unit) {
    composable(
        route = route,
        enterTransition = { NavTransitions.DetailEnter },
        popEnterTransition = { NavTransitions.DetailPopEnter },
        popExitTransition = { NavTransitions.DetailPopExit },
    ) { entry -> content(entry) }
}
