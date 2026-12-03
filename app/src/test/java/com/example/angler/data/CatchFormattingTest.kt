package com.example.angler.data

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class CatchFormattingTest {
    private val now = LocalDate.of(2026, 10, 22)

    @Test
    fun todayIsLabeledAsToday() {
        val label = CatchFormatting.dateLabel(
            caughtAt = LocalDateTime.of(2026, 10, 22, 8, 32),
            now = now
        )
        assertEquals(CatchDay.TODAY, label.day)
        assertEquals("08:32", label.timeText)
    }

    @Test
    fun yesterdayIsLabeledAsYesterday() {
        val label = CatchFormatting.dateLabel(
            caughtAt = LocalDateTime.of(2026, 10, 21, 17, 15),
            now = now
        )
        assertEquals(CatchDay.YESTERDAY, label.day)
        assertEquals("17:15", label.timeText)
    }

    @Test
    fun olderCatchUsesUkrainianShortMonth() {
        val label = CatchFormatting.dateLabel(
            caughtAt = LocalDateTime.of(2026, 10, 20, 9, 40),
            now = now
        )
        assertEquals(CatchDay.OTHER, label.day)
        assertEquals("20 жовт", label.dateText)
        assertEquals("09:40", label.timeText)
    }

    @Test
    fun weightUsesCommaSeparator() {
        assertEquals("2,4", CatchFormatting.weight(2.4))
    }
}
