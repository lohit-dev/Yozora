package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.SegmentedControl
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Yozora

/** Material 3 comes first: it is the default. */
private val NavChoices = listOf(NavStyle.Material3, NavStyle.Flat)

/** Theme, font and bottom bar, for the top of a [SettingsGroup]. Each saves at once and applies to the whole app. */
@Composable
internal fun AppearanceRows(
    settings: UserSettings,
    onThemeChange: (AppTheme) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onNavStyleChange: (NavStyle) -> Unit,
) {
    // Theme dots spread across the whole card; no label, the colours say what they are.
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AppTheme.entries.forEach { theme ->
            Dot(theme, selected = theme == settings.theme, onClick = { onThemeChange(theme) })
        }
    }
    Line(stringResource(R.string.appearance_font)) {
        SegmentedControl(
            labels = AppFont.entries.map { it.label },
            selected = settings.font.ordinal,
            onSelect = { onFontChange(AppFont.entries[it]) },
            modifier = Modifier.width(198.dp),
            fonts = AppFont.entries.map { it.family },
            compact = true,
        )
    }
    Line(stringResource(R.string.appearance_navigation)) {
        SegmentedControl(
            labels = NavChoices.map { stringResource(if (it == NavStyle.Material3) R.string.nav_material3 else R.string.nav_flat) },
            selected = NavChoices.indexOf(settings.navStyle),
            onSelect = { onNavStyleChange(NavChoices[it]) },
            modifier = Modifier.width(158.dp),
            compact = true,
        )
    }
}

/** A name with its control at the end. */
@Composable
private fun Line(title: String, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = Yozora.colors.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
        trailing()
    }
}

/** A dot in the theme's tint, ringed and ticked when chosen. */
@Composable
private fun Dot(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    Box(
        Modifier
            .size(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = theme.label },
        contentAlignment = Alignment.Center,
    ) {
        val ring = if (selected) Modifier.border(2.dp, c.text, CircleShape).padding(4.dp) else Modifier.padding(4.dp)
        Box(Modifier.size(36.dp).then(ring).clip(CircleShape).background(theme.swatch), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = c.text, modifier = Modifier.size(14.dp))
            }
        }
    }
}
