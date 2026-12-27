package com.king_grey.yozora.ui.settings

import android.content.Context
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.media3.exoplayer.offline.Download
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.components.SegmentedControl
import com.king_grey.yozora.ui.settings.components.SettingsPage
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import com.king_grey.yozora.ui.settings.components.FlatRow
import com.king_grey.yozora.ui.settings.components.FlatSwitchRow
import com.king_grey.yozora.ui.settings.components.PageCaption

private class Storage(val total: Long, val free: Long, val app: Long, val cache: Long, val downloads: Long)

/** Space used, download options, and removing what has been downloaded. */
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onPlay: (AnimeDownloadRecord) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val saved by viewModel.settings.collectAsStateWithLifecycle()
    val settings = saved ?: UserSettings()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var storage by remember { mutableStateOf<Storage?>(null) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(downloads) { storage = measure(context) }

    fun delete(folder: File) {
        scope.launch {
            withContext(Dispatchers.IO) { folder.listFiles()?.forEach { it.deleteRecursively() } }
            storage = measure(context)
        }
    }

    SettingsPage(stringResource(R.string.downloads_title), onBack, roundBack = true) {
        // One child, so the page's own spacing does not add to the captions'.
        Column {
            StorageCard(storage)
            PageCaption(stringResource(R.string.downloads_quality))
            SegmentedControl(
                labels = DownloadQuality.entries.map { it.label },
                selected = settings.downloadQuality.ordinal,
                onSelect = { viewModel.setDownloadQuality(DownloadQuality.entries[it]) },
            )
            Text(
                stringResource(R.string.downloads_quality_detail, settings.downloadQuality.label, settings.downloadQuality.detail),
                style = MaterialTheme.typography.bodySmall,
                color = Yozora.colors.text2,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            FlatSwitchRow(
                stringResource(R.string.settings_wifi), stringResource(R.string.settings_wifi_note), R.drawable.ic_wifi,
                settings.isOn(Toggle.WifiOnly),
            ) { viewModel.setToggle(Toggle.WifiOnly, it) }
            FlatSwitchRow(
                stringResource(R.string.downloads_remove_watched), stringResource(R.string.downloads_remove_watched_note), R.drawable.ic_check,
                settings.isOn(Toggle.RemoveWatched),
            ) { viewModel.setToggle(Toggle.RemoveWatched, it) }
            FlatSwitchRow(
                stringResource(R.string.downloads_next), stringResource(R.string.downloads_next_note), R.drawable.ic_download,
                settings.isOn(Toggle.DownloadNext),
            ) { viewModel.setToggle(Toggle.DownloadNext, it) }
            FlatRow(stringResource(R.string.downloads_location), R.drawable.ic_storage, note = stringResource(R.string.downloads_internal))
            val cached = storage?.let { Formatter.formatShortFileSize(context, it.cache) }.orEmpty()
            FlatRow(
                stringResource(R.string.downloads_cache),
                R.drawable.ic_trash,
                Modifier.clickable { delete(context.cacheDir) },
                note = stringResource(R.string.settings_storage_note, cached),
            )
            if (downloads.isNotEmpty()) {
                PageCaption(stringResource(R.string.downloads_queue))
                downloads.forEach { item ->
                    val status = when (item.state) {
                        Download.STATE_COMPLETED -> stringResource(R.string.downloads_done)
                        Download.STATE_DOWNLOADING -> stringResource(R.string.downloads_progress, item.percent.toInt().coerceIn(0, 100))
                        Download.STATE_QUEUED, Download.STATE_RESTARTING -> stringResource(
                            if (item.waitingForNetwork) R.string.downloads_paused else R.string.downloads_queued,
                        )
                        Download.STATE_FAILED -> item.error ?: stringResource(R.string.downloads_failed)
                        Download.STATE_REMOVING -> stringResource(R.string.downloads_removing)
                        else -> stringResource(R.string.downloads_paused)
                    }
                    FlatRow(
                        title = "${item.metadata.showTitle} · ${item.metadata.episodeTitle}",
                        icon = R.drawable.ic_download,
                        note = "${item.metadata.sourceName} · ${item.metadata.video.quality} · $status",
                        trailing = {
                            Row {
                                if (item.completed) {
                                    IconButton(onClick = { onPlay(item) }) {
                                        Icon(painterResource(R.drawable.ic_play), stringResource(R.string.downloads_play), Modifier.size(20.dp))
                                    }
                                }
                                if (item.state == Download.STATE_FAILED) {
                                    IconButton(onClick = { viewModel.retryDownload(item) }) {
                                        Icon(painterResource(R.drawable.ic_retry), stringResource(R.string.action_retry), Modifier.size(20.dp))
                                    }
                                }
                                IconButton(onClick = { viewModel.removeDownload(item.id) }) {
                                    Icon(painterResource(R.drawable.ic_trash), stringResource(R.string.downloads_remove), Modifier.size(20.dp), Yozora.colors.text2)
                                }
                            }
                        },
                    )
                    if (item.state == Download.STATE_DOWNLOADING) {
                        LinearProgressIndicator(
                            progress = { item.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = Yozora.colors.btn,
                            trackColor = Yozora.colors.surface2,
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            DangerButton(
                stringResource(R.string.downloads_remove_all),
                enabled = downloads.isNotEmpty(),
                onClick = { confirm = true },
            )
        }
    }

    if (confirm) {
        val size = Formatter.formatShortFileSize(context, storage?.downloads ?: 0L)
        ConfirmSheet(size, onDismiss = { confirm = false }) {
            confirm = false
            viewModel.removeAllDownloads()
        }
    }
}

@Composable
private fun StorageCard(storage: Storage?) {
    val c = Yozora.colors
    val context = LocalContext.current
    fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes)
    val total = storage?.total ?: 0L
    val app = storage?.app ?: 0L
    val free = storage?.free ?: 0L
    val other = (total - free - app).coerceAtLeast(0L)
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(size(app), style = MaterialTheme.typography.headlineMedium, color = c.text)
                Text(stringResource(R.string.downloads_of, size(total)), style = YozoraText.Mono, color = c.text2)
            }
            val mine = c.text
            val theirs = c.text2.copy(alpha = 0.6f)
            Box(
                Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.surface2).drawBehind {
                    if (total > 0L) {
                        val a = size.width * (app.toFloat() / total)
                        val b = size.width * (other.toFloat() / total)
                        drawRect(mine, size = Size(a, size.height))
                        drawRect(theirs, topLeft = Offset(a, 0f), size = Size(b, size.height))
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Legend(mine, stringResource(R.string.downloads_app, size(app)))
                Legend(theirs, stringResource(R.string.downloads_other, size(other)))
                Legend(c.surface2, stringResource(R.string.downloads_free, size(free)))
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2)
    }
}

@Composable
private fun DangerButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    Surface(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(48.dp), shape = CircleShape, color = c.surface2) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            val tint = if (enabled) c.err else c.text2
            Icon(painterResource(R.drawable.ic_trash), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmSheet(size: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = Yozora.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface, contentColor = c.text) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.downloads_confirm_title), style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(stringResource(R.string.downloads_confirm_note, size), style = MaterialTheme.typography.bodyMedium, color = c.text2)
            Surface(onClick = onConfirm, modifier = Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp), shape = CircleShape, color = c.err) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.downloads_confirm), style = MaterialTheme.typography.labelLarge, color = c.bg)
                }
            }
            Surface(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape, color = c.surface2) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(android.R.string.cancel), style = MaterialTheme.typography.labelLarge, color = c.text)
                }
            }
        }
    }
}

private fun bytesIn(folder: File): Long = folder.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

private suspend fun measure(context: Context): Storage = withContext(Dispatchers.IO) {
    val disk = StatFs(context.filesDir.path)
    val cache = bytesIn(context.cacheDir)
    val downloads = bytesIn(File(context.filesDir, "downloads"))
    Storage(disk.totalBytes, disk.availableBytes, cache + bytesIn(context.filesDir), cache, downloads)
}
