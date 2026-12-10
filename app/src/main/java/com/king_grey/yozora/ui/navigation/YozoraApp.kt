package com.king_grey.yozora.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.king_grey.yozora.ui.debug.ThemeShowcase
import com.king_grey.yozora.ui.onboarding.OnboardingScreen
import com.king_grey.yozora.ui.screens.PlaceholderScreen
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraThemeId

/**
 * Root of the app: Onboarding, then the four tabs with the bottom bar.
 * Add detail screens (title, player) as more composable() routes; they will not show the bar.
 */
@Composable
fun YozoraApp(
    themeId: YozoraThemeId,
    onThemeChange: (YozoraThemeId) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showBar = Tab.entries.any { it.route == route }

    fun enterApp() {
        navController.navigate(Tab.Home.route) {
            // Onboarding is gone for good: Back from Home leaves the app instead of returning to it.
            popUpTo(Routes.Onboarding) { inclusive = true }
        }
    }

    Scaffold(
        containerColor = Yozora.colors.bg,
        // Every screen handles its own system bar insets, so the scaffold adds none.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                YozoraBottomBar(
                    currentRoute = route,
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(Tab.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = Routes.Onboarding,
            modifier = Modifier.padding(inner),
        ) {
            composable(Routes.Onboarding) {
                OnboardingScreen(
                    onContinueWithAniList = ::enterApp,
                    onSkip = ::enterApp,
                )
            }
            // Home is the theme showcase for now so themes stay switchable.
            composable(Tab.Home.route) { ThemeShowcase(themeId = themeId, onThemeChange = onThemeChange) }
            composable(Tab.Search.route) { PlaceholderScreen(stringResource(Tab.Search.label)) }
            composable(Tab.Library.route) { PlaceholderScreen(stringResource(Tab.Library.label)) }
            composable(Tab.Airing.route) { PlaceholderScreen(stringResource(Tab.Airing.label)) }
        }
    }
}
