package com.king_grey.yozora.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.home.components.AiringTodayRows
import com.king_grey.yozora.ui.home.components.CaughtUpFooter
import com.king_grey.yozora.ui.home.components.ContinueShelf
import com.king_grey.yozora.ui.home.components.GenreGrid
import com.king_grey.yozora.ui.home.components.HomeHero
import com.king_grey.yozora.ui.home.components.PosterShelf
import com.king_grey.yozora.ui.home.components.SeasonBanner
import com.king_grey.yozora.ui.home.components.SectionHeader
import com.king_grey.yozora.ui.home.components.TrendingShelf
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** How long the first reveal lasts; sections that scroll in after it just appear. */
private const val IntroMillis = 1_000L

/**
 * Home tab: the show you were watching as a full-bleed hero, then shelves, today's airing, the season
 * banner and genres. Nothing here is a dead end yet: the title screen and "see all" lists do not exist,
 * so those taps go to the nearest tab that does (Library, Search, Airing) or open the show.
 */
@Composable
fun HomeScreen(
    onOpenTitle: (Long) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiring: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val feed = state.feed
    val c = Yozora.colors
    var intro by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(IntroMillis.milliseconds)
        intro = false
    }
    val listState = rememberLazyListState()
    // Once the hero has scrolled away, content would run under the clock and icons; a page-coloured band keeps them legible.
    val pastHero by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (pastHero) 1f else 0f,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "statusScrim",
    )

    if (feed == null) {
        if (state.failed) {
            Box(modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.home_error_title),
                    body = stringResource(R.string.home_error_body),
                )
            }
        } else {
            // Nothing to draw yet; the page colour keeps the tab from flashing.
            Spacer(modifier.fillMaxSize().background(c.bg))
        }
        return
    }
    val hero = feed.hero

    Box(modifier.fillMaxSize().background(c.bg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().contentWidth(max = 900.dp),
            contentPadding = PaddingValues(bottom = Space.ScreenBottom),
        ) {
            item(key = "hero") {
                HomeHero(
                    entry = hero,
                    avatar = state.avatar,
                    onResume = { onOpenTitle(hero.id) },
                    onDetails = { onOpenTitle(hero.id) },
                    onProfile = onOpenProfile,
                )
            }
            if (feed.continueWatching.isNotEmpty()) {
                section("continue", intro, 0, Modifier.padding(top = Space.Header)) {
                    SectionHeader(
                        title = stringResource(R.string.home_continue_watching),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onOpenLibrary,
                    )
                    ContinueShelf(feed.continueWatching, onOpenTitle, Modifier.padding(top = Space.Header))
                }
            }
            section("trending", intro, 1, Modifier.padding(top = Space.Section)) {
                SectionHeader(
                    title = stringResource(R.string.home_trending),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onOpenSearch,
                )
                TrendingShelf(feed.trending, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            if (state.airingToday.isNotEmpty()) {
                section("airing", intro, 2, Modifier.padding(top = Space.Section)) {
                    SectionHeader(
                        title = stringResource(R.string.home_airing_today),
                        actionLabel = stringResource(R.string.home_airing_link),
                        onAction = onOpenAiring,
                    )
                    AiringTodayRows(state.airingToday, state.now, viewModel.zone, onOpenTitle, Modifier)
                }
            }
            section("because", intro, 3, Modifier.padding(top = Space.Section)) {
                SectionHeader(
                    title = feed.recommendedFor?.let { stringResource(R.string.home_because, it) } ?: stringResource(R.string.home_popular),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onOpenSearch,
                )
                PosterShelf(feed.recommended, 120.dp, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            section("season", intro, 4, Modifier.padding(top = Space.Section)) {
                SeasonBanner(feed.season, onClick = onOpenSearch)
            }
            section("genres", intro, 5, Modifier.padding(top = Space.Section)) {
                SectionHeader(title = stringResource(R.string.home_browse_genre))
                GenreGrid(feed.genres, onOpen = { onOpenSearch() }, modifier = Modifier.padding(top = Space.Header))
            }
            section("top", intro, 6, Modifier.padding(top = Space.Section)) {
                SectionHeader(
                    title = stringResource(R.string.home_top_rated),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onOpenSearch,
                )
                PosterShelf(feed.topRated, 110.dp, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            section("end", intro, 7, Modifier.padding(top = Space.Section)) {
                CaughtUpFooter(cover = R.drawable.moon_mountain, onBrowse = onOpenSearch)
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopCenter).graphicsLayer { alpha = scrimAlpha })
    }
}

/** Solid under the status bar, then a short fade, in the page colour. */
@Composable
private fun StatusBarScrim(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(c.bg.copy(alpha = 0.94f)))
        Box(
            Modifier.fillMaxWidth().height(14.dp).background(
                Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.94f), c.bg.copy(alpha = 0f))),
            ),
        )
    }
}

private fun LazyListScope.section(
    key: String,
    intro: Boolean,
    index: Int,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = item(key = key, contentType = "section") {
    // Sections rise in one after another on first load, never again as they scroll into view.
    Enter(delayMs = 80 + index * 70, enabled = intro, modifier = modifier) {
        Column(content = content)
    }
}
