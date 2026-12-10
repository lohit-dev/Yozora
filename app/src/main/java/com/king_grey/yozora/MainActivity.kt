package com.king_grey.yozora

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.king_grey.yozora.navigation.AppNavigation
import com.king_grey.yozora.ui.settings.SettingsViewModel
import com.king_grey.yozora.ui.theme.YozoraTheme
import com.king_grey.yozora.utils.requestHighestRefreshRate
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash up until the saved theme and navigation style are loaded.
        installSplashScreen().setKeepOnScreenCondition { settingsViewModel.settings.value == null }
        super.onCreate(savedInstanceState)
        // Dark only: light icons on the status and navigation bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        requestHighestRefreshRate()

        setContent {
            val settings by settingsViewModel.settings.collectAsState()

            settings?.let { current ->
                YozoraTheme(current.theme) {
                    AppNavigation(
                        settings = current,
                        onThemeChange = settingsViewModel::setTheme,
                        onNavStyleChange = settingsViewModel::setNavStyle,
                    )
                }
            }
        }
    }
}
