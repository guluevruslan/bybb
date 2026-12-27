package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

internal data class ScheduleColumns(
    val repeatKind: RepeatKind?,
    val everyDays: Int?,
    val startMinutes: Int?,
    val reminderKind: ReminderKind?,
    val reminderBeforeMinutes: Int?,
    val reminderAtMinutes: Int?,
)

internal fun scheduleColumns(schedule: Schedule?): ScheduleColumns {
    if (schedule == null) {
        return ScheduleColumns(
            repeatKind = null,
            everyDays = null,
            startMinutes = null,
            reminderKind = null,
            reminderBeforeMinutes = null,
            reminderAtMinutes = null,
        )
    }
    val repeat = schedule.repeat
    val repeatKind = when (repeat) {
        is Repeat.Weekly -> RepeatKind.WEEKLY
        is Repeat.EveryDays -> RepeatKind.EVERY_DAYS
        is Repeat.Monthly -> RepeatKind.MONTHLY
    }
    val everyDays = (repeat as? Repeat.EveryDays)?.n
    val startMinutes = when (repeat) {
        is Repeat.Weekly -> null
        is Repeat.EveryDays -> repeat.time?.minutesOfDay()
        is Repeat.Monthly -> repeat.time?.minutesOfDay()
    }
    val reminder = schedule.reminder
    val reminderKind = when (reminder) {
        Reminder.None -> null
        is Reminder.Before -> ReminderKind.BEFORE
        is Reminder.At -> ReminderKind.AT
    }
    val reminderBeforeMinutes = (reminder as? Reminder.Before)?.minutes
    val reminderAtMinutes = (reminder as? Reminder.At)?.time?.minutesOfDay()
    return ScheduleColumns(
        repeatKind = repeatKind,
        everyDays = everyDays,
        startMinutes = startMinutes,
        reminderKind = reminderKind,
        reminderBeforeMinutes = reminderBeforeMinutes,
        reminderAtMinutes = reminderAtMinutes,
    )
}

internal data class ScheduleRows(
    val weekdays: List<ProgramWeekdayEntity>,
    val monthDays: List<ProgramMonthDayEntity>,
)

internal fun scheduleRows(programId: String, schedule: Schedule?): ScheduleRows =
    when (val repeat = schedule?.repeat) {
        null, is Repeat.EveryDays -> ScheduleRows(emptyList(), emptyList())
        is Repeat.Weekly -> ScheduleRows(
            weekdays = repeat.days.entries
                .sortedBy { it.key.isoDayNumber }
                .map { (day, time) ->
                    ProgramWeekdayEntity(
                        programId = programId,
                        weekday = day.isoDayNumber,
                        startMinutes = time?.minutesOfDay(),
                    )
                },
            monthDays = emptyList(),
        )
        is Repeat.Monthly -> ScheduleRows(
            weekdays = emptyList(),
            monthDays = repeat.dates.sorted().map { date ->
                ProgramMonthDayEntity(programId = programId, monthDay = date)
            },
        )
    }

internal fun scheduleFrom(
    program: ProgramEntity,
    weekdays: List<ProgramWeekdayEntity>,
    monthDays: List<ProgramMonthDayEntity>,
): Schedule? {
    val kind = program.repeatKind ?: return null
    return try {
        val repeat = when (kind) {
            RepeatKind.WEEKLY -> {
                val map = weekdays.associate { row ->
                    val weekday = DayOfWeek.entries.firstOrNull { it.isoDayNumber == row.weekday }
                        ?: throw IllegalArgumentException("Unknown weekday ${row.weekday}")
                    weekday to row.startMinutes?.let(::localTime)
                }
                Repeat.Weekly(map)
            }
            RepeatKind.EVERY_DAYS -> {
                val n = program.everyDays
                    ?: throw IllegalArgumentException("Every-days repeat without a day count")
                Repeat.EveryDays(n, program.startMinutes?.let(::localTime))
            }
            RepeatKind.MONTHLY -> {
                val dates = monthDays.map { it.monthDay }.toSet()
                Repeat.Monthly(dates, program.startMinutes?.let(::localTime))
            }
        }
        val reminder = when (program.reminderKind) {
            null -> Reminder.None
            ReminderKind.BEFORE -> {
                val minutes = program.reminderBeforeMinutes
                    ?: throw IllegalArgumentException("Before reminder without minutes")
                Reminder.Before(minutes)
            }
            ReminderKind.AT -> {
                val minutes = program.reminderAtMinutes
                    ?: throw IllegalArgumentException("At reminder without a time")
                Reminder.At(localTime(minutes))
            }
        }
        Schedule(repeat, reminder)
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun LocalTime.minutesOfDay(): Int = toSecondOfDay() / 60

private fun localTime(minutes: Int): LocalTime = LocalTime(minutes / 60, minutes % 60)
