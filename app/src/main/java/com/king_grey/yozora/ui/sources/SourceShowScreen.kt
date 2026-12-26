package com.king_grey.yozora.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import kotlin.math.roundToInt

/** A show's episodes, with the source they play from picked at the top. */
@Composable
fun SourceShowScreen(
    show: SourceShowUi,
    sources: List<SourceUi>,
    selectedSource: String,
    loading: Boolean,
    error: String?,
    onSelectSource: (String) -> Unit,
    onPlay: (String, SourceEpisodeUi) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    // The first episode that was started and not finished gets the card and the play button.
    val resume = show.episodes.firstOrNull { !it.watched && it.progress > 0f }?.number

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(
            show.title,
            onBack,
            subtitle = stringResource(R.string.show_counts, show.episodeCount, show.episodes.count { it.watched }),
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = Space.ScreenBottom),
        ) {
            if (loading) item { CircularProgressIndicator(Modifier.padding(horizontal = Space.Page, vertical = 12.dp), color = c.btn) }
            error?.let { message ->
                item { Text(message, color = c.err, modifier = Modifier.contentWidth().padding(horizontal = Space.Page, vertical = 8.dp)) }
            }
            item {
                Column(Modifier.contentWidth()) {
                    Label(stringResource(R.string.show_playing_from), Modifier.padding(start = Space.Page, bottom = Space.Header))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Page).selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sources.forEach { source ->
                            SourceChip(source, source.id == selectedSource, enabled = !loading, onClick = { onSelectSource(source.id) })
                        }
                    }
                }
            }
            items(show.episodes, key = { it.number }, contentType = { "episode" }) { episode ->
                Episode(episode, current = episode.number == resume, enabled = !loading, onPlay = { onPlay(selectedSource, episode) })
            }
        }
    }
}

@Composable
private fun SourceChip(source: SourceUi, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    val content = if (selected) c.onBtn else c.text
    Row(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) c.btn else c.surface2)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (source.iconPath != null) {
            SourceIconTile(source, size = 20)
        } else {
            Icon(painterResource(source.kind.icon), contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        }
        Text(source.name, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun Episode(episode: SourceEpisodeUi, current: Boolean, enabled: Boolean, onPlay: () -> Unit) {
    val c = Yozora.colors
    val note = when {
        episode.watched -> stringResource(R.string.show_watched, episode.minutes)
        current -> stringResource(R.string.show_resume, (episode.minutes * (1f - episode.progress)).roundToInt())
        else -> stringResource(R.string.show_minutes, episode.minutes)
    }
    // 10 dp outside and 10 dp inside: the highlighted card is wider than the page margin, its picture is not.
    Row(
        Modifier
            .contentWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(Corners.Card))
            .background(if (current) c.surface else Color.Transparent)
            .clickable(enabled = enabled, onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The poster sits 10 dp inside an 18 dp card corner, so its matching inner radius is 8 dp.
        Poster(url = episode.thumbnail, radius = 8.dp, modifier = Modifier.size(width = 124.dp, height = 70.dp)) {
            if (episode.watched) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).size(16.dp),
                )
            }
            if (current) {
                Box(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
                        .height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)),
                ) {
                    Box(Modifier.fillMaxWidth(episode.progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.show_episode, episode.number, episode.title),
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(note, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = c.text2)
        }
        if (current && enabled) {
            SurfaceIconButton(R.drawable.ic_play, stringResource(R.string.show_play, episode.number), onPlay)
        }
    }
}
