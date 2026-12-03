package com.example.angler.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.angler.R
import com.example.angler.data.CatchDateLabel
import com.example.angler.data.CatchDay

/**
 * Formats a catch date label as "Сьогодні · 08:32", "Вчора · 17:15" or "20 жовт · 09:40".
 */
@Composable
fun catchDateText(dateLabel: CatchDateLabel): String = when (dateLabel.day) {
    CatchDay.TODAY -> stringResource(R.string.catch_time_today, dateLabel.timeText)
    CatchDay.YESTERDAY -> stringResource(R.string.catch_time_yesterday, dateLabel.timeText)
    CatchDay.OTHER -> stringResource(
        R.string.catch_time_other,
        dateLabel.dateText,
        dateLabel.timeText
    )
}

/** Day part only: "Сьогодні", "Вчора" or "20 жовт". */
@Composable
fun catchDayText(dateLabel: CatchDateLabel): String = when (dateLabel.day) {
    CatchDay.TODAY -> stringResource(R.string.catch_day_today)
    CatchDay.YESTERDAY -> stringResource(R.string.catch_day_yesterday)
    CatchDay.OTHER -> dateLabel.dateText
}
