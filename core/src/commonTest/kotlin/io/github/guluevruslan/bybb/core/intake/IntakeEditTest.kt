package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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
    fun packStartDates() {
        val today = LocalDate(2026, 1, 20)
        assertEquals(today, packStart(today, 1))
        assertEquals(LocalDate(2026, 1, 9), packStart(today, 12))
    }
}
