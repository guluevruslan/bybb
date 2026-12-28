package io.github.guluevruslan.bybb.data.reminder

import io.github.guluevruslan.bybb.core.intake.IntakeCourseNotification
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeNotificationPlanner
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeSlotNotification
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.courseNoticesDue
import io.github.guluevruslan.bybb.core.intake.intakeRemindersAhead
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.WorkoutReminder
import io.github.guluevruslan.bybb.data.remindersAhead
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** A notification that is handed to the system before its time. */
sealed interface PlannedNotification {
    val at: Instant

    /** Repeats an earlier notification, so it is the first to go when there are too many. */
    val repeat: Boolean

    data class Workout(
        override val at: Instant,
        val reminder: WorkoutReminder,
        val title: ReminderTitle,
    ) : PlannedNotification {
        override val repeat: Boolean get() = false
    }

    data class Intake(
        override val at: Instant,
        override val repeat: Boolean,
        val slot: IntakeSlotNotification,
    ) : PlannedNotification

    data class Course(
        override val at: Instant,
        val notice: IntakeCourseNotification,
    ) : PlannedNotification {
        override val repeat: Boolean get() = false
    }
}

/** What the reminders are made of. [records] must cover yesterday and all later days. */
data class ReminderInputs(
    val programs: List<Program>,
    val workoutSnoozes: List<WorkoutSnooze>,
    val workoutRunning: Boolean,
    val workoutRemindersOn: Boolean,
    val items: List<IntakeItem>,
    val records: List<IntakeRecord>,
    val intakeSnoozes: List<IntakeSnooze>,
    val intakeSettings: IntakeReminderSettings,
)

/**
 * Plans reminders ahead for a system that cannot wake the app: iOS keeps at most 64
 * waiting notifications of an app. The rules are those of the checks on Android; the plan
 * is made again at every start of the app and after every change.
 */
object NotificationPlan {
    /** The most notifications iOS keeps waiting for one app. */
    const val SYSTEM_LIMIT = 64

    /** Places kept for the end of rest and of timers in a running workout. */
    const val SIGNAL_LIMIT = 8

    const val REMINDER_LIMIT = SYSTEM_LIMIT - SIGNAL_LIMIT

    /** Places that repeats cannot take from the first reminders. */
    private const val MAIN_LIMIT = 40
    private const val DAYS_AHEAD = 60
    private const val REPEAT_DAYS_AHEAD = 7

    /** The reminders to hand over at [now], at most [REMINDER_LIMIT], ordered by time. */
    fun reminders(
        inputs: ReminderInputs,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): List<PlannedNotification> =
        choose(workouts(inputs, now, zone) + intakes(inputs, now, zone, language) + courses(inputs, now, zone))

    /**
     * The nearest of [all] that fit into [limit]. Repeats get only the places the first
     * [mainLimit] other reminders leave free, so that a supplement repeated every 15 minutes
     * cannot push out the reminders of the next days.
     */
    internal fun choose(
        all: List<PlannedNotification>,
        limit: Int = REMINDER_LIMIT,
        mainLimit: Int = MAIN_LIMIT,
    ): List<PlannedNotification> {
        val (repeats, main) = all.sortedBy { it.at }.partition { it.repeat }
        val chosenRepeats = repeats.take(limit - minOf(main.size, mainLimit))
        val chosenMain = main.take(limit - chosenRepeats.size)
        return (chosenMain + chosenRepeats).sortedBy { it.at }
    }

    /**
     * Workout reminders. While a workout is running nothing reminds of another one on the
     * same day; the days after it stay planned, because the workout can be left open.
     */
    private fun workouts(
        inputs: ReminderInputs,
        now: Instant,
        zone: TimeZone,
    ): List<PlannedNotification> {
        if (!inputs.workoutRemindersOn) return emptyList()
        val planned = inputs.programs.remindersAhead(now, now + DAYS_AHEAD.days, zone)
        val snoozed = ReminderPlanner.splitSnoozes(inputs.workoutSnoozes, inputs.programs, now)
            .waiting
            .mapNotNull { snooze ->
                ReminderPlanner.snoozed(
                    programs = inputs.programs,
                    programId = snooze.programId,
                    day = snooze.day,
                    now = snooze.until,
                    workoutRunning = false,
                )
            }
        val today = now.toLocalDateTime(zone).date
        return (planned + snoozed)
            .filterNot { inputs.workoutRunning && it.at.toLocalDateTime(zone).date == today }
            .map { reminder ->
                PlannedNotification.Workout(
                    at = reminder.at,
                    reminder = reminder,
                    title = ReminderPlanner.title(reminder.day, reminder.time, reminder.at, zone),
                )
            }
    }

    private fun intakes(
        inputs: ReminderInputs,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): List<PlannedNotification> {
        val today = now.toLocalDateTime(zone).date
        return intakeRemindersAhead(
            items = inputs.items,
            records = inputs.records,
            settings = inputs.intakeSettings,
            snoozes = inputs.intakeSnoozes,
            now = now,
            zone = zone,
            lastDay = today.plus(DatePeriod(days = DAYS_AHEAD)),
            lastRepeatDay = today.plus(DatePeriod(days = REPEAT_DAYS_AHEAD)),
        ).map { ahead ->
            PlannedNotification.Intake(
                at = ahead.reminder.at,
                repeat = ahead.repeat,
                slot = IntakeNotificationPlanner.slotNotification(
                    reminder = ahead.reminder,
                    now = ahead.reminder.at,
                    zone = zone,
                    language = language,
                ),
            )
        }
    }

    private fun courses(
        inputs: ReminderInputs,
        now: Instant,
        zone: TimeZone,
    ): List<PlannedNotification> =
        courseNoticesDue(
            items = inputs.items,
            settings = inputs.intakeSettings,
            after = now,
            now = now + DAYS_AHEAD.days,
            zone = zone,
        ).map { due ->
            PlannedNotification.Course(
                at = due.at,
                notice = IntakeNotificationPlanner.courseNotification(due, due.at, zone),
            )
        }
}
