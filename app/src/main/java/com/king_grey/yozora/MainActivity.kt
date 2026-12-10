package com.king_grey.yozora

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.king_grey.yozora.core.requestHighestRefreshRate
import com.king_grey.yozora.data.SettingsRepository
import com.king_grey.yozora.data.UserSettings
import com.king_grey.yozora.ui.navigation.YozoraApp
import com.king_grey.yozora.ui.theme.YozoraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Null until the saved settings are read, so the first frame already has the right theme. */
    private var settings by mutableStateOf<UserSettings?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash up until the saved theme and navigation style are loaded.
        installSplashScreen().setKeepOnScreenCondition { settings == null }
        super.onCreate(savedInstanceState)
        // Dark only: light icons on the status and navigation bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        requestHighestRefreshRate()

        val repository = SettingsRepository(applicationContext)
        setContent {
            LaunchedEffect(Unit) { repository.settings.collect { settings = it } }
            val scope = rememberCoroutineScope()

            settings?.let { current ->
                YozoraTheme(current.theme) {
                    YozoraApp(
                        settings = current,
                        onThemeChange = { scope.launch { repository.setTheme(it) } },
                        onNavStyleChange = { scope.launch { repository.setNavStyle(it) } },
                    )
                }
            }
        }
    }
}
