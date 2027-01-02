package com.king_grey.yozora.ui.details

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.ui.sources.titleWithoutSpoiler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.alpha
import android.widget.Toast
import com.king_grey.yozora.ui.components.IconMoves
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.downloads.DownloadNote
import com.king_grey.yozora.ui.sources.episodeLabel
import androidx.activity.compose.BackHandler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.core.content.FileProvider
import android.content.ClipData
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.king_grey.yozora.ui.components.sharedPosterHero
import com.king_grey.yozora.ui.components.stretchOnPull
import com.king_grey.yozora.ui.components.RubberBandOverscroll
import com.king_grey.yozora.data.models.Trailer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.downloads.DownloadButton
import com.king_grey.yozora.ui.sources.SourceEpisodeUi
import androidx.compose.foundation.border
import com.king_grey.yozora.data.models.CastMember
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.ui.details.components.FriendsSheet
import com.king_grey.yozora.ui.cast.Avatar
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.StreamingEpisode
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.WatchedBar
import com.king_grey.yozora.ui.components.openLink
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeEdges
import com.king_grey.yozora.ui.details.components.DetailsSkeleton
import com.king_grey.yozora.ui.details.components.ListSheet
import com.king_grey.yozora.ui.details.components.TrailerPlayer
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.ui.home.components.PosterShelf
import com.king_grey.yozora.ui.home.components.SectionHeader
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.titles.TitleList
import com.king_grey.yozora.ui.theme.LocalYozoraColors
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.sources.AnimeSourcesViewModel
import com.king_grey.yozora.ui.sources.SourceTitleMatch
import com.king_grey.yozora.ui.sources.SourceUi
import com.king_grey.yozora.ui.theme.YozoraText
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** White on artwork whatever the theme, like the Home hero. */
internal val OnArt = Color(0xFFF4F4F1)

/** One show: artwork and title up top, then the story, the facts, where to watch, the cast and what else to watch. */
@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenCast: (Long) -> Unit,
    onOpenCharacter: (Long) -> Unit,
    onSeeAllTitles: (TitleList, Long) -> Unit,
    onSignIn: () -> Unit,
    sources: List<SourceUi>,
    /** Whether [sources] has been read yet. */
    sourcesReady: Boolean,
    sourcesViewModel: AnimeSourcesViewModel,
    onOpenSourceTitle: (SourceTitleMatch) -> Unit,
    /** Plays the given episode from a source that has this show. */
    onWatch: (SourceTitleMatch, Int) -> Unit,
    /** True while [onWatch] is still fetching. */
    opening: Boolean,
    /** Plays one of a source's episodes. */
    onPlayEpisode: (String, SourceEpisodeUi) -> Unit,
    onDownloadEpisode: (String, SourceEpisodeUi) -> Unit,
    /** Opens the list of streams, to pick another quality or a downloader app. */
    onChooseEpisode: (String, SourceEpisodeUi) -> Unit,
    /** The address of the episode whose links are being fetched. */
    loadingEpisode: String?,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    // Plain remember: a trailer does not resume after rotation or a process death, it just stops.
    var trailerPlaying by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val details = ui.fetch.value
    // In the user's order of preference.
    val enabled = remember(sources) { sources.filter { it.enabled } }
    val enabledIds = enabled.map { it.id }
    // The source chosen from the chips; until then, the first that turns out to have the show.
    var picked by rememberSaveable(details?.id) { mutableStateOf<String?>(null) }
    // What was found last time shows at once, so coming back to the page neither empties the list nor moves it.
    var match by remember(details?.id) { mutableStateOf(details?.let { sourcesViewModel.matchFor(it.id) }) }
    var looking by remember(details?.id) { mutableStateOf(match == null) }
    LaunchedEffect(details?.id, enabledIds, sourcesReady, picked) {
        if (details == null || !sourcesReady) return@LaunchedEffect
        val wanted = picked?.takeIf { it in enabledIds }
        val known = match?.takeIf { if (wanted == null) it.sourceId in enabledIds else it.sourceId == wanted }
        if (known != null) {
            looking = false
            return@LaunchedEffect
        }
        match = null
        looking = true
        // One at a time, stopping at the first: a source is not asked until it is needed.
        val found = (if (wanted != null) listOf(wanted) else enabledIds)
            .firstNotNullOfOrNull { sourcesViewModel.findTitleMatch(details.title, it) }
        if (found != null) sourcesViewModel.rememberMatch(details.id, found, details.title, details.cover)
        match = found
        looking = false
    }

    // For a show a source lists under another of its names.
    val scope = rememberCoroutineScope()
    var searchingNames by remember(details?.id) { mutableStateOf(false) }
    var candidates by remember(details?.id) { mutableStateOf<List<SourceTitleMatch>>(emptyList()) }
    fun use(found: SourceTitleMatch) {
        val shown = details ?: return
        sourcesViewModel.rememberMatch(shown.id, found, shown.title, shown.cover)
        match = found
        looking = false
        picked = found.sourceId
    }
    val tryOtherNames: () -> Unit = {
        val shown = details
        if (shown != null && !searchingNames) {
            searchingNames = true
            scope.launch {
                // A match already showing is being questioned: list its source's results and take none of them unasked.
                val current = match
                val ids = current?.sourceId?.let(::listOf) ?: picked?.takeIf { it in enabledIds }?.let(::listOf) ?: enabledIds
                val others = mutableListOf<SourceTitleMatch>()
                var found: SourceTitleMatch? = null
                for (id in ids) {
                    val result = sourcesViewModel.searchOtherNames(listOf(shown.title) + shown.names, id, all = current != null)
                    found = result.match
                    if (found != null) break
                    others += result.candidates
                }
                searchingNames = false
                val sure = found
                when {
                    sure != null -> use(sure)
                    others.isNotEmpty() -> candidates = others
                    else -> Toast.makeText(context, R.string.details_names_none, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val watched = ui.entry?.progress ?: 0
    LaunchedEffect(details?.title, watched) {
        if (details != null) {
            val numbered = details.episodeList.mapNotNull { episode ->
                EpisodeNumber.find(episode.title)?.groupValues?.get(1)?.toIntOrNull()?.let { it to episode }
            }
            // A sequel's episodes are often numbered on from the season before; count this one from 1.
            val first = numbered.minOfOrNull { it.first } ?: 1
            val offset = if (details.episodes != null && first > details.episodes) first - 1 else 0
            val thumbnails = numbered.mapNotNull { (number, episode) -> episode.thumbnail?.let { number - offset to it } }.toMap()
            val names = numbered.mapNotNull { (number, episode) ->
                val name = episode.title.replace(EpisodeNumber, "").trim(' ', '-', ':', '–')
                if (name.isEmpty()) null else number - offset to "Episode ${number - offset} - $name"
            }.toMap()
            sourcesViewModel.offerShowInfo(details.title, watched, thumbnails, names)
        }
    }
    val watching = Watching(
        sources = enabled,
        selected = picked?.takeIf { it in enabledIds } ?: match?.sourceId,
        match = match,
        looking = looking && (!sourcesReady || enabledIds.isNotEmpty()),
        loadingEpisode = loadingEpisode,
        onPickSource = { picked = it },
        onPlay = onPlayEpisode,
        onDownload = onDownloadEpisode,
        onChoose = onChooseEpisode,
        searchingNames = searchingNames,
        onTryOtherNames = tryOtherNames,
    )
    val actions = Actions(
        onOpenTitle = onOpenTitle,
        onOpenGenre = onOpenGenre,
        // Signed out there is no list to add to: the button takes the user to AniList's sign-in instead.
        onList = { if (ui.signedIn) sheetOpen = true else onSignIn() },
        // Played in place when the site gives an embed page for it, else handed to the system.
        onTrailer = {
            val trailer = details?.trailer
            if (trailer?.embed != null) trailerPlaying = true else if (trailer != null) openLink(context, trailer.url)
        },
        onCast = { onOpenCast(viewModel.id) },
        onCharacter = onOpenCharacter,
        onSeeAll = { kind -> onSeeAllTitles(kind, viewModel.id) },
        onStopTrailer = { trailerPlaying = false },
        onWatch = onWatch,
    )
    BackHandler(enabled = trailerPlaying) { trailerPlaying = false }
    DetailsContent(ui, watching, sourcesViewModel, onOpenSourceTitle, opening, trailerPlaying, onBack, actions, viewModel::retry, modifier)
    if (candidates.isNotEmpty()) {
        CandidateSheet(
            candidates = candidates,
            onPick = { found ->
                candidates = emptyList()
                sourcesViewModel.choose(found)
                use(found)
            },
            onDismiss = { candidates = emptyList() },
        )
    }
    if (sheetOpen && details != null && ui.signedIn) {
        ListSheet(
            details = details,
            entry = ui.entry,
            saving = ui.saving,
            failed = ui.saveFailed,
            onSave = { status, progress, score -> viewModel.save(details, status, progress, score) { sheetOpen = false } },
            onRemove = { viewModel.remove { sheetOpen = false } },
            onDismiss = {
                sheetOpen = false
                viewModel.dismissError()
            },
        )
    }
}

private class Actions(
    val onOpenTitle: (Long) -> Unit,
    val onOpenGenre: (String) -> Unit,
    val onList: () -> Unit,
    val onTrailer: () -> Unit,
    val onCast: () -> Unit,
    val onCharacter: (Long) -> Unit,
    val onSeeAll: (TitleList) -> Unit,
    val onStopTrailer: () -> Unit,
    val onWatch: (SourceTitleMatch, Int) -> Unit,
)

/** Where the episodes come from, and what can be done with one. */
private class Watching(
    val sources: List<SourceUi>,
    val selected: String?,
    val match: SourceTitleMatch?,
    val looking: Boolean,
    val loadingEpisode: String?,
    val onPickSource: (String) -> Unit,
    val onPlay: (String, SourceEpisodeUi) -> Unit,
    val onDownload: (String, SourceEpisodeUi) -> Unit,
    val onChoose: (String, SourceEpisodeUi) -> Unit,
    val searchingNames: Boolean,
    val onTryOtherNames: () -> Unit,
)

/** Shows that might be this one, as posters in a bottom sheet, for the user to say which. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CandidateSheet(candidates: List<SourceTitleMatch>, onPick: (SourceTitleMatch) -> Unit, onDismiss: () -> Unit) {
    val c = Yozora.colors
    val sources = candidates.map { it.sourceName }.distinct()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = c.surface,
        contentColor = c.text,
    ) {
        Column(Modifier.padding(horizontal = Space.Page)) {
            Text(stringResource(R.string.details_names_pick), style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(sources.joinToString(), style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
        // Part of the screen only: the page stays in sight behind, and the rest of the results scroll.
        val maxHeight = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height * 0.5f).toDp() }
        LazyVerticalGrid(
            modifier = Modifier.heightIn(max = maxHeight),
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.Gap),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(candidates, key = { it.sourceId + it.titleUrl }) { found ->
                Column(Modifier.clip(RoundedCornerShape(Corners.Poster)).clickable { onPick(found) }) {
                    Poster(url = found.thumbnail.orEmpty(), radius = Corners.Poster, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                    Text(
                        found.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (sources.size > 1) {
                        Text(found.sourceName, style = MaterialTheme.typography.bodySmall, color = c.text2)
                    }
                }
            }
        }
    }
}

private enum class Phase { Loading, Failed, Ready }

@Composable
private fun DetailsContent(
    ui: DetailsUiState,
    watching: Watching,
    sourcesViewModel: AnimeSourcesViewModel,
    onOpenSourceTitle: (SourceTitleMatch) -> Unit,
    opening: Boolean,
    trailerPlaying: Boolean,
    onBack: () -> Unit,
    actions: Actions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val details = ui.fetch.value
    val match = watching.match
    LaunchedEffect(match?.sourceId, match?.titleUrl) {
        if (match != null) {
            sourcesViewModel.loadEpisodes(match.sourceId, match.titleUrl)
        }
    }
    val sourcesState by sourcesViewModel.state.collectAsStateWithLifecycle()
    val source = sourcesState.sources.firstOrNull { it.id == match?.sourceId }
    val show = match?.let { source?.show(it.titleUrl) }
    val sourceEpisodes = show?.episodes.orEmpty()
    val answered = show?.loaded == true
    // One list from one place: nothing until it is known which, so rows never swap under a finger.
    val displayEpisodes = remember(watching.looking, match, sourceEpisodes, answered, source?.error, details?.episodeList) {
        when {
            watching.looking -> emptyList()
            match != null && sourceEpisodes.isNotEmpty() -> sourceEpisodes.map {
                StreamingEpisode(title = episodeLabel(it), thumbnail = it.thumbnail, url = it.url, site = match.sourceName)
            }
            match != null && !answered && source?.error == null -> emptyList()
            else -> details?.episodeList.orEmpty().distinctBy { it.url }
        }
    }
    // A source's episode plays here; a streaming site's opens there. Keyed by the address in [displayEpisodes].
    val playable = remember(sourceEpisodes) { sourceEpisodes.associateBy { it.url } }
    val downloads by sourcesViewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Waiting on the picked source's list.
    val listing = watching.looking || (match != null && !answered && source?.error == null)
    val openEpisode: (StreamingEpisode) -> Unit = { episode ->
        val own = playable[episode.url]
        if (match != null && own != null) {
            watching.onPlay(match.sourceId, own)
        } else {
            // No app for the link, or a malformed one, must not take the app down.
            runCatching { openLink(context, episode.url) }
        }
    }
    // Keep the scroll position while the ready Body switches in and out of Crossfade to show the player.
    val listState = rememberLazyListState()
    val phase = when {
        details != null -> Phase.Ready
        ui.fetch.failed -> Phase.Failed
        else -> Phase.Loading
    }
    // The page and its artwork share one rubber band: the artwork grows with the pull instead of sliding off the top.
    val overscroll = remember { RubberBandOverscroll() }
    // Only on a dark theme: the tint is a deep shade of the poster's colour, which a light page would clash with.
    val tint = rememberPosterTint(details?.cover, enabled = ui.posterColors && c.bg.luminance() < 0.3f)
    val page by animateColorAsState(tint?.page ?: c.bg, tween(Motion.Medium), label = "detailsPage")
    val button by animateColorAsState(tint?.button ?: c.btn, tween(Motion.Medium), label = "detailsButton")
    val surface by animateColorAsState(tint?.surface ?: c.surface, tween(Motion.Medium), label = "detailsSurface")
    val surface2 by animateColorAsState(tint?.surface2 ?: c.surface2, tween(Motion.Medium), label = "detailsSurface2")
    // Every card, chip and button below reads the theme's colours, so the tint replaces them for this screen only.
    val tinted = c.copy(bg = page, surface = surface, surface2 = surface2, btn = button)
    CompositionLocalProvider(LocalYozoraColors provides tinted) {
    Box(modifier.fillMaxSize().background(page)) {
        if (phase == Phase.Ready && trailerPlaying) {
            // Crossfade draws its content in an animated graphics layer. WebView video uses a separate surface and can
            // stay black when that surface is placed under the layer, even though the player UI and audio work.
            details?.let { Body(it, ui.entry, ui.friends, watching, listing, playable, downloads, displayEpisodes, openEpisode, onOpenSourceTitle, opening, actions, overscroll, page, button, listState, trailerPlaying = true) }
        } else {
            Crossfade(
                targetState = phase,
                modifier = Modifier.fillMaxSize(),
                animationSpec = tween(Motion.Medium, easing = Motion.Standard),
                label = "detailsPhase",
            ) { shown ->
                when (shown) {
                    Phase.Loading -> DetailsSkeleton()
                    Phase.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = stringResource(R.string.details_error_title),
                            body = stringResource(R.string.details_error_body),
                            actionLabel = stringResource(R.string.action_retry),
                            onAction = onRetry,
                        )
                    }
                    // `details` is null only while another phase is fading out, so the last one is kept on screen by Crossfade.
                    Phase.Ready -> details?.let { Body(it, ui.entry, ui.friends, watching, listing, playable, downloads, displayEpisodes, openEpisode, onOpenSourceTitle, opening, actions, overscroll, page, button, listState, trailerPlaying = false) }
                }
            }
        }
        // Over everything, so Back is there while loading, on an error and while the page scrolls.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Space.Page, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
            if (details != null) ShareButton(details)
        }
        // Text scrolling off the bottom would be cut mid-line by the screen's edge; it fades into the page instead.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(page))
    }
    }
}

/** Shares a card for the show (its picture, rating and story) with a link that opens it in this app, and nothing else. */
@Composable
private fun ShareButton(details: TitleDetails) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooser = stringResource(R.string.details_share)
    val text = stringResource(R.string.details_share_text, details.title, details.id)
    GlassButton(R.drawable.ic_share, chooser) {
        scope.launch {
            val card = shareCardFile(context, details)
            val send = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, text)
                if (card != null) {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", card)
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(details.title, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    // The card could not be made: the link still goes.
                    type = "text/plain"
                }
            }
            context.startActivity(Intent.createChooser(send, chooser))
        }
    }
}

/** A dark translucent circle, the design's glass button: readable over any artwork. */
@Composable
internal fun GlassButton(icon: Int, label: String, onClick: () -> Unit) {
    IconMoves { tap ->
        Surface(
            onClick = onClick,
            modifier = Modifier.size(44.dp).semantics { contentDescription = label }.then(tap),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.4f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                MotionIcon(icon, null, size = 22.dp, tint = OnArt)
            }
        }
    }
}

@Composable
private fun Body(
    details: TitleDetails,
    entry: LibraryEntry?,
    friends: List<Friend>,
    watching: Watching,
    listing: Boolean,
    /** The episodes of the chosen source by address; empty when the rows are a streaming site's. */
    playable: Map<String, SourceEpisodeUi>,
    downloads: List<AnimeDownloadRecord>,
    displayEpisodes: List<StreamingEpisode>,
    openEpisode: (StreamingEpisode) -> Unit,
    onOpenSourceTitle: (SourceTitleMatch) -> Unit,
    opening: Boolean,
    actions: Actions,
    overscroll: RubberBandOverscroll,
    page: Color,
    button: Color,
    listState: LazyListState,
    trailerPlaying: Boolean,
) {
    val sortedEpisodes = remember(displayEpisodes, details.status) {
        val isOngoing = details.status == TitleStatus.Releasing || details.status == TitleStatus.Hiatus
        val sorted = displayEpisodes.sortedBy { ep ->
            EpisodeNumber.find(ep.title)?.groupValues?.get(1)?.toIntOrNull()
                ?: Regex("(\\d+)").find(ep.title)?.groupValues?.get(1)?.toIntOrNull()
                ?: 0
        }
        if (isOngoing) sorted.reversed() else sorted
    }
    var showAll by rememberSaveable(details.id) { mutableStateOf(false) }
    val match = watching.match
    val fromSource = playable.isNotEmpty()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().contentWidth(max = 640.dp),
        contentPadding = PaddingValues(bottom = Space.ScreenBottom),
        // While the trailer plays the list has no stretch layer: a video inside a moving layer can come out black.
        overscrollEffect = if (trailerPlaying) null else overscroll,
    ) {
        item(key = "hero", contentType = "hero") {
            Hero(
                details, entry, actions.onList, actions.onTrailer, overscroll, page, button, Modifier,
                match = match,
                looking = watching.looking,
                opening = opening,
                onWatch = actions.onWatch,
            )
        }
        if (details.synopsis.isNotEmpty()) {
            item(key = "synopsis", contentType = "synopsis") { Synopsis(details.synopsis, Modifier.padding(horizontal = Space.Page)) }
        }
        if (details.genres.isNotEmpty()) {
            item(key = "genres", contentType = "genres") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // A genre is a way into the rest of the app: it opens that genre's list.
                    details.genres.forEach { genre -> YozoraFilterChip(label = genre, selected = false, onClick = { actions.onOpenGenre(genre) }) }
                }
            }
        }
        item(key = "facts", contentType = "facts") { Facts(details, friends, Modifier.padding(horizontal = Space.Page).padding(top = 18.dp)) }
        if (watching.sources.isNotEmpty() || details.watch.isNotEmpty()) {
            item(key = "watch", contentType = "watch") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_where_to_watch))
                    WatchLinks(
                        details,
                        watching.sources,
                        watching.selected,
                        watching.onPickSource,
                        searchingNames = watching.searchingNames,
                        onTryOtherNames = watching.onTryOtherNames.takeIf { !watching.looking && watching.sources.isNotEmpty() },
                        matched = match != null,
                        modifier = Modifier.padding(top = Space.Header),
                    )
                    val missing = watching.sources.firstOrNull { it.id == watching.selected }
                    if (!watching.looking && match == null && missing != null) {
                        Text(
                            stringResource(R.string.details_source_missing, missing.name),
                            style = MaterialTheme.typography.bodySmall,
                            color = Yozora.colors.text2,
                            modifier = Modifier.padding(horizontal = Space.Page).padding(top = 8.dp),
                        )
                    }
                }
            }
        }
        details.trailer?.let { trailer ->
            item(key = "trailer", contentType = "trailer") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_trailer_section))
                    TrailerCard(trailer, trailerPlaying, actions.onTrailer, actions.onStopTrailer, Modifier.padding(horizontal = Space.Page).padding(top = Space.Header))
                }
            }
        }
        if (sortedEpisodes.isNotEmpty() || listing) {
            item(key = "episodes-title", contentType = "sectionTitle") {
                SectionHeader(stringResource(R.string.details_episodes_title), Modifier.padding(top = 28.dp))
            }
            if (sortedEpisodes.isEmpty()) {
                item(key = "episodes-loading", contentType = "loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = button, strokeWidth = 2.dp)
                    }
                }
            }
            val visible = if (showAll) sortedEpisodes else sortedEpisodes.take(EpisodePreview)
            items(visible, key = { "episode-" + it.url }, contentType = { "episode" }) { episode ->
                val own = playable[episode.url]
                EpisodeRow(
                    episode = episode,
                    sourceId = match?.sourceId,
                    record = own?.let { found -> downloads.firstOrNull { it.isEpisode(match?.query.orEmpty(), found.number, found.url) } },
                    number = own?.number,
                    onList = own?.watched == true,
                    loading = watching.loadingEpisode != null && watching.loadingEpisode == episode.url,
                    onClick = { openEpisode(episode) },
                    onDownload = { if (match != null && own != null) watching.onDownload(match.sourceId, own) },
                    onChoose = { if (match != null && own != null) watching.onChoose(match.sourceId, own) },
                    modifier = Modifier.padding(horizontal = Space.Page).padding(top = 12.dp),
                )
            }
            if (sortedEpisodes.size > visible.size) {
                item(key = "episodes-all", contentType = "button") {
                    PillButton(
                        stringResource(R.string.details_show_all, sortedEpisodes.size),
                        { if (fromSource && match != null) onOpenSourceTitle(match) else showAll = true },
                        Modifier.fillMaxWidth().padding(horizontal = Space.Page).padding(top = 16.dp),
                        height = 48.dp,
                    )
                }
            }
        }
        if (details.cast.isNotEmpty()) {
            item(key = "cast", contentType = "shelf") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_cast), actionLabel = stringResource(R.string.home_see_all), onAction = actions.onCast)
                    Cast(details.cast, actions.onCharacter, Modifier.padding(top = 14.dp))
                }
            }
        }
        if (details.related.isNotEmpty()) {
            item(key = "related", contentType = "shelf") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_related), actionLabel = stringResource(R.string.home_see_all), onAction = { actions.onSeeAll(TitleList.Related) })
                    PosterShelf(details.related.take(ShelfSize), 120.dp, actions.onOpenTitle, Modifier.padding(top = Space.Header))
                }
            }
        }
        if (details.similar.isNotEmpty()) {
            item(key = "similar", contentType = "shelf") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_similar), actionLabel = stringResource(R.string.home_see_all), onAction = { actions.onSeeAll(TitleList.Similar) })
                    PosterShelf(details.similar.take(ShelfSize), 120.dp, actions.onOpenTitle, Modifier.padding(top = Space.Header))
                }
            }
        }
    }
}

/** How many a shelf shows before "See all". */
private const val ShelfSize = 10

/** How many episodes the page lists before "Show all". */
private const val EpisodePreview = 12

/** A chip per source to list episodes from, then one per streaming site, which opens that site's app. */
@Composable
private fun WatchLinks(
    details: TitleDetails,
    sources: List<SourceUi>,
    selected: String?,
    onPickSource: (String) -> Unit,
    searchingNames: Boolean,
    /** Null while sources are still being asked. */
    onTryOtherNames: (() -> Unit)?,
    /** Whether a source's title is in use, which the first chip then offers to change. */
    matched: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // First, so it is seen without scrolling the row.
        if (onTryOtherNames != null) {
            YozoraFilterChip(
                label = stringResource(
                    when {
                        searchingNames -> R.string.details_names_searching
                        matched -> R.string.details_names_wrong
                        else -> R.string.details_names_try
                    },
                ),
                selected = false,
                onClick = onTryOtherNames,
            )
        }
        sources.forEach { source ->
            YozoraFilterChip(label = source.name, selected = source.id == selected, onClick = { onPickSource(source.id) })
        }
        details.watch.forEach { link -> YozoraFilterChip(label = link.site, selected = false, onClick = { openLink(context, link.url) }) }
    }
}


/**
 * The trailer's picture at 16:9 with a play button on it. Tapping plays the trailer in this very spot: the picture is
 * swapped for the player, and nothing else on the page changes.
 */
@Composable
private fun TrailerCard(trailer: Trailer, playing: Boolean, onPlay: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val label = stringResource(R.string.details_trailer)
    val embed = trailer.embed
    if (playing && embed != null) {
        TrailerPlayer(trailer, embed, onStop, modifier)
        return
    }
    IconMoves { tap ->
        Surface(
            onClick = onPlay,
            modifier = modifier.fillMaxWidth().semantics { contentDescription = label }.then(tap),
            shape = RoundedCornerShape(Corners.Card),
            color = c.surface2,
        ) {
            Box(Modifier.aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
                // The picture rounds itself: relying on the surface's clip left square corners while the image faded in.
                Poster(url = trailer.thumbnail.orEmpty(), radius = 16.dp, modifier = Modifier.fillMaxSize())
                Box(Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    // A triangle's weight sits left of its box, so it is nudged right to look centred in the circle.
                    MotionIcon(R.drawable.ic_play, null, size = 28.dp, tint = OnArt)
                }
            }
        }
    }
}

/**
 * One episode. From a source it plays here and can be downloaded; holding it offers the choice of streams.
 * From a streaming site it opens there.
 */
@Composable
private fun EpisodeRow(
    episode: StreamingEpisode,
    sourceId: String?,
    record: AnimeDownloadRecord?,
    /** Null for a streaming site's episode. */
    number: Int?,
    /** Watched going by the AniList list. */
    onList: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val context = LocalContext.current
    val progress = remember(sourceId, episode.url) { PlaybackPositions.fraction(context, "$sourceId|${episode.url}") }
    val watched = onList || progress > CurrentSettings.value.watchedAt.fraction
    val hidden = !watched && CurrentSettings.value.isOn(Toggle.HideSpoilers)
    val picture = episode.thumbnail?.takeIf { it.isNotBlank() && !hidden }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Corners.Card))
            .background(c.surface)
            .combinedClickable(onClick = onClick, onLongClick = if (number != null) onChoose else null)
            .padding(8.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (picture != null) {
            // 20 outside, 8 padding, 12 inside: concentric corners.
            Poster(url = picture, radius = Corners.Control, modifier = Modifier.width(128.dp).height(72.dp).alpha(if (watched) 0.4f else 1f)) {
                if (progress > 0f && !watched) WatchedBar(progress, Modifier.align(Alignment.BottomCenter))
            }
        }
        Column(Modifier.weight(1f).padding(start = if (picture == null) 8.dp else 0.dp)) {
            Text(
                if (hidden) titleWithoutSpoiler(episode.title) else episode.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = if (watched) c.text2 else c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            // A saved or saving episode says so where the source's name would be.
            if (loading || !DownloadNote(record, Modifier.padding(top = 2.dp))) {
                val note = if (loading) stringResource(R.string.details_finding) else episode.site
                note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.text2, modifier = Modifier.padding(top = 2.dp)) }
            }
        }
        if (loading) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.btn, strokeWidth = 2.dp)
            }
        } else if (number != null) {
            DownloadButton(record, stringResource(R.string.download_episode, number), onDownload, onChoose)
        } else {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                MotionIcon(R.drawable.ic_play, null, size = 20.dp, tint = c.text2)
            }
        }
    }
}

/**
 * Artwork behind the title, with the buttons over the lower part. The block is at least [heightFraction] of the screen
 * and grows with a long title, which is pushed down from the top buttons rather than under them.
 */
@Composable
private fun Hero(
    details: TitleDetails,
    entry: LibraryEntry?,
    onList: () -> Unit,
    onTrailer: () -> Unit,
    overscroll: RubberBandOverscroll,
    page: Color,
    button: Color,
    modifier: Modifier = Modifier,
    match: SourceTitleMatch? = null,
    looking: Boolean = false,
    opening: Boolean = false,
    onWatch: (SourceTitleMatch, Int) -> Unit = { _, _ -> },
) {
    val c = Yozora.colors
    val watched = entry?.progress ?: 0
    // How many are out: while airing, those before the next one.
    val out = details.next?.let { it.number - 1 } ?: details.episodes
    val finished = details.episodes != null && watched >= details.episodes
    val caughtUp = !finished && out != null && out > 0 && watched >= out
    val next = when {
        finished -> 1
        caughtUp -> out ?: 1
        else -> watched + 1
    }
    val watchLabel = when {
        finished -> stringResource(R.string.details_watch_again)
        caughtUp -> stringResource(R.string.details_rewatch_episode, next)
        watched == 0 -> stringResource(R.string.details_watch_episode, next)
        else -> stringResource(R.string.details_continue_episode, next)
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val containerHeightDp = with(density) { windowInfo.containerSize.height.toDp() }
    val height = (containerHeightDp.value * 0.6f).coerceIn(400f, 560f).dp
    val art = remember(details.cover) { ImageRequest.Builder(context).data(details.cover.ifEmpty { null }).crossfade(Motion.Medium).build() }
    val primary = details.watch.firstOrNull()?.let { it.site to it.url }
        ?: details.trailer?.let { null to it.url }
    Box(modifier.fillMaxWidth().heightIn(min = height)) {
        // Artwork and its shades are one layer, so a pull stretches them together and no seam of shade shows.
        Box(Modifier.matchParentSize().stretchOnPull(overscroll)) {
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                // The artwork stays put: it is under the words, and moving it against the page is what overlapped the story.
                modifier = Modifier.fillMaxSize().sharedPosterHero(details.id),
            )
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(96.dp).background(Brush.verticalGradient(listOf(Color(0x470B0B0A), Color(0x000B0B0A)))))
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.1f to page.copy(alpha = 0f),
                        0.4f to page.copy(alpha = 0.35f),
                        0.62f to page.copy(alpha = 0.78f),
                        0.82f to page.copy(alpha = 0.96f),
                        1f to page,
                    ),
                ),
            )
        }
        // The picture's last pixel row can show as a faint line along the seam where the next block starts: a solid strip covers it.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).offset(y = 1.dp).background(page))
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                // Clear of the back and share buttons (8 + 44 + 12) whatever the title's length.
                .statusBarsPadding().padding(top = 64.dp)
                .padding(horizontal = Space.Page).padding(bottom = 16.dp),
        ) {
            status(details)?.let { label ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (details.status == TitleStatus.Releasing) c.ok else c.text2))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
            }
            Text(
                text = details.title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp, lineHeight = 41.sp),
                color = OnArt,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                details.score?.let { score ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        MotionIcon(R.drawable.ic_star, null, size = 16.dp, tint = c.text)
                        Text(String.format(Locale.ROOT, "%.1f", score), style = YozoraText.Mono.copy(fontSize = 14.sp), color = c.text)
                    }
                }
                Text(facts(details), style = MaterialTheme.typography.bodyMedium, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(top = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (match != null || looking) {
                    IconMoves { tap ->
                        Button(
                            onClick = { if (match != null) onWatch(match, next) },
                            modifier = Modifier.weight(1f).height(48.dp).then(tap),
                            enabled = !opening && !looking,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = button, contentColor = c.onBtn),
                        ) {
                            if (opening || looking) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = c.text, strokeWidth = 2.dp)
                            } else {
                                MotionIcon(R.drawable.ic_play, null, size = 20.dp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    looking -> stringResource(R.string.details_looking)
                                    opening -> stringResource(R.string.details_finding)
                                    else -> watchLabel
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                    SurfaceIconButton(
                        icon = if (entry != null) R.drawable.ic_check else R.drawable.ic_plus,
                        contentDescription = stringResource(if (entry != null) R.string.details_on_list else R.string.details_add_to_list),
                        onClick = onList,
                        size = 48.dp,
                    )
                } else if (primary != null) {
                    val (site, url) = primary
                    IconMoves { tap ->
                        Button(
                            onClick = { if (site == null) onTrailer() else openLink(context, url) },
                            modifier = Modifier.weight(1f).height(48.dp).then(tap),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = button, contentColor = c.onBtn),
                        ) {
                            MotionIcon(R.drawable.ic_play, null, size = 20.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (site != null) stringResource(R.string.details_watch_on, site) else stringResource(R.string.details_trailer),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    SurfaceIconButton(
                        icon = if (entry != null) R.drawable.ic_check else R.drawable.ic_plus,
                        contentDescription = stringResource(if (entry != null) R.string.details_on_list else R.string.details_add_to_list),
                        onClick = onList,
                        size = 48.dp,
                    )
                } else {
                    // Nothing to play, so the list is the one thing to do here and gets the width.
                    IconMoves { tap ->
                        Button(
                            onClick = onList,
                            modifier = Modifier.weight(1f).height(48.dp).then(tap),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = button, contentColor = c.onBtn),
                        ) {
                            MotionIcon(if (entry != null) R.drawable.ic_check else R.drawable.ic_plus, null, size = 20.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (entry != null) stringResource(entry.status.label()) else stringResource(R.string.details_add_to_list),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The number in "Episode 12 - Night Market", as streaming sites title theirs. */
private val EpisodeNumber = Regex("episode\\s+(\\d+)", RegexOption.IGNORE_CASE)

/** "Airing · Ep 8 Sun 22:30", "Finished"... or nothing when AniList does not say. */
@Composable
private fun status(details: TitleDetails): String? {
    val next = details.next
    return when (details.status) {
        TitleStatus.Releasing -> if (next != null) {
            val time = remember(next) {
                DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()).withZone(ZoneId.systemDefault()).format(next.airsAt)
            }
            stringResource(R.string.details_airing_next, next.number, time)
        } else {
            stringResource(R.string.details_status_airing)
        }
        TitleStatus.Finished -> stringResource(R.string.details_status_finished)
        TitleStatus.NotYetReleased -> stringResource(R.string.details_status_upcoming)
        TitleStatus.Cancelled -> stringResource(R.string.details_status_cancelled)
        TitleStatus.Hiatus -> stringResource(R.string.details_status_hiatus)
        null -> null
    }
}

/** "2020 · TV · 24 min · Action". */
@Composable
private fun facts(details: TitleDetails): String {
    val minutes = details.episodeMinutes?.let { stringResource(R.string.home_minutes, it) }
    return listOfNotNull(details.year?.toString(), details.format, minutes, details.genres.firstOrNull()).joinToString(" · ")
}

/**
 * Four lines of the story. When there is more, the last line ends "… More" in the text itself, not on a line of its own;
 * tapping the text opens the rest, which ends "Less". Lines stay under about 60 characters on a tablet.
 */
@Composable
internal fun Synopsis(text: String, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val more = stringResource(R.string.details_more)
    val less = stringResource(R.string.details_less)
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    // Where the collapsed text is cut so that "… More" fits on its fourth line; null until the text has been measured.
    var cut by remember(text) { mutableStateOf<Int?>(null) }
    val cutAt = cut
    val label = SpanStyle(color = c.text, fontWeight = FontWeight.Medium)
    val shown = remember(text, expanded, cutAt, more, less, label) {
        buildAnnotatedString {
            when {
                expanded -> {
                    append(text)
                    append(" ")
                    withStyle(label) { append(less) }
                }
                cutAt != null -> {
                    append(text.substring(0, cutAt).trimEnd())
                    append("… ")
                    withStyle(label) { append(more) }
                }
                else -> append(text)
            }
        }
    }
    Text(
        text = shown,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
        color = c.text2,
        maxLines = if (expanded) Int.MAX_VALUE else CollapsedLines,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout ->
            if (!expanded && layout.hasVisualOverflow) {
                val end = layout.getLineEnd(CollapsedLines - 1, visibleEnd = true)
                cut = (minOf(end, cutAt ?: end) - (more.length + 3)).coerceAtLeast(0)
            }
        },
        modifier = modifier
            .widthIn(max = 600.dp)
            .padding(top = 4.dp)
            .animateContentSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { expanded = !expanded },
    )
}

private const val CollapsedLines = 4

/** The design's two-column card; a fact AniList does not have is left out, not shown as a dash. */
@Composable
private fun Facts(details: TitleDetails, friends: List<Friend>, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val rows = listOfNotNull(
        details.studio?.let { stringResource(R.string.details_studio) to it },
        details.status?.let { stringResource(R.string.details_status) to statusName(it) },
        details.source?.let { stringResource(R.string.details_source) to it },
        details.episodes?.let { stringResource(R.string.details_episodes) to it.toString() },
        details.format?.let { stringResource(R.string.details_format) to it },
    )
    if (rows.isEmpty() && friends.isEmpty()) return
    var friendsOpen by rememberSaveable { mutableStateOf(false) }
    if (friendsOpen && friends.isNotEmpty()) FriendsSheet(friends, onDismiss = { friendsOpen = false })
    // Each cell is one fact; friends, when there are any, take the next free one.
    val cells = buildList<@Composable (Modifier) -> Unit> {
        rows.forEach { (label, value) -> add { cell -> Fact(label, value, cell) } }
        if (friends.isNotEmpty()) add { cell -> FriendsFact(friends, { friendsOpen = true }, cell) }
    }
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            cells.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { cell -> cell(Modifier.weight(1f)) }
                    // An odd last row keeps its single fact on the left, at half width like the others.
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.text2)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = c.text,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** People the user follows who have the show on their list: round pictures, each over the one before, and "+3" for the rest. */
@Composable
private fun FriendsFact(friends: List<Friend>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val shown = friends.take(MaxFriendFaces)
    val extra = friends.size - shown.size
    val names = friends.joinToString { it.name }
    val scores = friends.mapNotNull { it.score }
    Column(
        modifier
            .clip(RoundedCornerShape(Corners.Compact))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = names },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.details_friends), style = MaterialTheme.typography.bodySmall, color = c.text2)
            // What they thought, at a glance; the sheet has each rating.
            if (scores.isNotEmpty()) {
                MotionIcon(R.drawable.ic_star, null, size = 12.dp, tint = c.text)
                Text(String.format(Locale.ROOT, "%.1f", scores.average()), style = YozoraText.Mono.copy(fontSize = 12.sp), color = c.text)
            }
        }
        val faces = shown.size + if (extra > 0) 1 else 0
        Box(Modifier.padding(top = 6.dp).width(FriendStep * (faces - 1) + FriendFace)) {
            // Later faces sit on top; the ring is the card's own colour, so it reads as a cut-out.
            shown.forEachIndexed { index, friend ->
                Avatar(
                    friend.avatar,
                    friend.name,
                    FriendFace,
                    Modifier.offset(x = FriendStep * index).border(2.dp, c.surface, CircleShape),
                )
            }
            if (extra > 0) {
                Box(
                    Modifier
                        .offset(x = FriendStep * shown.size)
                        .size(FriendFace)
                        .border(2.dp, c.surface, CircleShape)
                        .clip(CircleShape)
                        .background(c.surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+$extra", style = MaterialTheme.typography.labelSmall, color = c.text2)
                }
            }
        }
    }
}

private const val MaxFriendFaces = 4
private val FriendFace = 32.dp
private val FriendStep = 20.dp

@Composable
private fun statusName(status: TitleStatus): String = stringResource(
    when (status) {
        TitleStatus.Releasing -> R.string.details_status_airing
        TitleStatus.Finished -> R.string.details_status_finished
        TitleStatus.NotYetReleased -> R.string.details_status_upcoming
        TitleStatus.Cancelled -> R.string.details_status_cancelled
        TitleStatus.Hiatus -> R.string.details_status_hiatus
    },
)

/** Round pictures of the characters, with the voice behind each, as in the design. */
@Composable
private fun Cast(cast: List<CastMember>, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val listState = rememberLazyListState()
    LazyRow(
        modifier.fadeEdges(listState),
        state = listState,
        contentPadding = PaddingValues(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(cast, key = { it.name }, contentType = { "cast" }) { member ->
            Column(
                Modifier.width(84.dp).clip(RoundedCornerShape(Corners.Control)).clickable(enabled = member.characterId != 0L) { onOpen(member.characterId) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (member.image != null) {
                    Poster(url = member.image, radius = 36.dp, modifier = Modifier.size(72.dp))
                } else {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                        Text(member.name.take(2).uppercase(), style = MaterialTheme.typography.titleLarge, color = c.text2)
                    }
                }
                Text(
                    member.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
                member.voice?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
