package com.king_grey.yozora.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.king_grey.yozora.R

object Routes {
    const val Onboarding = "onboarding"

    /** Theme and navigation style. Not a tab, so the bar hides while it is open. */
    const val Appearance = "appearance"
}

/** The four tabs in the bottom bar. Detail screens (title, player) are not tabs and hide the bar. */
enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home("home", R.string.tab_home, R.drawable.ic_home),
    Search("search", R.string.tab_search, R.drawable.ic_search),
    Library("library", R.string.tab_library, R.drawable.ic_library),
    Airing("airing", R.string.tab_airing, R.drawable.ic_schedule),
}
