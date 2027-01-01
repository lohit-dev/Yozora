package com.king_grey.yozora.ui.home.components

import com.king_grey.yozora.ui.components.IconMoves
import com.king_grey.yozora.ui.components.MotionIcon
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.data.models.Featured
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

/** Light text for anything sitting on the artwork: it is dark under the scrim in every theme. */
internal val OnArt = Color(0xFFF4F4F1)
internal val OnArtQuiet = Color(0xFFC9C9C4)

/**
 * 60% of the screen's height, but never taller than 1.2 x the hero's own width: a tablet or a phone on its side
 * would otherwise get a hero several screens wide and short of everything else. 400 to 560 dp either way.
 */
@Composable
fun heroHeight(): Dp {
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val containerWidthDp = with(density) { windowInfo.containerSize.width.toDp().value }
    val containerHeightDp = with(density) { windowInfo.containerSize.height.toDp().value }
    val byHeight = containerHeightDp * 0.6f
    val byWidth = min(containerWidthDp, MaxHeroWidth.toFloat()) * 1.2f
    return min(byHeight, byWidth).coerceIn(400f, 560f).dp
}

private const val MaxHeroWidth = 900

/** How long a page stays before the carousel moves on by itself. */
private const val AdvanceMillis = 6_000L

/** A loop of this many pages is "endless" for anyone's thumb and lets the last page flow into the first. */
private const val LoopPages = 10_000

/**
 * The top of Home: a carousel of featured shows, edge to edge behind the status bar, fading into the page.
 * Swipe, or wait: it turns by itself every few seconds unless a finger is on it or it is [autoAdvance]d off
 * (Home turns it off once the hero has scrolled away).
 * Height follows the screen (about 506 dp on the design's 844 dp phone) so short phones do not lose the shelves below it.
 */
@Composable
fun HomeHero(
    heroes: List<Featured>,
    avatar: String?,
    onOpen: (Long) -> Unit,
    onProfile: () -> Unit,
    autoAdvance: Boolean,
    modifier: Modifier = Modifier,
) {
    if (heroes.isEmpty()) return
    val c = Yozora.colors
    val height = heroHeight()
    val profileLabel = stringResource(R.string.home_profile)
    val count = heroes.size
    val loops = count > 1
    val pagerState = rememberPagerState(
        // Starts on the first show, in the middle of the loop so it can be swiped either way.
        initialPage = if (loops) LoopPages / 2 - (LoopPages / 2) % count else 0,
        pageCount = { if (loops) LoopPages else count },
    )
    // Wait for both touch flings and programmatic movement to settle before starting the next timer.
    LaunchedEffect(pagerState, loops, autoAdvance) {
        if (!loops || !autoAdvance) return@LaunchedEffect
        while (currentCoroutineContext().isActive) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            delay(AdvanceMillis.milliseconds)
            if (!pagerState.isScrollInProgress) {
                try {
                    pagerState.animateScrollToPage(
                        page = pagerState.currentPage + 1,
                        animationSpec = tween(durationMillis = Motion.Medium + 100, easing = Motion.Standard),
                    )
                } catch (cancelled: CancellationException) {
                    // A user's swipe interrupts the auto-scroll. Keep the timer alive for the next idle period.
                    if (!currentCoroutineContext().isActive) throw cancelled
                }
            }
        }
    }

    // Auto-advance can be cut off mid-slide (the screen is left, or scrolled away); nothing else would finish it.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collectLatest { moving ->
            if (!moving && abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                delay(80.milliseconds)
                pagerState.animateScrollToPage(pagerState.currentPage)
            }
        }
    }

    Box(modifier.fillMaxWidth().height(height).background(c.bg)) {
        HeroArt(heroes = heroes, pagerState = pagerState)
        // Page colour rising from the bottom: the same stops as the design's .hero .shade, measured from the top.
        // One shade over the artwork and under the text: the artwork changes beneath it, and the text stays readable.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0.08f to c.bg.copy(alpha = 0f),
                    0.32f to c.bg.copy(alpha = 0.26f),
                    0.54f to c.bg.copy(alpha = 0.62f),
                    0.74f to c.bg.copy(alpha = 0.9f),
                    0.95f to c.bg,
                    1f to c.bg,
                ),
            ),
        )
        HorizontalPager(
            state = pagerState,
            key = { it },
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            HeroText(
                entry = heroes[page % count],
                pagerState = pagerState,
                page = page,
                onOpen = onOpen,
            )
        }
        // Outside the pager: only the words change with the page. The buttons act on whichever show is in view.
        HeroActions(
            onOpen = { onOpen(heroes[pagerState.currentPage % count].id) },
            // 48 dp below leaves room for the page dots (18 dp up, 6 dp tall) with a 24 dp gap above them.
            modifier = Modifier.align(Alignment.BottomStart).padding(start = Space.Page, end = Space.Page, bottom = 48.dp),
        )
        // Keeps the status bar and the header legible over bright artwork.
        Box(
            Modifier.fillMaxWidth().height(96.dp).background(
                Brush.verticalGradient(listOf(Color(0x470B0B0A), Color(0x000B0B0A))),
            ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = Space.Page, end = Space.Page, top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_for_you), style = MaterialTheme.typography.headlineMedium, color = OnArt)
            // A native surface button around the picture, so it gets the app's standard press feedback.
            IconMoves { tap ->
                Surface(
                    onClick = onProfile,
                    modifier = Modifier.size(40.dp).semantics { contentDescription = profileLabel }.then(tap),
                    shape = CircleShape,
                    color = c.surface2,
                ) {
                    if (avatar != null) {
                        Poster(url = avatar, radius = 20.dp, modifier = Modifier.fillMaxSize())
                    } else {
                        MotionIcon(R.drawable.ic_profile, null, modifier = Modifier.padding(10.dp), size = 20.dp, tint = c.text2)
                    }
                }
            }
        }
        if (loops) {
            PageDots(
                pagerState = pagerState,
                count = count,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = Space.Page, bottom = 18.dp),
            )
        }
    }
}

/**
 * The pictures of every show stacked in one place, fixed while the pager's text slides. Each one is as visible as its
 * show is close to the page in view, so a swipe dissolves one into the next with no seam down the screen.
 */
@Composable
private fun HeroArt(heroes: List<Featured>, pagerState: PagerState) {
    val context = LocalContext.current
    val count = heroes.size
    // Only the settled page and its neighbours need decoded artwork. Keeping every featured image
    // alive as a full-screen layer makes swipes and crossfades needlessly expensive.
    val settledIndex = pagerState.settledPage % count
    // Clipped: the artwork is enlarged for its parallax and must not spill below the hero into the shelves.
    Box(Modifier.fillMaxSize().clipToBounds()) {
        heroes.forEachIndexed { index, entry ->
            val indexGap = kotlin.math.abs(index - settledIndex)
            if (min(indexGap, count - indexGap) <= 1) {
                val art = remember(entry.cover) { ImageRequest.Builder(context).data(entry.cover.ifEmpty { null }).crossfade(Motion.Medium).build() }
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        // Steeper than linear, so two neighbours never both sit at half strength and let the dark page through.
                        alpha = (1.5f * (1f - distance(pagerState, index, count))).coerceIn(0f, 1f)
                        // The words travel a whole page per swipe and the artwork a fraction of that, so it sits behind them.
                        // Enlarged by a little more than it can shift (alpha is 0 past two thirds of a page), so no edge shows.
                        scaleX = ArtGrow
                        scaleY = ArtGrow
                        translationX = signedGap(pagerState, index, count) * size.width * ArtDrift
                    },
                )
            }
        }
    }
}

/** The artwork moves this share of a page's width per page of swipe; the text moves all of it. */
private const val ArtDrift = 0.20f
private const val ArtGrow = 1.20f

/** Pages from the pager's position to show [index] (positive when it is to the right), the short way round the loop. */
private fun signedGap(pagerState: PagerState, index: Int, count: Int): Float {
    if (count < 2) return 0f
    val position = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) % count + count) % count
    var d = index - position
    if (d > count / 2f) d -= count
    if (d < -count / 2f) d += count
    return d
}

/** How many pages the pager's position is from show [index], around the loop. */
private fun distance(pagerState: PagerState, index: Int, count: Int): Float {
    val position = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) % count + count) % count
    val d = abs(position - index)
    return min(d, count - d)
}

/** The words and buttons of one show: they slide with the page and fade as it leaves. */
@Composable
private fun HeroText(entry: Featured, pagerState: PagerState, page: Int, onOpen: (Long) -> Unit) {
    val c = Yozora.colors
    // 0 when this page is the one in view, 1 or -1 a full page away; read inside the layer block so a swipe never recomposes.
    fun offset() = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

    Box(
        // The artwork and the title open the show too, not only the buttons: the whole page is a target (Fitts).
        Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onOpen(entry.id) },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                // Clear of the buttons, which stay put below while this slides: their 48 dp, the 48 under them, 16 between.
                .padding(start = Space.Page, end = Space.Page, bottom = 112.dp)
                .graphicsLayer { alpha = (1f - abs(offset()) * 1.6f).coerceIn(0f, 1f) },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                Text(stringResource(R.string.home_featured), style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp, lineHeight = 41.sp),
                color = OnArt,
                maxLines = 2,
                // A 38 sp letter carries side bearing that small text does not; 2 dp back puts the ink on the margin.
                modifier = Modifier.padding(top = 8.dp).offset(x = (-2).dp),
            )
            Text(
                text = (entry.genres.take(3) + listOfNotNull(entry.episodeMinutes?.let { stringResource(R.string.home_minutes, it) })).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun HeroActions(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        // Material's Button in the white pill look: 48 dp tall, icon then label.
        IconMoves { tap ->
            Button(
                onClick = onOpen,
                modifier = Modifier.weight(1f).height(48.dp).then(tap),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                // The play icon has air inside its box, so it takes 4 dp less padding than the label side.
                contentPadding = PaddingValues(start = 18.dp, end = 22.dp),
            ) {
                MotionIcon(R.drawable.ic_play, null, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_view), style = MaterialTheme.typography.labelLarge)
            }
        }
        SurfaceIconButton(
            icon = R.drawable.ic_more,
            contentDescription = stringResource(R.string.home_details),
            onClick = onOpen,
            size = 48.dp,
            iconSize = 22.dp,
        )
    }
}

/** Capsules that follow the finger: the dot for the page in view is wide, and the width is handed over as pages cross. */
@Composable
private fun PageDots(pagerState: PagerState, count: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.home_hero_page, pagerState.currentPage % count + 1, count)
    val spacing = with(LocalDensity.current) { 6.dp.toPx() }
    val rest = Color(0x66C9C9C4)
    Box(
        modifier
            .size(width = (6f * count + 16f + 6f * (count - 1)).dp, height = 6.dp)
            .semantics { contentDescription = description }
            // Drawn, not composed: the capsules change width every frame of a swipe, and nothing recomposes for it.
            .drawBehind {
                val dot = 6.dp.toPx()
                var x = 0f
                repeat(count) { index ->
                    val focus = focus(pagerState, index, count)
                    val width = dot + 16.dp.toPx() * focus
                    drawRoundRect(
                        color = lerp(rest, OnArt, focus),
                        topLeft = Offset(x, 0f),
                        size = Size(width, dot),
                        cornerRadius = CornerRadius(dot / 2f),
                    )
                    x += width + spacing
                }
            },
    )
}

/** 1 when dot [index] is the page in view, falling to 0 a page away, measured around the loop. */
private fun focus(pagerState: PagerState, index: Int, count: Int): Float {
    val position = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) % count + count) % count
    val distance = abs(position - index)
    return (1f - min(distance, count - distance)).coerceIn(0f, 1f)
}
