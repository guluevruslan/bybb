package io.github.guluevruslan.bybb.ui.notifications

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeBeforeTime
import io.github.guluevruslan.bybb.core.intake.IntakeCourseNotification
import io.github.guluevruslan.bybb.core.intake.IntakeCourseTitle
import io.github.guluevruslan.bybb.core.intake.IntakeLineText
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlotNotification
import io.github.guluevruslan.bybb.core.intake.IntakeSlotTitle
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.WorkoutReminder
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.reminder.PlannedNotification
import io.github.guluevruslan.bybb.data.reminder.ReminderTitle
import io.github.guluevruslan.bybb.ui.notification.NotificationButtons
import io.github.guluevruslan.bybb.ui.notification.NotificationTarget
import io.github.guluevruslan.bybb.ui.notification.reminderContent
import io.github.guluevruslan.bybb.ui.notification.signalContent
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class NotificationTextsTest {
    private val day = LocalDate(2026, 3, 27)
    private val at = Instant.parse("2026-03-27T08:00:00Z")

    private fun line(id: String, unit: DoseUnit, amount: String, quantity: Int, meal: MealRelation) =
        IntakeLineText(id, "Item $id", amount, unit, quantity, meal)

    private fun intake(vararg lines: IntakeLineText, showNames: Boolean = false) =
        PlannedNotification.Intake(
            at = at,
            repeat = false,
            slot = IntakeSlotNotification(
                slot = IntakeSlot(day, LocalTime(8, 30)),
                title = IntakeSlotTitle.NORMAL,
                lines = lines.toList(),
                showNames = showNames,
                takeAll = lines.size > 1,
                beforeTime = IntakeBeforeTime.TODAY,
            ),
        )

    @Test
    fun supplementsInRussian(): Unit = withLocale(ru) {
        runBlocking {
            val content = reminderContent(
                intake(
                    line("a", DoseUnit.CAPSULE, "2", 2, MealRelation.AFTER),
                    line("b", DoseUnit.MG, "1,5", 2, MealRelation.ANY),
                ),
                openPreviews = false,
            )
            assertEquals("Пора принять", content.title)
            assertEquals("В 08:30: Item a, 2\u00A0капсулы, после еды\nItem b, 1,5\u00A0мг", content.text)
            assertEquals(NotificationButtons.INTAKE_ALL, content.buttons)
            assertEquals(content.target, NotificationTarget.decode(content.target.encode()))
        }
    }

    @Test
    fun namesAreHiddenWhenAnyoneCanReadTheLockedScreen(): Unit = withLocale(Locale.ENGLISH) {
        runBlocking {
            val single = line("a", DoseUnit.TABLET, "1", 1, MealRelation.ANY)
            val hidden = reminderContent(intake(single), openPreviews = true)
            assertEquals("At 08:30", hidden.text)
            assertEquals(NotificationButtons.INTAKE_ONE, hidden.buttons)
            val allowed = reminderContent(intake(single, showNames = true), openPreviews = true)
            assertEquals("At 08:30: Item a, 1\u00A0tablet", allowed.text)

            val notice = IntakeCourseNotification("a", "Item a", IntakeCourseTitle.LAST_DAY, day)
            val course = PlannedNotification.Course(at, notice)
            assertEquals("", reminderContent(course, openPreviews = true).text)
            assertEquals("Item a", reminderContent(course, openPreviews = false).text)
        }
    }

    @Test
    fun anEmptyProgramHasNoStartButton(): Unit = withLocale(ru) {
        runBlocking {
            val program = Program("p", "Спина", ProgramColor.MAIN.first(), null, emptyList(), null)
            val planned = PlannedNotification.Workout(
                at = at,
                reminder = WorkoutReminder(program, at, day, LocalTime(20, 0)),
                title = ReminderTitle.TODAY_AT_TIME,
            )
            val content = reminderContent(planned, openPreviews = false)
            assertEquals("Тренировка в 20:00", content.title)
            assertEquals("Спина", content.text)
            assertEquals(NotificationButtons.WORKOUT_LATER, content.buttons)

            val hidden = reminderContent(planned, openPreviews = true, lockOn = true)
            assertEquals("Пора на тренировку", hidden.text)
            assertEquals("Спина", reminderContent(planned, openPreviews = false, lockOn = true).text)
        }
    }

    @Test
    fun theEndOfRestWithoutAnExercise(): Unit = withLocale(ru) {
        runBlocking {
            val content = signalContent(
                workout = fakeWorkout(),
                signal = WorkoutSignal(SignalKind.REST_END, null, at),
                library = ExerciseLibrary(),
                weightUnit = WeightUnit.KG,
                language = "ru",
            )
            assertEquals("Отдых закончился", content.title)
            assertEquals(NotificationTarget.Signal, content.target)
        }
    }

    @Test
    fun targetsSurviveTheWayThroughTheSystem() {
        val targets = listOf(
            NotificationTarget.Workout("p", day),
            NotificationTarget.Intake(IntakeSlot(day, LocalTime(8, 0)), listOf("a", "b")),
            NotificationTarget.Course("a", day),
            NotificationTarget.Signal,
        )
        for (target in targets) assertEquals(target, NotificationTarget.decode(target.encode()))
        for (damaged in listOf(null, "", "workout", "workout|x|p", "intake|2026-03-27", "new|1")) {
            assertNull(NotificationTarget.decode(damaged))
        }
    }
}
