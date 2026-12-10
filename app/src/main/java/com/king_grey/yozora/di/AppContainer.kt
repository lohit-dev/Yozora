package com.king_grey.yozora.di

import android.content.Context
import com.king_grey.yozora.data.repositories.SettingsRepository

/** Builds the app-wide objects once. Hand them to ViewModels through their factories. */
class AppContainer(context: Context) {
    val settingsRepository = SettingsRepository(context)
}
