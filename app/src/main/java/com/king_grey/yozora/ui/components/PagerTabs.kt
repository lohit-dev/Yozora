package com.king_grey.yozora.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.Yozora
import kotlin.math.abs
import kotlin.math.floor

private val TabGap = 22.dp

/**
 * The design's text tabs over a hairline, driven by a pager. [position] is the pager's page plus its swipe offset,
 * so the 2 dp underline stretches and slides with the finger and the labels fade between text2 and text.
 * Left aligned and content sized like the design, which Material's tab rows (equal width, 48 dp tall) cannot do.
 */
@Composable
fun PagerTabs(
    labels: List<String>,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val widths = remember(labels.size) { mutableStateListOf<Int>().apply { repeat(labels.size) { add(0) } } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val y = size.height - 0.5.dp.toPx()
                drawLine(c.line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())

                val gap = TabGap.toPx()
                fun left(i: Int): Float {
                    var x = 0f
                    for (k in 0 until i) x += widths[k] + gap
                    return x
                }
                val p = position().coerceIn(0f, (labels.size - 1).toFloat())
                val from = floor(p).toInt()
                val to = (from + 1).coerceAtMost(labels.size - 1)
                val f = p - from
                val x = left(from) + (left(to) - left(from)) * f
                val w = widths[from] + (widths[to] - widths[from]) * f
                // 2 dp thick, reaching 1 dp below the row so it covers the hairline, like the design.
                drawRect(c.text, Offset(x, size.height - 1.dp.toPx()), Size(w, 2.dp.toPx()))
            }
            .padding(bottom = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(TabGap),
    ) {
        labels.forEachIndexed { index, label ->
            Text(
                text = label,
                // The design sets tabs at 14 px with a line height of 1, so the row is 14 + 24 of padding tall.
                style = MaterialTheme.typography.titleSmall.copy(lineHeight = 14.sp),
                color = lerp(c.text2, c.text, (1f - abs(position() - index)).coerceIn(0f, 1f)),
                maxLines = 1,
                modifier = Modifier
                    .onSizeChanged { widths[index] = it.width }
                    // Rounded, so the press ripple is a soft pill over the label, not a hard grey box.
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(vertical = 12.dp),
            )
        }
    }
}
