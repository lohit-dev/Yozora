package com.king_grey.yozora.ui.home.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.king_grey.yozora.ui.components.ConfirmDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.RankedTitle
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.components.fadeEdges
import com.king_grey.yozora.ui.components.parallaxX
import com.king_grey.yozora.ui.components.rowFraction
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import kotlin.math.abs

private val ShelfPadding = PaddingValues(horizontal = Space.Page)
private val ShelfGap = Arrangement.spacedBy(Space.Gap)
private val HeaderHeight = 32.dp

/**
 * Section title on the left, a quiet link on the right. Every header is the same height, with or without a link,
 * so the gap under it never changes from section to section.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val c = Yozora.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = HeaderHeight).padding(horizontal = Space.Page),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.text,
            modifier = Modifier.weight(1f, fill = false).semantics { heading() },
        )
        if (actionLabel != null) {
            // Not Material's TextButton: it is never narrower than 58 dp and centres its label, so a short link
            // like "Airing" ended further left than "See all". This one always ends on the page margin.
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier
                    // The 8 dp of padding is the touch area; the offset gives it back so the text itself ends on the margin.
                    .offset(x = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

/** Wide cards with a thin progress line along the bottom edge. */
/** How far a shelf picture slides inside its card from one end of the screen to the other. */
private val ShelfParallax = 24.dp

@Composable
fun ContinueShelf(
    items: List<ContinueEntry>,
    onContinue: (titleId: Long, episode: Int) -> Unit,
    openingId: Long?,
    onRemove: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var removing by remember { mutableStateOf<ContinueEntry?>(null) }
    removing?.let { entry ->
        ConfirmDialog(
            title = stringResource(R.string.continue_remove_title),
            body = stringResource(R.string.continue_remove_body, entry.title),
            confirm = stringResource(R.string.downloads_remove),
            onConfirm = { onRemove(entry.id) },
            onDismiss = { removing = null },
        )
    }
    LazyRow(modifier.fadeEdges(listState), state = listState, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.id }, contentType = { "continue" }) { entry ->
            PosterCard(
                // The episode's own picture when there is one, the poster only when there is not.
                cover = entry.still ?: entry.cover,
                title = entry.title,
                meta = if (entry.resuming) {
                    stringResource(R.string.home_resume_episode, entry.episode)
                } else if (entry.episodeMinutes != null) {
                    stringResource(R.string.home_next_episode_minutes, entry.episode, entry.episodeMinutes)
                } else {
                    stringResource(R.string.home_next_episode, entry.episode)
                },
                onClick = { onContinue(entry.id, entry.episode) },
                onLongClick = { removing = entry },
                modifier = Modifier.width(236.dp),
                aspectRatio = 16f / 9f,
                imageModifier = Modifier.parallaxX(ShelfParallax) { listState.rowFraction(entry.id) },
                overlay = {
                    if (entry.id == openingId) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center).size(32.dp), color = OnArt, strokeWidth = 3.dp)
                    }
                    ProgressLine(entry.progress, Modifier.align(Alignment.BottomStart))
                },
            )
        }
    }
}

@Composable
private fun ProgressLine(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.28f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(OnArt))
    }
}

/** Posters with a big outlined rank number over a dark fade, and how far each moved. */
@Composable
fun TrendingShelf(
    items: List<RankedTitle>,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LazyRow(modifier.fadeEdges(listState), state = listState, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.title.id }, contentType = { "ranked" }) { ranked ->
            PosterCard(
                cover = ranked.title.cover,
                title = ranked.title.title,
                meta = ranked.title.meta,
                onClick = { onOpen(ranked.title.id) },
                modifier = Modifier.width(136.dp),
                imageModifier = Modifier.parallaxX(ShelfParallax) { listState.rowFraction(ranked.title.id) },
                sharedId = ranked.title.id,
                metaEnd = if (ranked.change != 0) {
                    { RankChange(ranked.change) }
                } else {
                    null
                },
                overlay = { RankOverlay(ranked.rank) },
            )
        }
    }
}

/** A dark fade up the poster's lower part with its rank as a big outlined figure, for ranked shelves and lists. */
@Composable
fun BoxScope.RankOverlay(rank: Int) {
    val strokePx = with(LocalDensity.current) { 2.dp.toPx() }
    Box(
        Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .fillMaxHeight(0.68f)
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0f),
                    0.62f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Black.copy(alpha = 0.94f),
                ),
            ),
    )
    Text(
        text = rank.toString(),
        style = YozoraText.Rank.copy(drawStyle = Stroke(width = strokePx)),
        color = Color.White,
        // The font's line box keeps room for descenders the digits never use, so the figure is moved down
        // until it sits near the bottom edge of the poster instead of floating above it.
        modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 2.dp).offset(y = 12.dp),
    )
}

/** How far a show moved: a small arrow and the number, green up and red down, at the right end of the meta line. */
@Composable
private fun RankChange(change: Int) {
    val c = Yozora.colors
    val up = change > 0
    val tint = if (up) c.ok else c.err
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        MotionIcon(R.drawable.ic_next, null, modifier = Modifier.rotate(if (up) -90f else 90f), size = 14.dp, tint = tint)
        Text(abs(change).toString(), style = YozoraText.Mono.copy(fontSize = 12.sp), color = tint)
    }
}

/** Plain poster shelf; [cardWidth] is 120 for recommendations and 110 for Top rated, as in the design. */
@Composable
fun PosterShelf(
    items: List<HomeTitle>,
    cardWidth: Dp,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LazyRow(modifier.fadeEdges(listState), state = listState, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.id }, contentType = { "poster" }) { item ->
            PosterCard(
                cover = item.cover,
                title = item.title,
                meta = item.meta,
                onClick = { onOpen(item.id) },
                modifier = Modifier.width(cardWidth),
                imageModifier = Modifier.parallaxX(ShelfParallax) { listState.rowFraction(item.id) },
                sharedId = item.id,
            )
        }
    }
}
