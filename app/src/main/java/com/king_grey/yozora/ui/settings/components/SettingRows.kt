package com.king_grey.yozora.ui.settings.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.theme.Yozora

/** Back arrow and title, shared by Settings and Privacy. */
@Composable
internal fun SettingsTopBar(title: String, onBack: () -> Unit) {
    val c = Yozora.colors
    Box(Modifier.statusBarsPadding().contentWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = c.text, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
        }
    }
}

/** The rounded card that holds a section's rows. */
@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Yozora.colors.surface), content = content)
}

/** A line between two rows of a [SettingsGroup]. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Yozora.colors.line)
}

/** Icon, title, note, and whatever sits at the end. */
@Composable
internal fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    @DrawableRes icon: Int? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = Yozora.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = c.text2, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
        trailing()
    }
}

/** A row that opens something, marked with a chevron. */
@Composable
internal fun LinkRow(title: String, onClick: () -> Unit, note: String? = null, @DrawableRes icon: Int? = null) {
    SettingRow(title, Modifier.clickable(onClick = onClick), note, icon) {
        Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = Yozora.colors.text2, modifier = Modifier.size(16.dp))
    }
}

/** A row whose whole width flips its switch. */
@Composable
internal fun SwitchRow(title: String, note: String, @DrawableRes icon: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Yozora.colors
    SettingRow(title, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange), note, icon) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.btn,
                checkedThumbColor = c.onBtn,
                uncheckedTrackColor = c.surface2,
                uncheckedThumbColor = c.text2,
                uncheckedBorderColor = c.surface2,
            ),
        )
    }
}

/** Pick one of [options]; picking closes the dialog. */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, color = c.text) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = option == selected, role = Role.RadioButton) {
                                onPick(option)
                                onDismiss()
                            },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(label(option), style = MaterialTheme.typography.bodyLarge, color = c.text)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel), color = c.text) } },
    )
}
