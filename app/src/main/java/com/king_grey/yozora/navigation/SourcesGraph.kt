package com.king_grey.yozora.navigation

import com.king_grey.yozora.ui.sources.SourceEpisodeUi
import com.king_grey.yozora.ui.details.PosterTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.king_grey.yozora.ui.sources.SourcesScreen
import com.king_grey.yozora.ui.sources.StreamHost
import com.king_grey.yozora.ui.sources.choiceKey
import com.king_grey.yozora.ui.sources.matching
import com.king_grey.yozora.ui.sources.streamOf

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
            val raw = entry.arguments?.getString(Routes.CatalogUrlArg).orEmpty()
            mutableStateOf(if (raw.startsWith("{")) "" else raw)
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
        val rawUrl = entry.arguments?.getString(Routes.CatalogUrlArg).orEmpty()
        val url = if (rawUrl.startsWith("{")) "" else rawUrl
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
        val having = state.sources.filter { source -> source.enabled && source.show(showId)?.episodes?.isNotEmpty() == true }
        val current = having.firstOrNull { it.id == selected } ?: having.firstOrNull()
        val show = current?.show(showId)
        if (current == null || show == null) {
            LaunchedEffect(Unit) { back() }
            return@detail
        }
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        StreamHost(viewModel, onPlay = { go(Routes.AnimePlayer) }) { streams ->
          PosterTheme(viewModel.coverOf(sourceId, showId), viewModel.posterColors) {
            SourceShowScreen(
                downloads = downloads,
                onDownload = streams.download,
                show = show,
                sources = having,
                selectedSource = current.id,
                loading = state.busy,
                error = state.error,
                loadingEpisode = streams.loading,
                onSelectSource = { selected = it },
                onPlay = streams.play,
                onChoose = streams.choose,
                onCancel = streams.cancel,
                onBack = leave,
            )
          }
        }
    }
    composable(
        route = Routes.AnimePlayer,
        enterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(200)) },
    ) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val video = state.selectedVideo
        if (video == null) {
            LaunchedEffect(Unit) { back() }
            return@composable
        }
        // A download has no other qualities; its episode list is what else of the show is saved.
        val online = state.selectedDownloadId == null
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val saved = downloads.firstOrNull { it.id == state.selectedDownloadId }
        val savedEpisodes = remember(downloads, saved?.metadata?.showTitle) {
            downloads
                .filter { it.completed && it.metadata.showTitle == saved?.metadata?.showTitle }
                .mapNotNull { record ->
                    record.number?.let { number ->
                        SourceEpisodeUi(
                            number = number,
                            title = record.metadata.episodeTitle,
                            thumbnail = record.metadata.thumbnail.orEmpty(),
                            minutes = 0,
                            url = record.id,
                        )
                    }
                }
                .sortedBy { it.number }
        }
        val show = state.sources.firstOrNull { online && it.id == state.resolvedSourceId }
            ?.showWithEpisode(state.resolvedEpisode)
        var asked by remember { mutableStateOf(false) }
        // Tied to the link being played, so it cannot run ahead to the next episode while that one loads.
        val resumeKey = remember(video.url) {
            state.selectedDownloadId ?: state.resolvedEpisode?.let { "${state.resolvedSourceId}|$it" }
        }
        // Noted on opening and again on leaving, so History keeps the order things were watched in.
        DisposableEffect(resumeKey) {
            resumeKey?.let(viewModel::recordWatch)
            onDispose { resumeKey?.let(viewModel::recordWatch) }
        }
        AnimePlayerScreen(
            video = video,
            title = state.resolvedTitle ?: "Anime",
            onBack = back,
            showTitle = state.resolvedShowTitle?.takeIf { it != state.resolvedTitle },
            videos = if (online) state.videos else emptyList(),
            onSelectVideo = viewModel::selectVideo,
            episodes = if (online) show?.episodes.orEmpty() else savedEpisodes,
            currentEpisode = if (online) state.resolvedEpisode else state.selectedDownloadId,
            onPlayEpisode = { episode ->
                if (!online) {
                    downloads.firstOrNull { it.id == episode.url }?.let(viewModel::playDownloaded)
                    return@AnimePlayerScreen
                }
                val sourceId = state.resolvedSourceId ?: return@AnimePlayerScreen
                asked = true
                viewModel.loadVideos(sourceId, episode) {
                    val videos = viewModel.state.value.videos
                    // Stay on the same type, server and quality where the next episode has it.
                    val pick = videos.matching(streamOf(video).choiceKey())
                        ?: videos.firstOrNull()
                    pick?.let(viewModel::selectVideo)
                }
            },
            loadingEpisode = asked && state.busy,
            episodeError = state.error.takeIf { asked && !state.busy },
            downloadId = state.selectedDownloadId,
            resumeKey = resumeKey,
            cover = if (online) {
                state.resolvedSourceId?.let { source -> state.resolvedEpisode?.let { viewModel.coverForEpisode(source, it) } }
            } else {
                downloads.firstOrNull { it.id == state.selectedDownloadId }?.metadata?.thumbnail
            },
            onWatched = { resumeKey?.let(viewModel::markWatched) },
        )
    }
}

/** A screen that opens with the same motion as the other settings pages. */
private fun NavGraphBuilder.detail(route: String, content: @Composable (NavBackStackEntry) -> Unit) {
    composable(
        route = route,
        enterTransition = { NavTransitions.DetailEnter },
        exitTransition = { NavTransitions.BackdropExit },
        popEnterTransition = { NavTransitions.DetailPopEnter },
        popExitTransition = { NavTransitions.DetailPopExit },
    ) { entry -> content(entry) }
}
