package com.king_grey.yozora.ui.settings.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.king_grey.yozora.ui.theme.Motion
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
    Header(R.drawable.ic_theme, stringResource(R.string.appearance_theme), settings.theme.label)
    // 12 dp here, plus 4 dp inside each 48 dp target, puts the first circle on the 16 dp line.
    Row(
        Modifier.fillMaxWidth().selectableGroup().padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AppTheme.entries.forEach { theme ->
            Swatch(theme, selected = theme == settings.theme, onClick = { onThemeChange(theme) })
        }
    }
    RowDivider(afterIcon = true)
    Header(R.drawable.ic_font, stringResource(R.string.appearance_font))
    SegmentedControl(
        labels = AppFont.entries.map { it.label },
        selected = settings.font.ordinal,
        onSelect = { onFontChange(AppFont.entries[it]) },
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        fonts = AppFont.entries.map { it.family },
    )
    RowDivider(afterIcon = true)
    Header(R.drawable.ic_navbar, stringResource(R.string.appearance_navigation))
    SegmentedControl(
        labels = NavChoices.map { stringResource(if (it == NavStyle.Material3) R.string.nav_material3 else R.string.nav_flat) },
        selected = NavChoices.indexOf(settings.navStyle),
        onSelect = { onNavStyleChange(NavChoices[it]) },
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
    )
}

/** Icon and name on the same lines as every other settings row, with the current choice at the end if it needs naming. */
@Composable
private fun Header(@DrawableRes icon: Int, title: String, value: String? = null) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = c.text2, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = c.text2)
    }
}

/** A circle split between the theme's page colour and its tint, ringed when chosen. */
@Composable
private fun Swatch(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    val ring by animateColorAsState(
        if (selected) c.text else Color.Transparent,
        tween(Motion.Short, easing = Motion.Standard),
        label = "swatchRing",
    )
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = theme.label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(40.dp).border(2.dp, ring, CircleShape).padding(4.dp)) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(0.5f to theme.colors.bg, 0.5f to theme.swatch))
                    .border(1.dp, c.text2.copy(alpha = 0.35f), CircleShape),
            )
        }
    }
}
