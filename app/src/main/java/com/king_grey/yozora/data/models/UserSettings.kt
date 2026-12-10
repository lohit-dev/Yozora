package com.king_grey.yozora.data.models

import com.king_grey.yozora.ui.theme.AppTheme

/** Everything the user can change in Settings. Add new options here with a default. */
data class UserSettings(
    val theme: AppTheme = AppTheme.Black,
    val navStyle: NavStyle = NavStyle.Flat,
)
