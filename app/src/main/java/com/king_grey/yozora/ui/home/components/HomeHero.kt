package com.king_grey.yozora.ui.home.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.abs
import kotlin.math.min

/** Light text for anything sitting on the artwork: it is dark under the scrim in every theme. */
internal val OnArt = Color(0xFFF4F4F1)
internal val OnArtQuiet = Color(0xFFC9C9C4)

/** How long a page stays before the carousel moves on by itself. */
private const val AdvanceMillis = 6_000L

/** The page's artwork moves this much of its own travel slower than the page, so the picture seems set back from the text. */
private const val Parallax = 0.4f

/** A loop of this many pages is "endless" for anyone's thumb and lets the last page flow into the first. */
private const val LoopPages = 10_000

/**
 * The top of Home: a carousel of featured shows, edge to edge behind the status bar, fading into the page.
 * Swipe, or wait: it turns by itself every few seconds unless a finger is on it or it is [autoAdvance]d off
 * (Home turns it off once the hero has scrolled away).
 * Height follows the screen (570 dp on the design's 844 dp phone) so short phones do not lose the shelves below it.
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
    val c = Yozora.colors
    val height = (LocalConfiguration.current.screenHeightDp * 0.675f).coerceIn(440f, 640f).dp
    val profileLabel = stringResource(R.string.home_profile)
    val count = heroes.size
    val loops = count > 1
    val pagerState = rememberPagerState(
        // Starts on the first show, in the middle of the loop so it can be swiped either way.
        initialPage = if (loops) LoopPages / 2 - (LoopPages / 2) % count else 0,
        pageCount = { if (loops) LoopPages else count },
    )
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()
    // Restarts the wait whenever a finger lets go, so a swipe is never followed straight away by another turn.
    LaunchedEffect(pagerState, loops, autoAdvance, dragged) {
        if (!loops || !autoAdvance || dragged) return@LaunchedEffect
        while (true) {
            delay(AdvanceMillis)
            pagerState.animateScrollToPage(
                page = pagerState.currentPage + 1,
                animationSpec = tween(durationMillis = Motion.Long + 200, easing = Motion.Standard),
            )
        }
    }

    Box(modifier.fillMaxWidth().height(height).background(c.bg)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            HeroPage(
                entry = heroes[page % count],
                pagerState = pagerState,
                page = page,
                onOpen = onOpen,
            )
        }
        // Keeps the status bar and the header legible over bright artwork.
        Box(
            Modifier.fillMaxWidth().height(120.dp).background(
                Brush.verticalGradient(listOf(Color(0x730B0B0A), Color(0x000B0B0A))),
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
            Surface(
                onClick = onProfile,
                modifier = Modifier.size(40.dp).semantics { contentDescription = profileLabel },
                shape = CircleShape,
                color = c.surface2,
            ) {
                if (avatar != null) {
                    Poster(url = avatar, radius = 20.dp, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(painterResource(R.drawable.ic_profile), contentDescription = null, tint = c.text2, modifier = Modifier.padding(10.dp))
                }
            }
        }
        if (loops) {
            PageDots(
                pagerState = pagerState,
                count = count,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = Space.Page, bottom = 14.dp),
            )
        }
    }
}

/** One show: artwork that trails the swipe, the page colour rising over it, and the text that fades as the page leaves. */
@Composable
private fun HeroPage(entry: Featured, pagerState: PagerState, page: Int, onOpen: (Long) -> Unit) {
    val c = Yozora.colors
    val context = LocalContext.current
    val art = remember(entry.cover) { ImageRequest.Builder(context).data(entry.cover.ifEmpty { null }).crossfade(Motion.Medium).build() }
    // 0 when this page is the one in view, 1 or -1 a full page away; read inside the layer blocks so a swipe never recomposes.
    fun offset() = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize().graphicsLayer { translationX = offset() * size.width * Parallax },
        )
        // Page colour rising from the bottom: the same stops as the design's .hero .shade, measured from the top.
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
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                // 36 dp below the buttons is where the page dots sit.
                .padding(start = Space.Page, end = Space.Page, bottom = 36.dp)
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
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Material's Button in the white pill look: 48 dp tall, icon then label.
                Button(
                    onClick = { onOpen(entry.id) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                    // The play icon has air inside its box, so it takes 4 dp less padding than the label side.
                    contentPadding = PaddingValues(start = 18.dp, end = 22.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_view), style = MaterialTheme.typography.labelLarge)
                }
                SurfaceIconButton(
                    icon = R.drawable.ic_more,
                    contentDescription = stringResource(R.string.home_details),
                    onClick = { onOpen(entry.id) },
                    size = 48.dp,
                    iconSize = 22.dp,
                )
            }
        }
    }
}

/** Capsules that follow the finger: the dot for the page in view is wide, and the width is handed over as pages cross. */
@Composable
private fun PageDots(pagerState: PagerState, count: Int, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val description = stringResource(R.string.home_hero_page, pagerState.currentPage % count + 1, count)
    Row(
        modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            // Read during composition: three tiny boxes recomposing while a page moves is cheaper than a custom layout.
            val focus = focus(pagerState, index, count)
            Box(
                Modifier
                    .height(6.dp)
                    .width((6f + 16f * focus).dp)
                    .clip(CircleShape)
                    .background(lerp(c.text2.copy(alpha = 0.4f), OnArt, focus)),
            )
        }
    }
}

/** 1 when dot [index] is the page in view, falling to 0 a page away, measured around the loop. */
private fun focus(pagerState: PagerState, index: Int, count: Int): Float {
    val position = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) % count + count) % count
    val distance = abs(position - index)
    return (1f - min(distance, count - distance)).coerceIn(0f, 1f)
}
