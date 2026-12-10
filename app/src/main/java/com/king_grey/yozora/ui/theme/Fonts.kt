package com.king_grey.yozora.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.king_grey.yozora.R

/**
 * The font files live in res/font (scripts/prepare-fonts.sh regenerates them).
 * Geist and Geist Mono are variable fonts, so one file covers every weight.
 */
@OptIn(ExperimentalTextApi::class)
private fun variable(resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

object YozoraFonts {
    /** UI text everywhere. */
    val Geist = FontFamily(
        variable(R.font.geist, FontWeight.Normal),
        variable(R.font.geist, FontWeight.Medium),
        variable(R.font.geist, FontWeight.SemiBold),
    )

    /** Numbers, timers, episode counters. */
    val GeistMono = FontFamily(
        variable(R.font.geist_mono, FontWeight.Normal),
        variable(R.font.geist_mono, FontWeight.Medium),
    )

    /**
     * Quiet, literary moments: the end-of-Home card, empty states.
     * Subset to Latin, kana and 夜空 to keep the APK small; other kanji fall back to the system font.
     */
    val ShipporiMincho = FontFamily(
        Font(R.font.shippori_mincho_medium, FontWeight.Medium),
        Font(R.font.shippori_mincho_bold, FontWeight.Bold),
    )

    /** Big outlined rank numbers on Trending. */
    val Anton = FontFamily(Font(R.font.anton, FontWeight.Normal))
}
