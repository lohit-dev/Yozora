package com.king_grey.yozora.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingRow
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.SettingsPage
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.theme.Yozora

/** Font names and their licence files in assets/licenses. */
private val Fonts = listOf(
    "Geist" to "OFL-Geist.txt",
    "Geist Mono" to "OFL-Geist-Mono.txt",
    "Inter" to "OFL-Inter.txt",
    "Source Serif 4" to "OFL-Source-Serif-4.txt",
    "Trebuchet MS" to "Trebuchet-MS.txt",
    "Shippori Mincho" to "OFL-Shippori-Mincho.txt",
    "Anton" to "OFL-Anton.txt",
)

/** What the app keeps and sends, and the licences of the fonts it ships. */
@Composable
fun PrivacyScreen(onBack: () -> Unit, onOpenLicense: (String) -> Unit) {
    SettingsPage(stringResource(R.string.privacy_title), onBack) {
        SettingsSection(stringResource(R.string.privacy_section)) {
            SettingsGroup {
                SettingRow(stringResource(R.string.privacy_kept), note = stringResource(R.string.privacy_kept_note))
                RowDivider()
                SettingRow(stringResource(R.string.privacy_sent), note = stringResource(R.string.privacy_sent_note))
                RowDivider()
                SettingRow(stringResource(R.string.privacy_remove), note = stringResource(R.string.privacy_remove_note))
            }
        }
        SettingsSection(stringResource(R.string.privacy_fonts)) {
            SettingsGroup {
                Fonts.forEachIndexed { index, (name, file) ->
                    if (index > 0) RowDivider()
                    LinkRow(name, onClick = { onOpenLicense(file) })
                }
            }
        }
    }
}

/** The full text of one licence from assets/licenses. */
@Composable
fun LicenseScreen(file: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember(file) { context.assets.open("licenses/" + file).bufferedReader().use { it.readText() } }
    SettingsPage(Fonts.firstOrNull { it.second == file }?.first.orEmpty(), onBack) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2)
    }
}
