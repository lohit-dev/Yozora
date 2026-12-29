package com.king_grey.yozora.ui.downloads

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.ui.theme.Yozora

private enum class Saving { No, Waiting, Running, Paused, Done, Failed }

private val AnimeDownloadRecord?.saving: Saving
    get() = when (this?.state) {
        null, Download.STATE_REMOVING -> Saving.No
        Download.STATE_COMPLETED -> Saving.Done
        Download.STATE_DOWNLOADING -> Saving.Running
        Download.STATE_STOPPED -> Saving.Paused
        Download.STATE_FAILED -> Saving.Failed
        else -> Saving.Waiting
    }

/** What a [DownloadButton] can do to a download it already has. Provided once, around the whole app. */
class DownloadControls(val setPaused: (String, Boolean) -> Unit, val remove: (String) -> Unit)

val LocalDownloadControls = staticCompositionLocalOf<DownloadControls?> { null }

/**
 * Downloads an episode, and shows how far that has got. While it is on its way a tap offers pause and cancel; once
 * saved, removal. Holding it offers the choice of streams.
 */
@Composable
fun DownloadButton(
    record: AnimeDownloadRecord?,
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val controls = LocalDownloadControls.current
    var menu by remember { mutableStateOf(false) }
    val progress by animateFloatAsState((record?.percent ?: 0f) / 100f, tween(900), label = "downloadProgress")
    val tap = {
        val saving = record.saving
        if (controls != null && saving != Saving.No && saving != Saving.Failed) menu = true else onClick()
    }
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .combinedClickable(role = Role.Button, onClick = tap, onLongClick = onLongClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (record != null && controls != null) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = c.surface2) {
                fun act(action: () -> Unit) {
                    menu = false
                    action()
                }
                if (record.completed) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.download_remove_one), color = c.text) },
                        onClick = { act { controls.remove(record.id) } },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_trash), null, Modifier.size(20.dp), c.text) },
                    )
                } else {
                    if (!record.preparing) {
                        val paused = record.state == Download.STATE_STOPPED
                        DropdownMenuItem(
                            text = { Text(stringResource(if (paused) R.string.download_resume else R.string.download_pause), color = c.text) },
                            onClick = { act { controls.setPaused(record.id, !paused) } },
                            leadingIcon = {
                                Icon(painterResource(if (paused) R.drawable.ic_play else R.drawable.ic_pause), null, Modifier.size(20.dp), c.text)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.download_cancel_one), color = c.text) },
                        onClick = { act { controls.remove(record.id) } },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_close), null, Modifier.size(20.dp), c.text) },
                    )
                }
            }
        }
        AnimatedContent(
            targetState = record.saving,
            transitionSpec = {
                (scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), initialScale = 0.4f) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 0.4f) + fadeOut())
            },
            contentAlignment = Alignment.Center,
            label = "downloadState",
        ) { state ->
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                when (state) {
                    Saving.No -> Icon(painterResource(R.drawable.ic_download), null, Modifier.size(20.dp), c.text2)
                    Saving.Waiting -> {
                        CircularProgressIndicator(Modifier.size(28.dp), color = c.btn, strokeWidth = 2.dp)
                        Icon(painterResource(R.drawable.ic_download), null, Modifier.size(14.dp), c.text)
                    }
                    Saving.Running, Saving.Paused -> {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(28.dp),
                            color = c.btn,
                            trackColor = c.line,
                            strokeWidth = 2.dp,
                        )
                        Icon(
                            painterResource(if (state == Saving.Paused) R.drawable.ic_pause else R.drawable.ic_download),
                            null,
                            Modifier.size(14.dp),
                            c.text,
                        )
                    }
                    Saving.Done -> Box(Modifier.size(24.dp).background(c.btn, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(14.dp), c.onBtn)
                    }
                    Saving.Failed -> Icon(painterResource(R.drawable.ic_retry), null, Modifier.size(20.dp), c.err)
                }
            }
        }
    }
}

/** Where an episode's download stands, said under its title so a saved one reads differently at a glance. */
@Composable
fun DownloadNote(record: AnimeDownloadRecord?, modifier: Modifier = Modifier): Boolean {
    val c = Yozora.colors
    val context = LocalContext.current
    val saving = record.saving
    if (record == null || saving == Saving.No || saving == Saving.Failed) return false
    val percent = record.percent.toInt().coerceIn(0, 100)
    val text = when (saving) {
        Saving.Done -> stringResource(R.string.downloads_complete) + " · " + Formatter.formatShortFileSize(context, record.bytesDownloaded)
        Saving.Paused -> stringResource(R.string.download_paused) + " · $percent%"
        Saving.Running -> stringResource(R.string.downloads_progress, percent)
        else -> stringResource(R.string.downloads_queued)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (saving == Saving.Done) Icon(painterResource(R.drawable.ic_offline), null, Modifier.size(14.dp), c.ok)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = if (saving == Saving.Done) c.ok else c.text2,
            maxLines = 1,
        )
    }
    return true
}

/** Call before starting a download: its progress notification needs the permission on Android 13 and later. */
@Composable
fun rememberNotificationRequest(): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}
