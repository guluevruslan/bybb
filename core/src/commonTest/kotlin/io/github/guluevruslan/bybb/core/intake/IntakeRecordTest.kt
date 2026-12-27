package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IntakeRecordTest {
    private val day = LocalDate(2026, 1, 12)
    private val today = LocalDate(2026, 1, 12)
    private val morning = IntakeTime(LocalTime(8, 0), 1000)
    private val evening = IntakeTime(LocalTime(20, 0), 500)

    private fun item(id: String, times: List<IntakeTime> = listOf(morning, evening)) = IntakeItem(
        id = id,
        name = id,
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), IntakeRepeat.EveryDay, CourseEnd.Never, times),
        ),
    )

    private fun line(item: IntakeItem, mark: IntakeMark) =
        IntakeLine(item, LocalTime(8, 0), 1000, mark, null, MealRelation.ANY)

    @Test
    fun recordValidation() {
        assertFailsWith<IllegalArgumentException> {
            IntakeRecord(
                "a",
                day,
                LocalTime(8, 0),
                IntakeStatus.SKIPPED,
                1000,
                LocalDateTime(day, LocalTime(8, 5)),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            IntakeRecord("a", day, LocalTime(8, 0), IntakeStatus.TAKEN, 0)
        }
        val record = IntakeRecord(
            "a",
            day,
            LocalTime(8, 0),
            IntakeStatus.TAKEN,
            1000,
            LocalDateTime(day, LocalTime(8, 5)),
        )
        assertEquals(LocalDateTime(day, LocalTime(8, 5)), record.takenAt)
        assertEquals(null, IntakeRecord("a", day, LocalTime(8, 0), IntakeStatus.SKIPPED, 1000).takenAt)
    }

    @Test
    fun takenMomentPicksTheNearestDayAndKeepsTiesOnTheSameDay() {
        val nextDay = LocalDate(2026, 1, 13)
        val previousDay = LocalDate(2026, 1, 11)
        assertEquals(
            LocalDateTime(nextDay, LocalTime(0, 30)),
            takenMoment(day, LocalTime(23, 0), LocalTime(0, 30)),
        )
        assertEquals(
            LocalDateTime(previousDay, LocalTime(23, 50)),
            takenMoment(day, LocalTime(0, 15), LocalTime(23, 50)),
        )
        assertEquals(
            LocalDateTime(day, LocalTime(9, 10)),
            takenMoment(day, LocalTime(8, 0), LocalTime(9, 10)),
        )
        // Exactly twelve hours away is the same day.
        assertEquals(
            LocalDateTime(day, LocalTime(20, 0)),
            takenMoment(day, LocalTime(8, 0), LocalTime(20, 0)),
        )
        assertEquals(
            LocalDateTime(day, LocalTime(8, 0)),
            takenMoment(day, LocalTime(20, 0), LocalTime(8, 0)),
        )
    }

    @Test
    fun withoutRecordPastIsUnmarkedTodayIsWaiting() {
        val a = item("a")
        val onToday = intakeDay(listOf(a), emptyList(), day, today)
        assertEquals(listOf(IntakeMark.WAITING, IntakeMark.WAITING), onToday.map { it.mark })
        assertEquals(listOf(LocalTime(8, 0), LocalTime(20, 0)), onToday.map { it.time })
        assertEquals(listOf(1000, 500), onToday.map { it.amountMilli })
        assertEquals(listOf(null, null), onToday.map { it.takenAt })

        val past = day.minus(DatePeriod(days = 1))
        val onPast = intakeDay(listOf(a), emptyList(), past, today)
        assertEquals(listOf(IntakeMark.UNMARKED, IntakeMark.UNMARKED), onPast.map { it.mark })
    }

    @Test
    fun recordWinsAmountAndTakenAt() {
        val a = item("a")
        val records = listOf(
            IntakeRecord(
                "a",
                day,
                LocalTime(8, 0),
                IntakeStatus.TAKEN,
                750,
                LocalDateTime(day, LocalTime(8, 5)),
            ),
            IntakeRecord("a", day, LocalTime(20, 0), IntakeStatus.SKIPPED, 500),
        )
        val lines = intakeDay(listOf(a), records, day, today)
        assertEquals(2, lines.size)
        assertEquals(IntakeMark.TAKEN, lines[0].mark)
        assertEquals(750, lines[0].amountMilli)
        assertEquals(LocalDateTime(day, LocalTime(8, 5)), lines[0].takenAt)
        assertEquals(IntakeMark.SKIPPED, lines[1].mark)
        assertEquals(500, lines[1].amountMilli)
        assertEquals(null, lines[1].takenAt)
    }

    @Test
    fun recordOfRemovedTimeIsKept() {
        val a = item("a", times = listOf(evening))
        val record = IntakeRecord(
            "a",
            day,
            LocalTime(8, 0),
            IntakeStatus.TAKEN,
            700,
            LocalDateTime(day, LocalTime(8, 30)),
        )
        val lines = intakeDay(listOf(a), listOf(record), day, today)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(20, 0)), lines.map { it.time })
        assertEquals(IntakeMark.TAKEN, lines[0].mark)
        assertEquals(700, lines[0].amountMilli)
        assertEquals(LocalDateTime(day, LocalTime(8, 30)), lines[0].takenAt)
        assertEquals(IntakeMark.WAITING, lines[1].mark)

        val paused = a.copy(pauses = listOf(IntakePause(day, null)))
        val pausedLines = intakeDay(listOf(paused), listOf(record), day, today)
        assertEquals(1, pausedLines.size)
        assertEquals(IntakeMark.TAKEN, pausedLines[0].mark)
    }

    @Test
    fun unknownItemAndOtherDayAreIgnored() {
        val a = item("a")
        val records = listOf(
            IntakeRecord("unknown", day, LocalTime(8, 0), IntakeStatus.TAKEN, 1000),
            IntakeRecord("a", day.minus(DatePeriod(days = 1)), LocalTime(8, 0), IntakeStatus.TAKEN, 1000),
        )
        val lines = intakeDay(listOf(a), records, day, today)
        assertEquals(listOf(IntakeMark.WAITING, IntakeMark.WAITING), lines.map { it.mark })
    }

    @Test
    fun sortedByTimeThenItemOrder() {
        val a = item("a", times = listOf(IntakeTime(LocalTime(9, 0), 1), IntakeTime(LocalTime(18, 0), 2)))
        val b = item("b", times = listOf(IntakeTime(LocalTime(8, 0), 3), IntakeTime(LocalTime(9, 0), 4)))
        val lines = intakeDay(listOf(a, b), emptyList(), day, today)
        assertEquals(
            listOf("b" to LocalTime(8, 0), "a" to LocalTime(9, 0), "b" to LocalTime(9, 0), "a" to LocalTime(18, 0)),
            lines.map { it.item.id to it.time },
        )
    }

    @Test
    fun lineCarriesRelationOfItsOwnTime() {
        val a = item(
            "a",
            times = listOf(
                IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE),
                IntakeTime(LocalTime(20, 0), 500, MealRelation.AFTER),
            ),
        )
        val records = listOf(
            IntakeRecord("a", day, LocalTime(12, 0), IntakeStatus.TAKEN, 300),
        )
        val lines = intakeDay(listOf(a), records, day, today)
        assertEquals(
            listOf(LocalTime(8, 0), LocalTime(12, 0), LocalTime(20, 0)),
            lines.map { it.time },
        )
        assertEquals(
            listOf(MealRelation.BEFORE, MealRelation.ANY, MealRelation.AFTER),
            lines.map { it.meal },
        )
    }

    @Test
    fun summaryCounts() {
        val a = item("a")
        val lines = listOf(
            line(a, IntakeMark.TAKEN),
            line(a, IntakeMark.SKIPPED),
            line(a, IntakeMark.WAITING),
            line(a, IntakeMark.UNMARKED),
        )
        assertEquals(IntakeSummary(taken = 1, total = 4, marked = 2), summary(lines))
        assertEquals(IntakeSummary(0, 0, 0), summary(emptyList()))
    }

    @Test
    fun dayResultAllBranches() {
        val a = item("a")
        assertEquals(DayResult.NOTHING, dayResult(emptyList(), day, today))

        val taken = listOf(line(a, IntakeMark.TAKEN))
        assertEquals(DayResult.ALL_TAKEN, dayResult(taken, day, today))
        assertEquals(DayResult.ALL_TAKEN, dayResult(taken, day.minus(DatePeriod(days = 1)), today))
        assertEquals(DayResult.ALL_TAKEN, dayResult(taken, day.plus(DatePeriod(days = 1)), today))

        val waiting = listOf(line(a, IntakeMark.WAITING))
        assertEquals(DayResult.OPEN, dayResult(waiting, day.plus(DatePeriod(days = 1)), today))
        assertEquals(DayResult.OPEN, dayResult(waiting, day, today))

        val waitingAndSkipped = listOf(line(a, IntakeMark.WAITING), line(a, IntakeMark.SKIPPED))
        assertEquals(DayResult.NOT_ALL, dayResult(waitingAndSkipped, day, today))

        val takenAndSkipped = listOf(line(a, IntakeMark.TAKEN), line(a, IntakeMark.SKIPPED))
        assertEquals(DayResult.NOT_ALL, dayResult(takenAndSkipped, day, today))

        val skipped = listOf(line(a, IntakeMark.SKIPPED))
        assertEquals(DayResult.NOT_ALL, dayResult(skipped, day, today))

        val unmarked = listOf(line(a, IntakeMark.UNMARKED))
        assertEquals(DayResult.NOT_ALL, dayResult(unmarked, day.minus(DatePeriod(days = 1)), today))

        val takenAndUnmarked = listOf(line(a, IntakeMark.TAKEN), line(a, IntakeMark.UNMARKED))
        assertEquals(DayResult.NOT_ALL, dayResult(takenAndUnmarked, day.minus(DatePeriod(days = 1)), today))
    }
}
