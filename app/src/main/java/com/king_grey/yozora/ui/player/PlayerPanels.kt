package com.king_grey.yozora.ui.player

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.sources.SourceEpisodeUi
import com.king_grey.yozora.ui.sources.episodeLabel
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

private val PanelRadius = 26.dp
private val PanelInset = 8.dp
private val RowInset = 8.dp

/** A sheet on the right edge, so the video keeps playing beside it. */
@Composable
internal fun SidePanel(title: String, width: Dp, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Yozora.colors
    Column(
        Modifier
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(topStart = PanelRadius, bottomStart = PanelRadius))
            .background(c.surface)
            // Swallows taps on empty space, so they do not fall through to the video.
            .clickable(interactionSource = null, indication = null) {}
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
            // Rows bring their own 12, which lines all text and the close icon up at 20.
            .padding(start = PanelInset, end = PanelInset, top = PanelInset),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.weight(1f).padding(start = 12.dp))
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.list_sheet_close), tint = c.text, modifier = Modifier.size(24.dp))
            }
        }
        content()
    }
}

@Composable
internal fun PanelLabel(text: String) {
    Text(text, style = YozoraText.Mono, color = Yozora.colors.text2, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp))
}

/** What the source says about these tracks. */
@Composable
internal fun PanelNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2, modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp))
}

/** One of several choices: the chosen one is shaded and ticked. */
@Composable
internal fun PanelChoice(title: String, selected: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(Corners.Control))
            .background(if (selected) c.surface2 else c.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            color = if (selected) c.text else c.text2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
    }
}

/** Material's segmented buttons in Yozora's colours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Segments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Yozora.colors
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        labels.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selected,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = c.btn,
                    activeContentColor = c.onBtn,
                    activeBorderColor = c.line,
                    inactiveContainerColor = c.surface,
                    inactiveContentColor = c.text,
                    inactiveBorderColor = c.line,
                ),
                icon = {},
                label = { Text(label, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), maxLines = 1) },
            )
        }
    }
}

@Composable
internal fun PanelScroll(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp), content = content)
}

/** The show's episodes, opened on the one playing. */
@Composable
internal fun EpisodeList(episodes: List<SourceEpisodeUi>, current: Int, onPlay: (SourceEpisodeUi) -> Unit) {
    val c = Yozora.colors
    val list = rememberLazyListState(initialFirstVisibleItemIndex = current.coerceAtLeast(0))
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        itemsIndexed(episodes, key = { index, episode -> "$index:${episode.url}" }) { index, episode ->
            Row(
                Modifier
                    .fillMaxWidth()
                    // Concentric with the panel, and the picture concentric with the row.
                    .clip(RoundedCornerShape(PanelRadius - PanelInset))
                    .background(if (index == current) c.surface2 else c.surface)
                    .clickable { onPlay(episode) }
                    .padding(RowInset),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Poster(url = episode.thumbnail, radius = PanelRadius - PanelInset - RowInset, modifier = Modifier.size(width = 112.dp, height = 63.dp).alpha(if (episode.watched && index != current) 0.4f else 1f))
                Column(Modifier.weight(1f)) {
                    Text(
                        episodeLabel(episode),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (episode.watched && index != current) c.text2 else c.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (episode.minutes > 0) {
                        Text(
                            stringResource(R.string.show_minutes, episode.minutes),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = c.text2,
                        )
                    }
                }
            }
        }
    }
}
