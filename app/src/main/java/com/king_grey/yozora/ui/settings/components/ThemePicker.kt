package com.king_grey.yozora.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

private val SwatchGap = 4.dp

/** Five swatches, each half page colour and half raised colour of its theme. */
@Composable
internal fun ThemePicker(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    PickerPanel(selected.label, selected.note) {
        AppTheme.entries.forEach { theme ->
            Swatch(theme, theme == selected, { onSelect(theme) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Swatch(theme: AppTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring by animateColorAsState(
        if (selected) Yozora.colors.text else Color.Transparent,
        tween(Motion.Short, easing = Motion.Standard),
        label = "swatchRing",
    )
    val p = theme.colors
    val inner = RoundedCornerShape(TileRadius - SwatchGap)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(TileRadius))
            .border(2.dp, ring, RoundedCornerShape(TileRadius))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = theme.label }
            .padding(SwatchGap),
    ) {
        Box(Modifier.fillMaxSize().clip(inner).background(p.bg).border(1.dp, p.line, inner)) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.5f).background(p.surface2))
            Box(Modifier.align(Alignment.Center).size(12.dp).background(p.text, CircleShape))
        }
    }
}
