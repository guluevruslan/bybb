package io.github.guluevruslan.bybb.data.reminder

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeShownSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.databaseTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReminderStoreTest {
    private val utc = TimeZone.UTC
    private val today = LocalDate(2026, 3, 27)
    private val slot = IntakeSlot(today, LocalTime(8, 0))
    private val now = Instant.parse("2026-03-27T08:10:00Z")

    private class Stored(database: BybbDatabase) {
        val programs = ProgramRepository(database)
        val workouts = WorkoutRepository(database)
        val intakes = IntakeRepository(database)
        val settings = SettingRepository(database)
        val store = ReminderStore(programs, workouts, intakes, settings)
    }

    private fun test(block: suspend Stored.() -> Unit) = databaseTest {
        val database = Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val stored = Stored(database)
            stored.settings.setNotifyWorkouts(true)
            stored.settings.setNotifyIntakes(true)
            stored.block()
        } finally {
            database.close()
        }
    }

    private suspend fun Stored.addItem(name: String): String = intakes.saveItem(
        IntakeItem(
            id = "",
            name = name,
            unit = DoseUnit.TABLET,
            plans = listOf(
                IntakePlan(
                    from = LocalDate(2026, 3, 1),
                    start = LocalDate(2026, 3, 1),
                    repeat = IntakeRepeat.EveryDay,
                    end = CourseEnd.Never,
                    times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
                ),
            ),
            reminder = IntakeReminder(on = true),
        ),
    )

    private suspend fun Stored.addProgram(): String {
        val program = programs.create(
            NewProgram(
                name = "Back",
                color = ProgramColor.MAIN.first(),
                schedule = null,
                items = listOf(ProgramItem("", "squat", null, null, null, null)),
            ),
        )
        programs.setSchedule(
            program,
            Schedule(Repeat.EveryDays(1, LocalTime(20, 0)), Reminder.Before(0)),
        )
        return program
    }

    @Test
    fun takenMarksOnlyTheItemsOfTheNotification() = test {
        val first = addItem("A")
        val second = addItem("B")
        store.mark(slot, setOf(first), IntakeStatus.TAKEN, now, utc)

        val inputs = store.inputs(now, utc)
        val record = inputs.records.single()
        assertEquals(first, record.itemId)
        assertEquals(IntakeStatus.TAKEN, record.status)

        val shown = listOf(IntakeShownSlot(slot, setOf(first, second)))
        assertTrue(store.stale(shown, emptyList(), inputs, now, utc).slots.isEmpty())
        store.mark(slot, setOf(second), IntakeStatus.SKIPPED, now, utc)
        assertEquals(setOf(slot), store.stale(shown, emptyList(), store.inputs(now, utc), now, utc).slots)
    }

    @Test
    fun anOldSlotOnScreenIsReadWithItsRecords() = test {
        val item = addItem("A")
        val old = IntakeSlot(LocalDate(2026, 3, 20), LocalTime(8, 0))
        store.mark(old, setOf(item), IntakeStatus.TAKEN, now, utc)
        val inputs = store.inputs(now, utc, listOf(old))
        assertEquals(old.day, inputs.records.single().day)
        assertTrue(store.inputs(now, utc).records.isEmpty())
    }

    @Test
    fun aSnoozeIsPlannedAndForgottenAfterTheMark() = test {
        val item = addItem("A")
        store.snoozeIntake(slot, now)
        store.snoozeIntake(slot, now + 5.minutes)
        val inputs = store.inputs(now, utc)
        assertEquals(listOf(IntakeSnooze(slot, now + 35.minutes)), inputs.intakeSnoozes)
        val first = NotificationPlan.reminders(inputs, now, utc, "ru").first()
        assertEquals(now + 35.minutes, first.at)

        store.mark(slot, setOf(item), IntakeStatus.TAKEN, now, utc)
        store.dropOldSnoozes(store.inputs(now, utc), now)
        assertTrue(settings.intakeSnoozes().isEmpty())
    }

    @Test
    fun aWorkoutSnoozeLastsUntilItsMomentAndNeedsRemindersOn() = test {
        val program = addProgram()
        store.snoozeWorkout(program, today, now)
        val until = now + 30.minutes
        assertEquals(listOf(WorkoutSnooze(program, today, until)), settings.workoutSnoozes())
        store.dropOldSnoozes(store.inputs(now, utc), now)
        assertEquals(1, settings.workoutSnoozes().size)
        store.dropOldSnoozes(store.inputs(until, utc), until)
        assertTrue(settings.workoutSnoozes().isEmpty())

        settings.setNotifyWorkouts(false)
        store.snoozeWorkout(program, today, now)
        assertTrue(settings.workoutSnoozes().isEmpty())
    }

    @Test
    fun aStartedWorkoutTakesItsReminderBack() = test {
        val program = addProgram()
        val shown = listOf(ShownWorkoutReminder(program, today))
        val before = store.inputs(now, utc)
        assertFalse(before.workoutRunning)
        assertTrue(store.stale(emptyList(), shown, before, now, utc).programIds.isEmpty())
        workouts.start(program)
        val after = store.inputs(now, utc)
        assertTrue(after.workoutRunning)
        assertEquals(setOf(program), store.stale(emptyList(), shown, after, now, utc).programIds)
    }
}
