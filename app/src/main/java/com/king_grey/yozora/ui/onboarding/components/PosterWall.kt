package com.king_grey.yozora.ui.onboarding.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.rememberPosterBitmap
import com.king_grey.yozora.ui.onboarding.OnboardingPosters
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

private val WallPadding = 20.dp
private val TileGap = 10.dp
private val TileRadius = 14.dp

/** Posters never get narrower than this, so a tablet shows more columns instead of huge tiles. */
private val MinTileWidth = 110.dp
private const val MinColumns = 3
private const val MaxColumns = 7

/** How one column drifts. [reverse] runs it downward; [shift] starts it on a different poster. */
private class ColumnSpec(val shift: Int, val speedDpPerSec: Float, val reverse: Boolean)

private val ColumnSpecs = listOf(
    ColumnSpec(shift = 0, speedDpPerSec = 14f, reverse = false),
    ColumnSpec(shift = 4, speedDpPerSec = 10f, reverse = true),
    ColumnSpec(shift = 7, speedDpPerSec = 17f, reverse = false),
    ColumnSpec(shift = 2, speedDpPerSec = 12f, reverse = true),
    ColumnSpec(shift = 5, speedDpPerSec = 15f, reverse = false),
    ColumnSpec(shift = 8, speedDpPerSec = 11f, reverse = true),
    ColumnSpec(shift = 1, speedDpPerSec = 16f, reverse = false),
)

/**
 * Columns of posters that drift forever, alternating up and down. It fills whatever space it is
 * given (the screen decides how tall), and the number of columns follows the width.
 */
@Composable
fun PosterWall(modifier: Modifier = Modifier) {
    val posters = OnboardingPosters.map { rememberPosterBitmap(it).value }

    // Wait until every poster is decoded, then fade the whole wall in once.
    val ready = posters.all { it != null }
    val fade by animateFloatAsState(
        targetValue = if (ready) 1f else 0f,
        animationSpec = tween(Motion.Long + 300, easing = Motion.Standard),
        label = "wallFade",
    )

    BoxWithConstraints(modifier.clipToBounds().graphicsLayer { alpha = fade }) {
        if (!ready) return@BoxWithConstraints
        val columns = wallColumns(maxWidth)
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = WallPadding),
            horizontalArrangement = Arrangement.spacedBy(TileGap),
        ) {
            repeat(columns) { index ->
                PosterColumn(
                    posters = posters.filterNotNull(),
                    spec = ColumnSpecs[index % ColumnSpecs.size],
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun wallColumns(width: Dp): Int {
    val usable = width - WallPadding * 2
    return ((usable + TileGap) / (MinTileWidth + TileGap)).toInt().coerceIn(MinColumns, MaxColumns)
}

/**
 * One drifting column. The poster list is laid out twice, one after the other, and the whole
 * column slides up by exactly one list length and starts over, which looks endless because the
 * second copy is identical to the first.
 *
 * The slide is a graphicsLayer translation, so each frame only moves a layer on the GPU: nothing
 * is recomposed, measured or re-rasterised, and the movement is sub-pixel smooth at any refresh rate.
 */
@Composable
private fun PosterColumn(
    posters: List<ImageBitmap>,
    spec: ColumnSpec,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val speedPxPerNano = with(density) { spec.speedDpPerSec.dp.toPx() } / 1_000_000_000f
    val gapPx = with(density) { TileGap.toPx() }

    // Distance travelled so far. Only the graphicsLayer below reads it.
    val travelled = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(speedPxPerNano) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            travelled.floatValue += (now - last) * speedPxPerNano
            last = now
        }
    }

    val tiles = remember(posters, spec.shift) { List(posters.size) { posters[(it + spec.shift) % posters.size] } }

    Column(
        modifier = modifier
            // Let the column be taller than the screen; the parent clips it.
            .wrapContentHeight(Alignment.Top, unbounded = true)
            .graphicsLayer {
                // Two copies plus the gaps between every tile: one cycle is half of that, plus half a gap.
                val cycle = (size.height + gapPx) / 2f
                val offset = travelled.floatValue % cycle
                translationY = if (spec.reverse) offset - cycle else -offset
            },
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        repeat(2) { tiles.forEach { Tile(it) } }
    }
}

@Composable
private fun Tile(bitmap: ImageBitmap) {
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(TileRadius))
            .background(Yozora.colors.surface2),
    )
}
