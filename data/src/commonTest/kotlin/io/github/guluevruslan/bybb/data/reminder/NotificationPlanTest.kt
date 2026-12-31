package io.github.guluevruslan.bybb.data.reminder

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeBeforeTime
import io.github.guluevruslan.bybb.core.intake.IntakeCourseTitle
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeSlotTitle
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.nextReminderAt
import io.github.guluevruslan.bybb.data.remindersAhead
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class NotificationPlanTest {
    private val utc = TimeZone.UTC
    private val today = LocalDate(2026, 3, 27)
    private val now = Instant.parse("2026-03-27T07:00:00Z")

    private fun program(
        id: String = "p",
        repeat: Repeat = Repeat.EveryDays(1, LocalTime(20, 0)),
        lastWorkout: LocalDate? = null,
        skipped: Set<LocalDate> = emptySet(),
    ) = Program(
        id = id,
        name = id,
        color = ProgramColor.MAIN.first(),
        schedule = Schedule(repeat, Reminder.Before(60)),
        items = emptyList(),
        lastWorkout = lastWorkout,
        skippedDays = skipped,
    )

    private fun item(id: String = "a", end: CourseEnd = CourseEnd.Never) = IntakeItem(
        id = id,
        name = id,
        unit = DoseUnit.CAPSULE,
        plans = listOf(
            IntakePlan(
                from = today,
                start = today,
                repeat = IntakeRepeat.EveryDay,
                end = end,
                times = listOf(IntakeTime(LocalTime(8, 0), 1500)),
            ),
        ),
        reminder = IntakeReminder(on = true),
    )

    private fun inputs(
        programs: List<Program> = emptyList(),
        snoozes: List<WorkoutSnooze> = emptyList(),
        running: Boolean = false,
        workoutsOn: Boolean = true,
        items: List<IntakeItem> = emptyList(),
        settings: IntakeReminderSettings = IntakeReminderSettings(),
    ) = ReminderInputs(
        programs = programs,
        workoutSnoozes = snoozes,
        workoutRunning = running,
        workoutRemindersOn = workoutsOn,
        items = items,
        records = emptyList(),
        intakeSnoozes = emptyList(),
        intakeSettings = settings,
    )

    private fun plan(inputs: ReminderInputs) = NotificationPlan.reminders(inputs, now, utc, "ru")

    @Test
    fun workoutsAheadAreThoseTheAlarmsWouldShow() {
        val berlin = TimeZone.of("Europe/Berlin")
        val programs = listOf(
            program("late", Repeat.EveryDays(1, LocalTime(3, 30)), lastWorkout = today),
            program("skipped", Repeat.EveryDays(2, LocalTime(9, 0)), skipped = setOf(LocalDate(2026, 3, 29))),
            program("without").copy(schedule = null),
        )
        val until = now + 20.days
        val byAlarms = mutableListOf<Instant>()
        var next = programs.nextReminderAt(now, berlin)
        while (next != null && next <= until) {
            byAlarms += next
            next = programs.nextReminderAt(next, berlin)
        }
        val ahead = programs.remindersAhead(now, until, berlin)
        assertTrue(byAlarms.size > 15)
        assertEquals(byAlarms, ahead.map { it.at }.distinct())
    }

    @Test
    fun titlesAreThoseOfTheMomentOfTheNotification() {
        val first = plan(inputs(programs = listOf(program()))).first()
        assertIs<PlannedNotification.Workout>(first)
        assertEquals(Instant.parse("2026-03-27T19:00:00Z"), first.at)
        assertEquals(ReminderTitle.TODAY_AT_TIME, first.title)
    }

    @Test
    fun snoozedWorkoutComesAtTheEndOfTheSnooze() {
        val until = Instant.parse("2026-03-27T07:30:00Z")
        val snoozes = listOf(
            WorkoutSnooze("p", LocalDate(2026, 3, 26), until),
            WorkoutSnooze("gone", today, until),
        )
        val first = plan(inputs(programs = listOf(program()), snoozes = snoozes)).first()
        assertIs<PlannedNotification.Workout>(first)
        assertEquals(until, first.at)
        assertEquals(ReminderTitle.NOW, first.title)
    }

    @Test
    fun aRunningWorkoutSilencesOnlyToday() {
        val first = plan(inputs(programs = listOf(program()), running = true)).first()
        assertEquals(Instant.parse("2026-03-28T19:00:00Z"), first.at)
    }

    @Test
    fun nothingWhenAllRemindersAreOff() {
        val off = IntakeReminderSettings(on = false, course = false)
        val planned = plan(
            inputs(programs = listOf(program()), workoutsOn = false, items = listOf(item()), settings = off),
        )
        assertTrue(planned.isEmpty())
    }

    @Test
    fun repeatsOfASlotAreLateAndTheFirstIsNot() {
        val settings = IntakeReminderSettings(mode = ReminderMode.Repeat(60))
        val planned = plan(inputs(items = listOf(item()), settings = settings))
            .filterIsInstance<PlannedNotification.Intake>()
        assertEquals(IntakeSlotTitle.NORMAL, planned[0].slot.title)
        assertEquals(IntakeBeforeTime.NONE, planned[0].slot.beforeTime)
        assertEquals("1,5", planned[0].slot.lines.single().amountText)
        assertTrue(planned[1].repeat)
        assertEquals(IntakeSlotTitle.LATE, planned[1].slot.title)
    }

    @Test
    fun theLastDayOfIntakeIsPlanned() {
        val planned = plan(inputs(items = listOf(item(end = CourseEnd.Length(3, PeriodUnit.DAY)))))
        val course = planned.filterIsInstance<PlannedNotification.Course>().single()
        assertEquals(IntakeCourseTitle.LAST_DAY, course.notice.kind)
        assertEquals(Instant.parse("2026-03-29T08:00:00Z"), course.at)
        assertEquals(false, course.notice.tomorrow)
    }

    @Test
    fun frequentRepeatsDoNotPushOutTheNextDays() {
        val settings = IntakeReminderSettings(mode = ReminderMode.Repeat(15))
        val planned = plan(inputs(programs = listOf(program()), items = listOf(item()), settings = settings))
        assertEquals(NotificationPlan.REMINDER_LIMIT, planned.size)
        assertEquals(40, planned.count { !it.repeat })
        assertEquals(16, planned.count { it.repeat })
        assertEquals(planned.sortedBy { it.at }, planned)
    }

    @Test
    fun freePlacesGoToTheOtherKind() {
        val many = listOf(item())
        val onlyMain = plan(inputs(items = many))
        assertEquals(NotificationPlan.REMINDER_LIMIT, onlyMain.size)

        val course = item(end = CourseEnd.Length(1, PeriodUnit.DAY))
        val settings = IntakeReminderSettings(mode = ReminderMode.Repeat(15), course = false)
        val mostlyRepeats = plan(inputs(items = listOf(course), settings = settings))
        assertEquals(1, mostlyRepeats.count { !it.repeat })
        assertTrue(mostlyRepeats.size > 40)
    }
}
