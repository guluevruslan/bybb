package io.github.guluevruslan.bybb.data.reminder

import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.WorkoutReminder
import io.github.guluevruslan.bybb.data.isDoneOn
import io.github.guluevruslan.bybb.data.remindersDue
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Which title a reminder notification shows. */
enum class ReminderTitle {
    TODAY_AT_TIME,
    TODAY,
    TOMORROW_AT_TIME,
    TOMORROW,
    NOW,
}

/** Stored snoozes split by whether their time has come. */
data class SnoozeSplit(val waiting: List<WorkoutSnooze>, val due: List<WorkoutSnooze>)

/** A workout reminder on screen: the program id is its notification tag, [day] its planned day. */
data class ShownWorkoutReminder(val programId: String, val day: LocalDate?)

/**
 * Decides which reminders are due at a check and how a reminder is titled.
 * Pure Kotlin, so it is covered by JVM unit tests.
 */
object ReminderPlanner {
    private val maxWindow = 3.hours

    /**
     * Reminders of [programs] in (after, now], where after is the later of [checkedAt]
     * and now - 3 hours. Nothing when [checkedAt] is null (first start) or when a
     * workout is running. With [known] from the last check only reminders of programs
     * whose schedule did not change count; null (a new process) lets all count.
     */
    fun due(
        programs: List<Program>,
        known: List<Program>?,
        checkedAt: Instant?,
        now: Instant,
        zone: TimeZone,
        workoutRunning: Boolean,
        enabled: Boolean = true,
    ): List<WorkoutReminder> {
        if (!enabled || checkedAt == null || workoutRunning) return emptyList()
        val after = maxOf(checkedAt, now - maxWindow)
        val due = programs.remindersDue(after, now, zone)
        if (known == null) return due
        val previous = known.associateBy { it.id }
        return due.filter { reminder ->
            previous[reminder.program.id]?.schedule == reminder.program.schedule
        }
    }

    /** The title kind of a reminder for the planned [day] with its planned [time]. */
    fun title(day: LocalDate, time: LocalTime?, now: Instant, zone: TimeZone): ReminderTitle {
        val local = now.toLocalDateTime(zone)
        val today = local.date
        return when {
            day < today -> ReminderTitle.NOW
            day == today -> if (time == null) {
                ReminderTitle.TODAY
            } else if (local.time > time) {
                ReminderTitle.NOW
            } else {
                ReminderTitle.TODAY_AT_TIME
            }
            day == today + DatePeriod(days = 1) ->
                if (time == null) ReminderTitle.TOMORROW else ReminderTitle.TOMORROW_AT_TIME
            else -> if (time == null) ReminderTitle.TOMORROW else ReminderTitle.TOMORROW_AT_TIME
        }
    }

    /**
     * Splits stored [snoozes] at [now]: [SnoozeSplit.waiting] come later, [SnoozeSplit.due]
     * have come within the last three hours. Snoozes of programs that are gone, have no
     * schedule, are done on their day, have their day skipped and snoozes older than three
     * hours are in neither list.
     */
    fun splitSnoozes(
        snoozes: List<WorkoutSnooze>,
        programs: List<Program>,
        now: Instant,
    ): SnoozeSplit {
        val byId = programs.associateBy { it.id }
        val waiting = mutableListOf<WorkoutSnooze>()
        val due = mutableListOf<WorkoutSnooze>()
        for (snooze in snoozes) {
            val program = byId[snooze.programId] ?: continue
            if (program.schedule == null) continue
            if (snooze.day in program.skippedDays) continue
            if (program.isDoneOn(snooze.day)) continue
            if (snooze.until > now) {
                waiting += snooze
            } else if (snooze.until >= now - maxWindow) {
                due += snooze
            }
        }
        return SnoozeSplit(waiting = waiting, due = due)
    }

    /**
     * The reminder shown when a snooze fires, or null when it is no longer wanted:
     * the program is gone, has no schedule, was done on its planned [day], the day was
     * skipped or a workout is running.
     */
    fun snoozed(
        programs: List<Program>,
        programId: String,
        day: LocalDate,
        now: Instant,
        workoutRunning: Boolean,
    ): WorkoutReminder? {
        if (workoutRunning) return null
        val program = programs.firstOrNull { it.id == programId } ?: return null
        val schedule = program.schedule ?: return null
        if (day in program.skippedDays) return null
        if (program.isDoneOn(day)) return null
        return WorkoutReminder(
            program = program,
            at = now,
            day = day,
            time = schedule.timeOn(day),
        )
    }

    /**
     * The program ids of [shown] reminders to take back: all of them when workout reminders
     * are off, otherwise those whose program is gone, has no schedule, was done on that day
     * or has that day skipped.
     */
    fun staleShownReminders(
        shown: List<ShownWorkoutReminder>,
        programs: List<Program>,
        enabled: Boolean,
    ): List<String> {
        if (!enabled) return shown.map { entry -> entry.programId }
        val byId = programs.associateBy { it.id }
        return shown.filter { entry ->
            val program = byId[entry.programId]
            when {
                program == null -> true
                program.schedule == null -> true
                entry.day == null -> false
                program.isDoneOn(entry.day) -> true
                entry.day in program.skippedDays -> true
                else -> false
            }
        }.map { entry -> entry.programId }
    }
}
