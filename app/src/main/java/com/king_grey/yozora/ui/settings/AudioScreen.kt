package com.king_grey.yozora.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.settings.components.ChoiceRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.SettingsPage

@Composable
fun AudioScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val saved by viewModel.settings.collectAsStateWithLifecycle()
    val settings = saved ?: UserSettings()
    SettingsPage(stringResource(R.string.settings_audio), onBack) {
        SettingsGroup {
            AudioLanguage.entries.forEachIndexed { index, audio ->
                if (index > 0) RowDivider()
                ChoiceRow(audio.label, audio == settings.audio, onClick = { viewModel.setAudio(audio) })
            }
        }
    }
}
