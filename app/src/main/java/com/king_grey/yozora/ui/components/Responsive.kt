package com.king_grey.yozora.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Widest a column of text and controls gets before it stops growing and centres (tablets, landscape). */
val MaxContentWidth = 600.dp

/** Full width on phones, [max] wide and centred on anything bigger. */
fun Modifier.contentWidth(max: Dp = MaxContentWidth): Modifier = this
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = max)
    .fillMaxWidth()

/**
 * As many columns as fit with each at least [minCellWidth] wide, never fewer than [minCount].
 * Cells share the leftover width, so a 360 dp phone and a 412 dp phone both get two clean columns,
 * and a tablet gets more instead of two huge posters.
 */
@Stable
class MinColumns(
    private val minCellWidth: Dp,
    private val minCount: Int = 2,
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val minPx = minCellWidth.roundToPx()
        val count = maxOf(minCount, (availableSize + spacing) / (minPx + spacing))
        val usable = availableSize - spacing * (count - 1)
        val cell = usable / count
        val remainder = usable - cell * count
        return List(count) { cell + if (it < remainder) 1 else 0 }
    }
}
