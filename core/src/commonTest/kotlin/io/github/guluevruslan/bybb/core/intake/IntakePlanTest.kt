package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IntakePlanTest {
    private val day = LocalDate(2026, 1, 1)
    private val time = IntakeTime(LocalTime(9, 0), 1000)

    private fun plan(
        from: LocalDate = day,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(time),
    ) = IntakePlan(from, start, repeat, end, times)

    @Test
    fun packCompanionConstants() {
        assertEquals(IntakeRepeat.Pack(21, 0, 7), IntakeRepeat.Pack.P21_7_OFF)
        assertEquals(IntakeRepeat.Pack(21, 7, 0), IntakeRepeat.Pack.P21_7_EMPTY)
        assertEquals(IntakeRepeat.Pack(24, 4, 0), IntakeRepeat.Pack.P24_4_EMPTY)
        assertEquals(IntakeRepeat.Pack(28, 0, 0), IntakeRepeat.Pack.P28)
    }

    @Test
    fun planOnTakesLastPlanStartingNotAfterDay() {
        val first = plan(from = LocalDate(2026, 1, 1))
        val second = plan(from = LocalDate(2026, 1, 10))
        val item = IntakeItem(
            id = "a",
            name = "A",
            kind = IntakeKind.SUPPLEMENT,
            unit = DoseUnit.TABLET,
            meal = MealRelation.ANY,
            plans = listOf(first, second),
        )
        assertEquals(null, item.planOn(LocalDate(2025, 12, 31)))
        assertEquals(first, item.planOn(LocalDate(2026, 1, 9)))
        assertEquals(second, item.planOn(LocalDate(2026, 1, 10)))
        assertEquals(second, item.planOn(LocalDate(2026, 2, 1)))
    }

    @Test
    fun timeValidation() {
        assertFailsWith<IllegalArgumentException> { IntakeTime(LocalTime(9, 0), 0) }
        assertFailsWith<IllegalArgumentException> { IntakeTime(LocalTime(9, 0), 100_000_001) }
        IntakeTime(LocalTime(9, 0), 1)
        IntakeTime(LocalTime(9, 0), 100_000_000)
    }

    @Test
    fun repeatValidation() {
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Weekdays(emptySet()) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.EveryDays(1) }
        IntakeRepeat.EveryDays(2)
        IntakeRepeat.EveryDays(90)
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.EveryDays(91) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Breaks(0, 1, PeriodUnit.DAY) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Breaks(1, 0, PeriodUnit.DAY) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Breaks(366, 1, PeriodUnit.DAY) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Breaks(1, 366, PeriodUnit.DAY) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Pack(0, 0, 0) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Pack(121, 0, 0) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Pack(21, 29, 0) }
        assertFailsWith<IllegalArgumentException> { IntakeRepeat.Pack(21, 7, 29) }
        IntakeRepeat.Breaks(365, 365, PeriodUnit.MONTH)
        IntakeRepeat.Pack(120, 28, 28)
        IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY))
    }

    @Test
    fun courseEndValidation() {
        assertFailsWith<IllegalArgumentException> { CourseEnd.Length(0, PeriodUnit.DAY) }
        assertFailsWith<IllegalArgumentException> { CourseEnd.Length(3651, PeriodUnit.DAY) }
        CourseEnd.Length(3650, PeriodUnit.DAY)
        assertFailsWith<IllegalArgumentException> {
            plan(end = CourseEnd.Until(LocalDate(2025, 12, 31)))
        }
        plan(start = LocalDate(2026, 1, 1), end = CourseEnd.Until(LocalDate(2026, 1, 1)))
    }

    @Test
    fun planTimesValidation() {
        assertFailsWith<IllegalArgumentException> { plan(times = emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            plan(times = List(13) { IntakeTime(LocalTime(it, 0), 1) })
        }
        assertFailsWith<IllegalArgumentException> {
            plan(times = listOf(IntakeTime(LocalTime(9, 0), 1), IntakeTime(LocalTime(9, 0), 2)))
        }
        assertFailsWith<IllegalArgumentException> {
            plan(times = listOf(IntakeTime(LocalTime(10, 0), 1), IntakeTime(LocalTime(9, 0), 1)))
        }
        val twelve = List(12) { IntakeTime(LocalTime(it, 0), 1) }
        assertEquals(12, plan(times = twelve).times.size)
    }

    @Test
    fun pauseValidation() {
        assertFailsWith<IllegalArgumentException> {
            IntakePause(LocalDate(2026, 1, 10), LocalDate(2026, 1, 9))
        }
        IntakePause(LocalDate(2026, 1, 10), LocalDate(2026, 1, 10))
        IntakePause(LocalDate(2026, 1, 10), null)
    }

    @Test
    fun itemPlansValidation() {
        assertFailsWith<IllegalArgumentException> {
            IntakeItem(
                id = "a",
                name = "A",
                kind = IntakeKind.SUPPLEMENT,
                unit = DoseUnit.TABLET,
                meal = MealRelation.ANY,
                plans = emptyList(),
            )
        }
        val first = plan(from = LocalDate(2026, 1, 1))
        val same = plan(from = LocalDate(2026, 1, 1), repeat = IntakeRepeat.EveryDays(2))
        assertFailsWith<IllegalArgumentException> {
            IntakeItem("a", "A", IntakeKind.SUPPLEMENT, DoseUnit.TABLET, MealRelation.ANY, listOf(first, same))
        }
        val later = plan(from = LocalDate(2026, 1, 5))
        assertFailsWith<IllegalArgumentException> {
            IntakeItem("a", "A", IntakeKind.SUPPLEMENT, DoseUnit.TABLET, MealRelation.ANY, listOf(later, first))
        }
        val item = IntakeItem(
            "a", "A", IntakeKind.SUPPLEMENT, DoseUnit.TABLET, MealRelation.ANY, listOf(first, later),
        )
        assertEquals(2, item.plans.size)
        assertEquals(listOf<IntakePause>(), item.pauses)
        assertEquals(null, item.finishedOn)
        assertEquals(IntakeReminder(), item.reminder)
    }
}
