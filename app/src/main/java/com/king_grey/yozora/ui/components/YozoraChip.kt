package com.king_grey.yozora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

/** Filter pill. The selected one is the white button colour; [count] is a quiet mono number after the label. */
@Composable
fun YozoraChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    val c = Yozora.colors
    val container by animateColorAsState(
        targetValue = if (selected) c.btn else c.surface2,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "chipContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) c.onBtn else c.text,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "chipContent",
    )
    val countColor by animateColorAsState(
        targetValue = if (selected) c.onBtn.copy(alpha = 0.6f) else c.text2,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "chipCount",
    )
    val press = rememberPressScale()
    Row(
        modifier = modifier
            .then(press.modifier)
            .height(36.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = press.interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
        if (count != null) {
            Text(
                text = count.toString(),
                style = YozoraText.Mono.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                color = countColor,
            )
        }
    }
}
