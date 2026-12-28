package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class IntakeEditTest {
    private val morning = IntakeTime(LocalTime(8, 0), 1000)
    private val evening = IntakeTime(LocalTime(20, 0), 500)

    private fun plan(
        from: LocalDate,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(morning),
    ) = IntakePlan(from, start, repeat, end, times)

    private fun item(plans: List<IntakePlan>) = IntakeItem(
        id = "a",
        name = "A",
        unit = DoseUnit.TABLET,
        plans = plans,
    )

    @Test
    fun withPlanKeepsThePast() {
        val first = plan(LocalDate(2026, 1, 1), times = listOf(morning))
        val base = item(listOf(first))
        val second = plan(LocalDate(2026, 1, 10), times = listOf(evening))
        val changed = base.withPlan(second)
        assertEquals(listOf(first, second), changed.plans)
        assertEquals(listOf(morning), changed.timesOn(LocalDate(2026, 1, 9)))
        assertEquals(listOf(evening), changed.timesOn(LocalDate(2026, 1, 10)))
        assertEquals(DayPhase.Active, changed.phaseOn(LocalDate(2026, 1, 9)))

        val replacement = plan(LocalDate(2026, 1, 10), times = listOf(morning))
        val again = changed.withPlan(replacement)
        assertEquals(listOf(first, replacement), again.plans)
        assertEquals(listOf(morning), again.timesOn(LocalDate(2026, 1, 10)))

        val earlier = plan(LocalDate(2026, 1, 5), times = listOf(evening))
        val cut = again.withPlan(earlier)
        assertEquals(listOf(first, earlier), cut.plans)
        assertEquals(listOf(evening), cut.timesOn(LocalDate(2026, 1, 10)))
    }

    @Test
    fun restartOfFinishedItemClosesGapAsPause() {
        val start = LocalDate(2026, 1, 1)
        val finished = LocalDate(2026, 1, 5)
        val day = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(start))).finishOn(finished)
        val next = plan(day, times = listOf(evening))
        val restarted = base.restart(next)
        assertEquals(null, restarted.finishedOn)
        assertEquals(listOf(IntakePause(finished, LocalDate(2026, 1, 9))), restarted.pauses)
        assertEquals(listOf(plan(start), next), restarted.plans)
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), restarted.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), restarted.phaseOn(LocalDate(2026, 1, 9)))
        assertEquals(DayPhase.Active, restarted.phaseOn(day))
        assertEquals(listOf(evening), restarted.timesOn(day))
    }

    @Test
    fun restartOfEndedCourseAddsNoPause() {
        val start = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 1, 10)
        val day = LocalDate(2026, 1, 20)
        val base = item(listOf(plan(start, end = CourseEnd.Until(end))))
        val restarted = base.restart(plan(day))
        assertEquals(emptyList(), restarted.pauses)
        assertEquals(null, restarted.finishedOn)
        assertEquals(DayPhase.Finished(end), restarted.phaseOn(LocalDate(2026, 1, 15)))
        assertEquals(DayPhase.Active, restarted.phaseOn(day))
        assertEquals(listOf(plan(start, end = CourseEnd.Until(end)), plan(day)), restarted.plans)
    }

    @Test
    fun restartOfFinishedAndPausedItemKeepsDistinctPauses() {
        val start = LocalDate(2026, 1, 1)
        val finished = LocalDate(2026, 1, 5)
        val pausedOn = LocalDate(2026, 1, 8)
        val day = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(start))).finishOn(finished).pauseFrom(pausedOn)
        val restarted = base.restart(plan(day))
        assertEquals(null, restarted.finishedOn)
        assertEquals(
            listOf(
                IntakePause(finished, LocalDate(2026, 1, 7)),
                IntakePause(pausedOn, LocalDate(2026, 1, 9)),
            ),
            restarted.pauses,
        )
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 7)), restarted.phaseOn(LocalDate(2026, 1, 6)))
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), restarted.phaseOn(LocalDate(2026, 1, 9)))
        assertEquals(DayPhase.Active, restarted.phaseOn(day))
    }

    @Test
    fun restartOfFinishedItemWithOpenPauseStartedEarlierAddsNoSecondPause() {
        val start = LocalDate(2026, 1, 1)
        val pausedOn = LocalDate(2026, 1, 3)
        val finished = LocalDate(2026, 1, 5)
        val day = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(start))).pauseFrom(pausedOn).finishOn(finished)
        val restarted = base.restart(plan(day))
        assertEquals(null, restarted.finishedOn)
        assertEquals(listOf(IntakePause(pausedOn, LocalDate(2026, 1, 9))), restarted.pauses)
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), restarted.phaseOn(finished))
        assertEquals(DayPhase.Active, restarted.phaseOn(day))
    }

    @Test
    fun twoRestartsOneAfterAnotherKeepPausesUnique() {
        val start = LocalDate(2026, 1, 1)
        val finished = LocalDate(2026, 1, 5)
        val firstDay = LocalDate(2026, 1, 10)
        val secondDay = LocalDate(2026, 1, 20)
        val base = item(listOf(plan(start))).finishOn(finished).pauseFrom(LocalDate(2026, 1, 8))
        val first = base.restart(plan(firstDay))
        val second = first.restart(plan(secondDay))
        assertEquals(listOf(plan(start), plan(firstDay), plan(secondDay)), second.plans)
        assertEquals(
            listOf(
                IntakePause(finished, LocalDate(2026, 1, 7)),
                IntakePause(LocalDate(2026, 1, 8), LocalDate(2026, 1, 9)),
            ),
            second.pauses,
        )
        assertEquals(2, second.pauses.map { it.from }.distinct().size)
        assertEquals(DayPhase.Active, second.phaseOn(secondDay))
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), second.phaseOn(LocalDate(2026, 1, 8)))
    }

    @Test
    fun newPlanFromHandlesRestartFutureStartAndRecordsToday() {
        val today = LocalDate(2026, 1, 10)
        val tomorrow = LocalDate(2026, 1, 11)
        val later = LocalDate(2026, 1, 20)
        val earlier = LocalDate(2026, 1, 5)
        val newTimes = listOf(IntakeTime(LocalTime(9, 0), 1000))
        val oldRecord = IntakeRecord(
            itemId = "a",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        val skippedRecord = oldRecord.copy(status = IntakeStatus.SKIPPED, takenAt = null)
        val sameTimeRecord = oldRecord.copy(time = LocalTime(9, 0))

        assertEquals(
            today,
            newPlanFrom(today, later, notBegun = true, restart = true, itemId = "a", times = newTimes),
        )
        assertEquals(
            today,
            newPlanFrom(today, earlier, notBegun = true, restart = false, itemId = "a", times = newTimes),
        )
        assertEquals(
            later,
            newPlanFrom(today, later, notBegun = true, restart = false, itemId = "a", times = newTimes),
        )
        assertEquals(
            tomorrow,
            newPlanFrom(
                today,
                earlier,
                notBegun = false,
                restart = false,
                itemId = "a",
                times = newTimes,
                records = listOf(oldRecord),
            ),
        )
        assertEquals(
            tomorrow,
            newPlanFrom(
                today,
                earlier,
                notBegun = false,
                restart = false,
                itemId = "a",
                times = newTimes,
                records = listOf(skippedRecord),
            ),
        )
        assertEquals(
            today,
            newPlanFrom(
                today,
                earlier,
                notBegun = false,
                restart = false,
                itemId = "a",
                times = newTimes,
                records = listOf(sameTimeRecord),
            ),
        )
        assertEquals(
            today,
            newPlanFrom(
                today,
                earlier,
                notBegun = false,
                restart = false,
                itemId = "a",
                times = newTimes,
                records = listOf(oldRecord.copy(itemId = "b")),
            ),
        )
        assertEquals(
            today,
            newPlanFrom(
                today,
                earlier,
                notBegun = false,
                restart = false,
                itemId = "a",
                times = newTimes,
                records = listOf(oldRecord.copy(day = tomorrow)),
            ),
        )
        assertEquals(
            today,
            newPlanFrom(today, earlier, notBegun = false, restart = false, itemId = "a", times = newTimes),
        )
    }

    @Test
    fun finishDayTodayWhenALineIsUnmarkedAndTomorrowWhenAllMarked() {
        val today = LocalDate(2026, 1, 10)
        val tomorrow = LocalDate(2026, 1, 11)
        val one = item(listOf(plan(LocalDate(2026, 1, 1))))
        val two = item(listOf(plan(LocalDate(2026, 1, 1), times = listOf(morning, evening))))
        val takenMorning = IntakeRecord(
            itemId = "a",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        val takenEvening = IntakeRecord(
            itemId = "a",
            day = today,
            time = LocalTime(20, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 500,
            takenAt = LocalDateTime(today, LocalTime(20, 5)),
        )
        val skippedEvening = takenEvening.copy(status = IntakeStatus.SKIPPED, takenAt = null)

        assertEquals(today, one.finishDay(today, emptyList()))
        assertEquals(tomorrow, one.finishDay(today, listOf(takenMorning)))
        assertEquals(today, two.finishDay(today, emptyList()))
        assertEquals(today, two.finishDay(today, listOf(takenMorning)))
        assertEquals(tomorrow, two.finishDay(today, listOf(takenMorning, takenEvening)))
        assertEquals(tomorrow, two.finishDay(today, listOf(takenMorning, skippedEvening)))
        assertEquals(
            today,
            two.finishDay(today, listOf(takenMorning.copy(status = IntakeStatus.SKIPPED, takenAt = null))),
        )
    }

    @Test
    fun finishedLastDayNamesTodayWhenSomethingWasMarkedToday() {
        val today = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(LocalDate(2026, 1, 1)))).finishOn(today)
        val phase = base.phaseOn(today) as DayPhase.Finished
        assertEquals(LocalDate(2026, 1, 9), base.finishedLastDay(phase, emptyList()))
        val recordToday = IntakeRecord(
            itemId = "a",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        val recordBefore = recordToday.copy(day = LocalDate(2026, 1, 8))
        assertEquals(today, base.finishedLastDay(phase, listOf(recordToday, recordBefore)))
        assertEquals(LocalDate(2026, 1, 9), base.finishedLastDay(phase, listOf(recordBefore)))
        assertEquals(
            LocalDate(2026, 1, 9),
            base.finishedLastDay(phase, listOf(recordToday.copy(itemId = "b"))),
        )
    }
}
