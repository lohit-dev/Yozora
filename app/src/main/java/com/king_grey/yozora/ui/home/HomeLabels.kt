package com.king_grey.yozora.ui.home

import androidx.annotation.StringRes
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Season

@StringRes
internal fun Season.label(): Int = when (this) {
    Season.Winter -> R.string.season_winter
    Season.Spring -> R.string.season_spring
    Season.Summer -> R.string.season_summer
    Season.Fall -> R.string.season_fall
}
