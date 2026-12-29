package com.king_grey.yozora.ui.sources

import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.king_grey.yozora.ui.theme.Corners
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.settings.components.YozoraSwitch
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Every stream for one episode in one sheet: audio type, then server, then quality.
 * [keepByDefault] is what "Always use this" starts as.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamSheet(
    title: String,
    sourceName: String,
    videos: List<AnimeVideo>,
    loading: Boolean,
    error: String?,
    keepByDefault: Boolean,
    /** Opened by a download button: picking a row downloads it. */
    downloading: Boolean,
    /** The stream nearest the quality set in Settings, pointed out but not picked for the user. */
    suggested: AnimeVideo?,
    onPlay: (AnimeVideo, Boolean) -> Unit,
    onDownload: (AnimeVideo, Boolean) -> Unit,
    downloader: DownloaderApp?,
    preferDub: Boolean,
    onSendToDownloader: (DownloaderApp, AnimeVideo) -> Unit,
    onExternal: (AnimeVideo) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    // A link listed again under another name is not another choice.
    val streams = remember(videos) { videos.distinctBy { it.url }.map(::streamOf) }
    val kinds = remember(streams) { streams.map { it.kind }.distinct().sortedBy { it.ordinal } }
    var pickedKind by remember { mutableStateOf<StreamKind?>(null) }
    val hint = streams.firstOrNull { it.video.url == suggested?.url }
    val kind = pickedKind?.takeIf { it in kinds } ?: hint?.kind ?: StreamKind.Dub.takeIf { preferDub && it in kinds } ?: kinds.firstOrNull()
    val ofKind = streams.filter { it.kind == kind }
    val servers = ofKind.map { it.server }.distinct()
    var pickedServer by remember { mutableStateOf<String?>(null) }
    val server = pickedServer?.takeIf { it in servers } ?: hint?.server?.takeIf { it in servers } ?: servers.firstOrNull()
    val shown = ofKind.filter { it.server == server }
    var always by remember { mutableStateOf(keepByDefault) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = c.surface,
        contentColor = c.text,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 12.dp)) {
            Column(Modifier.padding(horizontal = Space.Page)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(sourceName, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            when {
                loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.btn)
                }

                streams.isEmpty() -> Column(Modifier.padding(horizontal = Space.Page, vertical = 16.dp)) {
                    Text(stringResource(R.string.stream_none, sourceName), style = MaterialTheme.typography.titleSmall, color = c.text)
                    Text(error ?: stringResource(R.string.stream_none_body), style = MaterialTheme.typography.bodySmall, color = c.text2)
                    PillButton(stringResource(R.string.action_retry), onRetry, Modifier.padding(top = 16.dp), filled = true)
                }

                else -> {
                    if (kinds.size > 1) {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = Space.Page).padding(top = 16.dp)) {
                            kinds.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = option == kind,
                                    onClick = { pickedKind = option },
                                    shape = SegmentedButtonDefaults.itemShape(index, kinds.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = c.btn,
                                        activeContentColor = c.onBtn,
                                        inactiveContainerColor = c.surface,
                                        inactiveContentColor = c.text,
                                    ),
                                    icon = {},
                                    label = { Text(stringResource(option.label), style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                )
                            }
                        }
                    }
                    if (servers.size > 1) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page).padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            servers.forEach { option ->
                                YozoraFilterChip(
                                    label = option.ifEmpty { stringResource(R.string.stream_server_default) },
                                    selected = option == server,
                                    onClick = { pickedServer = option },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    shown.sortedByDescending { it.height ?: 0 }.forEach { stream ->
                        val detail = listOfNotNull(
                            stream.bitrate,
                            stream.megabytes?.let { stringResource(R.string.stream_size, it) },
                        ).joinToString(" · ")
                        ListItem(
                            headlineContent = {
                                Text(
                                    stream.height?.let { "${it}p" } ?: stream.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            supportingContent = if (detail.isEmpty()) {
                                null
                            } else {
                                { Text(detail, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")) }
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (downloader != null) {
                                        TextButton(onClick = { onSendToDownloader(downloader, stream.video) }) {
                                            Text(downloader.name, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 1)
                                        }
                                    }
                                    // Pushed out so the glyph sits on the page margin like the text opposite.
                                    IconButton(onClick = { onDownload(stream.video, always) }, modifier = Modifier.offset(x = 5.dp)) {
                                        Icon(painterResource(R.drawable.ic_download), stringResource(R.string.stream_download), Modifier.size(22.dp))
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(
                                containerColor = Color.Transparent,
                                headlineColor = c.text,
                                supportingColor = c.text2,
                                trailingIconColor = c.text,
                            ),
                            modifier = Modifier
                                // With the item's own 16, the text lines up with the title above.
                                .padding(horizontal = Space.Page - 16.dp)
                                .clip(RoundedCornerShape(Corners.Control))
                                .background(if (stream.video.url == hint?.video?.url) c.surface2 else Color.Transparent)
                                .clickable { if (downloading) onDownload(stream.video, always) else onPlay(stream.video, always) }
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(value = always, role = Role.Switch) { always = it }
                            .padding(horizontal = Space.Page, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.stream_always), style = MaterialTheme.typography.bodyLarge, color = c.text)
                            Text(stringResource(R.string.stream_always_note), style = MaterialTheme.typography.bodySmall, color = c.text2)
                        }
                        YozoraSwitch(checked = always, onChange = null)
                    }
                    shown.firstOrNull()?.let { stream ->
                        Column(Modifier.padding(horizontal = Space.Page), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(
                                stringResource(R.string.stream_external),
                                { onExternal(stream.video) },
                                Modifier.fillMaxWidth(),
                                height = 48.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}
