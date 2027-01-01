package com.king_grey.yozora.ui.settings.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.MotionIcon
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
    Line(R.drawable.ic_theme, stringResource(R.string.appearance_theme), height = 52.dp, end = 11.dp) {
        // Each dot is 24 dp inside a 34 x 48 dp target: 10 dp between dots, and 16 dp to the card edge.
        Row(Modifier.selectableGroup()) {
            AppTheme.entries.forEach { theme ->
                Dot(theme, selected = theme == settings.theme, onClick = { onThemeChange(theme) })
            }
        }
    }
    RowDivider(afterIcon = true)
    Line(R.drawable.ic_font, stringResource(R.string.appearance_font), height = 56.dp, end = 16.dp) {
        SegmentedControl(
            labels = AppFont.entries.map { it.label },
            selected = settings.font.ordinal,
            onSelect = { onFontChange(AppFont.entries[it]) },
            modifier = Modifier.width(160.dp),
            fonts = AppFont.entries.map { it.family },
            compact = true,
        )
    }
    RowDivider(afterIcon = true)
    Line(R.drawable.ic_navbar, stringResource(R.string.appearance_navigation), height = 56.dp, end = 16.dp) {
        SegmentedControl(
            labels = NavChoices.map { stringResource(if (it == NavStyle.Material3) R.string.nav_material3 else R.string.nav_flat) },
            selected = NavChoices.indexOf(settings.navStyle),
            onSelect = { onNavStyleChange(NavChoices[it]) },
            modifier = Modifier.width(160.dp),
            compact = true,
        )
    }
}

/** Icon and name on the same lines as every other settings row, with an optional control at the end. */
@Composable
private fun Line(
    @DrawableRes icon: Int,
    title: String,
    height: Dp,
    end: Dp = 16.dp,
    trailing: @Composable () -> Unit = {},
) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = height).padding(start = 16.dp, end = end),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MotionIcon(icon, null, size = 20.dp, tint = c.text2)
        Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f).padding(start = 14.dp, end = 8.dp))
        trailing()
    }
}

/** A dot in the theme's tint, ticked when chosen. */
@Composable
private fun Dot(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 34.dp, height = 48.dp)
            // The tick is the feedback; a highlight here would show the oblong touch target.
            .selectable(selected = selected, interactionSource = null, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = theme.label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(theme.swatch), contentAlignment = Alignment.Center) {
            if (selected) {
                MotionIcon(R.drawable.ic_check, null, size = 14.dp, tint = Yozora.colors.text)
            }
        }
    }
}
