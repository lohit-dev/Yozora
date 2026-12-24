package com.king_grey.yozora.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Every colour the app uses, as roles instead of raw values.
 * Screens read these roles (Yozora.colors.surface), never a hex.
 * Role names match the design tokens: bg, surface, surface2, text, text2, line, btn, on.
 */
@Immutable
data class YozoraColors(
    val bg: Color,        // page background
    val surface: Color,   // cards, rows
    val surface2: Color,  // chips, raised cards, sheets
    val text: Color,      // primary text
    val text2: Color,     // secondary text, captions
    val line: Color,      // hairlines and outlines
    val btn: Color,       // primary button fill (also the "selected" fill)
    val onBtn: Color,     // text and icons on btn
    val ok: Color,
    val warn: Color,
    val err: Color,
)

private val BlackPalette = YozoraColors(
    bg = Color(0xFF0B0B0A), surface = Color(0xFF161615), surface2 = Color(0xFF222220),
    text = Color(0xFFF4F4F1), text2 = Color(0xFFA9A9A4), line = Color(0xFF2A2A28),
    btn = Color(0xFFF4F4F1), onBtn = Color(0xFF0B0B0A),
    ok = Color(0xFF5FCB86), warn = Color(0xFFE2B04A), err = Color(0xFFFF8F86),
)

private val MidnightPalette = YozoraColors(
    bg = Color(0xFF080B14), surface = Color(0xFF10152A), surface2 = Color(0xFF1A2140),
    text = Color(0xFFEEF1FA), text2 = Color(0xFF99A2BC), line = Color(0xFF222B4A),
    btn = Color(0xFFEEF1FA), onBtn = Color(0xFF080B14),
    ok = Color(0xFF6FD3A0), warn = Color(0xFFE6B65A), err = Color(0xFFFF9A92),
)

private val DuskPalette = YozoraColors(
    bg = Color(0xFF130C15), surface = Color(0xFF1D1321), surface2 = Color(0xFF2B1D31),
    text = Color(0xFFF6EFF5), text2 = Color(0xFFB6A5B6), line = Color(0xFF36263D),
    btn = Color(0xFFF6EFF5), onBtn = Color(0xFF130C15),
    ok = Color(0xFF7AD3A2), warn = Color(0xFFE6B65A), err = Color(0xFFFF9A92),
)

private val ForestPalette = YozoraColors(
    bg = Color(0xFF090E0B), surface = Color(0xFF111A15), surface2 = Color(0xFF1B2820),
    text = Color(0xFFEDF4EE), text2 = Color(0xFF98AA9D), line = Color(0xFF223127),
    btn = Color(0xFFEDF4EE), onBtn = Color(0xFF090E0B),
    ok = Color(0xFF7FD6A4), warn = Color(0xFFE6B65A), err = Color(0xFFFF9A92),
)

private val EmberPalette = YozoraColors(
    bg = Color(0xFF100C09), surface = Color(0xFF1A130E), surface2 = Color(0xFF281D15),
    text = Color(0xFFF6EFE8), text2 = Color(0xFFB5A596), line = Color(0xFF35271C),
    btn = Color(0xFFF6EFE8), onBtn = Color(0xFF100C09),
    ok = Color(0xFF7AD3A2), warn = Color(0xFFE6B65A), err = Color(0xFFFF9A92),
)

/** The themes the user can pick from. Each one carries its own colour roles. */
// swatch: the theme's tint, a little stronger than any surface so the five picker circles tell apart.
enum class AppTheme(val label: String, val note: String, val colors: YozoraColors, val swatch: Color) {
    Black("Neutral black", "Pure black, the default", BlackPalette, Color(0xFF262624)),
    Midnight("Midnight", "Deep blue-black", MidnightPalette, Color(0xFF2B3870)),
    Dusk("Dusk", "Warm plum-black", DuskPalette, Color(0xFF4C3157)),
    Forest("Forest", "Green-black, easy on the eyes", ForestPalette, Color(0xFF2C4A37)),
    Ember("Ember", "Warm brown-black", EmberPalette, Color(0xFF4D3623)),
}
