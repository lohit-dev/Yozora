package com.king_grey.yozora.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val Geist = YozoraFonts.Geist

/**
 * Same scale as the design boards.
 *   h1 32, h2 22, section 18, h3 17, button 15, card title 14, body 13, caption 12
 * Letter spacing is in em, like the CSS.
 */
val Typography = Typography(
    headlineLarge = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 35.sp, letterSpacing = (-0.035).em),
    headlineMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.025).em),
    titleLarge = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.015).em),
    titleSmall = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = (-0.01).em),
    bodyLarge = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 15.sp, letterSpacing = (-0.01).em),
    labelMedium = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 13.sp),
    labelSmall = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.04.em),
)

/** Extra styles Material has no slot for. */
object YozoraText {
    /** Episode numbers, timers, counts. Tabular digits so they do not jitter. */
    val Mono = TextStyle(fontFamily = YozoraFonts.GeistMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum")

    /** Serif title for the end-of-Home card and empty states. */
    val Serif = TextStyle(fontFamily = YozoraFonts.ShipporiMincho, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 22.sp)

    /** Big rank number, drawn as an outline in the Trending row. */
    val Rank = TextStyle(fontFamily = YozoraFonts.Anton, fontWeight = FontWeight.Normal, fontSize = 104.sp, lineHeight = 88.sp)
}
