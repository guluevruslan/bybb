package io.github.guluevruslan.bybb.ui.home

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.date_day_month
import io.github.guluevruslan.bybb.ui.generated.resources.date_day_month_year
import io.github.guluevruslan.bybb.ui.generated.resources.months
import io.github.guluevruslan.bybb.ui.generated.resources.planned_time
import io.github.guluevruslan.bybb.ui.generated.resources.status_last_date
import io.github.guluevruslan.bybb.ui.generated.resources.status_last_today
import io.github.guluevruslan.bybb.ui.generated.resources.status_last_yesterday
import io.github.guluevruslan.bybb.ui.generated.resources.status_never
import io.github.guluevruslan.bybb.ui.generated.resources.status_running
import io.github.guluevruslan.bybb.ui.generated.resources.status_today
import io.github.guluevruslan.bybb.ui.generated.resources.status_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.time_hm
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_planned
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun statusText(status: ProgramStatus, today: LocalDate): String = when (status) {
    ProgramStatus.Running -> stringResource(Res.string.status_running)
    ProgramStatus.Never -> stringResource(Res.string.status_never)

    is ProgramStatus.Planned -> {
        val date = if (status.date < today) today else status.date
        val dayText = when (daysBetween(today, date)) {
            0 -> stringResource(Res.string.status_today)
            1 -> stringResource(Res.string.status_tomorrow)
            in 2..6 -> stringArrayResource(Res.array.weekdays_planned)[weekdayIndex(date.dayOfWeek)]
            else -> formatDayMonth(date)
        }
        val time = status.time
        if (time == null) {
            dayText
        } else {
            val minutes = time.minute.toString().padStart(2, '0')
            val clock = stringResource(Res.string.time_hm, time.hour, minutes)
            stringResource(Res.string.planned_time, dayText, clock)
        }
    }

    is ProgramStatus.Last -> {
        val date = status.date
        when {
            date == today -> stringResource(Res.string.status_last_today)
            date == today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.status_last_yesterday)
            else -> stringResource(Res.string.status_last_date, formatDate(date, today))
        }
    }
}

@Composable
internal fun formatDayMonth(date: LocalDate): String {
    val month = stringArrayResource(Res.array.months)[date.month.ordinal]
    return stringResource(Res.string.date_day_month, date.day, month)
}

@Composable
internal fun formatDate(date: LocalDate, today: LocalDate): String {
    val month = stringArrayResource(Res.array.months)[date.month.ordinal]
    return if (date.year != today.year) {
        stringResource(Res.string.date_day_month_year, date.day, month, date.year)
    } else {
        stringResource(Res.string.date_day_month, date.day, month)
    }
}

private fun daysBetween(from: LocalDate, to: LocalDate): Int {
    if (to <= from) return 0
    var day = from
    var count = 0
    while (day < to && count < 7) {
        day = day.plus(DatePeriod(days = 1))
        count++
    }
    return count
}

private fun weekdayIndex(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> 0
    DayOfWeek.TUESDAY -> 1
    DayOfWeek.WEDNESDAY -> 2
    DayOfWeek.THURSDAY -> 3
    DayOfWeek.FRIDAY -> 4
    DayOfWeek.SATURDAY -> 5
    DayOfWeek.SUNDAY -> 6
}
