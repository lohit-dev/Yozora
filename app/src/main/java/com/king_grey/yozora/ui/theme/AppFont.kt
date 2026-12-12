package com.king_grey.yozora.ui.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * The face used for UI text and for numbers (episode counts, timers). Anton's rank numerals and the
 * Shippori Mincho serif are part of the design and stay the same whichever face is picked.
 *
 * [mono] is the numbers face. Inter has no monospaced sibling, so it uses its own tabular figures
 * ([monoFeatures]), which keep digits the same width too.
 */
enum class AppFont(
    val label: String,
    val note: String,
    val family: FontFamily,
    val mono: FontFamily,
    val monoFeatures: String? = null,
) {
    Geist("Geist", "The default", YozoraFonts.Geist, YozoraFonts.GeistMono),
    Inter("Inter", "Neutral and open", YozoraFonts.Inter, YozoraFonts.Inter, monoFeatures = "tnum"),
    Roboto("Roboto", "Android's own", YozoraFonts.Roboto, YozoraFonts.RobotoMono),
    System("System", "System default", FontFamily.Default, FontFamily.Monospace),
}
