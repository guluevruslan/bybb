package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activities_count
import io.github.guluevruslan.bybb.ui.generated.resources.every_day
import io.github.guluevruslan.bybb.ui.generated.resources.every_days
import io.github.guluevruslan.bybb.ui.generated.resources.every_month
import io.github.guluevruslan.bybb.ui.generated.resources.every_other_day
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_count
import io.github.guluevruslan.bybb.ui.generated.resources.no_exercises
import io.github.guluevruslan.bybb.ui.generated.resources.planned_time
import io.github.guluevruslan.bybb.ui.generated.resources.schedule_none
import io.github.guluevruslan.bybb.ui.generated.resources.time_hm
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun countText(exercises: Int, activities: Int): String {
    if (exercises == 0 && activities == 0) {
        return stringResource(Res.string.no_exercises)
    }
    val exercisesPart = if (exercises > 0) {
        pluralStringResource(Res.plurals.exercises_count, exercises, exercises)
    } else {
        null
    }
    val activitiesPart = if (activities > 0) {
        pluralStringResource(Res.plurals.activities_count, activities, activities)
    } else {
        null
    }
    return listOfNotNull(exercisesPart, activitiesPart).joinToString(", ")
}

@Composable
fun scheduleText(schedule: Schedule?): String {
    if (schedule == null) return stringResource(Res.string.schedule_none)
    return when (val repeat = schedule.repeat) {
        is Repeat.Weekly -> weeklyText(repeat.days)
        is Repeat.EveryDays -> withTime(everyDaysText(repeat.n), repeat.time)
        is Repeat.Monthly -> {
            val dates = repeat.dates.sorted().joinToString(", ")
            val base = stringResource(Res.string.every_month, dates)
            withTime(base, repeat.time)
        }
    }
}

@Composable
fun everyDaysText(n: Int): String = when (n) {
    1 -> stringResource(Res.string.every_day)
    2 -> stringResource(Res.string.every_other_day)
    else -> pluralStringResource(Res.plurals.every_days, n, n)
}

@Composable
private fun weeklyText(days: Map<DayOfWeek, LocalTime?>): String {
    val selected = weekOrder.filter { it in days }
    val names = stringArrayResource(Res.array.weekdays_short)
    val allDays = selected.size == 7
    val firstTime = selected.firstNotNullOfOrNull { days[it] }
    if (firstTime == null) {
        return if (allDays) {
            stringResource(Res.string.every_day)
        } else {
            selected.joinToString(", ") { names[weekdayIndex(it)] }
        }
    }
    val sameTime = selected.all { days[it] == firstTime }
    if (sameTime) {
        val base = if (allDays) {
            stringResource(Res.string.every_day)
        } else {
            selected.joinToString(", ") { names[weekdayIndex(it)] }
        }
        return stringResource(Res.string.planned_time, base, clock(firstTime))
    }
    val parts = ArrayList<String>()
    for (index in selected.indices) {
        val day = selected[index]
        val time = days.getValue(day) ?: firstTime
        parts.add("${names[weekdayIndex(day)]} ${clock(time)}")
    }
    return parts.joinToString(", ")
}

@Composable
private fun withTime(base: String, time: LocalTime?): String =
    if (time == null) base else stringResource(Res.string.planned_time, base, clock(time))

@Composable
private fun clock(time: LocalTime): String {
    val minutes = time.minute.toString().padStart(2, '0')
    return stringResource(Res.string.time_hm, time.hour, minutes)
}

private val weekOrder = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

private fun weekdayIndex(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> 0
    DayOfWeek.TUESDAY -> 1
    DayOfWeek.WEDNESDAY -> 2
    DayOfWeek.THURSDAY -> 3
    DayOfWeek.FRIDAY -> 4
    DayOfWeek.SATURDAY -> 5
    DayOfWeek.SUNDAY -> 6
}
