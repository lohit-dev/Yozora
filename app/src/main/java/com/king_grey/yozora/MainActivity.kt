package com.king_grey.yozora

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.king_grey.yozora.ui.debug.ThemeShowcase
import com.king_grey.yozora.ui.onboarding.OnboardingScreen
import com.king_grey.yozora.ui.theme.YozoraTheme
import com.king_grey.yozora.ui.theme.YozoraThemeId

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Dark only: light icons on the status and navigation bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Request 120Hz refresh rate for the app window
        window.attributes = window.attributes.apply {
            preferredRefreshRate = 120f
        }
        setContent {
            var themeId by rememberSaveable { mutableStateOf(YozoraThemeId.Black) }
            // Temporary: no navigation yet, so a flag decides Onboarding or the showcase (stands in for Home).
            var onboarded by rememberSaveable { mutableStateOf(false) }
            YozoraTheme(themeId) {
                if (onboarded) {
                    ThemeShowcase(themeId = themeId, onThemeChange = { themeId = it })
                } else {
                    OnboardingScreen(
                        onContinueWithAniList = { onboarded = true },
                        onSkip = { onboarded = true },
                    )
                }
            }
        }
    }
}
