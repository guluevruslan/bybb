package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * How often a program is planned.
 *
 * A [Weekly] map either has a time for every chosen day or no time at all;
 * the time may differ by day.
 */
sealed interface Repeat {
    val hasTime: Boolean

    data class Weekly(val days: Map<DayOfWeek, LocalTime?>) : Repeat {
        init {
            require(days.isNotEmpty()) { "A weekly schedule needs at least one day" }
            val withTime = days.values.count { it != null }
            require(withTime == 0 || withTime == days.size) {
                "Weekly days must either all have a time or all be day only"
            }
        }

        override val hasTime: Boolean get() = days.values.first() != null
    }

    data class EveryDays(val n: Int, val time: LocalTime? = null) : Repeat {
        init {
            require(n in 1..30) { "n must be between 1 and 30, was $n" }
        }

        override val hasTime: Boolean get() = time != null
    }

    data class Monthly(val dates: Set<Int>, val time: LocalTime? = null) : Repeat {
        init {
            require(dates.isNotEmpty()) { "A monthly schedule needs at least one date" }
            require(dates.all { it in 1..31 }) { "Dates must be between 1 and 31" }
        }

        override val hasTime: Boolean get() = time != null
    }
}

/**
 * When to remind about a planned day.
 *
 * [Before] is used with a schedule that has a time; [At] is a time of day on the planned
 * day itself and is allowed for both timed and day-only schedules. On a timed schedule a
 * day whose start is not after [At.time] has no reminder.
 */
sealed interface Reminder {
    data object None : Reminder

    /** A number of minutes before the start time, from 0 (at the start) to 1439. */
    data class Before(val minutes: Int) : Reminder {
        init {
            require(minutes in 0..1439) { "minutes must be between 0 and 1439, was $minutes" }
        }
    }

    /** A time of day on the planned day. */
    data class At(val time: LocalTime) : Reminder
}

data class Schedule(val repeat: Repeat, val reminder: Reminder = Reminder.None) {
    init {
        val timed = repeat.hasTime
        require(timed || reminder !is Reminder.Before) {
            "A before-start reminder needs a schedule with a time"
        }
    }
}

/**
 * The next planned day on or after [today]. Today is skipped when the program was already
 * done on [today]. Days in [skipped] are passed over. For [Repeat.EveryDays] the count
 * starts from [lastWorkout] or the latest skipped day not after [today], whichever is
 * later, and the program is due today when the next day is overdue or there was no
 * workout and no skipped day yet. A future skipped day only leaves its own place out.
 */
fun nextDay(
    schedule: Schedule,
    today: LocalDate,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate> = emptySet(),
): LocalDate {
    val doneToday = lastWorkout == today
    return when (val repeat = schedule.repeat) {
        is Repeat.Weekly -> {
            var day = if (doneToday) today + DatePeriod(days = 1) else today
            while (day.dayOfWeek !in repeat.days || day in skipped) {
                day += DatePeriod(days = 1)
            }
            day
        }

        is Repeat.EveryDays -> {
            val latestSkip = skipped.filter { it <= today }.maxOrNull()
            val anchor = listOfNotNull(lastWorkout, latestSkip).maxOrNull()
            if (anchor == null) {
                today
            } else {
                val due = anchor + DatePeriod(days = repeat.n)
                var day = if (due <= today) today else due
                while (day in skipped) {
                    day += DatePeriod(days = repeat.n)
                }
                day
            }
        }

        is Repeat.Monthly -> {
            var day = if (doneToday) today + DatePeriod(days = 1) else today
            while (!repeat.matches(day) || day in skipped) {
                day += DatePeriod(days = 1)
            }
            day
        }
    }
}

/**
 * All planned days of [schedule] within [from]..[to] that are not before [today].
 *
 * The first planned day is [nextDay] for [today] and [lastWorkout]. Day-based schedules
 * repeat every matching day from there on, and [Repeat.EveryDays] repeats every `n` days.
 * Days in [skipped] are left out.
 */
fun plannedDays(
    schedule: Schedule,
    from: LocalDate,
    to: LocalDate,
    today: LocalDate,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate> = emptySet(),
): List<LocalDate> {
    if (from > to) return emptyList()
    val first = nextDay(schedule, today, lastWorkout, skipped)
    if (first > to) return emptyList()
    val days = mutableListOf<LocalDate>()
    when (val repeat = schedule.repeat) {
        is Repeat.EveryDays -> {
            var day = first
            while (day <= to) {
                if (day >= from && day !in skipped) days += day
                day += DatePeriod(days = repeat.n)
            }
        }

        is Repeat.Weekly, is Repeat.Monthly -> {
            var day = first
            while (day <= to) {
                if (day >= from && day !in skipped) days += day
                day += DatePeriod(days = 1)
                while (day <= to && (!repeat.matches(day) || day in skipped)) {
                    day += DatePeriod(days = 1)
                }
            }
        }
    }
    return days
}

/**
 * A reminder at [at], with [day] the planned day it belongs to. The planned day can be
 * the day after [at] when a before-start reminder crosses midnight.
 */
data class PlannedReminder(val at: LocalDateTime, val day: LocalDate)

/**
 * The first reminder strictly after [now], or null when the reminder is turned off.
 * There is no reminder for a day on which the program was done or for a day in [skipped],
 * including a reminder on the evening before that day. For [Repeat.EveryDays] a missed
 * day shifts the plan: when the reminder of the due day has passed, the next day is
 * tried until a reminder is in the future.
 */
fun nextReminder(
    schedule: Schedule,
    now: LocalDateTime,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate> = emptySet(),
): LocalDateTime? = nextPlannedReminder(schedule, now, lastWorkout, skipped)?.at

/**
 * The first reminder strictly after [now] with the planned day it belongs to, or null
 * when the reminder is turned off. Behaves as [nextReminder] for the reminder time.
 * A timed schedule whose [Reminder.At] time is never before the start time gives null.
 */
fun nextPlannedReminder(
    schedule: Schedule,
    now: LocalDateTime,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate> = emptySet(),
): PlannedReminder? {
    if (schedule.reminder is Reminder.None) return null
    if (!canHaveReminder(schedule)) return null

    return when (val rule = schedule.repeat) {
        is Repeat.EveryDays -> {
            var day = nextDay(schedule, now.date, lastWorkout, skipped)
            var reminder = reminderAt(schedule, day)
            while (reminder == null || reminder <= now) {
                day += DatePeriod(days = 1)
                while (day in skipped) {
                    day += DatePeriod(days = rule.n)
                }
                reminder = reminderAt(schedule, day)
            }
            PlannedReminder(reminder, day)
        }

        is Repeat.Weekly, is Repeat.Monthly -> {
            var day = now.date
            var result: PlannedReminder? = null
            while (result == null) {
                if (day != lastWorkout && day !in skipped && rule.matches(day)) {
                    val reminder = reminderAt(schedule, day)
                    if (reminder != null && reminder > now) {
                        result = PlannedReminder(reminder, day)
                    }
                }
                day += DatePeriod(days = 1)
            }
            result
        }
    }
}

/**
 * The time of day planned on [date], or null when the schedule has no time
 * or [date] is not a planned day for a [Repeat.Weekly] schedule.
 */
fun Schedule.timeOn(date: LocalDate): LocalTime? = repeatTime(repeat, date)

private fun Repeat.matches(date: LocalDate): Boolean = when (this) {
    is Repeat.Weekly -> date.dayOfWeek in days
    is Repeat.EveryDays -> false
    is Repeat.Monthly -> {
        val day = date.day
        val isLastDay = (date + DatePeriod(days = 1)).day == 1
        if (isLastDay) dates.any { it >= day } else day in dates
    }
}

private fun repeatTime(repeat: Repeat, date: LocalDate): LocalTime? = when (repeat) {
    is Repeat.Weekly -> repeat.days[date.dayOfWeek]
    is Repeat.EveryDays -> repeat.time
    is Repeat.Monthly -> repeat.time
}

/**
 * Whether any planned day of [schedule] can have a reminder. A timed schedule with an
 * [Reminder.At] time has no reminder when every planned start is not after that time,
 * and the loops of [nextPlannedReminder] would otherwise never end.
 */
private fun canHaveReminder(schedule: Schedule): Boolean {
    val reminder = schedule.reminder
    if (reminder !is Reminder.At) return true
    return when (val repeat = schedule.repeat) {
        is Repeat.Weekly -> repeat.days.values.any { start ->
            start == null || reminder.time < start
        }
        is Repeat.EveryDays -> repeat.time?.let { reminder.time < it } ?: true
        is Repeat.Monthly -> repeat.time?.let { reminder.time < it } ?: true
    }
}

private fun reminderAt(schedule: Schedule, date: LocalDate): LocalDateTime? =
    when (val reminder = schedule.reminder) {
        Reminder.None -> null

        is Reminder.Before -> {
            val time = repeatTime(schedule.repeat, date) ?: return null
            val minutesOfDay = time.hour * 60 + time.minute - reminder.minutes
            if (minutesOfDay >= 0) {
                LocalDateTime(date, LocalTime(minutesOfDay / 60, minutesOfDay % 60))
            } else {
                val minutes = minutesOfDay + 24 * 60
                LocalDateTime(date - DatePeriod(days = 1), LocalTime(minutes / 60, minutes % 60))
            }
        }

        is Reminder.At -> {
            val start = repeatTime(schedule.repeat, date)
            if (start != null && reminder.time >= start) null else LocalDateTime(date, reminder.time)
        }
    }
