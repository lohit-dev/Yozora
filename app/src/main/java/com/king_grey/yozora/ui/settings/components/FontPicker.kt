package com.king_grey.yozora.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

/** One tile per font, each written in its own face. */
@Composable
internal fun FontPicker(selected: AppFont, onSelect: (AppFont) -> Unit) {
    val c = Yozora.colors
    PickerPanel(selected.label, selected.note) {
        AppFont.entries.forEach { font ->
            val on = font == selected
            val fill by animateColorAsState(
                if (on) c.surface2 else c.surface,
                tween(Motion.Short, easing = Motion.Standard),
                label = "fontTile",
            )
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(TileRadius))
                    .background(fill)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(font) })
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Aa", style = TextStyle(fontFamily = font.family, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 28.sp), color = if (on) c.text else c.text2)
                Text(font.label, style = TextStyle(fontFamily = font.family, fontSize = 12.sp, lineHeight = 16.sp), color = if (on) c.text else c.text2, maxLines = 1)
            }
        }
    }
}
