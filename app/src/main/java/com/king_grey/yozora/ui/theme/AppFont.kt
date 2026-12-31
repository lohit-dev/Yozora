package com.king_grey.yozora.ui.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * The face used for UI text and for numbers (episode counts, timers). Anton's rank numerals and the
 * Shippori Mincho serif are part of the design and stay the same whichever face is picked.
 *
 * [mono] is the numbers face. Inter and the system font use their own tabular figures
 * ([monoFeatures]), which keep digits the same width too.
 */
enum class AppFont(
    val label: String,
    val note: String,
    val family: FontFamily,
    val mono: FontFamily,
    val monoFeatures: String? = null,
) {
    System("System", "Your phone's font, the default", FontFamily.Default, FontFamily.Default, monoFeatures = "tnum"),
    Geist("Geist", "Yozora's own", YozoraFonts.Geist, YozoraFonts.GeistMono),
    Inter("Inter", "Neutral and open", YozoraFonts.Inter, YozoraFonts.Inter, monoFeatures = "tnum"),
    SourceSerif4("Source Serif 4", "Classic serif", YozoraFonts.SourceSerif4, YozoraFonts.SourceSerif4, monoFeatures = "tnum"),
    TrebuchetMs("Trebuchet MS", "Clean sans-serif", YozoraFonts.TrebuchetMs, YozoraFonts.TrebuchetMs, monoFeatures = "tnum"),
}
