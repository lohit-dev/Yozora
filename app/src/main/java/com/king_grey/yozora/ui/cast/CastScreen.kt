package com.king_grey.yozora.ui.cast

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CastEntry
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat

/** Start loading the next page when this many rows are left below the last visible one. */
private const val PrefetchDistance = 6

private enum class Tab { Characters, Voices }

/** "Cast and voices": every character of a show, or the people who voice them in Japanese or English. */
@Composable
fun CastScreen(
    onBack: () -> Unit,
    onOpenCharacter: (Long) -> Unit,
    onOpenActor: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val c = Yozora.colors
    var tab by rememberSaveable { mutableStateOf(Tab.Characters) }
    var english by rememberSaveable { mutableStateOf(false) }
    val phase = when {
        state.failed -> 2
        state.loading -> 0
        else -> 1
    }
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth(max = 720.dp)) {
            Column(Modifier.padding(horizontal = Space.Page).padding(top = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundBack(onBack)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.cast_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.text,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (state.title.isNotEmpty()) {
                            Text(
                                stringResource(R.string.cast_caption, state.title, NumberFormat.getIntegerInstance().format(state.items.size), NumberFormat.getIntegerInstance().format(maxOf(state.total, state.items.size))),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text2,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Segments(tab, { tab = it }, Modifier.padding(top = 16.dp))
                if (tab == Tab.Voices) {
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        YozoraFilterChip(label = stringResource(R.string.cast_japanese), selected = !english, onClick = { english = false })
                        YozoraFilterChip(label = stringResource(R.string.cast_english), selected = english, onClick = { english = true })
                    }
                }
            }
        }
        Crossfade(
            targetState = phase,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            animationSpec = tween(Motion.Medium, easing = Motion.Standard),
            label = "castPhase",
        ) { shown ->
            when (shown) {
                0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = c.text2, strokeWidth = 2.dp)
                }
                2 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.cast_error_title),
                        body = stringResource(R.string.see_all_error_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = viewModel::loadMore,
                    )
                }
                else -> if (state.items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(title = stringResource(R.string.cast_empty_title), body = stringResource(R.string.cast_empty_body))
                    }
                } else {
                    CastList(state, tab, english, viewModel::loadMore, onOpenCharacter, onOpenActor)
                }
            }
        }
    }
}

/** The design's segmented control: a surface2 track, the chosen half raised to the page colour. */
@Composable
private fun Segments(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Row(modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(14.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            Surface(
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(11.dp),
                color = if (on) c.bg else androidx.compose.ui.graphics.Color.Transparent,
            ) {
                Text(
                    stringResource(if (tab == Tab.Characters) R.string.cast_characters else R.string.cast_voices),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (on) c.text else c.text2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                )
            }
        }
    }
}

@Composable
private fun CastList(
    state: CastUiState,
    tab: Tab,
    english: Boolean,
    onLoadMore: () -> Unit,
    onOpenCharacter: (Long) -> Unit,
    onOpenActor: (Long) -> Unit,
) {
    val c = Yozora.colors
    val listState = rememberLazyListState()
    // Voice actors lists only the characters someone voices in that language.
    val rows = remember(state.items, tab, english) {
        if (tab == Tab.Voices) state.items.filter { (if (english) it.english else it.japanese) != null } else state.items
    }
    PrefetchWhenNearEnd(listState, state, onLoadMore)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.contentWidth(max = 720.dp).fillMaxSize().fadeTop(listState),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 6.dp, bottom = Space.ScreenBottom),
        ) {
            itemsIndexed(rows, key = { _, e -> tab.name + e.character.id }, contentType = { _, _ -> "cast" }) { _, entry ->
                if (tab == Tab.Characters) CharacterRow(entry, onOpenCharacter) else VoiceRow(entry, english, onOpenActor)
            }
            item(key = "footer", contentType = "footer") {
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

@Composable
private fun CharacterRow(entry: CastEntry, onOpen: (Long) -> Unit) {
    val c = Yozora.colors
    val voice = entry.japanese?.name
    PersonRow(
        image = entry.character.image,
        name = entry.character.name,
        subtitle = voice?.let { stringResource(R.string.cast_voiced_by, it) },
        onClick = { onOpen(entry.character.id) },
    ) {
        entry.role?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.text2) }
    }
}

@Composable
private fun VoiceRow(entry: CastEntry, english: Boolean, onOpen: (Long) -> Unit) {
    val c = Yozora.colors
    val actor = (if (english) entry.english else entry.japanese) ?: return
    PersonRow(
        image = actor.image,
        name = actor.name,
        subtitle = stringResource(R.string.cast_as, entry.character.name),
        onClick = { onOpen(actor.id) },
    ) {
        Text(stringResource(if (english) R.string.cast_en else R.string.cast_jp), style = YozoraText.Mono.copy(fontSize = 12.sp), color = c.text2)
    }
}

@Composable
private fun PrefetchWhenNearEnd(listState: LazyListState, state: CastUiState, onLoadMore: () -> Unit) {
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - PrefetchDistance
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.hasNext, state.loadingMore, state.moreFailed) {
        if (nearEnd && state.hasNext && !state.loadingMore && !state.moreFailed) onLoadMore()
    }
}
