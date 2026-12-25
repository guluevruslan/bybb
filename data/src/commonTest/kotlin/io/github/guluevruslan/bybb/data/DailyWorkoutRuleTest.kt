package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class DailyWorkoutRuleTest {
    private val today = LocalDate(2026, 12, 24)

    private fun workout(
        id: String,
        programId: String? = "p1",
        date: LocalDate = today,
        hour: Int = 12,
    ): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val hourText = hour.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T$hourText:00:00Z")
        return HistoryWorkout(
            id = id,
            programId = programId,
            name = "Back",
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 30.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    @Test
    fun fiveWorkoutsIsTheDailyLimit() {
        val four = listOf(workout("a"), workout("b"), workout("c"), workout("d"))
        assertEquals(StartWorkoutDecision.START, startWorkoutDecision(four, today, "p2"))
        val five = four + workout("e")
        assertEquals(StartWorkoutDecision.LIMIT_REACHED, startWorkoutDecision(five, today, "p2"))
    }

    @Test
    fun sameProgramTodayNeedsAQuestion() {
        val history = listOf(workout("a", programId = "p1"), workout("b", programId = "p2"))
        assertEquals(StartWorkoutDecision.REPEAT_PROGRAM, startWorkoutDecision(history, today, "p1"))
        assertEquals(StartWorkoutDecision.START, startWorkoutDecision(history, today, "p3"))
    }

    @Test
    fun limitWinsOverRepeatQuestion() {
        val history = listOf("a", "b", "c", "d", "e").map { workout(it, programId = "p1") }
        assertEquals(StartWorkoutDecision.LIMIT_REACHED, startWorkoutDecision(history, today, "p1"))
    }

    @Test
    fun otherDaysAndDeletedWorkoutsDoNotCount() {
        val yesterday = LocalDate(2026, 12, 23)
        val history = listOf(
            workout("y1", date = yesterday),
            workout("y2", date = yesterday),
            workout("y3", date = yesterday),
            workout("y4", date = yesterday),
            workout("y5", date = yesterday),
        )
        assertEquals(StartWorkoutDecision.START, startWorkoutDecision(history, today, "p1"))
        assertEquals(emptyList(), workoutsToday(history, today))

        val todayHistory = listOf(
            workout("a", programId = "p1"),
            workout("b", programId = "p2"),
            workout("c", programId = "p2"),
            workout("d", programId = "p2"),
            workout("e", programId = "p1"),
        )
        assertEquals(
            StartWorkoutDecision.LIMIT_REACHED,
            startWorkoutDecision(todayHistory, today, "p2"),
        )
        assertEquals(
            StartWorkoutDecision.START,
            startWorkoutDecision(todayHistory, today, "p3", deletedIds = setOf("e")),
        )
        assertEquals(
            StartWorkoutDecision.START,
            startWorkoutDecision(todayHistory, today, "p1", deletedIds = setOf("a", "e")),
        )
    }

    @Test
    fun latestWorkoutTodayIsTheNewestStartOfTheProgramOnTheDay() {
        val history = listOf(
            workout("late", programId = "p1", hour = 19),
            workout("other", programId = "p2", hour = 20),
            workout("early", programId = "p1", hour = 8),
            workout("yesterday", programId = "p1", date = LocalDate(2026, 12, 23)),
        )
        assertEquals("late", latestWorkoutToday(history, today, "p1")?.id)
        assertNull(latestWorkoutToday(history, today, "p3"))
        assertEquals("early", latestWorkoutToday(history, today, "p1", setOf("late"))?.id)
    }
}
