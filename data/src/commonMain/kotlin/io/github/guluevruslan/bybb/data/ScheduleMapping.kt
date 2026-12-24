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
    val timeMinutes: Int?,
    val reminderKind: ReminderKind?,
    val reminderMinutes: Int?,
    val reminderDayBefore: Boolean,
)

internal fun scheduleColumns(schedule: Schedule?): ScheduleColumns {
    if (schedule == null) {
        return ScheduleColumns(
            repeatKind = null,
            everyDays = null,
            timeMinutes = null,
            reminderKind = null,
            reminderMinutes = null,
            reminderDayBefore = false,
        )
    }
    val repeat = schedule.repeat
    val repeatKind = when (repeat) {
        is Repeat.Weekly -> RepeatKind.WEEKLY
        is Repeat.EveryDays -> RepeatKind.EVERY_DAYS
        is Repeat.Monthly -> RepeatKind.MONTHLY
    }
    val everyDays = (repeat as? Repeat.EveryDays)?.n
    val timeMinutes = when (repeat) {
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
    val reminderMinutes = when (reminder) {
        Reminder.None -> null
        is Reminder.Before -> reminder.minutes
        is Reminder.At -> reminder.time.minutesOfDay()
    }
    val reminderDayBefore = (reminder as? Reminder.At)?.dayBefore == true
    return ScheduleColumns(
        repeatKind = repeatKind,
        everyDays = everyDays,
        timeMinutes = timeMinutes,
        reminderKind = reminderKind,
        reminderMinutes = reminderMinutes,
        reminderDayBefore = reminderDayBefore,
    )
}

internal fun scheduleDays(programId: String, schedule: Schedule?): List<ProgramDayEntity> =
    when (val repeat = schedule?.repeat) {
        null -> emptyList()
        is Repeat.EveryDays -> emptyList()
        is Repeat.Weekly -> repeat.days.entries
            .sortedBy { it.key.isoDayNumber }
            .map { (day, time) ->
                ProgramDayEntity(
                    programId = programId,
                    day = day.isoDayNumber,
                    timeMinutes = time?.minutesOfDay(),
                )
            }
        is Repeat.Monthly -> repeat.dates.sorted().map { date ->
            ProgramDayEntity(programId = programId, day = date, timeMinutes = null)
        }
    }

internal fun scheduleFrom(program: ProgramEntity, days: List<ProgramDayEntity>): Schedule? {
    val kind = program.repeatKind ?: return null
    return try {
        val repeat = when (kind) {
            RepeatKind.WEEKLY -> {
                val map = days.associate { row ->
                    val weekday = DayOfWeek.entries.firstOrNull { it.isoDayNumber == row.day }
                        ?: throw IllegalArgumentException("Unknown weekday ${row.day}")
                    weekday to row.timeMinutes?.let(::localTime)
                }
                Repeat.Weekly(map)
            }
            RepeatKind.EVERY_DAYS -> {
                val n = program.everyDays
                    ?: throw IllegalArgumentException("Every-days repeat without a day count")
                Repeat.EveryDays(n, program.timeMinutes?.let(::localTime))
            }
            RepeatKind.MONTHLY -> {
                val dates = days.map { it.day }.toSet()
                Repeat.Monthly(dates, program.timeMinutes?.let(::localTime))
            }
        }
        val reminder = when (program.reminderKind) {
            null -> Reminder.None
            ReminderKind.BEFORE -> {
                val minutes = program.reminderMinutes
                    ?: throw IllegalArgumentException("Before reminder without minutes")
                Reminder.Before(minutes)
            }
            ReminderKind.AT -> {
                val minutes = program.reminderMinutes
                    ?: throw IllegalArgumentException("At reminder without a time")
                Reminder.At(localTime(minutes), program.reminderDayBefore)
            }
        }
        Schedule(repeat, reminder)
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun LocalTime.minutesOfDay(): Int = toSecondOfDay() / 60

private fun localTime(minutes: Int): LocalTime = LocalTime(minutes / 60, minutes % 60)
