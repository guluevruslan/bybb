package io.github.guluevruslan.bybb.data.reminder

import io.github.guluevruslan.bybb.core.intake.IntakeNotificationPlanner
import io.github.guluevruslan.bybb.core.intake.IntakeShownSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.pendingSnoozes
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Notifications on screen that nobody needs any more. */
data class StaleReminders(val slots: Set<IntakeSlot>, val programIds: Set<String>)

/** Reads what the plan of notifications is made of and writes what their buttons do. */
class ReminderStore(
    private val programs: ProgramRepository,
    private val workouts: WorkoutRepository,
    private val intakes: IntakeRepository,
    private val settings: SettingRepository,
) {
    /** The stored data at [now], with records from the earliest day of [slots] on. */
    suspend fun inputs(
        now: Instant,
        zone: TimeZone,
        slots: List<IntakeSlot> = emptyList(),
    ): ReminderInputs {
        val today = now.toLocalDateTime(zone).date
        val notifications = settings.notifications.first()
        val snoozes = settings.intakeSnoozes()
        return ReminderInputs(
            programs = programs.programs.first(),
            workoutSnoozes = settings.workoutSnoozes(),
            workoutRunning = workouts.running.first() != null,
            workoutRemindersOn = notifications.workoutRemindersOn,
            items = intakes.items.first(),
            records = intakes.records(
                IntakeNotificationPlanner.recordsFrom(today, slots, snoozes),
                today.plus(DatePeriod(years = 1)),
            ).first(),
            intakeSnoozes = snoozes,
            intakeSettings = notifications.intakeReminders,
        )
    }

    /** Forgets the snoozes of [inputs] that are over or have nothing left to remind of. */
    suspend fun dropOldSnoozes(inputs: ReminderInputs, now: Instant) {
        val intakeKept = pendingSnoozes(inputs.intakeSnoozes, inputs.records, inputs.items, now)
        if (intakeKept != inputs.intakeSnoozes) settings.setIntakeSnoozes(intakeKept)
        val workoutKept = if (inputs.workoutRemindersOn) {
            ReminderPlanner.splitSnoozes(inputs.workoutSnoozes, inputs.programs, now).waiting
        } else {
            emptyList()
        }
        if (workoutKept != inputs.workoutSnoozes) settings.setWorkoutSnoozes(workoutKept)
    }

    /**
     * Which of the notifications on screen to take back: supplements that are marked or no
     * longer remind, workouts that are done, skipped or running right now.
     */
    suspend fun stale(
        shownSlots: List<IntakeShownSlot>,
        shownWorkouts: List<ShownWorkoutReminder>,
        inputs: ReminderInputs,
        now: Instant,
        zone: TimeZone,
    ): StaleReminders {
        val refresh = IntakeNotificationPlanner.refresh(
            shown = shownSlots,
            items = inputs.items,
            records = inputs.records,
            settings = inputs.intakeSettings,
            now = now,
            zone = zone,
            language = "",
        )
        val old = ReminderPlanner.staleShownReminders(
            shown = shownWorkouts,
            programs = inputs.programs,
            enabled = inputs.workoutRemindersOn,
        )
        return StaleReminders(
            slots = refresh.cancel.toSet(),
            programIds = old.toSet() + setOfNotNull(workouts.running.first()?.programId),
        )
    }

    /** Marks the still unmarked [itemIds] of [slot], as the button of a notification does. */
    suspend fun mark(
        slot: IntakeSlot,
        itemIds: Set<String>,
        status: IntakeStatus,
        now: Instant,
        zone: TimeZone,
    ) {
        val inputs = inputs(now, zone, listOf(slot))
        intakes.markAll(
            IntakeNotificationPlanner.actionRecords(
                slot = slot,
                items = inputs.items,
                records = inputs.records,
                now = now,
                zone = zone,
                status = status,
                itemIds = itemIds,
            ),
        )
    }

    suspend fun snoozeIntake(slot: IntakeSlot, now: Instant) {
        settings.setIntakeSnoozes(
            IntakeNotificationPlanner.withSnooze(settings.intakeSnoozes(), slot, now + snoozeLength),
        )
    }

    suspend fun snoozeWorkout(programId: String, day: LocalDate, now: Instant) {
        if (!settings.notifications.first().workoutRemindersOn) return
        val others = settings.workoutSnoozes().filterNot { it.programId == programId }
        settings.setWorkoutSnoozes(others + WorkoutSnooze(programId, day, now + snoozeLength))
    }

    private companion object {
        val snoozeLength = 30.minutes
    }
}
