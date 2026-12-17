package com.king_grey.yozora.ui.details

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterPaletteTest {

    private fun pixels(count: Int, argb: Int) = IntArray(count) { argb }

    @Test
    fun aRedPosterGivesADarkRedPageAndALightButton() {
        val tint = posterTint(pixels(576, 0xFFD02020.toInt()))
        assertNotNull(tint)
        val page = tint!!.page
        assertTrue("page is dark", page.red < 0.25f && page.green < 0.25f)
        assertTrue("page leans red", page.red > page.green)
        assertTrue("button is light", tint.button.red > 0.9f)
    }

    @Test
    fun aGreyPosterKeepsTheAppTheme() {
        assertNull(posterTint(pixels(576, 0xFF808080.toInt())))
    }

    @Test
    fun aMostlyBlackPosterWithATinyBitOfColourKeepsTheAppTheme() {
        val mixed = IntArray(576) { if (it < 5) 0xFFD02020.toInt() else 0xFF050505.toInt() }
        assertNull(posterTint(mixed))
    }

    @Test
    fun theBiggerColourWins() {
        val mixed = IntArray(576) { if (it < 400) 0xFF2030D0.toInt() else 0xFFD02020.toInt() }
        val page = posterTint(mixed)!!.page
        assertTrue("blue wins", page.blue > page.red)
    }
}
