package com.king_grey.yozora.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.king_grey.yozora.data.models.CatalogSort
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.ui.components.SurfaceIconButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.ui.home.components.PosterShelf
import androidx.compose.ui.layout.layout
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat

private const val PrefetchDistance = 6

/** White on artwork whatever the theme, like the Home hero. */
private val OnArt = Color(0xFFF4F4F1)

private enum class Phase { Idle, Loading, Failed, Empty, Results }

/**
 * Search tab, as designed: the title and a field, then recent searches, trending and genre tiles while nothing is typed;
 * typing swaps them for a poster grid of matches that follows the keys after a short pause.
 */
@Composable
fun SearchScreen(
    onOpenTitle: (Long) -> Unit,
    onOpenGenre: (String) -> Unit,
    onSeeAll: (CatalogSource) -> Unit,
    onAllGenres: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val c = Yozora.colors
    val focus = LocalFocusManager.current
    val phase = when {
        state.idle -> Phase.Idle
        state.failed -> Phase.Failed
        state.loading -> Phase.Loading
        state.items.isEmpty() -> Phase.Empty
        else -> Phase.Results
    }
    // Back out of results to the start of search, like the arrow in the design.
    // Typing, or any filter on, is a search: the title gives way to the back arrow, as in the design.
    val typing = state.query.isNotEmpty() || state.filters.active
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val leave = {
        focus.clearFocus()
        viewModel.onQueryChange("")
        viewModel.setFilters(SearchFilters())
    }
    BackHandler(enabled = typing, onBack = leave)
    if (showFilters) {
        FiltersSheet(
            current = state.filters,
            count = viewModel::count,
            onApply = { next ->
                viewModel.setFilters(next)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth(max = 900.dp)) {
            Column(Modifier.padding(horizontal = Space.Page)) {
                if (typing) {
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        SurfaceIconButton(R.drawable.ic_back, stringResource(R.string.back), leave, size = 44.dp, iconSize = 24.dp)
                        SearchField(state.query, viewModel::onQueryChange, onSearch = { focus.clearFocus(); viewModel.commit() }, height = 48.dp, modifier = Modifier.weight(1f))
                        FilterButton(state.filters.count, 48.dp) { showFilters = true }
                    }
                } else {
                    Text(
                        stringResource(R.string.tab_search),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                        color = c.text,
                        modifier = Modifier.padding(top = 16.dp).semantics { heading() },
                    )
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        SearchField(state.query, viewModel::onQueryChange, onSearch = { focus.clearFocus(); viewModel.commit() }, height = 52.dp, modifier = Modifier.weight(1f))
                        FilterButton(0, 52.dp) { showFilters = true }
                    }
                }
            }
        }
        Crossfade(
            targetState = phase,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            animationSpec = tween(Motion.Medium, easing = Motion.Standard),
            label = "searchPhase",
        ) { shown ->
            when (shown) {
                Phase.Idle -> Idle(state, viewModel, onOpenTitle, onOpenGenre, onSeeAll, onAllGenres)
                Phase.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = c.text2, strokeWidth = 2.dp)
                }
                Phase.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.search_error_title),
                        body = stringResource(R.string.see_all_error_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = viewModel::loadMore,
                    )
                }
                Phase.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.search_empty_title),
                        body = if (state.query.isBlank()) stringResource(R.string.search_empty_filters) else stringResource(R.string.search_empty_body, state.query.trim()),
                    )
                }
                Phase.Results -> Results(state, viewModel::loadMore, viewModel::setFilters) { id ->
                    viewModel.commit()
                    onOpenTitle(id)
                }
            }
        }
    }
}

/** The design's field: 16 dp corner on the surface colour with a hairline, a search icon, and a clear button once typing. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit, height: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val focus = remember { FocusRequester() }
    // Once per visit to the tab, not on every return from a show's page.
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked) {
            asked = true
            focus.requestFocus()
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.text.copy(alpha = 0.10f)),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = c.text2, modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = c.text2, maxLines = 1)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                    cursorBrush = SolidColor(c.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty(), enter = scaleIn(spring(stiffness = Spring.StiffnessMedium), initialScale = 0.5f) + fadeIn(), exit = scaleOut(targetScale = 0.5f) + fadeOut()) {
                Surface(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp), shape = CircleShape, color = Color.Transparent) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.library_search_clear), tint = c.text2, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionRow(title: String, action: String? = null, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        if (action != null) {
            Text(
                action,
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Idle(
    state: SearchUiState,
    viewModel: SearchViewModel,
    onOpenTitle: (Long) -> Unit,
    onOpenGenre: (String) -> Unit,
    onSeeAll: (CatalogSource) -> Unit,
    onAllGenres: () -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.contentWidth(max = 900.dp).fillMaxSize().fadeTop(scroll).verticalScroll(scroll)
                .padding(horizontal = Space.Page).padding(top = 8.dp, bottom = Space.ScreenBottom),
        ) {
            if (state.recent.isNotEmpty()) {
                SectionRow(stringResource(R.string.search_recent), stringResource(R.string.search_clear_recent), viewModel::clearRecent, Modifier.padding(top = 16.dp))
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recent.forEach { text -> YozoraFilterChip(label = text, selected = false, onClick = { viewModel.onQueryChange(text) }) }
                }
            }
            if (state.trending.isNotEmpty()) {
                SectionRow(stringResource(R.string.search_trending), modifier = Modifier.padding(top = 28.dp))
                Column(Modifier.padding(top = 6.dp)) {
                    state.trending.forEach { title -> TrendingRow(title) { onOpenTitle(title.id) } }
                }
            }
            SectionRow(stringResource(R.string.search_genres), stringResource(R.string.search_all_genres), onAllGenres, Modifier.padding(top = 24.dp))
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchGenres.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { genre ->
                            GenreTile(genre, state.genreCovers[genre], { onOpenGenre(genre) }, Modifier.weight(1f))
                        }
                    }
                }
            }
            if (state.airing.isNotEmpty()) {
                SectionRow(stringResource(R.string.search_airing), stringResource(R.string.home_see_all), { onSeeAll(CatalogSource.CurrentSeason) }, Modifier.padding(top = 28.dp))
                ShelfBleed { PosterShelf(state.airing, 108.dp, onOpenTitle, Modifier.padding(top = 12.dp)) }
            }
            if (state.popular.isNotEmpty()) {
                SectionRow(stringResource(R.string.search_popular), stringResource(R.string.home_see_all), { onSeeAll(CatalogSource.Popular) }, Modifier.padding(top = 28.dp))
                ShelfBleed { PosterShelf(state.popular, 108.dp, onOpenTitle, Modifier.padding(top = 12.dp)) }
            }
        }
    }
}

/** Poster, name and what kind of show it is; the whole row opens the show. */
@Composable
private fun TrendingRow(title: HomeTitle, onClick: () -> Unit) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(url = title.cover, radius = 12.dp, modifier = Modifier.width(64.dp).height(92.dp))
        Column(Modifier.weight(1f)) {
            Text(title.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(title.meta, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** 2:1 tile: the genre's most popular poster under a 45% black wash, the name bottom left. */
@Composable
internal fun GenreTile(genre: String, cover: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Surface(onClick = onClick, modifier = modifier.aspectRatio(2f), shape = RoundedCornerShape(14.dp), color = c.surface2) {
        Box {
            if (cover != null) {
                Poster(url = cover, radius = 0.dp, modifier = Modifier.fillMaxSize())
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (cover != null) 0.45f else 0f)))
            Text(
                genre,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (cover != null) OnArt else c.text,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 12.dp),
            )
        }
    }
}

/** A shelf runs to the screen edges: it takes back the page's side padding, and PosterShelf adds its own. */
@Composable
private fun ShelfBleed(content: @Composable () -> Unit) {
    Box(Modifier.layout { measurable, constraints ->
        val bleed = Space.Page.roundToPx()
        val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + bleed * 2, minWidth = constraints.maxWidth + bleed * 2))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
    }) { content() }
}

@Composable
private fun Results(state: SearchUiState, onLoadMore: () -> Unit, onFilters: (SearchFilters) -> Unit, onOpenTitle: (Long) -> Unit) {
    val c = Yozora.colors
    val gridState = rememberLazyGridState()
    PrefetchWhenNearEnd(gridState, state, onLoadMore)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            state = gridState,
            columns = MinColumns(minCellWidth = 104.dp),
            modifier = Modifier.contentWidth(max = 900.dp).fillMaxSize().fadeTop(gridState),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 16.dp, bottom = Space.ScreenBottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.filters.active) {
                item(key = "applied", span = { GridItemSpan(maxLineSpan) }, contentType = "applied") {
                    AppliedFilters(state.filters, onFilters)
                }
            }
            item(key = "count", span = { GridItemSpan(maxLineSpan) }, contentType = "count") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(NumberFormat.getIntegerInstance().format(state.total), style = YozoraText.Mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = c.text)
                        Text(stringResource(R.string.search_results), style = MaterialTheme.typography.bodySmall, color = c.text2)
                    }
                    SortMenu(state.filters.sort, bestMatch = state.query.isNotBlank()) { onFilters(state.filters.copy(sort = it)) }
                }
            }
            itemsIndexed(state.items, key = { _, title -> title.id }, contentType = { _, _ -> "poster" }) { _, title ->
                PosterCard(
                    cover = title.cover,
                    title = title.title,
                    meta = title.meta,
                    onClick = { onOpenTitle(title.id) },
                    sharedId = title.id,
                )
            }
            item(key = "footer", span = { GridItemSpan(maxLineSpan) }, contentType = "footer") {
                Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                    when {
                        state.moreFailed -> TextButton(onClick = onLoadMore) {
                            Text(stringResource(R.string.see_all_more_failed), style = MaterialTheme.typography.labelLarge, color = c.text)
                        }
                        state.loadingMore -> CircularProgressIndicator(Modifier.size(24.dp), color = c.text2, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

/** The design's Filters button, with a badge counting what is on. */
@Composable
private fun FilterButton(count: Int, size: Dp, onClick: () -> Unit) {
    val c = Yozora.colors
    Box {
        SurfaceIconButton(R.drawable.ic_filter, stringResource(R.string.filters_open), onClick, size = size, iconSize = 22.dp)
        // Pops in and out with a spring, so a filter being set is acknowledged where the eye already is.
        val scale by animateFloatAsState(
            if (count > 0) 1f else 0f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "filterBadge",
        )
        if (scale > 0.01f) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-2).dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp).clip(CircleShape).background(c.btn).padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(count.coerceAtLeast(1).toString(), style = YozoraText.Mono.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = c.onBtn)
            }
        }
    }
}

/** One chip per filter that is on, each with a cross that turns just that one off. */
@Composable
private fun AppliedFilters(filters: SearchFilters, onChange: (SearchFilters) -> Unit) {
    val chips = buildList {
        filters.genres.sorted().forEach { genre -> add(genre to { onChange(filters.copy(genres = filters.genres - genre)) }) }
        filters.season?.let { add((if (it == Season.Fall) "Autumn" else it.name) to { onChange(filters.copy(season = null)) }) }
        filters.format?.let { add(it.label to { onChange(filters.copy(format = null)) }) }
        filters.years?.let { add("${it.first} \u2013 ${it.last}" to { onChange(filters.copy(years = null)) }) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEach { (label, remove) -> RemovableChip(label, remove) }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    val c = Yozora.colors
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilterChip(
            selected = true,
            onClick = onRemove,
            modifier = Modifier.height(32.dp),
            shape = CircleShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.btn, selectedLabelColor = c.onBtn, selectedTrailingIconColor = c.onBtn),
            label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
            trailingIcon = {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.filters_remove, label), modifier = Modifier.size(16.dp))
            },
        )
    }
}

/** "Most popular v": the order of the results, picked from a small menu. */
@Composable
private fun SortMenu(sort: CatalogSort?, bestMatch: Boolean, onPick: (CatalogSort?) -> Unit) {
    val c = Yozora.colors
    var open by remember { mutableStateOf(false) }
    fun label(option: CatalogSort?): Int = when (option) {
        null -> R.string.search_sort_match
        CatalogSort.Popular, CatalogSort.Trending -> R.string.sort_popular
        CatalogSort.TopRated -> R.string.sort_top_rated
        CatalogSort.New -> R.string.sort_new
        CatalogSort.Title -> R.string.sort_az
    }
    val shown = if (sort == null && !bestMatch) CatalogSort.Popular else sort
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable { open = true }.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(label(shown)), style = MaterialTheme.typography.bodySmall, color = c.text2)
            val turn by animateFloatAsState(if (open) 270f else 90f, tween(Motion.Short, easing = Motion.Standard), label = "sortArrow")
            Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = c.text2, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = turn })
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface2) {
            val all = (if (bestMatch) listOf<CatalogSort?>(null, CatalogSort.Popular) else listOf<CatalogSort?>(CatalogSort.Popular)) + listOf(CatalogSort.TopRated, CatalogSort.New, CatalogSort.Title)
            all.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(label(option)), style = MaterialTheme.typography.bodyMedium, color = if (option == shown) c.text else c.text2) },
                    onClick = {
                        open = false
                        onPick(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun PrefetchWhenNearEnd(gridState: LazyGridState, state: SearchUiState, onLoadMore: () -> Unit) {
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
