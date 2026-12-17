package com.king_grey.yozora.data.models

import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme

/** Everything the user can change in Settings. Add new options here with a default. */
data class UserSettings(
    val theme: AppTheme = AppTheme.Black,
    val navStyle: NavStyle = NavStyle.Flat,
    val font: AppFont = AppFont.Geist,
    /** A show's page takes its colours from the poster, instead of the app theme. */
    val posterColors: Boolean = true,
    /** Set once the user has picked "Continue with AniList" or "Skip", so onboarding is not shown again. */
    val onboarded: Boolean = false,
)
