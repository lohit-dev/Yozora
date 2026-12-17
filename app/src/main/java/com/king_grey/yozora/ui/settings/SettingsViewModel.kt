package com.king_grey.yozora.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.repositories.SettingsRepository
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Exposes the saved settings and saves changes. Survives rotation, so the theme never flashes. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository
) : ViewModel() {

    /** Null until the saved settings are read, so the first frame already has the right theme. */
    val settings: StateFlow<UserSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setFont(font: AppFont) {
        viewModelScope.launch { repository.setFont(font) }
    }

    fun setPosterColors(on: Boolean) {
        viewModelScope.launch { repository.setPosterColors(on) }
    }

    fun setOnboarded() {
        viewModelScope.launch { repository.setOnboarded() }
    }

    fun setNavStyle(style: NavStyle) {
        viewModelScope.launch { repository.setNavStyle(style) }
    }
}
