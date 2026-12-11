package com.king_grey.yozora.ui.schedule.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.components.rememberPressScale
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Seven day tiles in a row. The selected day is the white button colour. */
@Composable
fun WeekStrip(
    days: List<LocalDate>,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { day ->
            DayTile(day, day == selected, { onSelect(day) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayTile(day: LocalDate, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val container by animateColorAsState(
        targetValue = if (selected) c.btn else c.surface2,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "dayContainer",
    )
    val weekday by animateColorAsState(
        targetValue = if (selected) c.onBtn.copy(alpha = 0.7f) else c.text2,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "dayWeekday",
    )
    val number by animateColorAsState(
        targetValue = if (selected) c.onBtn else c.text,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "dayNumber",
    )
    val press = rememberPressScale()
    Column(
        modifier = modifier
            .then(press.modifier)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = press.interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.2.sp),
            color = weekday,
            maxLines = 1,
        )
        Text(
            text = day.dayOfMonth.toString(),
            style = YozoraText.Mono.copy(fontSize = 15.sp, lineHeight = 21.75.sp, fontWeight = FontWeight.Medium),
            color = number,
        )
    }
}
