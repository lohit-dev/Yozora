package com.king_grey.yozora.ui.details

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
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
import com.king_grey.yozora.data.models.CastMember
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.StreamingEpisode
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.MorphIcon
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeEdges
import com.king_grey.yozora.ui.details.components.DetailsSkeleton
import com.king_grey.yozora.ui.details.components.ListSheet
import com.king_grey.yozora.ui.details.components.TrailerPlayer
import androidx.compose.ui.graphics.luminance
import com.king_grey.yozora.ui.home.components.PosterShelf
import com.king_grey.yozora.ui.home.components.SectionHeader
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.titles.TitleList
import com.king_grey.yozora.ui.theme.LocalYozoraColors
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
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
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsState()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    // Plain remember: a trailer does not resume after rotation or a process death, it just stops.
    var trailerPlaying by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val details = ui.fetch.value
    val actions = Actions(
        onOpenTitle = onOpenTitle,
        onOpenGenre = onOpenGenre,
        // Signed out there is no list to add to: the button takes the user to AniList's sign-in instead.
        onList = { if (ui.signedIn) sheetOpen = true else onSignIn() },
        // Played in place when the site gives an embed page for it, else handed to the system.
        onTrailer = {
            val trailer = details?.trailer
            if (trailer?.embed != null) trailerPlaying = true else if (trailer != null) uri.openUri(trailer.url)
        },
        onCast = { onOpenCast(viewModel.id) },
        onCharacter = onOpenCharacter,
        onSeeAll = { kind -> onSeeAllTitles(kind, viewModel.id) },
        onStopTrailer = { trailerPlaying = false },
    )
    BackHandler(enabled = trailerPlaying) { trailerPlaying = false }
    DetailsContent(ui, trailerPlaying, onBack, actions, viewModel::retry, modifier)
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
)

private enum class Phase { Loading, Failed, Ready }

@Composable
private fun DetailsContent(
    ui: DetailsUiState,
    trailerPlaying: Boolean,
    onBack: () -> Unit,
    actions: Actions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val details = ui.fetch.value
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
    // Everything but the trailer steps back while it plays.
    val dim = animateFloatAsState(if (trailerPlaying) 0.25f else 1f, tween(Motion.Medium, easing = Motion.Standard), label = "detailsDim")
    CompositionLocalProvider(LocalYozoraColors provides tinted) {
    Box(modifier.fillMaxSize().background(page)) {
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
                Phase.Ready -> details?.let { Body(it, ui.entry, actions, overscroll, page, button, trailerPlaying, dim) }
            }
        }
        // Over everything, so Back is there while loading, on an error and while the page scrolls.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Space.Page, vertical = 8.dp).dimmed(dim),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
            if (details != null) ShareButton(details)
        }
        // Text scrolling off the bottom would be cut mid-line by the screen's edge; it fades into the page instead.
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(24.dp).background(Brush.verticalGradient(listOf(Color.Transparent, page))))
            Box(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(page))
        }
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
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp).semantics { contentDescription = label },
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.4f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = OnArt, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun Body(
    details: TitleDetails,
    entry: LibraryEntry?,
    actions: Actions,
    overscroll: RubberBandOverscroll,
    page: Color,
    button: Color,
    trailerPlaying: Boolean,
    dim: State<Float>,
) {
    var allEpisodes by rememberSaveable(details.id) { mutableStateOf(false) }
    val episodes = if (allEpisodes) details.episodeList else details.episodeList.take(CollapsedEpisodes)
    val listState = rememberLazyListState()
    // Items above the trailer: the hero, the story and genres when there are any, the facts, and where to watch.
    val trailerIndex = 1 + (if (details.synopsis.isNotEmpty()) 1 else 0) + (if (details.genres.isNotEmpty()) 1 else 0) + 1 +
        (if (details.watch.isNotEmpty()) 1 else 0)
    val above = with(LocalDensity.current) { 96.dp.roundToPx() }
    LaunchedEffect(trailerPlaying) {
        if (!trailerPlaying) return@LaunchedEffect
        val info = listState.layoutInfo
        val shown = info.visibleItemsInfo.firstOrNull { it.key == "trailer" }
        // Already whole on screen: leave the page where it is.
        if (shown == null || shown.offset < 0 || shown.offset + shown.size > info.viewportEndOffset) {
            listState.animateScrollToItem(trailerIndex, -above)
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().contentWidth(max = 720.dp),
        contentPadding = PaddingValues(bottom = Space.ScreenBottom),
        overscrollEffect = overscroll,
    ) {
        item(key = "hero") { Hero(details, entry, actions.onList, actions.onTrailer, overscroll, page, button, Modifier.dimmed(dim)) }
        if (details.synopsis.isNotEmpty()) {
            item(key = "synopsis") { Synopsis(details.synopsis, Modifier.dimmed(dim).padding(horizontal = Space.Page)) }
        }
        if (details.genres.isNotEmpty()) {
            item(key = "genres") {
                Row(
                    Modifier.dimmed(dim).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // A genre is a way into the rest of the app: it opens that genre's list.
                    details.genres.forEach { genre -> YozoraFilterChip(label = genre, selected = false, onClick = { actions.onOpenGenre(genre) }) }
                }
            }
        }
        item(key = "facts") { Facts(details, Modifier.dimmed(dim).padding(horizontal = Space.Page).padding(top = 18.dp)) }
        if (details.watch.isNotEmpty()) {
            item(key = "watch") {
                Column(Modifier.dimmed(dim).padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_where_to_watch))
                    WatchLinks(details, Modifier.padding(top = Space.Header))
                }
            }
        }
        details.trailer?.let { trailer ->
            item(key = "trailer") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_trailer_section))
                    TrailerCard(trailer, trailerPlaying, actions.onTrailer, actions.onStopTrailer, Modifier.padding(horizontal = Space.Page).padding(top = Space.Header))
                }
            }
        }
        if (details.episodeList.isNotEmpty()) {
            item(key = "episodes-title") {
                SectionHeader(stringResource(R.string.details_episodes_title), Modifier.dimmed(dim).padding(top = 28.dp))
            }
            items(episodes, key = { "episode-" + it.url }, contentType = { "episode" }) { episode ->
                EpisodeRow(episode, Modifier.dimmed(dim).padding(horizontal = Space.Page).padding(top = 12.dp))
            }
            if (details.episodeList.size > CollapsedEpisodes) {
                item(key = "episodes-toggle") {
                    TextButton(
                        onClick = { allEpisodes = !allEpisodes },
                        modifier = Modifier.dimmed(dim).padding(horizontal = Space.Page - 12.dp).animateItem(),
                    ) {
                        Text(
                            if (allEpisodes) stringResource(R.string.details_fewer_episodes) else stringResource(R.string.details_all_episodes, details.episodeList.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = Yozora.colors.text,
                        )
                    }
                }
            }
        }
        if (details.cast.isNotEmpty()) {
            item(key = "cast") {
                Column(Modifier.dimmed(dim).padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_cast), actionLabel = stringResource(R.string.home_see_all), onAction = actions.onCast)
                    Cast(details.cast, actions.onCharacter, Modifier.padding(top = 14.dp))
                }
            }
        }
        if (details.related.isNotEmpty()) {
            item(key = "related") {
                Column(Modifier.dimmed(dim).padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_related), actionLabel = stringResource(R.string.home_see_all).takeIf { details.related.size > ShelfSize }, onAction = { actions.onSeeAll(TitleList.Related) })
                    PosterShelf(details.related.take(ShelfSize), 120.dp, actions.onOpenTitle, Modifier.padding(top = Space.Header))
                }
            }
        }
        if (details.similar.isNotEmpty()) {
            item(key = "similar") {
                Column(Modifier.dimmed(dim).padding(top = 28.dp)) {
                    SectionHeader(stringResource(R.string.details_similar), actionLabel = stringResource(R.string.home_see_all).takeIf { details.similar.size > ShelfSize }, onAction = { actions.onSeeAll(TitleList.Similar) })
                    PosterShelf(details.similar.take(ShelfSize), 120.dp, actions.onOpenTitle, Modifier.padding(top = Space.Header))
                }
            }
        }
    }
}

private const val CollapsedEpisodes = 3

/** How many a shelf shows before "See all". */
private const val ShelfSize = 10

/** Chips for each site AniList knows the show is on; each hands its link to the system. */
@Composable
private fun WatchLinks(details: TitleDetails, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        details.watch.forEach { link -> YozoraFilterChip(label = link.site, selected = false, onClick = { uri.openUri(link.url) }) }
    }
}

/** Steps a piece of the page back while the trailer plays; reads the animation in the draw phase, so it never recomposes. */
private fun Modifier.dimmed(alpha: State<Float>): Modifier = graphicsLayer { this.alpha = alpha.value }

/**
 * The trailer's picture at 16:9 with a play button on it. Tapping plays the trailer in this very spot: the picture is
 * swapped for the player and the rest of the page dims.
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
    Surface(
        onClick = onPlay,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        shape = RoundedCornerShape(16.dp),
        color = c.surface2,
    ) {
        Box(Modifier.aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
            // The picture rounds itself: relying on the surface's clip left square corners while the image faded in.
            Poster(url = trailer.thumbnail.orEmpty(), radius = 16.dp, modifier = Modifier.fillMaxSize())
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                // A triangle's weight sits left of its box, so it is nudged right to look centred in the circle.
                Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = OnArt, modifier = Modifier.size(28.dp).offset(x = 2.dp))
            }
        }
    }
}

/** An episode a streaming site lists: its picture, its title and the site; tapping opens it there. */
@Composable
private fun EpisodeRow(episode: StreamingEpisode, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val uri = LocalUriHandler.current
    Surface(
        onClick = { uri.openUri(episode.url) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
    ) {
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // 16 outside, 8 padding, 8 inside: concentric corners.
            Poster(url = episode.thumbnail.orEmpty(), radius = 8.dp, modifier = Modifier.width(128.dp).height(72.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    episode.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                episode.site?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.text2, modifier = Modifier.padding(top = 2.dp)) }
            }
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = c.text2, modifier = Modifier.padding(end = 8.dp).size(20.dp))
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
) {
    val c = Yozora.colors
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val configuration = LocalConfiguration.current
    val height = (configuration.screenHeightDp * 0.6f).coerceIn(400f, 560f).dp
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
                        Icon(painterResource(R.drawable.ic_star), contentDescription = null, tint = c.text, modifier = Modifier.size(16.dp))
                        Text(String.format(Locale.ROOT, "%.1f", score), style = YozoraText.Mono.copy(fontSize = 14.sp), color = c.text)
                    }
                }
                Text(facts(details), style = MaterialTheme.typography.bodyMedium, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(top = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (primary != null) {
                    val (site, url) = primary
                    Button(
                        onClick = { if (site == null) onTrailer() else uri.openUri(url) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = button, contentColor = c.onBtn),
                    ) {
                        Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (site != null) stringResource(R.string.details_watch_on, site) else stringResource(R.string.details_trailer),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SurfaceIconButton(
                        icon = if (entry != null) R.drawable.ic_check else R.drawable.ic_plus,
                        contentDescription = stringResource(if (entry != null) R.string.details_on_list else R.string.details_add_to_list),
                        onClick = onList,
                        size = 48.dp,
                    )
                } else {
                    // Nothing to play, so the list is the one thing to do here and gets the width.
                    Button(
                        onClick = onList,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = button, contentColor = c.onBtn),
                    ) {
                        MorphIcon(if (entry != null) R.drawable.ic_check else R.drawable.ic_plus, null, size = 20.dp)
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
private fun Facts(details: TitleDetails, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val rows = listOfNotNull(
        details.studio?.let { stringResource(R.string.details_studio) to it },
        details.status?.let { stringResource(R.string.details_status) to statusName(it) },
        details.source?.let { stringResource(R.string.details_source) to it },
        details.episodes?.let { stringResource(R.string.details_episodes) to it.toString() },
        details.format?.let { stringResource(R.string.details_format) to it },
    )
    if (rows.isEmpty()) return
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = c.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { (label, value) ->
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodySmall, color = c.text2)
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                color = c.text,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    // An odd last row keeps its single fact on the left, at half width like the others.
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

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
                Modifier.width(84.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = member.characterId != 0L) { onOpen(member.characterId) },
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
