package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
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
        kind = IntakeKind.SUPPLEMENT,
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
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
        assertEquals(DayPhase.Active(), changed.phaseOn(LocalDate(2026, 1, 9)))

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
    fun startNewPackStartsFromDay() {
        val start = LocalDate(2026, 1, 1)
        val pack = IntakeRepeat.Pack.P21_7_OFF
        val base = item(listOf(plan(start, repeat = pack)))
        val day = LocalDate(2026, 1, 10)
        val restarted = base.startNewPack(day)
        assertEquals(2, restarted.plans.size)
        val old = restarted.plans[0]
        val new = restarted.plans[1]
        assertEquals(start, old.from)
        assertEquals(day, new.from)
        assertEquals(day, new.start)
        assertEquals(pack, new.repeat)
        assertEquals(CourseEnd.Never, new.end)
        assertEquals(listOf(morning), new.times)
        assertEquals(DayPhase.Active(PillOfPack(9, 21, false)), restarted.phaseOn(LocalDate(2026, 1, 9)))
        assertEquals(DayPhase.Active(PillOfPack(1, 21, false)), restarted.phaseOn(day))

        val everyDay = item(listOf(plan(start)))
        assertSame(everyDay, everyDay.startNewPack(day))
    }

    @Test
    fun startNewPackAfterUntilEndUsesNeverWhenEndIsBeforeDay() {
        val start = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 1, 10)
        val day = LocalDate(2026, 2, 1)
        val base = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF, end = CourseEnd.Until(end))))
        val restarted = base.startNewPack(day)
        assertEquals(2, restarted.plans.size)
        assertEquals(CourseEnd.Never, restarted.plans[1].end)
        assertEquals(day, restarted.plans[1].from)
        assertEquals(day, restarted.plans[1].start)
        assertEquals(CourseEnd.Until(end), restarted.plans[0].end)

        val stillGoing = item(
            listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF, end = CourseEnd.Until(LocalDate(2026, 2, 10)))),
        )
        assertEquals(CourseEnd.Until(LocalDate(2026, 2, 10)), stillGoing.startNewPack(day).plans[1].end)
    }

    @Test
    fun startNewPackOnFinishedItemPausesTheGap() {
        val start = LocalDate(2026, 1, 1)
        val finished = LocalDate(2026, 1, 5)
        val day = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF)))
            .finishOn(finished)
        val restarted = base.startNewPack(day)
        assertEquals(null, restarted.finishedOn)
        assertEquals(listOf(IntakePause(finished, day.minus(DatePeriod(days = 1)))), restarted.pauses)
        for (offset in 0..4) {
            val date = finished.plus(DatePeriod(days = offset))
            assertEquals(DayPhase.Paused(day.minus(DatePeriod(days = 1))), restarted.phaseOn(date))
        }
        assertEquals(DayPhase.Active(PillOfPack(1, 21, false)), restarted.phaseOn(day))
    }

    @Test
    fun startNewPackOnPausedItemClosesThePause() {
        val start = LocalDate(2026, 1, 1)
        val pausedOn = LocalDate(2026, 1, 5)
        val day = LocalDate(2026, 1, 10)
        val base = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF))).pauseFrom(pausedOn)
        val restarted = base.startNewPack(day)
        assertEquals(listOf(IntakePause(pausedOn, day.minus(DatePeriod(days = 1)))), restarted.pauses)
        assertEquals(DayPhase.Paused(day.minus(DatePeriod(days = 1))), restarted.phaseOn(LocalDate(2026, 1, 7)))
        assertEquals(DayPhase.Active(PillOfPack(1, 21, false)), restarted.phaseOn(day))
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
        assertEquals(DayPhase.Active(), restarted.phaseOn(day))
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
        assertEquals(DayPhase.Active(), restarted.phaseOn(day))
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
        assertEquals(DayPhase.Active(), restarted.phaseOn(day))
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
        assertEquals(DayPhase.Active(), restarted.phaseOn(day))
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
        assertEquals(DayPhase.Active(), second.phaseOn(secondDay))
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 9)), second.phaseOn(LocalDate(2026, 1, 8)))
    }

    @Test
    fun packStartDates() {
        val today = LocalDate(2026, 1, 20)
        assertEquals(today, packStart(today, 1))
        assertEquals(LocalDate(2026, 1, 9), packStart(today, 12))
    }
}
