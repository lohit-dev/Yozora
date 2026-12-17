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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CastMember
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.fadeTop
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora

/** Start loading the next page when this many rows are left below the last visible one. */
private const val PrefetchDistance = 6

/** Every character of a show with the voice behind them, a page at a time. */
@Composable
fun CastScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val c = Yozora.colors
    val phase = when {
        state.failed -> 2
        state.loading -> 0
        else -> 1
    }
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth()) { CastHeader(onBack) }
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
                    CastList(state, viewModel::loadMore)
                }
            }
        }
    }
}

@Composable
private fun CastHeader(onBack: () -> Unit) {
    val c = Yozora.colors
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = c.text, modifier = Modifier.size(24.dp))
        }
        Text(
            stringResource(R.string.cast_title),
            style = MaterialTheme.typography.headlineMedium,
            color = c.text,
            modifier = Modifier.padding(start = 4.dp).semantics { heading() },
        )
    }
}

@Composable
private fun CastList(state: CastUiState, onLoadMore: () -> Unit) {
    val listState = rememberLazyListState()
    PrefetchWhenNearEnd(listState, state, onLoadMore)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.contentWidth(max = 720.dp).fillMaxSize().fadeTop(listState),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 8.dp, bottom = Space.ScreenBottom),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(state.items, key = { _, m -> m.name + "|" + m.voice }, contentType = { _, _ -> "cast" }) { _, member ->
                CastRow(member)
            }
            item(key = "footer", contentType = "footer") {
                Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                    when {
                        state.moreFailed -> TextButton(onClick = onLoadMore) {
                            Text(stringResource(R.string.see_all_more_failed), style = MaterialTheme.typography.labelLarge, color = Yozora.colors.text)
                        }
                        state.loadingMore -> CircularProgressIndicator(Modifier.size(24.dp), color = Yozora.colors.text2, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

/** Character on the left, the voice on the right; 16 outside, 8 padding, 8 inside: concentric corners. */
@Composable
private fun CastRow(member: CastMember) {
    val c = Yozora.colors
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = c.surface) {
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Portrait(member.image, member.name)
            Column(Modifier.weight(1f)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                member.role?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.text2, modifier = Modifier.padding(top = 2.dp)) }
            }
            if (member.voice != null) {
                Text(
                    member.voice,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(96.dp),
                )
                Portrait(member.voiceImage, member.voice)
            }
        }
    }
}

@Composable
private fun Portrait(url: String?, name: String) {
    val c = Yozora.colors
    if (url != null) {
        Poster(url = url, radius = 8.dp, modifier = Modifier.size(56.dp))
    } else {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            Text(name.take(2).uppercase(), style = MaterialTheme.typography.titleMedium, color = c.text2)
        }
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
