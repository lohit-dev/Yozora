package com.king_grey.yozora.ui.seeall

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.columnFraction
import com.king_grey.yozora.ui.components.parallaxX
import com.king_grey.yozora.ui.components.pressable
import com.king_grey.yozora.ui.home.label
import com.king_grey.yozora.ui.seeall.components.SeeAllSkeleton
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** First reveal only: the first rows rise in one after another, later pages just appear. */
private const val IntroMillis = 900L
private const val IntroRows = 8

/** How far a picture slides sideways inside its frame from the top of the list to the bottom. */
private val RowParallax = 5.dp
private val GridParallax = 8.dp

/** Start loading the next page when this many items are left below the last visible one. */
private const val PrefetchDistance = 6

/** A long list behind a "See all" link: Trending, Popular, Top rated, this season or one genre. */
@Composable
fun SeeAllScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeeAllViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    SeeAllContent(
        state = state,
        onBack = onBack,
        onSelectSort = viewModel::selectSort,
        onLoadMore = viewModel::loadMore,
        onOpenTitle = onOpenTitle,
        modifier = modifier,
    )
}

private enum class Phase { Loading, Failed, Content }

@Composable
private fun SeeAllContent(
    state: SeeAllUiState,
    onBack: () -> Unit,
    onSelectSort: (CatalogSort) -> Unit,
    onLoadMore: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val grid = !state.source.ranked
    val order = state.sort ?: state.source.defaultSort
    // Saved with the screen: coming back from the title screen must not play the entrance again.
    var intro by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(state.loading) {
        if (!state.loading) {
            delay(IntroMillis.milliseconds)
            intro = false
        }
    }
    val phase = when {
        state.failed -> Phase.Failed
        state.loading -> Phase.Loading
        else -> Phase.Content
    }

    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth()) {
            SeeAllHeader(title = title(state.source, order), caption = caption(state, order), onBack = onBack)
        }
        Box(Modifier.contentWidth()) {
            SortChips(sorts = state.source.sorts, selected = order, onSelect = onSelectSort, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
        }
        Crossfade(
            targetState = phase,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            animationSpec = tween(Motion.Medium, easing = Motion.Standard),
            label = "seeAllPhase",
        ) { shown ->
            when (shown) {
                Phase.Loading -> SeeAllSkeleton(grid = grid)
                Phase.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.see_all_error_title),
                        body = stringResource(R.string.see_all_error_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = onLoadMore,
                    )
                }
                Phase.Content -> if (grid) {
                    PosterGrid(state, intro, onLoadMore, onOpenTitle)
                } else {
                    RankedList(state, intro, onLoadMore, onOpenTitle)
                }
            }
        }
    }
}

/** A ranked list is named for the order it is in, so switching the chip renames the page with it. */
@Composable
private fun title(source: CatalogSource, order: CatalogSort): String = when {
    source.ranked -> stringResource(
        when (order) {
            CatalogSort.Popular -> R.string.home_popular
            CatalogSort.TopRated -> R.string.home_top_rated
            else -> R.string.home_trending
        },
    )
    source == CatalogSource.CurrentSeason -> {
        val today = remember { LocalDate.now() }
        stringResource(R.string.home_season_name, stringResource(Season.of(today).label()), today.year)
    }
    source is CatalogSource.Genre -> source.name
    else -> ""
}

@Composable
private fun caption(state: SeeAllUiState, order: CatalogSort): String? = when {
    state.source.ranked -> stringResource(
        when (order) {
            CatalogSort.Popular -> R.string.see_all_popular_caption
            CatalogSort.TopRated -> R.string.see_all_top_caption
            else -> R.string.see_all_trending_caption
        },
    )
    // The count is only known once the first page is in.
    state.total > 0 -> stringResource(R.string.see_all_titles, NumberFormat.getIntegerInstance().format(state.total))
    else -> null
}

/** Back, a title and one quiet line under it; the same 56 dp and 20 dp arrow position as Appearance. */
@Composable
private fun SeeAllHeader(title: String, caption: String?, onBack: () -> Unit) {
    val c = Yozora.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = c.text, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.padding(start = 4.dp).weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (caption != null) {
                Text(text = caption, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
        }
    }
}

@StringRes
private fun CatalogSort.label(): Int = when (this) {
    CatalogSort.Trending -> R.string.sort_trending
    CatalogSort.Popular -> R.string.sort_popular
    CatalogSort.TopRated -> R.string.sort_top_rated
    CatalogSort.New -> R.string.sort_new
    CatalogSort.Title -> R.string.sort_az
}

@Composable
private fun SortChips(sorts: List<CatalogSort>, selected: CatalogSort, onSelect: (CatalogSort) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sorts.forEach { sort ->
            YozoraFilterChip(label = stringResource(sort.label()), selected = sort == selected, onClick = { onSelect(sort) })
        }
    }
}

/** Trending, Popular, Top rated: the order is the point, so every row carries its rank. */
@Composable
private fun RankedList(state: SeeAllUiState, intro: Boolean, onLoadMore: () -> Unit, onOpenTitle: (Long) -> Unit) {
    val listState = rememberLazyListState()
    PrefetchWhenNearEnd(listState, state, onLoadMore)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().contentWidth(max = 900.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = Space.ScreenBottom),
    ) {
        itemsIndexed(state.items, key = { _, title -> title.id }, contentType = { _, _ -> "row" }) { index, title ->
            Enter(delayMs = Motion.stagger(index), enabled = intro && index < IntroRows, fade = false, rise = 16.dp) {
                RankedRow(
                    rank = index + 1,
                    title = title,
                    onClick = { onOpenTitle(title.id) },
                    imageModifier = Modifier.parallaxX(RowParallax) { listState.columnFraction(title.id) },
                )
            }
        }
        item(key = "footer", contentType = "footer") { Footer(state, onLoadMore) }
    }
}

/** A native list item in the design's layout: rank, poster, then title and its quiet line. */
@Composable
private fun RankedRow(rank: Int, title: HomeTitle, onClick: () -> Unit, imageModifier: Modifier) {
    val c = Yozora.colors
    ListItem(
        modifier = Modifier
            // 4 dp here plus the 16 dp ListItem pads itself puts the rank on the 20 dp page margin.
            .padding(horizontal = 4.dp)
            // Poster corner 12 plus the 8 dp ListItem padding keeps the row's shape concentric with it.
            .clip(RoundedCornerShape(20.dp))
            .pressable(onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rank.toString(),
                    style = YozoraText.Mono.copy(fontSize = 20.sp, lineHeight = 24.sp),
                    color = c.text2,
                    modifier = Modifier.width(28.dp),
                )
                Poster(url = title.cover, radius = 12.dp, modifier = Modifier.size(width = 64.dp, height = 92.dp), imageModifier = imageModifier)
            }
        },
        headlineContent = {
            Text(
                text = title.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 21.sp),
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(text = title.meta, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = c.text2, maxLines = 1)
        },
    )
}

/** This season and genres: posters in a grid that adds columns on wide screens, like Library. */
@Composable
private fun PosterGrid(state: SeeAllUiState, intro: Boolean, onLoadMore: () -> Unit, onOpenTitle: (Long) -> Unit) {
    val gridState = rememberLazyGridState()
    PrefetchWhenNearEnd(gridState, state, onLoadMore)
    LazyVerticalGrid(
        state = gridState,
        columns = MinColumns(minCellWidth = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 14.dp, bottom = Space.ScreenBottom),
        horizontalArrangement = Arrangement.spacedBy(Space.Gap),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        itemsIndexed(state.items, key = { _, title -> title.id }, contentType = { _, _ -> "poster" }) { index, title ->
            Enter(delayMs = Motion.stagger(index), enabled = intro && index < IntroRows, fade = false, rise = 16.dp) {
                PosterCard(
                    cover = title.cover,
                    title = title.title,
                    meta = title.meta,
                    onClick = { onOpenTitle(title.id) },
                    imageModifier = Modifier.parallaxX(GridParallax) { gridState.columnFraction(title.id) },
                )
            }
        }
        item(key = "footer", span = { GridItemSpan(maxLineSpan) }, contentType = "footer") { Footer(state, onLoadMore) }
    }
}

/** A fixed-height strip under the list, so the spinner appearing never moves the rows above it. */
@Composable
private fun Footer(state: SeeAllUiState, onRetry: () -> Unit) {
    val c = Yozora.colors
    Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
        when {
            state.moreFailed -> TextButton(onClick = onRetry) {
                Text(stringResource(R.string.see_all_more_failed), style = MaterialTheme.typography.labelLarge, color = c.text)
            }
            state.loadingMore -> CircularProgressIndicator(Modifier.size(24.dp), color = c.text2, strokeWidth = 2.dp)
            else -> Spacer(Modifier.size(0.dp))
        }
    }
}

/** Asks for the next page while the user is still [PrefetchDistance] items from the bottom, so there is no wait at the end. */
@Composable
private fun PrefetchWhenNearEnd(listState: LazyListState, state: SeeAllUiState, onLoadMore: () -> Unit) {
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - PrefetchDistance
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.hasNext, state.loadingMore, state.moreFailed) {
        if (nearEnd && state.hasNext && !state.loadingMore && !state.moreFailed) onLoadMore()
    }
}

@Composable
private fun PrefetchWhenNearEnd(gridState: LazyGridState, state: SeeAllUiState, onLoadMore: () -> Unit) {
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - PrefetchDistance
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.hasNext, state.loadingMore, state.moreFailed) {
        if (nearEnd && state.hasNext && !state.loadingMore && !state.moreFailed) onLoadMore()
    }
}
