package com.example.angler.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CatchDay {
    TODAY,
    YESTERDAY,
    OTHER
}

data class CatchDateLabel(
    val day: CatchDay,
    val dateText: String,
    val timeText: String
)

object CatchFormatting {
    private val locale = Locale.forLanguageTag("uk-UA")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM", locale)

    fun weight(weightKg: Double): String = String.format(locale, "%.1f", weightKg)

    fun coordinate(value: Double): String = String.format(Locale.ROOT, "%.3f", value)

    fun dateLabel(caughtAt: LocalDateTime, now: LocalDate): CatchDateLabel {
        val catchDate = caughtAt.toLocalDate()
        val day = when (catchDate) {
            now -> CatchDay.TODAY
            now.minusDays(1) -> CatchDay.YESTERDAY
            else -> CatchDay.OTHER
        }
        return CatchDateLabel(
            day = day,
            dateText = catchDate.format(dateFormatter).removeSuffix("."),
            timeText = caughtAt.format(timeFormatter)
        )
    }
}
