package com.king_grey.yozora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

/**
 * Material 3 [FilterChip] in the Yozora look: a pill on the raised surface, the white button colour when
 * selected. [count] is a quiet mono number after the label.
 */
@Composable
fun YozoraFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    val c = Yozora.colors
    // Without this the chip takes a 48 dp tall layout box and every gap around it grows by 6 dp.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            modifier = modifier.height(36.dp),
            shape = CircleShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = c.surface2,
                labelColor = c.text,
                selectedContainerColor = c.btn,
                selectedLabelColor = c.onBtn,
            ),
            label = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    if (count != null) {
                        Text(
                            text = count.toString(),
                            style = YozoraText.Mono.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                            color = if (selected) c.onBtn.copy(alpha = 0.6f) else c.text2,
                        )
                    }
                }
            },
        )
    }
}
