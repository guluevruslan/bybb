package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.phaseOn
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IntakeListMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(IntakeTime(LocalTime(8, 0), 1000)),
    ) = IntakePlan(from = from, start = start, repeat = repeat, end = end, times = times)

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        unit: DoseUnit = DoseUnit.CAPSULE,
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
        pauses = pauses,
        finishedOn = finishedOn,
    )

    @Test
    fun activeSubtitleTexts() {
        val one = item(plans = listOf(plan()))
        assertEquals(
            "1\u00A0капсула в 08:00, каждый день",
            intakeListActiveSubtitle(one, one.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00, every day",
            intakeListActiveSubtitle(one, one.phaseOn(today), today, "en"),
        )

        val twoTimes = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        )
        assertEquals(
            "2\u00A0раза в день, каждый день",
            intakeListActiveSubtitle(twoTimes, twoTimes.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "2\u00A0times a day, every day",
            intakeListActiveSubtitle(twoTimes, twoTimes.phaseOn(today), today, "en"),
        )

        val weekdays = item(
            plans = listOf(
                plan(
                    repeat = IntakeRepeat.Weekdays(
                        setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
                    ),
                ),
            ),
        )
        assertEquals(DayPhase.Active, weekdays.phaseOn(today))
        assertEquals(
            "1\u00A0капсула в 08:00, по вт, чт, сб",
            intakeListActiveSubtitle(weekdays, weekdays.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00, on Tue, Thu, Sat",
            intakeListActiveSubtitle(weekdays, weekdays.phaseOn(today), today, "en"),
        )

        val everyDays = item(
            plans = listOf(plan(repeat = IntakeRepeat.EveryDays(3))),
        )
        assertEquals(
            "1\u00A0капсула в 08:00, раз в 3 дня",
            intakeListActiveSubtitle(everyDays, everyDays.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00, every 3 days",
            intakeListActiveSubtitle(everyDays, everyDays.phaseOn(today), today, "en"),
        )

        val breaks = item(
            plans = listOf(plan(repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY))),
        )
        assertEquals(
            "1\u00A0капсула в 08:00, 10 дней через 5",
            intakeListActiveSubtitle(breaks, breaks.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00, 10 days on, 5 off",
            intakeListActiveSubtitle(breaks, breaks.phaseOn(today), today, "en"),
        )
    }

    @Test
    fun activeSubtitleShowsMealRelationOfTimes() {
        val one = item(
            plans = listOf(
                plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE))),
            ),
        )
        assertEquals(
            "1\u00A0капсула в 08:00, до еды, каждый день",
            intakeListActiveSubtitle(one, one.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00, before food, every day",
            intakeListActiveSubtitle(one, one.phaseOn(today), today, "en"),
        )

        val same = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000, MealRelation.AFTER),
                        IntakeTime(LocalTime(20, 0), 1000, MealRelation.AFTER),
                    ),
                ),
            ),
        )
        assertEquals(
            "2\u00A0раза в день, после еды, каждый день",
            intakeListActiveSubtitle(same, same.phaseOn(today), today, "ru"),
        )

        val different = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE),
                        IntakeTime(LocalTime(14, 0), 1000, MealRelation.AFTER),
                    ),
                ),
            ),
        )
        assertEquals(
            "2\u00A0раза в день, 08:00 до еды, 14:00 после еды, каждый день",
            intakeListActiveSubtitle(different, different.phaseOn(today), today, "ru"),
        )
    }

    @Test
    fun courseAndBeforeSubtitles() {
        val course = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 13),
                    end = CourseEnd.Length(30, PeriodUnit.DAY),
                ),
            ),
        )
        assertEquals(DayPhase.Active, course.phaseOn(today))
        assertEquals(
            "1\u00A0капсула в 08:00. День 12 из 30",
            intakeListActiveSubtitle(course, course.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "1\u00A0capsule at 08:00. Day 12 of 30",
            intakeListActiveSubtitle(course, course.phaseOn(today), today, "en"),
        )

        val before = item(
            plans = listOf(
                plan(from = LocalDate(2026, 12, 28), start = LocalDate(2026, 12, 28)),
            ),
        )
        assertEquals(DayPhase.Before(LocalDate(2026, 12, 28)), before.phaseOn(today))
        assertEquals(
            "С 28 декабря",
            intakeListActiveSubtitle(before, before.phaseOn(today), today, "ru"),
        )
        assertEquals(
            "From December 28",
            intakeListActiveSubtitle(before, before.phaseOn(today), today, "en"),
        )
    }

    @Test
    fun breakAndPausedTexts() {
        val onBreak = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 10),
                    repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
                ),
            ),
        )
        val phase = onBreak.phaseOn(today)
        assertTrue(phase is DayPhase.Break)
        assertEquals(
            "Снова с 25 декабря",
            intakeStateLine(onBreak, phase, emptyList(), today, "ru"),
        )
        assertEquals(
            "Again from December 25",
            intakeStateLine(onBreak, phase, emptyList(), today, "en"),
        )

        val noResume = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
                    end = CourseEnd.Until(LocalDate(2026, 12, 14)),
                ),
            ),
        )
        val breakDay = LocalDate(2026, 12, 12)
        val breakPhase = noResume.phaseOn(breakDay)
        assertTrue(breakPhase is DayPhase.Break)
        assertEquals(
            "До конца приёма",
            intakeStateLine(noResume, breakPhase, emptyList(), breakDay, "ru"),
        )
        assertEquals(
            "Until the last day",
            intakeStateLine(noResume, breakPhase, emptyList(), breakDay, "en"),
        )

        val paused = item(
            pauses = listOf(IntakePause(LocalDate(2026, 12, 20), null)),
        )
        assertEquals(
            "На паузе",
            intakeStateLine(paused, paused.phaseOn(today), emptyList(), today, "ru"),
        )
        assertEquals(
            "Paused",
            intakeStateLine(paused, paused.phaseOn(today), emptyList(), today, "en"),
        )
    }

    @Test
    fun finishedCountsAndDates() {
        val finished = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        )
        val phase = finished.phaseOn(today)
        assertTrue(phase is DayPhase.Finished)
        val records = mutableListOf<IntakeRecord>()
        for (dayNumber in 1..13) {
            for (time in listOf(LocalTime(8, 0), LocalTime(20, 0))) {
                records += IntakeRecord(
                    itemId = "i1",
                    day = LocalDate(2026, 12, dayNumber),
                    time = time,
                    status = IntakeStatus.TAKEN,
                    amountMilli = 1000,
                    takenAt = LocalDateTime(LocalDate(2026, 12, dayNumber), time),
                )
            }
        }
        assertEquals(
            "1-14 декабря, принято 26 из 28",
            intakeFinishedLine(finished, phase, records, today, "ru"),
        )
        assertEquals(
            "December 1-14, taken 26 of 28",
            intakeFinishedLine(finished, phase, records, today, "en"),
        )
    }

    @Test
    fun finishedLastDayNamesTodayWhenSomethingWasMarkedToday() {
        val finished = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
            finishedOn = today,
        )
        val phase = finished.phaseOn(today)
        assertTrue(phase is DayPhase.Finished)
        val records = mutableListOf<IntakeRecord>()
        for (dayNumber in 1..23) {
            for (time in listOf(LocalTime(8, 0), LocalTime(20, 0))) {
                records += IntakeRecord(
                    itemId = "i1",
                    day = LocalDate(2026, 12, dayNumber),
                    time = time,
                    status = IntakeStatus.TAKEN,
                    amountMilli = 1000,
                    takenAt = LocalDateTime(LocalDate(2026, 12, dayNumber), time),
                )
            }
        }
        records += IntakeRecord(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        assertEquals(
            "1-24 декабря, принято 47 из 47",
            intakeFinishedLine(finished, phase, records, today, "ru"),
        )
        assertEquals(
            "December 1-24, taken 47 of 47",
            intakeFinishedLine(finished, phase, records, today, "en"),
        )
    }

    @Test
    fun finishedItemRangeIncludesTheFinishDayWhenNotAfterToday() {
        val start = LocalDate(2026, 12, 1)

        val finishedToday = item(
            plans = listOf(plan(start = start)),
            finishedOn = today,
        )
        assertEquals(
            start to today,
            finishedItemRange(finishedToday, finishedToday.phaseOn(today) as DayPhase.Finished, today),
        )

        val finishedYesterday = item(
            plans = listOf(plan(start = start)),
            finishedOn = LocalDate(2026, 12, 23),
        )
        assertEquals(
            start to LocalDate(2026, 12, 23),
            finishedItemRange(
                finishedYesterday,
                finishedYesterday.phaseOn(today) as DayPhase.Finished,
                today,
            ),
        )

        val finishedTomorrow = item(
            plans = listOf(plan(start = start, end = CourseEnd.Length(20, PeriodUnit.DAY))),
            finishedOn = LocalDate(2026, 12, 25),
        )
        assertEquals(
            start to LocalDate(2026, 12, 20),
            finishedItemRange(
                finishedTomorrow,
                finishedTomorrow.phaseOn(today) as DayPhase.Finished,
                today,
            ),
        )

        val endedByItself = item(
            plans = listOf(
                plan(
                    start = start,
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        )
        assertEquals(
            start to LocalDate(2026, 12, 14),
            finishedItemRange(
                endedByItself,
                endedByItself.phaseOn(today) as DayPhase.Finished,
                today,
            ),
        )

        val finishedBeforeStart = item(
            plans = listOf(plan(start = LocalDate(2026, 12, 10))),
            finishedOn = LocalDate(2026, 12, 5),
        )
        val startLater = LocalDate(2026, 12, 10)
        assertEquals(
            startLater to startLater,
            finishedItemRange(
                finishedBeforeStart,
                finishedBeforeStart.phaseOn(today) as DayPhase.Finished,
                today,
            ),
        )
    }

    @Test
    fun listSectionsAppearOnlyWhenNotEmpty() {
        val active = item(id = "a", name = "Омега-3")
        val onBreak = item(
            id = "b",
            name = "Магний",
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 10),
                    repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
                ),
            ),
        )
        val finished = item(
            id = "c",
            name = "Цинк",
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        )
        val view = intakeListView(
            items = listOf(active, onBreak, finished),
            finishedRecords = emptyList(),
            today = today,
            language = "ru",
        )
        assertFalse(view.isEmpty)
        assertEquals("Мой список", view.title)
        assertEquals(listOf("Сейчас", "Перерыв", "Закончились"), view.sections.map { it.title })
        assertEquals(listOf("a"), view.sections[0].rows.map { it.itemId })
        assertEquals(listOf("b"), view.sections[1].rows.map { it.itemId })
        assertEquals(listOf("c"), view.sections[2].rows.map { it.itemId })

        val onlyActive = intakeListView(listOf(active), emptyList(), today, "en")
        assertEquals("My list", onlyActive.title)
        assertEquals(listOf("Now"), onlyActive.sections.map { it.title })
        val onlyBreak = intakeListView(listOf(onBreak), emptyList(), today, "en")
        assertEquals(listOf("On a break"), onlyBreak.sections.map { it.title })
        val onlyFinished = intakeListView(listOf(finished), emptyList(), today, "en")
        assertEquals(listOf("Finished"), onlyFinished.sections.map { it.title })
        val empty = intakeListView(emptyList(), emptyList(), today, "ru")
        assertTrue(empty.isEmpty)
        assertTrue(empty.sections.isEmpty())
    }
}
