package com.king_grey.yozora.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.data.models.HomeTitle
import com.king_grey.yozora.data.models.RankedTitle
import com.king_grey.yozora.ui.components.PosterCard
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import kotlin.math.abs

private val ShelfPadding = PaddingValues(horizontal = 20.dp)
private val ShelfGap = Arrangement.spacedBy(12.dp)

/** Section title on the left, a quiet link on the right. The two sit on one text baseline. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val c = Yozora.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.text,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (actionLabel != null) {
            // Material's own text button, trimmed to the design's quiet link: no extra touch padding, text colour 2.
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.offset(x = 8.dp).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.text2),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Wide cards with a thin progress line along the bottom edge. */
@Composable
fun ContinueShelf(
    items: List<ContinueEntry>,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.id }, contentType = { "continue" }) { entry ->
            PosterCard(
                cover = entry.cover,
                title = entry.title,
                meta = if (entry.season != null) {
                    stringResource(R.string.home_left_season, entry.season, entry.episode, entry.minutesLeft)
                } else {
                    stringResource(R.string.home_left_open, entry.episode, entry.minutesLeft)
                },
                onClick = { onOpen(entry.id) },
                modifier = Modifier.width(236.dp),
                aspectRatio = 16f / 9f,
                overlay = { ProgressLine(entry.progress, Modifier.align(Alignment.BottomStart)) },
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
    val strokePx = with(LocalDensity.current) { 2.dp.toPx() }
    LazyRow(modifier, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.title.id }, contentType = { "ranked" }) { ranked ->
            PosterCard(
                cover = ranked.title.cover,
                title = ranked.title.title,
                meta = ranked.title.meta,
                onClick = { onOpen(ranked.title.id) },
                modifier = Modifier.width(136.dp),
                metaEnd = if (ranked.change != 0) {
                    { RankChange(ranked.change) }
                } else {
                    null
                },
                overlay = {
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
                        text = ranked.rank.toString(),
                        style = YozoraText.Rank.copy(drawStyle = Stroke(width = strokePx)),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 2.dp),
                    )
                },
            )
        }
    }
}

/** How far a show moved: a small arrow and the number, green up and red down, at the right end of the meta line. */
@Composable
private fun RankChange(change: Int) {
    val c = Yozora.colors
    val up = change > 0
    val tint = if (up) c.ok else c.err
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_next),
            contentDescription = null,
            tint = tint,
            // The chevron points right in the icon set: turned up for a rise, down for a fall.
            modifier = Modifier.size(14.dp).rotate(if (up) -90f else 90f),
        )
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
    LazyRow(modifier, contentPadding = ShelfPadding, horizontalArrangement = ShelfGap) {
        items(items, key = { it.id }, contentType = { "poster" }) { item ->
            PosterCard(
                cover = item.cover,
                title = item.title,
                meta = item.meta,
                onClick = { onOpen(item.id) },
                modifier = Modifier.width(cardWidth),
            )
        }
    }
}
