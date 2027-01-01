package com.king_grey.yozora.ui.home

import com.king_grey.yozora.ui.components.rememberAskToNotify
import com.king_grey.yozora.data.models.AiringEpisode
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.data.models.HomeFeed
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.YozoraPullToRefresh
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.home.components.AiringTodayRows
import com.king_grey.yozora.ui.home.components.CaughtUpFooter
import com.king_grey.yozora.ui.home.components.ContinueShelf
import com.king_grey.yozora.ui.home.components.GenreGrid
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.ui.home.components.HomeHero
import com.king_grey.yozora.ui.home.components.HomeSkeleton
import com.king_grey.yozora.ui.home.components.PosterShelf
import com.king_grey.yozora.ui.home.components.SeasonBanner
import com.king_grey.yozora.ui.home.components.SectionHeader
import com.king_grey.yozora.ui.home.components.TrendingShelf
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** How long the first reveal lasts; sections that scroll in after it just appear. */
private const val IntroMillis = 1_000L

/**
 * Home tab: a rotating carousel of featured shows as a full-bleed hero, then shelves, today's airing, the season
 * banner and genres. "See all" opens the full list. The title screen does not exist yet,
 * so show taps do nothing until it does.
 */
@Composable
fun HomeScreen(
    onOpenTitle: (Long) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiring: () -> Unit,
    onOpenSeeAll: (CatalogSource) -> Unit,
    onAllGenres: () -> Unit,
    onContinue: (titleId: Long, episode: Int) -> Unit,
    openingId: Long?,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val askToNotify = rememberAskToNotify()
    val feed = state.feed
    val c = Yozora.colors
    // Saved with the screen, like its scroll position: coming back to the tab must not play the entrance again.
    var intro by rememberSaveable { mutableStateOf(true) }
    // The reveal runs once the content exists, so a slow first load still staggers in.
    LaunchedEffect(feed != null) {
        if (feed != null) {
            delay(IntroMillis.milliseconds)
            intro = false
        }
    }
    val listState = rememberLazyListState()
    // Once the hero has scrolled away, content would run under the clock and icons; a page-coloured band keeps them legible.
    val pastHero by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val scrimAlpha = animateFloatAsState(
        targetValue = if (pastHero) 1f else 0f,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "statusScrim",
    )

    val phase = when {
        feed != null -> HomePhase.Content
        state.failed -> HomePhase.Failed
        else -> HomePhase.Loading
    }
    // Doherty: something shaped like the page is on screen immediately, then it fills in.
    Crossfade(
        targetState = phase,
        modifier = modifier.fillMaxSize().background(c.bg),
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "homePhase",
    ) { shown ->
        when (shown) {
            HomePhase.Loading -> HomeSkeleton()
            HomePhase.Failed -> Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.home_error_title),
                    body = stringResource(R.string.home_error_body),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = viewModel::refresh,
                )
            }
            HomePhase.Content -> if (feed != null) {
                HomeContent(
                    state = state,
                    feed = feed,
                    intro = intro,
                    listState = listState,
                    scrimAlpha = scrimAlpha,
                    pastHero = pastHero,
                    zone = viewModel.zone,
                    onRefresh = viewModel::refresh,
                    onToggleReminder = { episode ->
                        if (episode.id !in state.reminders) askToNotify()
                        viewModel.toggleReminder(episode)
                    },
                    onOpenTitle = onOpenTitle,
                    onRemoveContinue = viewModel::removeFromContinue,
                    onOpenProfile = onOpenProfile,
                    onOpenLibrary = onOpenLibrary,
                    onOpenSearch = onOpenSearch,
                    onOpenAiring = onOpenAiring,
                    onOpenSeeAll = onOpenSeeAll,
                    onAllGenres = onAllGenres,
                    onContinue = onContinue,
                    openingId = openingId,
                )
            }
        }
    }
}

/** Home is long and mostly artwork, so its sections get more air than a settings or list screen. */
internal val SectionGap = 28.dp

private enum class HomePhase { Loading, Failed, Content }

@Composable
private fun HomeContent(
    state: HomeUiState,
    feed: HomeFeed,
    intro: Boolean,
    listState: LazyListState,
    scrimAlpha: State<Float>,
    pastHero: Boolean,
    zone: ZoneId,
    onRefresh: () -> Unit,
    onToggleReminder: (AiringEpisode) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onRemoveContinue: (Long) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiring: () -> Unit,
    onOpenSeeAll: (CatalogSource) -> Unit,
    onAllGenres: () -> Unit,
    onContinue: (titleId: Long, episode: Int) -> Unit,
    openingId: Long?,
) {
    YozoraPullToRefresh(refreshing = state.refreshing, onRefresh = onRefresh, belowStatusBar = true) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().contentWidth(max = 900.dp),
            contentPadding = PaddingValues(bottom = Space.ScreenBottom),
        ) {
            item(key = "hero", contentType = "hero") {
                HomeHero(
                    heroes = feed.heroes,
                    avatar = state.avatar,
                    onOpen = onOpenTitle,
                    onProfile = onOpenProfile,
                    // Turning pages nobody can see only wastes frames.
                    autoAdvance = !pastHero,
                )
            }
            if (state.continueWatching.isNotEmpty()) {
                section("continue", intro, 0, Modifier.padding(top = Space.Header)) {
                    SectionHeader(
                        title = stringResource(R.string.home_continue_watching),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onOpenLibrary,
                    )
                    ContinueShelf(state.continueWatching, onContinue, openingId, onRemoveContinue, Modifier.padding(top = Space.Header))
                }
            }
            section("trending", intro, 1, Modifier.padding(top = SectionGap)) {
                SectionHeader(
                    title = stringResource(R.string.home_trending),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = { onOpenSeeAll(CatalogSource.Trending) },
                )
                TrendingShelf(feed.trending, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            if (state.airingToday.isNotEmpty()) {
                section("airing", intro, 2, Modifier.padding(top = SectionGap)) {
                    SectionHeader(
                        title = stringResource(R.string.home_airing_today),
                        actionLabel = stringResource(R.string.home_airing_link),
                        onAction = onOpenAiring,
                    )
                    AiringTodayRows(state.airingToday, state.now, zone, state.reminders, onToggleReminder, onOpenTitle, Modifier)
                }
            }
            section("because", intro, 3, Modifier.padding(top = SectionGap)) {
                SectionHeader(
                    title = feed.recommendedFor?.let { stringResource(R.string.home_because, it) } ?: stringResource(R.string.home_popular),
                    // A personalised shelf already shows every pick; only the generic popular one has more behind it.
                    actionLabel = if (feed.recommendedFor == null) stringResource(R.string.home_see_all) else null,
                    onAction = { onOpenSeeAll(CatalogSource.Popular) },
                )
                PosterShelf(feed.recommended, 120.dp, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            section("season", intro, 4, Modifier.padding(top = SectionGap)) {
                SeasonBanner(feed.season, onClick = { onOpenSeeAll(CatalogSource.CurrentSeason) })
            }
            section("genres", intro, 5, Modifier.padding(top = SectionGap)) {
                SectionHeader(
                    title = stringResource(R.string.home_browse_genre),
                    actionLabel = stringResource(R.string.search_all_genres),
                    onAction = onAllGenres,
                )
                GenreGrid(feed.genres, onOpen = { onOpenSeeAll(CatalogSource.Genre(it.name)) }, modifier = Modifier.padding(top = Space.Header))
            }
            section("top", intro, 6, Modifier.padding(top = SectionGap)) {
                SectionHeader(
                    title = stringResource(R.string.home_top_rated),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = { onOpenSeeAll(CatalogSource.TopRated) },
                )
                PosterShelf(feed.topRated, 120.dp, onOpenTitle, Modifier.padding(top = Space.Header))
            }
            section("end", intro, 7, Modifier.padding(top = SectionGap)) {
                CaughtUpFooter(cover = R.drawable.moon_mountain_no_bg, onBrowse = onOpenSearch)
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopCenter).graphicsLayer { alpha = scrimAlpha.value })
    }
}

/** The page colour fading out from the top edge: enough behind the clock to read it, and gone before it hides the content. */
@Composable
private fun StatusBarScrim(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier.fillMaxWidth().height(bar + 20.dp).background(
            Brush.verticalGradient(
                0f to c.bg.copy(alpha = 0.72f),
                0.6f to c.bg.copy(alpha = 0.4f),
                1f to c.bg.copy(alpha = 0f),
            ),
        ),
    )
}

private fun LazyListScope.section(
    key: String,
    intro: Boolean,
    index: Int,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = item(key = key, contentType = "section") {
    // Sections rise in one after another on first load, never again as they scroll into view.
    // Translation only: the skeleton has just crossfaded to the same shapes, so fading again would flash.
    Enter(delayMs = Motion.stagger(index), enabled = intro, fade = false, rise = 16.dp, modifier = modifier) {
        Column(content = content)
    }
}
