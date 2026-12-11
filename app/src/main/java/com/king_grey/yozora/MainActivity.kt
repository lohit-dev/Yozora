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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.king_grey.yozora.navigation.AppNavigation
import com.king_grey.yozora.ui.settings.SettingsViewModel
import com.king_grey.yozora.ui.splash.SplashScreen
import com.king_grey.yozora.ui.theme.YozoraTheme
import com.king_grey.yozora.utils.requestHighestRefreshRate
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark only: light icons on the status and navigation bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        requestHighestRefreshRate()

        setContent {
            // Saveable so rotating the device doesn't play the splash again.
            var isSplashFinished by rememberSaveable { mutableStateOf(false) }
            val settings by settingsViewModel.settings.collectAsState()

            if (!isSplashFinished) {
                YozoraTheme {
                    SplashScreen(onSplashFinished = { isSplashFinished = true })
                }
            } else {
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
}
