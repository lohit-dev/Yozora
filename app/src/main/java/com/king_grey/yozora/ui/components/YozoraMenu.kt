package com.king_grey.yozora.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora

/** The menu's corner, and the room around its rows. A row's corner is the difference, so the two stay concentric. */
private val MenuRadius = 20.dp
private val MenuInset = 8.dp

/** The app's popup menu: a rounded panel of [YozoraMenuItem]s. Material adds the [MenuInset] above and below itself. */
@Composable
fun YozoraMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 200.dp),
        shape = RoundedCornerShape(MenuRadius),
        containerColor = Yozora.colors.surface2,
    ) {
        content()
    }
}

@Composable
fun YozoraMenuItem(
    label: String,
    onClick: () -> Unit,
    icon: Int? = null,
    destructive: Boolean = false,
    selected: Boolean = false,
) {
    val c = Yozora.colors
    val color = if (destructive) c.err else c.text
    IconMoves { tap ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MenuInset)
                .clip(RoundedCornerShape(MenuRadius - MenuInset))
                .then(tap)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.selected = selected }
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) MotionIcon(icon, null, size = 20.dp, tint = color)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f))
            if (selected) MotionIcon(R.drawable.ic_check, null, size = 18.dp, tint = color)
        }
    }
}
