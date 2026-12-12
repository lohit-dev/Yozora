package com.king_grey.yozora.utils

import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsParsingTest {

    @Test
    fun knownNameParses() {
        assertEquals(AppTheme.Ember, "Ember".toEnumOr(AppTheme.Black))
        assertEquals(NavStyle.Material3, "Material3".toEnumOr(NavStyle.Flat))
        assertEquals(AppFont.System, "System".toEnumOr(AppFont.Geist))
    }

    @Test
    fun missingOrUnknownNameFallsBackToDefault() {
        assertEquals(AppTheme.Black, null.toEnumOr(AppTheme.Black))
        assertEquals(NavStyle.Flat, "Gone".toEnumOr(NavStyle.Flat))
        assertEquals(AppFont.Geist, "Gone".toEnumOr(AppFont.Geist))
    }
}
