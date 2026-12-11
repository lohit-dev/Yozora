package com.king_grey.yozora.utils

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun underADayShowsClockStyle() {
        assertEquals("02:45:03", formatCountdown(Duration.ofSeconds(2 * 3600 + 45 * 60 + 3)))
        assertEquals("00:00:00", formatCountdown(Duration.ZERO))
    }

    @Test
    fun overADayShowsDaysAndHours() {
        assertEquals("1d 03h", formatCountdown(Duration.ofHours(27)))
    }

    @Test
    fun negativeNeverShowsMinusSigns() {
        assertEquals("00:00:00", formatCountdown(Duration.ofSeconds(-5)))
    }

    @Test
    fun weekStartsOnTheGivenDayAndHasSevenDays() {
        // Mon 2 Nov 2026 with Sunday first starts on Sun 1 Nov, like the design.
        val sunday = weekContaining(LocalDate.of(2026, 11, 2), DayOfWeek.SUNDAY)
        assertEquals(LocalDate.of(2026, 11, 1), sunday.first())
        assertEquals(LocalDate.of(2026, 11, 7), sunday.last())

        val monday = weekContaining(LocalDate.of(2026, 11, 2), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 11, 2), monday.first())
        assertEquals(7, monday.size)
    }
}
