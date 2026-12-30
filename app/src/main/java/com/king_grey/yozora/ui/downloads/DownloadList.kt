package com.king_grey.yozora.ui.downloads

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.king_grey.yozora.ui.components.ConfirmDialog
import com.king_grey.yozora.ui.components.SwipeToRemove
import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import com.king_grey.yozora.R
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.data.downloads.ShowRelease
import com.king_grey.yozora.data.downloads.franchiseShelves
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.WatchedBar
import com.king_grey.yozora.ui.theme.Yozora

class DownloadActions(
    val onPlay: (AnimeDownloadRecord) -> Unit,
    val onRemove: (String) -> Unit,
    val onSetPaused: (String, Boolean) -> Unit,
    val onRetry: (AnimeDownloadRecord) -> Unit,
)

private val Resolution = Regex("\\d{3,4}p")

private class Shelf(val name: String, val items: List<AnimeDownloadRecord>, val mixed: Boolean)

/**
 * Downloads by franchise, so movies and seasons of one stay together in release order, each show's episodes
 * in order. The order they were downloaded in plays no part.
 */
private fun List<AnimeDownloadRecord>.shelves(): List<Shelf> {
    val byShow = groupBy { it.metadata.showTitle }
    val shows = byShow.map { (title, items) ->
        ShowRelease(title, items.firstNotNullOfOrNull { it.metadata.titleId }, items.firstNotNullOfOrNull { it.release })
    }
    return franchiseShelves(shows).map { collection ->
        Shelf(
            name = collection.name,
            items = collection.shows.flatMap { show -> byShow.getValue(show).sortedBy { it.number ?: 0 } },
            mixed = collection.shows.size > 1,
        )
    }
}

private val AnimeDownloadRecord.running: Boolean
    get() = !preparing &&
        (state == Download.STATE_DOWNLOADING || state == Download.STATE_QUEUED || state == Download.STATE_RESTARTING)

/** What is still to fetch, guessed from how far it has got. Null before there is anything to go by. */
private val AnimeDownloadRecord.bytesLeft: Long?
    get() = if (percent >= 1f) (bytesDownloaded * (100f - percent) / percent).toLong() else null

/** Lets rows with their own inner padding keep their pictures on the margin of the page around them. */
private fun Modifier.bleed(by: Dp) = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/**
 * Everything saved. While anything is on its way it is listed first, in one flat queue that pauses as one;
 * what is finished is grouped by show. A row slides right, or uses its button, to be removed.
 */
@Composable
fun DownloadList(
    downloads: List<AnimeDownloadRecord>,
    actions: DownloadActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val active = downloads.filter { !it.completed && it.state != Download.STATE_REMOVING }
    val done = downloads.filter { it.completed }
    // The one whose button was pressed, until the question is answered. A slide is deliberate enough on its own.
    var asking by remember { mutableStateOf<AnimeDownloadRecord?>(null) }
    Column(modifier.bleed(8.dp)) {
        if (active.isNotEmpty()) {
            val running = active.filter { it.running }
            val paused = active.filter { it.state == Download.STATE_STOPPED }
            val known = running.map { it.bytesLeft }
            val summary = if (known.isNotEmpty() && known.all { it != null }) {
                stringResource(R.string.downloads_left, active.size, Formatter.formatShortFileSize(context, known.sumOf { it ?: 0L }))
            } else {
                active.size.toString()
            }
            Heading(stringResource(R.string.downloads_active), summary) {
                if (running.isNotEmpty() || paused.isNotEmpty()) {
                    val pause = running.isNotEmpty()
                    IconButton(onClick = { (if (pause) running else paused).forEach { actions.onSetPaused(it.id, pause) } }) {
                        Icon(
                            painterResource(if (pause) R.drawable.ic_pause else R.drawable.ic_play),
                            stringResource(if (pause) R.string.download_pause_all else R.string.download_resume_all),
                            Modifier.size(20.dp),
                            Yozora.colors.text,
                        )
                    }
                }
            }
            active.forEach { item ->
                key(item.id) { SwipeToRemove({ actions.onRemove(item.id) }) { ActiveRow(item, actions) { asking = item } } }
            }
        }
        done.shelves().forEachIndexed { index, shelf ->
            val items = shelf.items
            val size = Formatter.formatShortFileSize(context, items.sumOf { it.bytesDownloaded })
            Heading(
                shelf.name,
                pluralStringResource(R.plurals.download_episodes, items.size, items.size, size),
                Modifier.padding(top = if (index > 0 || active.isNotEmpty()) 16.dp else 0.dp),
                stacked = true,
            )
            items.forEach { item ->
                key(item.id) { SwipeToRemove({ actions.onRemove(item.id) }) { DoneRow(item, shelf.mixed, actions) { asking = item } } }
            }
        }
    }
    asking?.let { item ->
        ConfirmDialog(
            title = stringResource(if (item.completed) R.string.download_remove_title else R.string.download_cancel_title),
            body = item.metadata.showTitle + " · " + item.metadata.episodeTitle,
            confirm = stringResource(if (item.completed) R.string.downloads_remove else R.string.download_cancel_one),
            onConfirm = { actions.onRemove(item.id) },
            onDismiss = { asking = null },
        )
    }
}

/** A section's name with its total: beside it for the queue, under it for a show's name. */
@Composable
private fun Heading(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    actions: @Composable () -> Unit = {},
) {
    val c = Yozora.colors
    val small = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
    Row(modifier.fillMaxWidth().padding(start = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (stacked) Text(summary, style = small, color = c.text2)
        }
        if (!stacked) Text(summary, style = small, color = c.text2, modifier = Modifier.padding(start = 12.dp, end = 8.dp))
        actions()
    }
}

/** The saved picture, or nothing at all when there is none. */
@Composable
private fun Picture(item: AnimeDownloadRecord, content: @Composable () -> Unit = {}) {
    val url = item.metadata.thumbnail?.takeIf(String::isNotBlank) ?: return
    // 18 outside, 8 padding, 10 on the picture: concentric corners.
    Poster(url = url, radius = 10.dp, modifier = Modifier.width(100.dp).height(56.dp)) {
        Box(Modifier.align(Alignment.BottomCenter)) { content() }
    }
}

@Composable
private fun ActiveRow(item: AnimeDownloadRecord, actions: DownloadActions, onAskRemove: () -> Unit) {
    val c = Yozora.colors
    val context = LocalContext.current
    val percent = item.percent.toInt().coerceIn(0, 100)
    val progress by animateFloatAsState(item.percent / 100f, tween(900), label = "downloadProgress")
    val status = when {
        item.preparing -> stringResource(R.string.download_preparing)
        item.state == Download.STATE_DOWNLOADING -> if (item.bytesPerSecond > 0) {
            "$percent% · " + stringResource(R.string.downloads_speed, Formatter.formatShortFileSize(context, item.bytesPerSecond))
        } else {
            stringResource(R.string.downloads_progress, percent)
        }
        item.state == Download.STATE_STOPPED -> stringResource(R.string.download_paused) + " · $percent%"
        item.state == Download.STATE_FAILED -> item.error ?: stringResource(R.string.downloads_failed)
        else -> stringResource(if (item.waitingForNetwork) R.string.downloads_paused else R.string.downloads_queued)
    }
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Picture(item)
        Column(Modifier.weight(1f)) {
            Text(
                item.metadata.showTitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                (item.number?.let { "E$it" } ?: item.metadata.episodeTitle) + " · " + status,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (item.state == Download.STATE_FAILED) c.err else c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val bar = Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp)
            if (item.preparing) {
                LinearProgressIndicator(bar, color = c.btn, trackColor = c.line, gapSize = 0.dp)
            } else {
                // One plain line: no gap, and no dot marking the far end.
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = bar,
                    color = c.btn,
                    trackColor = c.line,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!item.preparing) {
                val (icon, label) = when (item.state) {
                    Download.STATE_STOPPED -> R.drawable.ic_play to R.string.download_resume
                    Download.STATE_FAILED -> R.drawable.ic_retry to R.string.action_retry
                    else -> R.drawable.ic_pause to R.string.download_pause
                }
                IconButton(
                    onClick = {
                        when (item.state) {
                            Download.STATE_STOPPED -> actions.onSetPaused(item.id, false)
                            Download.STATE_FAILED -> actions.onRetry(item)
                            else -> actions.onSetPaused(item.id, true)
                        }
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(painterResource(icon), stringResource(label), Modifier.size(20.dp), c.text)
                }
            }
            IconButton(onClick = onAskRemove, modifier = Modifier.size(40.dp)) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.download_cancel), Modifier.size(20.dp), c.text2)
            }
        }
    }
}

@Composable
private fun DoneRow(item: AnimeDownloadRecord, mixed: Boolean, actions: DownloadActions, onAskRemove: () -> Unit) {
    val c = Yozora.colors
    val context = LocalContext.current
    val size = Formatter.formatShortFileSize(context, item.bytesDownloaded)
    val played = remember(item.id) { PlaybackPositions.fraction(context, item.id) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = stringResource(R.string.downloads_play)) { actions.onPlay(item) }
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Picture(item) { if (played > 0f) WatchedBar(played) }
        Column(Modifier.weight(1f)) {
            Text(
                // Under a franchise's name each row has to say which of its shows it is.
                if (mixed) item.metadata.showTitle else item.metadata.episodeTitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(
                    item.number?.takeIf { mixed && item.release?.movie != true }?.let { "E$it" },
                    item.release?.date?.takeIf { mixed }?.let { (it / 10_000).toString() },
                    Resolution.find(item.metadata.video.quality)?.value,
                    size,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.text2,
                maxLines = 1,
            )
        }
        IconButton(onClick = onAskRemove) {
            Icon(painterResource(R.drawable.ic_trash), stringResource(R.string.downloads_remove), Modifier.size(20.dp), c.text2)
        }
    }
}
