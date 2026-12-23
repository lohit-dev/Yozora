package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.background
import com.king_grey.yozora.ui.settings.components.CheckCircle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.AppearanceHeader
import com.king_grey.yozora.ui.settings.components.FontPreview
import com.king_grey.yozora.ui.settings.components.NavPreview
import com.king_grey.yozora.ui.settings.components.OptionCard
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.settings.components.ThemePreview
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/** Theme, font and bottom navigation style. Each saves immediately and applies live. */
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding(),
    ) {
        Box(Modifier.contentWidth()) { AppearanceHeader(onBack) }
        // The scroll area is full width so swiping works anywhere; the content inside is capped and centred.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .contentWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Enter(delayMs = 0) {
                    SettingsSection(stringResource(R.string.appearance_theme)) {
                        AppTheme.entries.forEach { theme ->
                            ThemeCard(theme, selected = theme == settings.theme, onClick = { onThemeChange(theme) })
                        }
                        Text(stringResource(R.string.appearance_footnote), style = MaterialTheme.typography.bodySmall, color = c.text2)
                    }
                }
                Enter(delayMs = 100) {
                    SettingsSection(stringResource(R.string.appearance_font)) {
                        AppFont.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { font ->
                                    OptionCard(
                                        title = font.label,
                                        note = font.note,
                                        selected = font == settings.font,
                                        onClick = { onFontChange(font) },
                                        modifier = Modifier.weight(1f),
                                    ) { FontPreview(font) }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Enter(delayMs = 200) {
                    SettingsSection(stringResource(R.string.appearance_navigation)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OptionCard(
                                title = stringResource(R.string.nav_flat),
                                note = stringResource(R.string.nav_flat_note),
                                selected = settings.navStyle == NavStyle.Flat,
                                onClick = { onNavStyleChange(NavStyle.Flat) },
                                modifier = Modifier.weight(1f),
                            ) { NavPreview(NavStyle.Flat) }
                            OptionCard(
                                title = stringResource(R.string.nav_material3),
                                note = stringResource(R.string.nav_material3_note),
                                selected = settings.navStyle == NavStyle.Material3,
                                onClick = { onNavStyleChange(NavStyle.Material3) },
                                modifier = Modifier.weight(1f),
                            ) { NavPreview(NavStyle.Material3) }
                        }
                    }
                }
            }
        }
    }
}

/** The design's theme card: a small screen in that theme, then its name and a check. */
@Composable
private fun ThemeCard(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(2.dp, if (selected) c.text else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(14.dp))) { ThemePreview(theme.colors) }
        Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(theme.label, style = MaterialTheme.typography.bodyLarge, color = c.text)
                Text(theme.note, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            CheckCircle(selected)
        }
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
