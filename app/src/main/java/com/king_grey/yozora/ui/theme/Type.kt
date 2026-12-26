package com.king_grey.yozora.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Tabular figures: every digit is the same width, so counts, scores and timers line up and do not jitter. */
private const val Tabular = "tnum"

/**
 * Same scale as the design boards.
 *   h1 32, h2 22, section 18, h3 17, button 15, card title 14, body 13, caption 12
 * Headings break lines so the rows come out even (LineBreak.Heading) and paragraphs so the last line is never a lone word
 * (LineBreak.Paragraph), which is how line length stays calm at any width.
 * Text styles that can hold numbers use tabular figures. Letter spacing is in em, like the CSS. [family] is the face the user picked in Settings.
 */
fun yozoraTypography(family: FontFamily) = Typography(
    // Slots the design does not use are still set to the chosen font, so no stock component falls back to the system's.
    displayLarge = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.035).em),
    displayMedium = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-0.035).em),
    displaySmall = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.03).em),
    headlineSmall = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.025).em),
    headlineLarge = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 35.sp, letterSpacing = (-0.035).em),
    headlineMedium = TextStyle(fontFamily = family, lineBreak = LineBreak.Heading, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.025).em),
    titleLarge = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.015).em),
    titleSmall = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = (-0.01).em),
    bodyLarge = TextStyle(fontFamily = family, lineBreak = LineBreak.Paragraph, fontFeatureSettings = Tabular, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = family, lineBreak = LineBreak.Paragraph, fontFeatureSettings = Tabular, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = family, lineBreak = LineBreak.Paragraph, fontFeatureSettings = Tabular, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 15.sp, letterSpacing = (-0.01).em),
    labelMedium = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 13.sp),
    labelSmall = TextStyle(fontFamily = family, fontFeatureSettings = Tabular, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.04.em),
)

/** Extra styles Material has no slot for. */
object YozoraText {
    /** Episode numbers, timers, counts. Digits are all one width, so they do not jitter. Follows the chosen font. */
    val Mono: TextStyle
        @Composable
        @ReadOnlyComposable
        get() = with(LocalAppFont.current) {
            TextStyle(fontFamily = mono, fontFeatureSettings = monoFeatures, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
        }

    /** Serif title for the end-of-Home card and empty states. */
    val Serif = TextStyle(fontFamily = YozoraFonts.ShipporiMincho, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 22.sp)

    /** Big rank number, drawn as an outline in the Trending row. */
    val Rank = TextStyle(fontFamily = YozoraFonts.Anton, fontWeight = FontWeight.Normal, fontSize = 104.sp, lineHeight = 88.sp)
}
