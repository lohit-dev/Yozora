package com.king_grey.yozora.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.SegmentedControl
import com.king_grey.yozora.ui.settings.components.FontPicker
import com.king_grey.yozora.ui.settings.components.LivePreview
import com.king_grey.yozora.ui.settings.components.SettingsPage
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.settings.components.ThemePicker
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/** Material 3 comes first: it is the default. */
private val NavChoices = listOf(NavStyle.Material3, NavStyle.Flat)

/** One live preview, then theme, font and bottom bar. Each choice saves at once and shows in the preview. */
@Composable
fun AppearanceScreen(
    settings: UserSettings,
    onThemeChange: (AppTheme) -> Unit,
    onNavStyleChange: (NavStyle) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    SettingsPage(stringResource(R.string.appearance_title), onBack, modifier) {
        Enter(delayMs = 0) { LivePreview(settings.navStyle) }
        Enter(delayMs = 60) {
            SettingsSection(stringResource(R.string.appearance_theme)) {
                ThemePicker(settings.theme, onThemeChange)
            }
        }
        Enter(delayMs = 120) {
            SettingsSection(stringResource(R.string.appearance_font)) {
                FontPicker(settings.font, onFontChange)
            }
        }
        Enter(delayMs = 180) {
            SettingsSection(stringResource(R.string.appearance_navigation)) {
                SegmentedControl(
                    labels = NavChoices.map { stringResource(if (it == NavStyle.Material3) R.string.nav_material3 else R.string.nav_flat) },
                    selected = NavChoices.indexOf(settings.navStyle),
                    onSelect = { onNavStyleChange(NavChoices[it]) },
                )
                Text(
                    stringResource(if (settings.navStyle == NavStyle.Material3) R.string.nav_material3_note else R.string.nav_flat_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text2,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        Text(
            stringResource(R.string.appearance_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = c.text2,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun AppearancePreview() {
    YozoraTheme {
        AppearanceScreen(
            settings = UserSettings(),
            onThemeChange = {},
            onNavStyleChange = {},
            onFontChange = {},
            onBack = {},
        )
    }
}
