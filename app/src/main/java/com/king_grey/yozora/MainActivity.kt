package com.king_grey.yozora

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.king_grey.yozora.data.models.Toggle
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.navigation.AppNavigation
import com.king_grey.yozora.ui.account.AccountViewModel
import com.king_grey.yozora.ui.settings.SettingsViewModel
import com.king_grey.yozora.ui.splash.SplashScreen
import com.king_grey.yozora.ui.theme.YozoraTheme
import com.king_grey.yozora.utils.requestHighestRefreshRate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val accountViewModel: AccountViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark only: light icons on the status and navigation bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        requestHighestRefreshRate()
        // Only on a fresh start: after a rotation the same redirect is still in the intent and must not run twice.
        if (savedInstanceState == null) handleRedirect(intent)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                accountViewModel.signInFailed.collect {
                    Toast.makeText(this@MainActivity, R.string.sign_in_failed, Toast.LENGTH_LONG).show()
                }
            }
        }

        setContent {
            // Saveable so rotating the device doesn't play the splash again.
            var isSplashFinished by rememberSaveable { mutableStateOf(false) }
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val account by accountViewModel.account.collectAsStateWithLifecycle()

            if (!isSplashFinished) {
                YozoraTheme {
                    SplashScreen(onSplashFinished = { isSplashFinished = true })
                }
            } else {
                settings?.let { current ->
                    YozoraTheme(current.theme, current.font, current.reduceMotion) {
                        val haptics = LocalHapticFeedback.current
                        val vibrate = current.isOn(Toggle.Vibrate)
                        CompositionLocalProvider(LocalHapticFeedback provides if (vibrate) haptics else NoHaptics) {
                            AppNavigation(
                                settings = current,
                                account = account,
                                onOnboarded = settingsViewModel::setOnboarded,
                            )
                        }
                    }
                }
            }
        }
    }

    // singleTask: the Custom Tab returns here through yozora://auth, to the running activity.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleRedirect(intent)
    }

    private fun handleRedirect(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "yozora" && uri.host == "auth") accountViewModel.onRedirect(uri.fragment)
    }
}
