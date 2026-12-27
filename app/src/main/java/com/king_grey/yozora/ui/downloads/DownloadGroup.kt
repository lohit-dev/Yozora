package com.king_grey.yozora.ui.downloads

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import com.king_grey.yozora.R
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.WatchedBar
import com.king_grey.yozora.ui.theme.Yozora

class DownloadActions(
    val onPlay: (AnimeDownloadRecord) -> Unit,
    val onRemove: (String) -> Unit,
    val onSetPaused: (String, Boolean) -> Unit,
    val onRetry: (AnimeDownloadRecord) -> Unit,
)

private val Number = Regex("\\d+")
private val Resolution = Regex("\\d{3,4}p")

/** Downloads by show, each show's episodes in order. */
fun List<AnimeDownloadRecord>.byShow(): List<Pair<String, List<AnimeDownloadRecord>>> =
    groupBy { it.metadata.showTitle }
        .map { (show, items) -> show to items.sortedBy { Number.find(it.metadata.episodeTitle)?.value?.toLongOrNull() ?: 0L } }
        .sortedBy { it.first.lowercase() }

private val AnimeDownloadRecord.active: Boolean
    get() = state == Download.STATE_DOWNLOADING || state == Download.STATE_QUEUED || state == Download.STATE_RESTARTING

/** One show's downloads under its name, with pause or resume for all of them while any is unfinished. */
@Composable
fun DownloadGroup(show: String, items: List<AnimeDownloadRecord>, actions: DownloadActions, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val context = LocalContext.current
    val size = Formatter.formatShortFileSize(context, items.sumOf { it.bytesDownloaded })
    val running = items.filter { it.active }
    val paused = items.filter { it.state == Download.STATE_STOPPED }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(show, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    pluralStringResource(R.plurals.download_episodes, items.size, items.size, size),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = c.text2,
                )
            }
            if (running.isNotEmpty() || paused.isNotEmpty()) {
                val pause = running.isNotEmpty()
                IconButton(onClick = { (if (pause) running else paused).forEach { actions.onSetPaused(it.id, pause) } }) {
                    Icon(
                        painterResource(if (pause) R.drawable.ic_pause else R.drawable.ic_play),
                        stringResource(if (pause) R.string.download_pause_all else R.string.download_resume_all),
                        Modifier.size(20.dp),
                        c.text,
                    )
                }
            }
        }
        items.forEach { DownloadRow(it, actions) }
    }
}

/** Tapping does the one thing the state calls for: play, pause, resume or try again. */
@Composable
private fun DownloadRow(item: AnimeDownloadRecord, actions: DownloadActions) {
    val c = Yozora.colors
    val context = LocalContext.current
    val size = Formatter.formatShortFileSize(context, item.bytesDownloaded)
    val percent = item.percent.toInt().coerceIn(0, 100)
    val played = remember(item.id) { PlaybackPositions.fraction(context, item.id) }
    val status = when (item.state) {
        // A server's full label ("Server 1 - 720p (1280x720) - 2.05 Mbps") would not fit; the resolution says enough.
        Download.STATE_COMPLETED -> listOfNotNull(Resolution.find(item.metadata.video.quality)?.value, size).joinToString(" · ")
        Download.STATE_DOWNLOADING -> stringResource(R.string.downloads_progress, percent) + " · " + size
        Download.STATE_QUEUED, Download.STATE_RESTARTING ->
            stringResource(if (item.waitingForNetwork) R.string.downloads_paused else R.string.downloads_queued)
        Download.STATE_STOPPED -> stringResource(R.string.download_paused) + " · " + percent + "%"
        Download.STATE_FAILED -> item.error ?: stringResource(R.string.downloads_failed)
        else -> stringResource(R.string.downloads_removing)
    }
    val (icon, label) = when (item.state) {
        Download.STATE_COMPLETED -> R.drawable.ic_play to R.string.downloads_play
        Download.STATE_DOWNLOADING -> R.drawable.ic_pause to R.string.download_pause
        Download.STATE_STOPPED -> R.drawable.ic_download to R.string.download_resume
        Download.STATE_FAILED -> R.drawable.ic_retry to R.string.action_retry
        else -> R.drawable.ic_queued to R.string.download_pause
    }
    val tap = {
        when (item.state) {
            Download.STATE_COMPLETED -> actions.onPlay(item)
            Download.STATE_STOPPED -> actions.onSetPaused(item.id, false)
            Download.STATE_FAILED -> actions.onRetry(item)
            Download.STATE_REMOVING -> Unit
            else -> actions.onSetPaused(item.id, true)
        }
    }
    Surface(onClick = tap, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = c.surface) {
        // 16 outside, 8 padding, 8 on the picture: concentric corners.
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Poster(url = item.metadata.thumbnail.orEmpty(), radius = 8.dp, modifier = Modifier.width(112.dp).aspectRatio(16f / 9f)) {
                Box(
                    Modifier.align(Alignment.Center).size(32.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(icon), stringResource(label), Modifier.size(16.dp), Color.White)
                    if (item.state == Download.STATE_DOWNLOADING) {
                        CircularProgressIndicator(
                            progress = { item.percent / 100f },
                            modifier = Modifier.size(32.dp),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 2.dp,
                        )
                    }
                }
                if (item.completed && played > 0f) WatchedBar(played, Modifier.align(Alignment.BottomCenter))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.metadata.episodeTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (item.state == Download.STATE_FAILED) c.err else c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { actions.onRemove(item.id) }, enabled = item.state != Download.STATE_REMOVING) {
                Icon(painterResource(R.drawable.ic_trash), stringResource(R.string.downloads_remove), Modifier.size(20.dp), c.text2)
            }
        }
    }
}
