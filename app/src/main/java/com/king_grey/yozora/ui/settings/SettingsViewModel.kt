package com.king_grey.yozora.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.king_grey.yozora.YozoraApplication
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.repositories.SettingsRepository
import com.king_grey.yozora.ui.theme.AppTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Exposes the saved settings and saves changes. Survives rotation, so the theme never flashes. */
class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    /** Null until the saved settings are read, so the first frame already has the right theme. */
    val settings: StateFlow<UserSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setNavStyle(style: NavStyle) {
        viewModelScope.launch { repository.setNavStyle(style) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as YozoraApplication
                SettingsViewModel(app.container.settingsRepository)
            }
        }
    }
}
