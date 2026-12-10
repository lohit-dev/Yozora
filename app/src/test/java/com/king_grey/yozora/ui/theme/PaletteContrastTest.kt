package com.king_grey.yozora.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every theme must keep text readable (WCAG AA, 4.5:1) so a palette edit cannot quietly break it. */
class PaletteContrastTest {

    @Test
    fun textRolesAreReadableOnEveryTheme() {
        YozoraThemeId.entries.forEach { id ->
            val c = id.colors()
            assertReadable(id, "text on bg", c.text, c.bg)
            assertReadable(id, "text2 on bg", c.text2, c.bg)
            assertReadable(id, "text2 on surface", c.text2, c.surface)
            assertReadable(id, "onBtn on btn", c.onBtn, c.btn)
        }
    }

    private fun assertReadable(id: YozoraThemeId, pair: String, foreground: Color, background: Color) {
        val ratio = contrast(foreground, background)
        assertTrue("$id $pair has contrast $ratio, needs 4.5", ratio >= 4.5f)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun luminance(c: Color): Float {
        fun linear(v: Float) = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return 0.2126f * linear(c.red) + 0.7152f * linear(c.green) + 0.0722f * linear(c.blue)
    }
}
