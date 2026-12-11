package com.king_grey.yozora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

/** Text tabs over a hairline; the selected one is full colour with a 2 dp underline. */
@Composable
fun UnderlineTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val line = Yozora.colors.line
    val indicator = Yozora.colors.text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val y = size.height - 0.5.dp.toPx()
                drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            .padding(bottom = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val color by animateColorAsState(
                targetValue = if (selected) Yozora.colors.text else Yozora.colors.text2,
                animationSpec = tween(Motion.Short, easing = Motion.Standard),
                label = "tabColor",
            )
            Text(
                text = label,
                // The design sets tabs at 14 px with a line height of 1, so the row is 14 + 24 of padding tall.
                style = MaterialTheme.typography.titleSmall.copy(lineHeight = 14.sp),
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .selectable(
                        selected = selected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    // Drawn behind the tab's own bounds: the underline can never make the tab wider,
                    // and it covers the hairline at the bottom.
                    .drawBehind {
                        if (selected) {
                            // 2 dp thick, reaching 1 dp below the tab so it covers the hairline, like the design.
                            drawRect(indicator, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = Size(size.width, 2.dp.toPx()))
                        }
                    }
                    .padding(vertical = 12.dp),
            )
        }
    }
}
