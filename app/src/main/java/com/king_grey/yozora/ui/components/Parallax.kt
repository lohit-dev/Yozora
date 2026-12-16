package com.king_grey.yozora.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Horizontal parallax for a picture inside a frame that clips it (a [Poster]): the picture slides up to [travel]
 * sideways against the scroll, so it seems set back from its frame. [fraction] is -1..1, where 0 is the middle of
 * the scroll area. The picture is enlarged by exactly the travel, so no edge of it ever shows.
 *
 * [fraction] runs in the layer phase: scrolling moves the picture without recomposing or measuring anything.
 */
fun Modifier.parallaxX(travel: Dp, fraction: () -> Float): Modifier = graphicsLayer {
    val t = travel.toPx()
    val grow = 1f + 2f * t / size.width
    scaleX = grow
    scaleY = grow
    translationX = -fraction().coerceIn(-1f, 1f) * t
}

/**
 * [parallaxX] for a list that scrolls up and down: the picture slides up to [travel] vertically against the scroll,
 * so the motion has the direction of the finger's. Enlarged by exactly the travel, so no edge shows.
 */
fun Modifier.parallaxY(travel: Dp, fraction: () -> Float): Modifier = graphicsLayer {
    val t = travel.toPx()
    val grow = 1f + 2f * t / size.height
    scaleX = grow
    scaleY = grow
    translationY = -fraction().coerceIn(-1f, 1f) * t
}

/** Where the item with [key] is along a horizontally scrolling row: -1 at the start edge, 0 in the middle, 1 at the end. */
fun LazyListState.rowFraction(key: Any): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
    val half = info.viewportSize.width / 2f
    return if (half == 0f) 0f else (item.offset + item.size / 2f - half) / half
}

/** [columnFraction] for a grid. */
fun LazyGridState.columnFraction(key: Any): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
    val half = info.viewportSize.height / 2f
    return if (half == 0f) 0f else (item.offset.y + item.size.height / 2f - half) / half
}
