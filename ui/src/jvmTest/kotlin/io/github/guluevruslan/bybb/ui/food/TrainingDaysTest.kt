package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.trainingDaysRule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TrainingDaysTest {
    private val today = LocalDate(2026, 12, 24)
    private val nextThursday = LocalDate(2026, 12, 31)
    private val friday = LocalDate(2026, 12, 25)

    private fun program(
        skipped: Set<LocalDate> = emptySet(),
        name: String = "Тренировка",
        lastWorkout: LocalDate? = null,
    ) = Program(
        id = "p1",
        name = name,
        color = ProgramColor.MAIN.first(),
        schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null))),
        items = emptyList(),
        lastWorkout = lastWorkout,
        skippedDays = skipped,
    )

    private fun workout(date: LocalDate): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T12:00:00Z")
        return HistoryWorkout(
            id = "w-$day",
            programId = "p1",
            name = "Тренировка",
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 30.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    @Test
    fun trainingDayByPlanAndByRecord() {
        val byPlan = trainingDaysRule(today, listOf(program()), emptyList())
        assertTrue(byPlan(today))
        assertTrue(byPlan(nextThursday))
        assertFalse(byPlan(friday))

        // A recorded workout makes its day a training day even with no plan.
        val byRecord = trainingDaysRule(today, emptyList(), listOf(workout(friday)))
        assertTrue(byRecord(friday))
        assertFalse(byRecord(today))
    }

    @Test
    fun dayRemovedFromThePlanIsNotTraining() {
        val removed = trainingDaysRule(today, listOf(program(skipped = setOf(today))), emptyList())
        assertFalse(removed(today))
        assertTrue(removed(nextThursday))

        // A recorded workout on a removed day still counts.
        val recorded = trainingDaysRule(
            today,
            listOf(program(skipped = setOf(today))),
            listOf(workout(today)),
        )
        assertTrue(recorded(today))
    }

    @Test
    fun dayTrainingInfoNamesPlannedRemovedAndDoneSources() {
        val planned = dayTrainingInfo(today, today, listOf(program(name = "Ноги")), emptyList())
        assertEquals(listOf(TrainingProgram("p1", "Ноги")), planned.planned)
        assertTrue(planned.removed.isEmpty())
        assertTrue(planned.done.isEmpty())

        val removed = dayTrainingInfo(
            today,
            today,
            listOf(program(skipped = setOf(today), name = "Ноги")),
            emptyList(),
        )
        assertTrue(removed.planned.isEmpty())
        assertEquals(listOf(TrainingProgram("p1", "Ноги")), removed.removed)

        // A finished workout of the program is not planned again.
        val done = dayTrainingInfo(
            today,
            today,
            listOf(program(name = "Ноги", lastWorkout = today)),
            listOf(workout(today)),
        )
        assertTrue(done.planned.isEmpty())
        assertEquals(listOf("Тренировка"), done.done)

        // Past days only know finished workouts.
        val past = dayTrainingInfo(friday, nextThursday, listOf(program(name = "Ноги")), listOf(workout(friday)))
        assertTrue(past.planned.isEmpty())
        assertTrue(past.removed.isEmpty())
        assertEquals(listOf("Тренировка"), past.done)
    }
}
