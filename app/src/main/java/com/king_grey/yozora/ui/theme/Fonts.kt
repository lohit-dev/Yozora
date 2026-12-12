package com.king_grey.yozora.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.king_grey.yozora.R

/**
 * The font files live in res/font. Android resource names must be lowercase, so the downloaded
 * names are snake_case here. Geist and Geist Mono are variable fonts: one file covers every weight.
 */
@OptIn(ExperimentalTextApi::class)
private fun variable(resId: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) = Font(
    resId = resId,
    weight = weight,
    style = style,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

object YozoraFonts {
    /** UI text everywhere. */
    val Geist = FontFamily(
        variable(R.font.geist, FontWeight.Normal),
        variable(R.font.geist, FontWeight.Medium),
        variable(R.font.geist, FontWeight.SemiBold),
        variable(R.font.geist_italic, FontWeight.Normal, FontStyle.Italic),
        variable(R.font.geist_italic, FontWeight.Medium, FontStyle.Italic),
        variable(R.font.geist_italic, FontWeight.SemiBold, FontStyle.Italic),
    )

    /** Numbers, timers, episode counters. */
    val GeistMono = FontFamily(
        variable(R.font.geist_mono, FontWeight.Normal),
        variable(R.font.geist_mono, FontWeight.Medium),
        variable(R.font.geist_mono_italic, FontWeight.Normal, FontStyle.Italic),
        variable(R.font.geist_mono_italic, FontWeight.Medium, FontStyle.Italic),
    )

    /** Inter, for comparing the app in another face. One variable file; no italics are shipped. */
    val Inter = FontFamily(
        variable(R.font.inter, FontWeight.Normal),
        variable(R.font.inter, FontWeight.Medium),
        variable(R.font.inter, FontWeight.SemiBold),
    )

    /** Roboto, the Android system face, for the same comparison. One variable file. */
    val Roboto = FontFamily(
        variable(R.font.roboto, FontWeight.Normal),
        variable(R.font.roboto, FontWeight.Medium),
        variable(R.font.roboto, FontWeight.SemiBold),
    )

    /** Roboto Mono, the numbers face that goes with Roboto. */
    val RobotoMono = FontFamily(
        variable(R.font.roboto_mono, FontWeight.Normal),
        variable(R.font.roboto_mono, FontWeight.Medium),
    )

    /** Quiet, literary moments: the end-of-Home card, empty states. */
    val ShipporiMincho = FontFamily(
        Font(R.font.shippori_mincho_regular, FontWeight.Normal),
        Font(R.font.shippori_mincho_medium, FontWeight.Medium),
        Font(R.font.shippori_mincho_semibold, FontWeight.SemiBold),
        Font(R.font.shippori_mincho_bold, FontWeight.Bold),
        Font(R.font.shippori_mincho_extrabold, FontWeight.ExtraBold),
    )

    /** Big outlined rank numbers on Trending. */
    val Anton = FontFamily(Font(R.font.anton_regular, FontWeight.Normal))
}
