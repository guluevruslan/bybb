package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.schedule.PlannedReminder
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.schedule.nextPlannedReminder
import io.github.guluevruslan.bybb.core.schedule.timeOn
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class WorkoutReminder(
    val program: Program,
    val at: Instant,
    val day: LocalDate,
    val time: LocalTime?,
)

fun Program.isDoneOn(day: LocalDate): Boolean = lastWorkout == day

/**
 * The earliest next reminder of all programs that is strictly after [now],
 * or null when no program has a reminder.
 */
fun List<Program>.nextReminderAt(now: Instant, zone: TimeZone): Instant? =
    mapNotNull { program ->
        val schedule = program.schedule ?: return@mapNotNull null
        schedule.firstReminderInstantAfter(now, zone, program.lastWorkout, program.skippedDays)
    }.minOrNull()

/**
 * For each program the latest reminder that falls into (after, now], at most one per
 * program, ordered by [WorkoutReminder.at] and then by the order of the list.
 */
fun List<Program>.remindersDue(
    after: Instant,
    now: Instant,
    zone: TimeZone,
): List<WorkoutReminder> {
    if (now <= after) return emptyList()
    val due = mutableListOf<Pair<Int, WorkoutReminder>>()
    forEachIndexed { index, program ->
        val schedule = program.schedule ?: return@forEachIndexed
        val reminder = schedule.latestReminderBetween(after, now, zone, program)
            ?: return@forEachIndexed
        due += index to reminder
    }
    return due
        .sortedWith(compareBy<Pair<Int, WorkoutReminder>>({ it.second.at }, { it.first }))
        .map { it.second }
}

/**
 * All reminders of the programs in (now, until], ordered by [WorkoutReminder.at] and then
 * by the order of the list. For a system that needs its notifications planned ahead.
 */
fun List<Program>.remindersAhead(
    now: Instant,
    until: Instant,
    zone: TimeZone,
): List<WorkoutReminder> {
    val start = startOfDay(now.toLocalDateTime(zone).date + DatePeriod(days = -1))
    val stopDate = until.toLocalDateTime(zone).date + DatePeriod(days = 1)
    return flatMap { program ->
        val schedule = program.schedule ?: return@flatMap emptyList()
        schedule.plannedFrom(start, program.lastWorkout, program.skippedDays)
            .takeWhile { planned -> planned.at.date <= stopDate }
            .map { planned ->
                WorkoutReminder(
                    program = program,
                    at = planned.at.toInstant(zone),
                    day = planned.day,
                    time = schedule.timeOn(planned.day),
                )
            }
            .filter { reminder -> reminder.at > now && reminder.at <= until }
            .toList()
    }.sortedBy { it.at }
}

/**
 * Planned reminders of [schedule] in local time, starting strictly after [start].
 * The cursor always moves forward in local time, so this never loops.
 */
private fun Schedule.plannedFrom(
    start: LocalDateTime,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate>,
): Sequence<PlannedReminder> = sequence {
    var cursor = start
    while (true) {
        val next = nextPlannedReminder(this@plannedFrom, cursor, lastWorkout, skipped) ?: break
        yield(next)
        cursor = next.at
    }
}

private fun Schedule.firstReminderInstantAfter(
    now: Instant,
    zone: TimeZone,
    lastWorkout: LocalDate?,
    skipped: Set<LocalDate>,
): Instant? {
    val nowLocal = now.toLocalDateTime(zone)
    // A day earlier, so a reminder whose local time falls into a clock-change gap and is
    // shifted forward is still seen.
    val start = startOfDay(nowLocal.date + DatePeriod(days = -1))
    for (planned in plannedFrom(start, lastWorkout, skipped)) {
        val at = planned.at.toInstant(zone)
        if (at > now) return at
    }
    return null
}

private fun Schedule.latestReminderBetween(
    after: Instant,
    now: Instant,
    zone: TimeZone,
    program: Program,
): WorkoutReminder? {
    val afterLocal = after.toLocalDateTime(zone)
    val nowLocal = now.toLocalDateTime(zone)
    val start = startOfDay(afterLocal.date + DatePeriod(days = -1))
    val stopDate = nowLocal.date + DatePeriod(days = 1)
    var latest: WorkoutReminder? = null
    for (planned in plannedFrom(start, program.lastWorkout, program.skippedDays)) {
        if (planned.at.date > stopDate) break
        val at = planned.at.toInstant(zone)
        if (at > now || at <= after) continue
        latest = WorkoutReminder(
            program = program,
            at = at,
            day = planned.day,
            time = program.schedule?.timeOn(planned.day),
        )
    }
    return latest
}

private fun startOfDay(date: LocalDate): LocalDateTime = LocalDateTime(date, LocalTime(0, 0))
