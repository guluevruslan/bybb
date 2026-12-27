package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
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
        unit = DoseUnit.TABLET,
        plans = plans,
        pauses = pauses,
        finishedOn = finishedOn,
    )

    private fun plusDays(day: LocalDate, days: Int): LocalDate = day.plus(DatePeriod(days = days))

    @Test
    fun breaksTenDaysOnFiveOff() {
        val start = LocalDate(2026, 12, 26)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY))))
        assertEquals(DayPhase.Active, item.phaseOn(start))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2027, 1, 4)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 10)), item.phaseOn(LocalDate(2027, 1, 5)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 10)), item.phaseOn(LocalDate(2027, 1, 9)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2027, 1, 10)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2027, 1, 19)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 25)), item.phaseOn(LocalDate(2027, 1, 20)))
        assertEquals(DayPhase.Break(LocalDate(2027, 1, 25)), item.phaseOn(LocalDate(2027, 1, 24)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2027, 1, 25)))
    }

    @Test
    fun breaksInMonthsFrom31January() {
        val start = LocalDate(2026, 1, 31)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(1, 1, PeriodUnit.MONTH))))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 2, 27)))
        assertEquals(DayPhase.Break(LocalDate(2026, 3, 31)), item.phaseOn(LocalDate(2026, 2, 28)))
        assertEquals(DayPhase.Break(LocalDate(2026, 3, 31)), item.phaseOn(LocalDate(2026, 3, 30)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 3, 31)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 4, 29)))
        assertEquals(DayPhase.Break(LocalDate(2026, 5, 31)), item.phaseOn(LocalDate(2026, 4, 30)))
        assertEquals(DayPhase.Break(LocalDate(2026, 5, 31)), item.phaseOn(LocalDate(2026, 5, 30)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 5, 31)))
    }

    @Test
    fun breaksInWeeks() {
        val start = LocalDate(2026, 1, 5)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.WEEK))))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 18)))
        assertEquals(DayPhase.Break(LocalDate(2026, 1, 26)), item.phaseOn(LocalDate(2026, 1, 19)))
        assertEquals(DayPhase.Break(LocalDate(2026, 1, 26)), item.phaseOn(LocalDate(2026, 1, 25)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 26)))
    }

    @Test
    fun everyThreeDays() {
        val start = LocalDate(2026, 1, 1)
        val item = item(listOf(plan(start, repeat = IntakeRepeat.EveryDays(3))))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 1)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 2)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 3)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 4)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 7)))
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
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 2)))
        assertEquals(DayPhase.Off, item.phaseOn(LocalDate(2026, 1, 3)))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 5)))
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
    }

    @Test
    fun untilIsInclusive() {
        val start = LocalDate(2026, 1, 1)
        val last = LocalDate(2026, 1, 10)
        val item = item(listOf(plan(start, end = CourseEnd.Until(last))))
        assertEquals(DayPhase.Active, item.phaseOn(last))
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
        assertEquals(DayPhase.Active, laterStart.phaseOn(LocalDate(2026, 1, 10)))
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
    fun nextIntakeDayFindsALongBreakAndALaterPlan() {
        val start = LocalDate(2024, 1, 1)
        val longBreak = item(
            listOf(plan(start, repeat = IntakeRepeat.Breaks(1, 365, PeriodUnit.MONTH))),
        )
        val resumes = PeriodUnit.MONTH.add(start, 366)
        assertEquals(resumes, longBreak.nextIntakeDay(LocalDate(2024, 2, 1)))
        assertEquals(resumes, longBreak.nextIntakeDay(resumes))
        assertEquals(DayPhase.Active, longBreak.phaseOn(resumes))

        val first = plan(LocalDate(2026, 1, 1), end = CourseEnd.Until(LocalDate(2026, 1, 5)))
        val far = plan(LocalDate(2029, 1, 1))
        val later = item(listOf(first, far))
        assertEquals(LocalDate(2029, 1, 1), later.nextIntakeDay(LocalDate(2026, 1, 6)))
    }

    @Test
    fun nextIntakeDayFindsNextCycleAfterLongBreakInsideCourse() {
        val start = LocalDate(2024, 1, 1)
        val item = item(
            listOf(
                plan(
                    start,
                    repeat = IntakeRepeat.Breaks(1, 365, PeriodUnit.MONTH),
                    end = CourseEnd.Length(800, PeriodUnit.MONTH),
                ),
            ),
        )
        assertEquals(PeriodUnit.MONTH.add(start, 366), item.nextIntakeDay(LocalDate(2024, 6, 1)))
    }

    @Test
    fun nextIntakeDayStopsAtEndPauseAndFinish() {
        val start = LocalDate(2026, 1, 1)
        val paused = item(
            listOf(plan(start, repeat = IntakeRepeat.Breaks(1, 30, PeriodUnit.DAY))),
            pauses = listOf(IntakePause(LocalDate(2026, 1, 2), LocalDate(2026, 2, 5))),
        )
        assertEquals(LocalDate(2026, 3, 4), paused.nextIntakeDay(LocalDate(2026, 1, 2)))

        val finished = item(
            listOf(plan(start, repeat = IntakeRepeat.Breaks(1, 30, PeriodUnit.DAY))),
            finishedOn = LocalDate(2026, 1, 10),
        )
        assertNull(finished.nextIntakeDay(LocalDate(2026, 1, 2)))
    }

    @Test
    fun computedDaysMatchDayByDaySearchOnRandomPlans() {
        val random = kotlin.random.Random(20261227)
        val base = LocalDate(2026, 1, 1)
        fun date(offset: Int) = base.plus(DatePeriod(days = offset))
        fun randomRepeat() = when (random.nextInt(4)) {
            0 -> IntakeRepeat.EveryDay
            1 -> {
                val days = DayOfWeek.entries.filter { random.nextBoolean() }.toSet()
                    .ifEmpty { setOf(DayOfWeek.MONDAY) }
                IntakeRepeat.Weekdays(days)
            }
            2 -> IntakeRepeat.EveryDays(random.nextInt(2, 31))
            else -> {
                val unit = if (random.nextBoolean()) PeriodUnit.DAY else PeriodUnit.WEEK
                val limit = if (unit == PeriodUnit.DAY) 20 else 10
                IntakeRepeat.Breaks(random.nextInt(1, limit + 1), random.nextInt(1, limit + 1), unit)
            }
        }
        fun randomPlan(): IntakePlan {
            val from = date(random.nextInt(0, 200))
            val start = from.plus(DatePeriod(days = random.nextInt(-90, 91)))
            val end = when (random.nextInt(3)) {
                0 -> CourseEnd.Never
                1 -> CourseEnd.Length(random.nextInt(1, 400), PeriodUnit.DAY)
                else -> CourseEnd.Until(start.plus(DatePeriod(days = random.nextInt(1, 400))))
            }
            return plan(from, start, randomRepeat(), end, listOf(morning))
        }
        fun reference(item: IntakeItem, from: LocalDate): LocalDate? {
            var day = from
            repeat(800) {
                if (item.phaseOn(day) is DayPhase.Active) return day
                day = day.plus(DatePeriod(days = 1))
            }
            return null
        }
        repeat(1000) {
            val plans = List(random.nextInt(1, 4)) { randomPlan() }
                .sortedBy { it.from }
                .fold(mutableListOf<IntakePlan>()) { list, next ->
                    val adjusted = if (list.isEmpty() || next.from > list.last().from) {
                        next
                    } else {
                        next.copy(from = list.last().from.plus(DatePeriod(days = 1)))
                    }
                    list.add(adjusted)
                    list
                }
            val pauses = List(random.nextInt(0, 3)) {
                val from = date(random.nextInt(0, 300))
                if (random.nextInt(3) == 0) {
                    IntakePause(from, null)
                } else {
                    IntakePause(from, from.plus(DatePeriod(days = random.nextInt(1, 120))))
                }
            }
            val finishedOn = if (random.nextInt(4) == 0) date(random.nextInt(0, 400)) else null
            val item = IntakeItem(
                id = "a",
                name = "A",
                unit = DoseUnit.TABLET,
                plans = plans,
                pauses = pauses,
                finishedOn = finishedOn,
            )
            repeat(5) {
                val from = date(random.nextInt(0, 200))
                assertEquals(
                    reference(item, from),
                    item.nextIntakeDay(from),
                    "next for $item from $from",
                )
            }
        }
        repeat(500) {
            val singlePlan = randomPlan()
            val singleItem = item(listOf(singlePlan))
            val first = maxOf(singlePlan.from, singlePlan.start)
            val last = singlePlan.end.lastDay(singlePlan.start)
            var expected: LocalDate? = null
            var day = first
            var steps = 0
            while (expected == null && steps < 2000 && (last == null || day <= last)) {
                if (singleItem.phaseOn(day) is DayPhase.Active) {
                    expected = day
                } else {
                    day = day.plus(DatePeriod(days = 1))
                }
                steps++
            }
            val dayBefore = singlePlan.from.minus(DatePeriod(days = 1))
            assertEquals(
                DayPhase.Before(expected ?: first),
                singleItem.phaseOn(dayBefore),
                "first for $singlePlan",
            )
        }
    }

    @Test
    fun pauseOpenAndClosed() {
        val start = LocalDate(2026, 1, 1)
        val base = item(listOf(plan(start)))
        val paused = base.pauseFrom(LocalDate(2026, 1, 5))
        assertEquals(DayPhase.Active, paused.phaseOn(LocalDate(2026, 1, 4)))
        assertEquals(DayPhase.Paused(null), paused.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(DayPhase.Paused(null), paused.phaseOn(LocalDate(2026, 1, 20)))
        assertEquals(listOf(IntakePause(LocalDate(2026, 1, 5), null)), paused.pauses)
        assertEquals(paused, paused.pauseFrom(LocalDate(2026, 1, 5)))

        val resumed = paused.resumeOn(LocalDate(2026, 1, 8))
        assertEquals(listOf(IntakePause(LocalDate(2026, 1, 5), LocalDate(2026, 1, 7))), resumed.pauses)
        assertEquals(DayPhase.Paused(LocalDate(2026, 1, 7)), resumed.phaseOn(LocalDate(2026, 1, 7)))
        assertEquals(DayPhase.Active, resumed.phaseOn(LocalDate(2026, 1, 8)))
        assertEquals(LocalDate(2026, 1, 8), resumed.nextIntakeDay(LocalDate(2026, 1, 5)))
        assertEquals(resumed, resumed.resumeOn(LocalDate(2026, 1, 10)))
    }

    @Test
    fun resumeOnDayOfPauseRemovesIt() {
        val base = item(listOf(plan(LocalDate(2026, 1, 1))))
        val paused = base.pauseFrom(LocalDate(2026, 1, 5))
        val sameDay = paused.resumeOn(LocalDate(2026, 1, 5))
        assertEquals(emptyList(), sameDay.pauses)
        assertEquals(DayPhase.Active, sameDay.phaseOn(LocalDate(2026, 1, 5)))
        assertEquals(base, base.resumeOn(LocalDate(2026, 1, 5)))
    }

    @Test
    fun finishOnEndsTheItem() {
        val item = item(listOf(plan(LocalDate(2026, 1, 1))))
            .finishOn(LocalDate(2026, 1, 10))
        assertEquals(DayPhase.Active, item.phaseOn(LocalDate(2026, 1, 9)))
        assertEquals(DayPhase.Finished(LocalDate(2026, 1, 9)), item.phaseOn(LocalDate(2026, 1, 10)))
        assertEquals(DayPhase.Finished(LocalDate(2026, 1, 9)), item.phaseOn(LocalDate(2026, 2, 1)))
        assertNull(item.nextIntakeDay(LocalDate(2026, 1, 10)))
        assertEquals(LocalDate(2026, 1, 1), item.nextIntakeDay(LocalDate(2026, 1, 1)))
        assertNull(item.courseDay(LocalDate(2026, 1, 10)))
    }
}
