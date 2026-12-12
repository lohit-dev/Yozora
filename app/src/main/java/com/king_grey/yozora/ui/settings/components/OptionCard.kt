package com.king_grey.yozora.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

private val CardShape = RoundedCornerShape(16.dp)
// Concentric with the card: its 16 dp corner minus the 10 dp padding around the preview.
internal val PreviewShape = RoundedCornerShape(6.dp)
private val PreviewHeight = 96.dp

/**
 * One choice: a small preview, a name and a note. The selected card gets a 2 dp text-coloured
 * border and a check, the others a hairline.
 */
@Composable
internal fun OptionCard(
    title: String,
    note: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable BoxScope.() -> Unit,
) {
    val c = Yozora.colors
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.text else c.line,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "cardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "cardBorderWidth",
    )
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(c.surface)
            .border(borderWidth, borderColor, CardShape)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PreviewHeight)
                .clip(PreviewShape),
        ) {
            preview()
            if (selected) CheckBadge(Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Column(Modifier.padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
    }
}

@Composable
private fun CheckBadge(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(c.btn),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = c.onBtn, modifier = Modifier.size(13.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A)
@Composable
private fun OptionCardPreview() {
    YozoraTheme {
        Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OptionCard(
                title = AppTheme.Dusk.label,
                note = AppTheme.Dusk.note,
                selected = true,
                onClick = {},
                modifier = Modifier.weight(1f),
            ) { ThemePreview(AppTheme.Dusk.colors) }
            OptionCard(
                title = AppTheme.Forest.label,
                note = AppTheme.Forest.note,
                selected = false,
                onClick = {},
                modifier = Modifier.weight(1f),
            ) { ThemePreview(AppTheme.Forest.colors) }
        }
    }
}
