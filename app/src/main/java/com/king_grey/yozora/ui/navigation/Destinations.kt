package com.king_grey.yozora.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.icons.YozoraIcons

object Routes {
    const val Onboarding = "onboarding"
}

/** The four tabs in the bottom bar. Detail screens (title, player) are not tabs and hide the bar. */
enum class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, YozoraIcons.Home),
    Search("search", R.string.tab_search, YozoraIcons.Search),
    Library("library", R.string.tab_library, YozoraIcons.Library),
    Airing("airing", R.string.tab_airing, YozoraIcons.Schedule),
}
