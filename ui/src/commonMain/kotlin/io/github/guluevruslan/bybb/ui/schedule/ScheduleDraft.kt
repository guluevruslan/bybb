package io.github.guluevruslan.bybb.ui.schedule

import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

enum class ScheduleMode { NONE, WEEK, EVERY, MONTH }

enum class ReminderChoice {
    OFF,
    LEAD,
    AT,
}

enum class ScheduleProblem { NO_DAYS, NO_DATES }

internal val weekDays: List<DayOfWeek> = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

internal fun dayIndex(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> 0
    DayOfWeek.TUESDAY -> 1
    DayOfWeek.WEDNESDAY -> 2
    DayOfWeek.THURSDAY -> 3
    DayOfWeek.FRIDAY -> 4
    DayOfWeek.SATURDAY -> 5
    DayOfWeek.SUNDAY -> 6
}

data class ScheduleDraft(
    val mode: ScheduleMode = ScheduleMode.NONE,
    val days: Set<DayOfWeek> = emptySet(),
    val everyDays: Int = 3,
    val dates: Set<Int> = emptySet(),
    val timed: Boolean = false,
    val minutes: Int = 1140,
    val perDay: Boolean = false,
    val dayMinutes: Map<DayOfWeek, Int> = emptyMap(),
    val reminder: ReminderChoice = ReminderChoice.OFF,
    val ownLead: Int = 60,
    val ownTime: Int = 540,
) {
    val showsPerDay: Boolean
        get() = timed && mode == ScheduleMode.WEEK &&
            (days.size >= 2 || (perDay && days.size == 1))

    val separateTimes: Boolean
        get() = perDay && showsPerDay

    /** The smallest start time of the chosen days, or null without a time. */
    val earliestStart: Int?
        get() = when {
            !timed -> null
            separateTimes -> days.minOfOrNull { minutesOn(it) } ?: minutes
            else -> minutes
        }

    fun reminderTimeProblem(minutes: Int): Boolean =
        timed && minutes >= (earliestStart ?: MINUTES_IN_DAY)

    /**
     * The time the reminder wheel opens at: the stored time when it is valid, otherwise one hour
     * before the earliest start, not below 0:00. With a start at 0:00 there is no valid time,
     * so the wheel opens at 0:00.
     */
    val initialReminderTime: Int
        get() {
            val earliest = earliestStart
            val stored = ownTime.coerceIn(0, MINUTES_IN_DAY - 1)
            if (earliest == null || stored < earliest) return stored
            return (earliest - 60).coerceAtLeast(0)
        }

    fun minutesOn(day: DayOfWeek): Int = dayMinutes[day] ?: minutes

    val problem: ScheduleProblem?
        get() = when (mode) {
            ScheduleMode.WEEK -> if (days.isEmpty()) ScheduleProblem.NO_DAYS else null
            ScheduleMode.MONTH -> if (dates.isEmpty()) ScheduleProblem.NO_DATES else null
            ScheduleMode.NONE, ScheduleMode.EVERY -> null
        }

    fun withMode(mode: ScheduleMode): ScheduleDraft = copy(mode = mode)

    fun toggleDay(day: DayOfWeek): ScheduleDraft = copy(
        days = if (day in days) days - day else days + day,
    ).fixReminderTime()

    fun toggleDate(date: Int): ScheduleDraft = copy(
        dates = if (date in dates) dates - date else dates + date,
    )

    fun everyBy(delta: Int): ScheduleDraft = copy(
        everyDays = (everyDays + delta).coerceIn(1, 30),
    )

    fun withPerDay(perDay: Boolean): ScheduleDraft =
        copy(perDay = perDay).fixReminderTime()

    fun withReminder(reminder: ReminderChoice): ScheduleDraft = copy(reminder = reminder)

    fun withTime(minutes: Int): ScheduleDraft =
        copy(timed = true, minutes = minutes.coerceIn(0, MINUTES_IN_DAY - 1)).fixReminderTime()

    fun withoutTime(): ScheduleDraft {
        val adjusted = if (reminder == ReminderChoice.LEAD) ReminderChoice.AT else reminder
        return copy(timed = false, perDay = false, reminder = adjusted)
    }

    fun withDayTime(day: DayOfWeek, minutes: Int): ScheduleDraft = copy(
        dayMinutes = dayMinutes + (day to minutes.coerceIn(0, MINUTES_IN_DAY - 1)),
    ).fixReminderTime()

    fun withOwnLead(minutes: Int): ScheduleDraft = copy(
        reminder = ReminderChoice.LEAD,
        ownLead = minutes.coerceIn(1, MINUTES_IN_DAY - 1),
    )

    fun withOwnTime(minutes: Int): ScheduleDraft = copy(
        reminder = ReminderChoice.AT,
        ownTime = minutes.coerceIn(0, MINUTES_IN_DAY - 1),
    )

    private fun fixReminderTime(): ScheduleDraft =
        if (reminder == ReminderChoice.AT && reminderTimeProblem(ownTime)) {
            copy(reminder = ReminderChoice.LEAD)
        } else {
            this
        }

    fun toSchedule(): Schedule? {
        if (mode == ScheduleMode.NONE || problem != null) return null
        val time = if (timed) clockTime(minutes) else null
        val repeat = when (mode) {
            ScheduleMode.NONE -> return null

            ScheduleMode.WEEK -> {
                val chosen = weekDays.filter { it in days }
                val map: Map<DayOfWeek, LocalTime?> = chosen.associateWith { day ->
                    when {
                        !timed -> null
                        separateTimes -> clockTime(minutesOn(day))
                        else -> time
                    }
                }
                Repeat.Weekly(map)
            }

            ScheduleMode.EVERY -> Repeat.EveryDays(everyDays.coerceIn(1, 30), time)

            ScheduleMode.MONTH -> {
                val valid = dates.filter { it in 1..31 }.toSet()
                if (valid.isEmpty()) return null
                Repeat.Monthly(valid, time)
            }
        }
        val lead = ownLead.coerceIn(1, MINUTES_IN_DAY - 1)
        val reminderValue = when (reminder) {
            ReminderChoice.OFF -> Reminder.None
            ReminderChoice.LEAD -> if (timed) {
                Reminder.Before(lead)
            } else {
                Reminder.At(clockTime(ownTime))
            }
            ReminderChoice.AT -> if (timed && reminderTimeProblem(ownTime)) {
                Reminder.Before(lead)
            } else {
                Reminder.At(clockTime(ownTime))
            }
        }
        return Schedule(repeat, reminderValue)
    }

    companion object {
        const val MINUTES_IN_DAY = 24 * 60
    }
}

fun Schedule?.toDraft(): ScheduleDraft {
    if (this == null) return ScheduleDraft()
    val repeat = repeat
    val base = when (repeat) {
        is Repeat.Weekly -> {
            val chosen = weekDays.filter { it in repeat.days }
            if (repeat.hasTime) {
                val times = chosen.associateWith { day ->
                    minutesOf(repeat.days.getValue(day) ?: LocalTime(0, 0))
                }
                val first = times.getValue(chosen.first())
                val same = times.values.all { it == first }
                ScheduleDraft(
                    mode = ScheduleMode.WEEK,
                    days = repeat.days.keys.toSet(),
                    timed = true,
                    minutes = first,
                    perDay = !same,
                    dayMinutes = if (same) emptyMap() else times.filterValues { it != first },
                )
            } else {
                ScheduleDraft(
                    mode = ScheduleMode.WEEK,
                    days = repeat.days.keys.toSet(),
                    timed = false,
                )
            }
        }

        is Repeat.EveryDays -> ScheduleDraft(
            mode = ScheduleMode.EVERY,
            everyDays = repeat.n,
            timed = repeat.time != null,
            minutes = repeat.time?.let(::minutesOf) ?: ScheduleDraft().minutes,
        )

        is Repeat.Monthly -> ScheduleDraft(
            mode = ScheduleMode.MONTH,
            dates = repeat.dates,
            timed = repeat.time != null,
            minutes = repeat.time?.let(::minutesOf) ?: ScheduleDraft().minutes,
        )
    }
    return when (val value = reminder) {
        Reminder.None -> base.copy(reminder = ReminderChoice.OFF)

        is Reminder.Before -> base.copy(
            reminder = ReminderChoice.LEAD,
            ownLead = value.minutes.coerceIn(1, ScheduleDraft.MINUTES_IN_DAY - 1),
        )

        is Reminder.At -> base.copy(
            reminder = ReminderChoice.AT,
            ownTime = minutesOf(value.time),
        )
    }
}

private fun clockTime(minutes: Int): LocalTime {
    val clamped = minutes.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    return LocalTime(clamped / 60, clamped % 60)
}

private fun minutesOf(time: LocalTime): Int = time.hour * 60 + time.minute
