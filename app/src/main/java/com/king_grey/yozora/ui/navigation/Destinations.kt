package com.king_grey.yozora.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.king_grey.yozora.ui.icons.YozoraIcons

object Routes {
    const val Onboarding = "onboarding"
}

/** The four tabs in the bottom bar. Detail screens (title, player) are not tabs and hide the bar. */
enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", YozoraIcons.Home),
    Search("search", "Search", YozoraIcons.Search),
    Library("library", "Library", YozoraIcons.Library),
    Airing("airing", "Airing", YozoraIcons.Schedule),
}
