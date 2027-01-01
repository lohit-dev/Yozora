package com.king_grey.yozora.ui.sources

import com.king_grey.yozora.data.models.CurrentSettings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.alpha
import com.king_grey.yozora.ui.components.LocalIconTaps
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.components.rememberIconTaps
import com.king_grey.yozora.ui.downloads.DownloadNote
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.components.fadeEdges
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.downloads.DownloadButton
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.WatchedBar
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

private const val RangeSize = 50

/** A show's episodes: as rows with pictures, rows with numbers when there are none, or a grid of numbers. */
@Composable
fun SourceShowScreen(
    show: SourceShowUi,
    sources: List<SourceUi>,
    selectedSource: String,
    loading: Boolean,
    error: String?,
    loadingEpisode: SourceEpisodeUi?,
    onSelectSource: (String) -> Unit,
    onPlay: (String, SourceEpisodeUi) -> Unit,
    onChoose: (String, SourceEpisodeUi) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
    /** Everything saved or being saved. */
    downloads: List<AnimeDownloadRecord>,
    onDownload: (String, SourceEpisodeUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    // Sources disagree on order; the screen always starts from episode one.
    val ordered = show.episodes.sortedBy { it.number }
    val ranges = ordered.chunked(RangeSize)
    // The first episode not watched yet is the one the screen opens on.
    val next = ordered.firstOrNull { !it.watched }
    val nextRange = ranges.indexOfFirst { range -> range.any { it.url == next?.url } }.coerceAtLeast(0)
    // Nothing is pointed out on a show that has not been started.
    val marked = next?.takeIf { ordered.any { it.watched } }
    var range by rememberSaveable(show.id) { mutableIntStateOf(nextRange) }
    var reversed by rememberSaveable { mutableStateOf(false) }
    var numbers by rememberSaveable { mutableStateOf(false) }
    val inRange = ranges.getOrElse(range) { emptyList() }
    val shown = if (reversed) inRange.asReversed() else inRange
    val pictures = ordered.any { it.thumbnail.isNotEmpty() }
    val grid = rememberLazyGridState()

    // The list is placed when it changes, never on the way back to it, so returning keeps the reader's place.
    var placed by rememberSaveable(show.id) { mutableStateOf("") }
    LaunchedEffect(show.id, range, reversed, numbers) {
        val now = "$range|$reversed|$numbers"
        if (placed == now) return@LaunchedEffect
        placed = now
        val target = shown.indexOfFirst { it.url == next?.url }
        // One watched episode stays visible above, so it reads as a list that goes on.
        grid.scrollToItem(if (target > 0 && !numbers) target - 1 else 0)
    }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(
            show.title,
            onBack,
            subtitle = stringResource(R.string.show_counts, show.episodeCount, ordered.count { it.watched }),
            titleLines = 2,
            action = {
                // Out by 8, so these sit in one column with the buttons on the rows below.
                Row(Modifier.offset(x = 8.dp)) {
                    MotionIconButton(onClick = { reversed = !reversed }) {
                        MotionIcon(R.drawable.ic_sort, stringResource(R.string.show_reverse), size = 22.dp, tint = c.text)
                    }
                    MotionIconButton(onClick = { numbers = !numbers }) {
                        MotionIcon(if (numbers) R.drawable.ic_episodes else R.drawable.ic_grid, stringResource(if (numbers) R.string.show_as_list else R.string.show_as_grid), size = 22.dp, tint = c.text)
                    }
                }
            },
        )
        Column(Modifier.contentWidth()) {
            if (sources.size > 1) {
                val row = rememberLazyListState()
                LazyRow(
                    state = row,
                    modifier = Modifier.fillMaxWidth().fadeEdges(row).selectableGroup(),
                    contentPadding = PaddingValues(horizontal = Space.Page, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems(sources, key = { it.id }) { source ->
                        SourceChip(source, source.id == selectedSource, enabled = !loading, onClick = { onSelectSource(source.id) })
                    }
                }
            }
            if (ranges.size > 1) {
                // Opens with the chosen range in view.
                val row = rememberLazyListState(initialFirstVisibleItemIndex = (range - 1).coerceAtLeast(0))
                LazyRow(
                    state = row,
                    modifier = Modifier.fillMaxWidth().fadeEdges(row),
                    contentPadding = PaddingValues(horizontal = Space.Page, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(ranges) { index, episodes ->
                        YozoraFilterChip(
                            label = "${episodes.first().number}–${episodes.last().number}",
                            selected = index == range,
                            onClick = { range = index },
                        )
                    }
                }
            }
        }
        if (error != null) {
            Text(error, color = c.err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.contentWidth().padding(horizontal = Space.Page, vertical = 8.dp))
        }
        LazyVerticalGrid(
            columns = if (numbers) GridCells.Adaptive(60.dp) else GridCells.Fixed(1),
            state = grid,
            modifier = Modifier.weight(1f).contentWidth().fadeTop(grid),
            contentPadding = PaddingValues(
                // 12 and the row's own 8 put pictures on the page margin, under the back button and chips.
                start = if (numbers) Space.Page else 12.dp,
                end = if (numbers) Space.Page else 12.dp,
                top = 8.dp,
                // The list runs behind the navigation bar and can scroll clear of it.
                bottom = Space.ScreenBottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(if (numbers) 8.dp else 2.dp),
        ) {
            items(shown, key = { it.url }) { episode ->
                val busy = loadingEpisode?.url == episode.url
                val current = episode.url == marked?.url
                val play = { if (busy) onCancel() else onPlay(selectedSource, episode) }
                if (numbers) {
                    NumberCell(episode, current, busy, enabled = !loading || busy, onClick = play)
                } else {
                    EpisodeRow(
                        episode = episode,
                        pictures = pictures,
                        current = current,
                        record = downloads.firstOrNull { it.isEpisode(show.title, episode.number, episode.url) },
                        positionKey = "$selectedSource|${episode.url}",
                        busy = busy,
                        enabled = !loading || busy,
                        onClick = play,
                        onDownload = { onDownload(selectedSource, episode) },
                        onStreams = { onChoose(selectedSource, episode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceChip(source: SourceUi, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    val content = if (selected) c.onBtn else c.text
    val taps = rememberIconTaps()
    Row(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) c.btn else c.surface2)
            .then(taps.modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(start = 10.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (source.iconPath != null) {
            SourceIconTile(source, size = 20)
        } else {
            CompositionLocalProvider(LocalIconTaps provides taps.count) {
            MotionIcon(source.kind.icon, null, size = 16.dp, tint = content)
        }
        }
        Text(source.name, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun EpisodeRow(
    episode: SourceEpisodeUi,
    pictures: Boolean,
    current: Boolean,
    record: AnimeDownloadRecord?,
    positionKey: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onStreams: () -> Unit,
) {
    val c = Yozora.colors
    val context = LocalContext.current
    val played = remember(positionKey) { PlaybackPositions.fraction(context, positionKey) }
    // On the list as watched, or played to the end here.
    val watched = episode.watched || played > CurrentSettings.value.watchedAt.fraction
    // Only what is drawn; the row still plays and downloads the real episode.
    val shown = episode.withoutSpoilers(watched)
    val color = if (watched) c.text2 else c.text
    val progress = maxOf(played, episode.progress)
    val note = when {
        busy -> stringResource(R.string.details_finding)
        watched -> stringResource(R.string.show_watched, episode.minutes)
        else -> stringResource(R.string.show_minutes, episode.minutes)
    }
    // The card's corner is the poster's 12 dp plus the 8 dp around it, so the two stay concentric.
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Corners.Card))
            .background(if (current) c.surface else Color.Transparent)
            .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onStreams)
            .padding(start = if (pictures) 8.dp else 12.dp, top = 8.dp, bottom = 8.dp, end = 0.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pictures) {
            Poster(url = shown.thumbnail, radius = Corners.Control, modifier = Modifier.width(128.dp).aspectRatio(16f / 9f).alpha(if (watched) 0.4f else 1f)) {
                if (shown.thumbnail.isEmpty()) {
                    Text(episode.number.toString(), style = YozoraText.Mono, color = c.text2, modifier = Modifier.align(Alignment.Center))
                }
                if (progress > 0f && !watched) WatchedBar(progress, Modifier.align(Alignment.BottomCenter))
            }
        } else {
            // Right aligned in a fixed column, so 9, 10 and 100 line up.
            Text(
                episode.number.toString(),
                style = YozoraText.Mono.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                color = color,
                textAlign = TextAlign.End,
                modifier = Modifier.width(44.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                if (pictures) episodeLabel(shown) else episodeName(shown) ?: stringResource(R.string.show_number, episode.number),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = color,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (busy || !DownloadNote(record)) {
                Text(note, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = c.text2)
            }
        }
        if (busy) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), color = c.btn, strokeWidth = 2.dp)
            }
        } else {
            DownloadButton(record, stringResource(R.string.download_episode, episode.number), onDownload, onStreams)
        }
    }
}

@Composable
private fun NumberCell(episode: SourceEpisodeUi, current: Boolean, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Corners.Control))
            .background(if (current) c.btn else if (episode.watched) Color.Transparent else c.surface)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), color = if (current) c.onBtn else c.btn, strokeWidth = 2.dp)
        } else {
            Text(
                episode.number.toString(),
                style = YozoraText.Mono,
                color = if (current) c.onBtn else if (episode.watched) c.text2 else c.text,
            )
        }
    }
}
