package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IntakeDaysTest {
    private val morning = IntakeTime(LocalTime(8, 0), 1000)
    private val evening = IntakeTime(LocalTime(20, 0), 500)

    private fun plan(
        from: LocalDate,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(morning),
    ) = IntakePlan(from, start, repeat, end, times)

    private fun item(
        plans: List<IntakePlan>,
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
    ) = IntakeItem(
        id = "a",
        name = "A",
        kind = IntakeKind.SUPPLEMENT,
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
        plans = plans,
        pauses = pauses,
        finishedOn = finishedOn,
    )

    private fun plusDays(day: LocalDate, days: Int): LocalDate = day.plus(DatePeriod(days = days))

    @Test
    fun pack21With7OffOverTwoPacks() {
        val start = LocalDate(2026, 1, 1)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF)))
        val total = 21
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(start))
        assertEquals(DayPhase.Active(PillOfPack(21, total, false)), item.phaseOn(plusDays(start, 20)))
        assertEquals(DayPhase.Break(plusDays(start, 28)), item.phaseOn(plusDays(start, 21)))
        assertEquals(DayPhase.Break(plusDays(start, 28)), item.phaseOn(plusDays(start, 27)))
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(plusDays(start, 28)))
        assertEquals(DayPhase.Active(PillOfPack(21, total, false)), item.phaseOn(plusDays(start, 48)))
        assertEquals(DayPhase.Break(plusDays(start, 56)), item.phaseOn(plusDays(start, 49)))
        assertEquals(DayPhase.Break(plusDays(start, 56)), item.phaseOn(plusDays(start, 55)))
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(plusDays(start, 56)))

        assertEquals(plusDays(start, 28), item.nextPackStart(start))
        assertEquals(plusDays(start, 28), item.nextPackStart(plusDays(start, 27)))
        assertEquals(plusDays(start, 56), item.nextPackStart(plusDays(start, 28)))
        assertEquals(plusDays(start, 56), item.nextPackStart(plusDays(start, 55)))
    }

    @Test
    fun nextPackStartSeesAnEarlierPlannedPack() {
        val start = LocalDate(2026, 12, 1)
        val today = LocalDate(2026, 12, 24)
        val first = plan(start, repeat = IntakeRepeat.Pack.P28)
        val planned = plan(LocalDate(2026, 12, 25), repeat = IntakeRepeat.Pack.P28)
        val item = item(listOf(first, planned))
        assertEquals(LocalDate(2026, 12, 25), item.nextPackStart(today))
        assertEquals(LocalDate(2026, 12, 25), item.nextPackStart(LocalDate(2026, 12, 23)))
        val started = item(listOf(first)).startNewPack(LocalDate(2026, 12, 25))
        assertEquals(LocalDate(2026, 12, 25), started.nextPackStart(today))
        assertEquals(LocalDate(2027, 1, 22), started.nextPackStart(LocalDate(2026, 12, 25)))
    }

    @Test
    fun pack21With7EmptyOverTwoPacks() {
        val start = LocalDate(2026, 1, 1)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_EMPTY)))
        val total = 28
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(start))
        assertEquals(DayPhase.Active(PillOfPack(21, total, false)), item.phaseOn(plusDays(start, 20)))
        assertEquals(DayPhase.Active(PillOfPack(22, total, true)), item.phaseOn(plusDays(start, 21)))
        assertEquals(DayPhase.Active(PillOfPack(28, total, true)), item.phaseOn(plusDays(start, 27)))
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(plusDays(start, 28)))
        assertEquals(DayPhase.Active(PillOfPack(22, total, true)), item.phaseOn(plusDays(start, 49)))
        assertEquals(DayPhase.Active(PillOfPack(28, total, true)), item.phaseOn(plusDays(start, 55)))
        assertEquals(DayPhase.Active(PillOfPack(1, total, false)), item.phaseOn(plusDays(start, 56)))

        assertEquals(plusDays(start, 28), item.nextPackStart(start))
        assertEquals(plusDays(start, 28), item.nextPackStart(plusDays(start, 27)))
        assertEquals(plusDays(start, 56), item.nextPackStart(plusDays(start, 28)))
    }

    @Test
    fun pack24With4EmptyAnd28Active() {
        val start = LocalDate(2026, 1, 1)
        val p24 = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P24_4_EMPTY)))
        assertEquals(DayPhase.Active(PillOfPack(24, 28, false)), p24.phaseOn(plusDays(start, 23)))
        assertEquals(DayPhase.Active(PillOfPack(25, 28, true)), p24.phaseOn(plusDays(start, 24)))
        assertEquals(DayPhase.Active(PillOfPack(28, 28, true)), p24.phaseOn(plusDays(start, 27)))
        assertEquals(DayPhase.Active(PillOfPack(1, 28, false)), p24.phaseOn(plusDays(start, 28)))
        assertEquals(DayPhase.Active(PillOfPack(25, 28, true)), p24.phaseOn(plusDays(start, 52)))

        val p28 = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P28)))
        assertEquals(DayPhase.Active(PillOfPack(28, 28, false)), p28.phaseOn(plusDays(start, 27)))
        assertEquals(DayPhase.Active(PillOfPack(1, 28, false)), p28.phaseOn(plusDays(start, 28)))
        assertEquals(plusDays(start, 28), p28.nextPackStart(start))
    }

    @Test
    fun packBreakStopsWhenCourseEndsBeforeNextPack() {
        val start = LocalDate(2026, 1, 1)
        val end = CourseEnd.Until(plusDays(start, 30))
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF, end = end)))
        assertEquals(DayPhase.Break(plusDays(start, 28)), item.phaseOn(plusDays(start, 22)))
        assertEquals(plusDays(start, 28), item.nextPackStart(plusDays(start, 22)))
        assertEquals(DayPhase.Finished(end.day), item.phaseOn(plusDays(start, 31)))

        // The course ends on the last break day, before the next pack would start.
        val shortEnd = CourseEnd.Until(plusDays(start, 27))
        val short = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P21_7_OFF, end = shortEnd)))
        assertEquals(DayPhase.Break(null), short.phaseOn(plusDays(start, 22)))
        assertNull(short.nextPackStart(plusDays(start, 20)))
        assertNull(short.nextPackStart(plusDays(start, 22)))
        assertEquals(DayPhase.Finished(shortEnd.day), short.phaseOn(plusDays(start, 28)))
    }

    @Test
    fun pill12TodayThroughPackStart() {
        val today = LocalDate(2026, 1, 20)
        assertEquals(LocalDate(2026, 1, 9), packStart(today, 12))
        assertEquals(today, packStart(today, 1))
        assertEquals(LocalDate(2025, 12, 31), packStart(today, 21))

        val start = packStart(today, 12)
        val item = item(listOf(plan(from = today, start = start, repeat = IntakeRepeat.Pack.P28)))
        assertEquals(DayPhase.Active(PillOfPack(12, 28, false)), item.phaseOn(today))
        assertEquals(DayPhase.Before(today), item.phaseOn(plusDays(today, -1)))
        assertEquals(emptyList(), item.timesOn(plusDays(today, -1)))
        assertEquals(listOf(morning), item.timesOn(today))
        assertEquals(emptyList(), intakeDay(listOf(item), emptyList(), plusDays(today, -1), today))
        assertEquals(1, intakeDay(listOf(item), emptyList(), today, today).size)
    }

    @Test
    fun breaksTenDaysOnFiveOff() {
        val start = LocalDate(2026, 12, 26)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY))))
        assertEquals(DayPhase.Active(), item.phaseOn(start))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2027, 1, 4)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 10)), item.phaseOn(LocalDate(2027, 1, 5)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 10)), item.phaseOn(LocalDate(2027, 1, 9)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2027, 1, 10)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2027, 1, 19)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 25)), item.phaseOn(LocalDate(2027, 1, 20)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 25)), item.phaseOn(LocalDate(2027, 1, 24)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2027, 1, 25)))
    }

    @Test
    fun breaksInMonthsFrom31January() {
        val start = LocalDate(2026, 1, 31)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(1, 1, PeriodUnit.MONTH))))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 2, 27)))
        assertEquals(DayPhase.Break(LocalDate(2026, 3, 31)), item.phaseOn(LocalDate(2026, 2, 28)))
        assertEquals(DayPhase.Break(LocalDate(2026, 3, 31)), item.phaseOn(LocalDate(2026, 3, 30)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 3, 31)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 4, 29)))
        assertEquals(DayPhase.Break(LocalDate(2026, 5, 31)), item.phaseOn(LocalDate(2026, 4, 30)))
        assertEquals(DayPhase.Break(LocalDate(2026, 5, 31)), item.phaseOn(LocalDate(2026, 5, 30)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 5, 31)))
    }

    @Test
    fun breaksInWeeks() {
        val start = LocalDate(2026, 1, 5)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.WEEK))))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 18)))
        assertEquals(DayPhase.Break(LocalDate(2026, 1, 26)), item.phaseOn(LocalDate(2026, 1, 19)))
        assertEquals(DayPhase.Break(LocalDate(2026, 1, 26)), item.phaseOn(LocalDate(2026, 1, 25)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 26)))
    }

    @Test
    fun everyThreeDays() {
        val start = LocalDate(2026, 1, 1)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.EveryDays(3))))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 1)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 2)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 3)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 4)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 7)))
        assertEquals(emptyList(), item.timesOn(LocalDate(2026, 1, 2)))
        assertEquals(listOf(morning), item.timesOn(LocalDate(2026, 1, 4)))
    }

    @Test
    fun weekdays() {
        val start = LocalDate(2026, 1, 1) // Thursday
        val item = item(
            listOf(plan(start, repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)))),
        )
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 1)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 2)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 3)))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 5)))
    }

    @Test
    fun periodAddAndLastDay() {
        assertEquals(LocalDate(2026, 2, 28), PeriodUnit.MONTH.add(LocalDate(2026, 1, 31), 1))
        assertEquals(LocalDate(2024, 2, 29), PeriodUnit.MONTH.add(LocalDate(2024, 1, 31), 1))
        assertEquals(LocalDate(2027, 1, 26), PeriodUnit.MONTH.add(LocalDate(2026, 12, 26), 1))
        assertEquals(LocalDate(2027, 1, 2), PeriodUnit.WEEK.add(LocalDate(2026, 12, 26), 1))
        assertEquals(LocalDate(2027, 1, 25), PeriodUnit.DAY.add(LocalDate(2026, 12, 26), 30))

        val start = LocalDate(2026, 12, 26)
        assertEquals(LocalDate(2027, 1, 24), CourseEnd.Length(30, PeriodUnit.DAY).lastDay(start))
        assertEquals(LocalDate(2027, 1, 25), CourseEnd.Length(1, PeriodUnit.MONTH).lastDay(start))
        assertEquals(LocalDate(2027, 1, 1), CourseEnd.Length(1, PeriodUnit.WEEK).lastDay(start))
        assertEquals(LocalDate(2027, 1, 8), CourseEnd.Length(2, PeriodUnit.WEEK).lastDay(start))
        assertEquals(start, CourseEnd.Length(1, PeriodUnit.DAY).lastDay(start))
        assertNull(CourseEnd.Never.lastDay(start))
        assertEquals(LocalDate(2027, 2, 1), CourseEnd.Until(LocalDate(2027, 2, 1)).lastDay(start))
    }

    @Test
    fun courseProgressInDaysWeeksMonths() {
        val start = LocalDate(2026, 12, 26)
        val inDays = item(listOf(plan(start, end = CourseEnd.Length(30, PeriodUnit.DAY))))
        assertEquals(CourseProgress(1, 30), inDays.courseDay(start))
        assertEquals(CourseProgress(30, 30), inDays.courseDay(LocalDate(2027, 1, 24)))
        assertNull(inDays.courseDay(LocalDate(2027, 1, 25)))
        assertNull(inDays.courseDay(LocalDate(2026, 12, 25)))

        val inMonths = item(listOf(plan(start, end = CourseEnd.Length(1, PeriodUnit.MONTH))))
        assertEquals(CourseProgress(1, 31), inMonths.courseDay(start))
        assertEquals(CourseProgress(31, 31), inMonths.courseDay(LocalDate(2027, 1, 25)))
        assertNull(inMonths.courseDay(LocalDate(2027, 1, 26)))

        val endless = item(listOf(plan(start)))
        assertEquals(CourseProgress(3, null), endless.courseDay(LocalDate(2026, 12, 28)))

        val pack = item(listOf(plan(start, repeat = IntakeRepeat.Pack.P28)))
        assertNull(pack.courseDay(start))
    }

    @Test
    fun untilIsInclusive() {
        val start = LocalDate(2026, 1, 1)
        val last = LocalDate(2026, 1, 10)
        val item = item(listOf(plan(start, end = CourseEnd.Until(last))))
        assertEquals(DayPhase.Active(), item.phaseOn(last))
        assertEquals(DayPhase.Finished(last), item.phaseOn(plusDays(last, 1)))
        assertEquals(CourseProgress(10, 10), item.courseDay(last))
        assertNull(item.courseDay(plusDays(last, 1)))
        assertNull(item.nextIntakeDay(plusDays(last, 1)))
    }

    @Test
    fun beforeFirstPlanAndBeforeStart() {
        val from = LocalDate(2026, 1, 10) // Saturday
        val item = item(
            listOf(
                plan(
                    from = from,
                    repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY)),
                ),
            ),
        )
        assertEquals(DayPhase.Before(LocalDate(2026, 1, 12)), item.phaseOn(LocalDate(2026, 1, 1)))
        assertEquals(DayPhase.Before(LocalDate(2026, 1, 12)), item.phaseOn(LocalDate(2026, 1, 9)))

        val laterStart = item(listOf(plan(from = LocalDate(2026, 1, 1), start = LocalDate(2026, 1, 10))))
        assertEquals(DayPhase.Before(LocalDate(2026, 1, 10)), laterStart.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(DayPhase.Active(), laterStart.phaseOn(LocalDate(2026, 1, 10)))
    }

    @Test
    fun nextIntakeDaySeesLaterPlans() {
        val first = plan(
            from = LocalDate(2026, 1, 1),
            end = CourseEnd.Until(LocalDate(2026, 1, 10)),
            times = listOf(morning),
        )
        val second = plan(
            from = LocalDate(2026, 1, 15),
            times = listOf(evening),
        )
        val item = item(listOf(first, second))
        assertEquals(LocalDate(2026, 1, 10), item.nextIntakeDay(LocalDate(2026, 1, 10)))
        assertEquals(LocalDate(2026, 1, 15), item.nextIntakeDay(LocalDate(2026, 1, 11)))
        assertEquals(listOf(evening), item.timesOn(LocalDate(2026, 1, 15)))
    }

    @Test
    fun nextIntakeDayAfterEndAndWithEndlessPause() {
        val ended = item(
            listOf(plan(LocalDate(2026, 1, 1), end = CourseEnd.Until(LocalDate(2026, 1, 10)))),
        )
        assertNull(ended.nextIntakeDay(LocalDate(2026, 1, 11)))

        val endlessPause = item(
            listOf(plan(LocalDate(2026, 1, 1))),
            pauses = listOf(IntakePause(LocalDate(2026, 1, 5), null)),
        )
        assertNull(endlessPause.nextIntakeDay(LocalDate(2026, 1, 5)))
        assertEquals(LocalDate(2026, 1, 4), endlessPause.nextIntakeDay(LocalDate(2026, 1, 4)))

        val closedPause = item(
            listOf(plan(LocalDate(2026, 1, 1))),
            pauses = listOf(IntakePause(LocalDate(2026, 1, 5), LocalDate(2026, 1, 7))),
        )
        assertEquals(LocalDate(2026, 1, 8), closedPause.nextIntakeDay(LocalDate(2026, 1, 5)))
    }

    @Test
    fun nextIntakeDaySearchStopsAt800Days() {
        val first = plan(LocalDate(2026, 1, 1), end = CourseEnd.Until(LocalDate(2026, 1, 5)))
        val far = plan(LocalDate(2029, 1, 1))
        val item = item(listOf(first, far))
        assertNull(item.nextIntakeDay(LocalDate(2026, 1, 6)))
    }

    @Test
    fun pauseOpenAndClosed() {
        val start = LocalDate(2026, 1, 1)
        val base = item(listOf(plan(start)))
        val paused = base.pauseFrom(LocalDate(2026, 1, 5))
        assertEquals(DayPhase.Active(), paused.phaseOn(LocalDate(2026, 1, 4)))
        assertEquals(DayPhase.Paused(null), paused.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(DayPhase.Paused(null), paused.phaseOn(LocalDate(2026, 1, 20)))
        assertEquals(listOf(IntakePause(LocalDate(2026, 1, 5), null)), paused.pauses)
        assertEquals(paused, paused.pauseFrom(LocalDate(2026, 1, 5)))

        val resumed = paused.resumeOn(LocalDate(2026, 1, 8))
        assertEquals(listOf(IntakePause(LocalDate(2026, 1, 5), LocalDate(2026, 1, 7))), resumed.pauses)
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 7)), resumed.phaseOn(LocalDate(2026, 1, 7)))
        assertEquals(DayPhase.Active(), resumed.phaseOn(LocalDate(2026, 1, 8)))
        assertEquals(LocalDate(2026, 1, 8), resumed.nextIntakeDay(LocalDate(2026, 1, 5)))
        assertEquals(resumed, resumed.resumeOn(LocalDate(2026, 1, 10)))
    }

    @Test
    fun resumeOnDayOfPauseRemovesIt() {
        val base = item(listOf(plan(LocalDate(2026, 1, 1))))
        val paused = base.pauseFrom(LocalDate(2026, 1, 5))
        val sameDay = paused.resumeOn(LocalDate(2026, 1, 5))
        assertEquals(emptyList(), sameDay.pauses)
        assertEquals(DayPhase.Active(), sameDay.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(base, base.resumeOn(LocalDate(2026, 1, 5)))
    }

    @Test
    fun finishOnEndsTheItem() {
        val item = item(listOf(plan(LocalDate(2026, 1, 1))))
            .finishOn(LocalDate(2026, 1, 10))
        assertEquals(DayPhase.Active(), item.phaseOn(LocalDate(2026, 1, 9)))
        assertEquals(DayPhase.Finished(LocalDate(2026, 1, 9)), item.phaseOn(LocalDate(2026, 1, 10)))
        assertEquals(DayPhase.Finished(LocalDate(2026, 1, 9)), item.phaseOn(LocalDate(2026, 2, 1)))
        assertNull(item.nextIntakeDay(LocalDate(2026, 1, 10)))
        assertEquals(LocalDate(2026, 1, 1), item.nextIntakeDay(LocalDate(2026, 1, 1)))
        assertNull(item.courseDay(LocalDate(2026, 1, 10)))
    }
}
