package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

// Concentric corners: whatever sits against the padding uses the panel's radius minus that padding.
internal val PanelRadius = 20.dp
internal val PanelPadding = 8.dp
internal val TileRadius = PanelRadius - PanelPadding

/** A card holding a row of tiles, with the name and note of the chosen one underneath. */
@Composable
internal fun PickerPanel(title: String, note: String, tiles: @Composable RowScope.() -> Unit) {
    val c = Yozora.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(PanelRadius)).background(c.surface).padding(PanelPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp), content = tiles)
        // 8 dp here plus the panel's 8 dp puts the text on the same 16 dp line as every settings row.
        Column(Modifier.padding(horizontal = 8.dp).padding(bottom = 4.dp).semantics(mergeDescendants = true) {}) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
    }
}
