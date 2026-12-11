package com.king_grey.yozora.utils

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Time left until something airs: "02:45:03" under a day, "1d 03h" beyond it.
 * Seconds are floored, so the display reaches 00:00:00 exactly when the episode airs.
 */
fun formatCountdown(remaining: Duration): String {
    val totalSeconds = remaining.seconds.coerceAtLeast(0)
    val days = totalSeconds / 86_400
    val hours = (totalSeconds % 86_400) / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (days > 0) {
        String.format(Locale.ROOT, "%dd %02dh", days, hours)
    } else {
        String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
    }
}

/** The seven days of the week containing [date], starting on [firstDay] (the locale decides: Sunday in India and the US, Monday in much of Europe). */
fun weekContaining(date: LocalDate, firstDay: DayOfWeek): List<LocalDate> {
    val start = date.with(TemporalAdjusters.previousOrSame(firstDay))
    return List(7) { start.plusDays(it.toLong()) }
}
