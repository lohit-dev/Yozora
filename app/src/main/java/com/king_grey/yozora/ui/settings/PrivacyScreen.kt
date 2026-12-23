package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingRow
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Yozora

/** Font names and their licence files in assets/licenses. */
private val Fonts = listOf(
    "Geist" to "OFL-Geist.txt",
    "Geist Mono" to "OFL-Geist-Mono.txt",
    "Inter" to "OFL-Inter.txt",
    "Roboto" to "OFL-Roboto.txt",
    "Roboto Mono" to "OFL-Roboto-Mono.txt",
    "Shippori Mincho" to "OFL-Shippori-Mincho.txt",
    "Anton" to "OFL-Anton.txt",
)

/** What the app keeps and sends, and the licences of the fonts it ships. */
@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(stringResource(R.string.privacy_title), onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.contentWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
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
                            LinkRow(name, onClick = { open = file })
                        }
                    }
                }
            }
        }
    }

    open?.let { file ->
        val text = remember(file) { context.assets.open("licenses/" + file).bufferedReader().use { it.readText() } }
        AlertDialog(
            onDismissRequest = { open = null },
            containerColor = c.surface,
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(text, style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
            },
            confirmButton = { TextButton(onClick = { open = null }) { Text(stringResource(android.R.string.ok), color = c.text) } },
        )
    }
}
