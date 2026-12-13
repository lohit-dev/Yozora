package com.king_grey.yozora.ui.schedule.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.components.rememberPressScale
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.abs

private val Gap = 6.dp
private val Corner = 16.dp

/**
 * Seven day tiles in a row. The white pill is not part of any tile: it is drawn at [position]
 * (the pager's page plus its swipe offset), so it slides with the finger while the pages swipe
 * and glides to the tapped day, and each tile's text fades between the two colours as the pill passes.
 */
@Composable
fun WeekStrip(
    days: List<LocalDate>,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val gap = Gap.toPx()
                val tileWidth = (size.width - gap * (days.size - 1)) / days.size
                val radius = CornerRadius(Corner.toPx())
                val tile = Size(tileWidth, size.height)
                days.indices.forEach { i ->
                    drawRoundRect(c.surface2, Offset(i * (tileWidth + gap), 0f), tile, radius)
                }
                drawRoundRect(c.btn, Offset(position() * (tileWidth + gap), 0f), tile, radius)
            },
        horizontalArrangement = Arrangement.spacedBy(Gap),
    ) {
        days.forEachIndexed { index, day ->
            DayTile(day, index, position, { onSelect(index) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayTile(day: LocalDate, index: Int, position: () -> Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    // 1 while the pill is on this tile, 0 once it is a tile away. Derived, so only the tiles the pill
    // is passing recompose while it moves; the other five see 0 on every frame and are skipped.
    val onPill by remember { derivedStateOf { (1f - abs(position() - index)).coerceIn(0f, 1f) } }
    val press = rememberPressScale()
    Column(
        modifier = modifier
            .then(press.modifier)
            .clip(RoundedCornerShape(Corner))
            .clickable(interactionSource = press.interactionSource, indication = null, role = Role.Tab, onClick = onClick)
            // Read when accessibility asks, not on every frame of the pill moving.
            .semantics { selected = position() - index in -0.5f..0.5f }
            .padding(vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalLocale.current.platformLocale),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = lerp(c.text2, c.onBtn.copy(alpha = 0.7f), onPill),
            maxLines = 1,
        )
        Text(
            text = day.dayOfMonth.toString(),
            style = YozoraText.Mono.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
            color = lerp(c.text, c.onBtn, onPill),
        )
    }
}
