package com.king_grey.yozora.ui.library

import androidx.compose.ui.res.stringResource
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.ConfirmDialog
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.data.WatchedEpisode
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SwipeToRemove
import com.king_grey.yozora.ui.components.WatchedBar
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora

/** What was played on this phone, newest first. A tap goes on from where it stopped; a slide or a long press removes it. */
@Composable
internal fun HistoryPage(
    history: List<WatchedEpisode>,
    /** Calls its second argument once the episode has opened, or could not. */
    onResume: (WatchedEpisode, () -> Unit) -> Unit,
    onRemove: (WatchedEpisode) -> Unit,
) {
    var opening by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<WatchedEpisode?>(null) }
    removing?.let { entry ->
        ConfirmDialog(
            title = stringResource(R.string.history_remove_title),
            body = entry.showTitle,
            confirm = stringResource(R.string.downloads_remove),
            onConfirm = { onRemove(entry) },
            onDismiss = { removing = null },
        )
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.Page - 8.dp, end = Space.Page - 8.dp, top = 8.dp, bottom = Space.ScreenBottom),
    ) {
        items(history, key = { it.show }) { entry ->
            Box(Modifier.animateItem()) {
                SwipeToRemove({ onRemove(entry) }) {
                    HistoryRow(entry, busy = opening == entry.show, onLongClick = { removing = entry }) {
                        opening = entry.show
                        onResume(entry) { opening = null }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: WatchedEpisode, busy: Boolean, onLongClick: () -> Unit, onClick: () -> Unit) {
    val c = Yozora.colors
    val context = LocalContext.current
    val progress = remember(entry.key, entry.at) { PlaybackPositions.fraction(context, entry.key) }
    val picture = entry.thumbnail?.takeIf(String::isNotBlank) ?: entry.cover?.takeIf(String::isNotBlank)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(enabled = !busy, onLongClick = onLongClick, onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (picture != null) {
            Poster(url = picture, radius = 10.dp, modifier = Modifier.width(100.dp).height(56.dp)) {
                if (progress > 0f) WatchedBar(progress, Modifier.align(Alignment.BottomCenter))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                entry.showTitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.episodeTitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = c.btn, strokeWidth = 2.dp)
    }
}
