package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeItemMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val december = YearMonth(2026, 12)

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
        unit: DoseUnit = DoseUnit.TABLET,
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
        pauses = pauses,
    )

    @Test
    fun courseCardWithEndAndSeveralTimes() {
        val course = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 13),
                    end = CourseEnd.Length(30, PeriodUnit.DAY),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 2000),
                    ),
                ),
            ),
        )
        val card = intakeItemCardView(course, emptyList(), today, "ru")
        assertEquals("День приёма", card.heading)
        assertEquals("12 из 30", card.big)
        assertEquals(12f / 30f, card.progress)
        assertEquals(
            listOf(
                "1\u00A0таблетка в 08:00",
                "2\u00A0таблетки в 20:00, до 11 января",
            ),
            card.lines,
        )
        val english = intakeItemCardView(course, emptyList(), today, "en")
        assertEquals("Day of intake", english.heading)
        assertEquals("12 of 30", english.big)
        assertEquals(
            listOf(
                "1\u00A0tablet at 08:00",
                "2\u00A0tablets at 20:00, until January 11",
            ),
            english.lines,
        )
    }

    @Test
    fun cardShowsSameRelationOnceAndDifferentRelationsNextToTimes() {
        val same = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE),
                        IntakeTime(LocalTime(20, 0), 2000, MealRelation.BEFORE),
                    ),
                ),
            ),
        )
        assertEquals(
            listOf(
                "1\u00A0таблетка в 08:00",
                "2\u00A0таблетки в 20:00, до еды, каждый день",
            ),
            intakeItemCardView(same, emptyList(), today, "ru").lines,
        )
        assertEquals(
            listOf(
                "1\u00A0tablet at 08:00",
                "2\u00A0tablets at 20:00, before food, every day",
            ),
            intakeItemCardView(same, emptyList(), today, "en").lines,
        )

        val different = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE),
                        IntakeTime(LocalTime(20, 0), 2000, MealRelation.AFTER),
                    ),
                ),
            ),
        )
        assertEquals(
            listOf(
                "1\u00A0таблетка в 08:00 до еды",
                "2\u00A0таблетки в 20:00 после еды, каждый день",
            ),
            intakeItemCardView(different, emptyList(), today, "ru").lines,
        )
    }

    @Test
    fun endlessCardAndStateCards() {
        val endless = item(plans = listOf(plan(start = LocalDate(2026, 12, 1))))
        val card = intakeItemCardView(endless, emptyList(), today, "ru")
        assertEquals("Принимаете", card.heading)
        assertEquals("с 1 декабря", card.big)
        assertNull(card.progress)
        assertEquals(listOf("1\u00A0таблетка в 08:00, каждый день"), card.lines)
        val english = intakeItemCardView(endless, emptyList(), today, "en")
        assertEquals("Taking", english.heading)
        assertEquals("since December 1", english.big)

        val paused = item(pauses = listOf(IntakePause(LocalDate(2026, 12, 20), null)))
        val pausedCard = intakeItemCardView(paused, emptyList(), today, "ru")
        assertEquals("", pausedCard.heading)
        assertEquals(listOf("На паузе"), pausedCard.lines)

        val finished = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        )
        val finishedCard = intakeItemCardView(finished, emptyList(), today, "ru")
        assertEquals(listOf("1-14 декабря, принято 0 из 14"), finishedCard.lines)
    }

    @Test
    fun monthCellsFollowDayResult() {
        val item = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 18),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        )
        val records = listOf(
            IntakeRecord(
                itemId = "i1",
                day = LocalDate(2026, 12, 19),
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(LocalDate(2026, 12, 19), LocalTime(8, 5)),
            ),
            IntakeRecord(
                itemId = "i1",
                day = LocalDate(2026, 12, 19),
                time = LocalTime(20, 0),
                status = IntakeStatus.SKIPPED,
                amountMilli = 1000,
            ),
            IntakeRecord(
                itemId = "i1",
                day = LocalDate(2026, 12, 20),
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(LocalDate(2026, 12, 20), LocalTime(8, 5)),
            ),
            IntakeRecord(
                itemId = "i1",
                day = LocalDate(2026, 12, 20),
                time = LocalTime(20, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(LocalDate(2026, 12, 20), LocalTime(20, 5)),
            ),
        )
        val month = intakeMonthView(item, records, december, today, "ru")
        assertEquals("Декабрь 2026", month.title)
        assertEquals(1, month.leadingEmpty)
        assertEquals(31, month.cells.size)
        assertFalse(month.canPrevious)
        assertTrue(month.canNext)

        val beforeStart = month.cells.first { it.dayNumber == 17 }
        assertEquals(IntakeMonthTone.NONE, beforeStart.tone)
        assertEquals("17 декабря", beforeStart.description)
        assertFalse(beforeStart.enabled)

        val taken = month.cells.first { it.dayNumber == 20 }
        assertEquals(IntakeMonthTone.TAKEN, taken.tone)
        assertEquals("", taken.label)
        assertEquals("20 декабря, принято 2 из 2", taken.description)
        assertTrue(taken.enabled)

        val partial = month.cells.first { it.dayNumber == 19 }
        assertEquals(IntakeMonthTone.MISSED, partial.tone)
        assertEquals("1/2", partial.label)
        assertEquals("19 декабря, принято 1 из 2", partial.description)
        assertTrue(partial.enabled)

        val missed = month.cells.first { it.dayNumber == 21 }
        assertEquals(IntakeMonthTone.MISSED, missed.tone)
        assertEquals("×", missed.label)
        assertEquals("21 декабря, принято 0 из 2", missed.description)

        val openToday = month.cells.first { it.dayNumber == 24 }
        assertEquals(IntakeMonthTone.NONE, openToday.tone)
        assertTrue(openToday.isToday)
        assertFalse(openToday.selected)
        assertFalse(openToday.future)
        assertTrue(openToday.enabled)

        val future = month.cells.first { it.dayNumber == 25 }
        assertEquals(IntakeMonthTone.PLANNED, future.tone)
        assertTrue(future.future)
        assertTrue(future.enabled)
        assertEquals("25 декабря, по плану 2 приёма", future.description)
    }

    @Test
    fun monthBoundsAndEnglishCells() {
        val item = item(
            plans = listOf(
                plan(
                    from = LocalDate(2026, 11, 15),
                    start = LocalDate(2026, 11, 15),
                ),
            ),
        )
        val decemberView = intakeMonthView(item, emptyList(), december, today, "en")
        assertEquals("December 2026", decemberView.title)
        assertTrue(decemberView.canPrevious)
        assertTrue(decemberView.canNext)
        val lastMonth = intakeMonthView(item, emptyList(), YearMonth(2027, 12), today, "en")
        assertTrue(lastMonth.canPrevious)
        assertFalse(lastMonth.canNext)
        assertEquals(
            "December 24, taken 0 of 1",
            decemberView.cells.first { it.dayNumber == 24 }.description,
        )
        val novemberView = intakeMonthView(item, emptyList(), YearMonth(2026, 11), today, "en")
        assertFalse(novemberView.canPrevious)
        assertTrue(novemberView.canNext)
        assertEquals("November 2026", novemberView.title)
    }

    @Test
    fun breaks21With7WithStartInPastOnItemPage() {
        val breaks = item(
            plans = listOf(
                plan(
                    from = LocalDate(2026, 11, 26),
                    start = LocalDate(2026, 11, 26),
                    repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
                ),
            ),
        )
        val activeCard = intakeItemCardView(breaks, emptyList(), today, "ru")
        assertEquals("Принимаете", activeCard.heading)
        assertEquals("с 26 ноября", activeCard.big)
        assertEquals(listOf("1\u00A0таблетка в 08:00, 21 день через 7"), activeCard.lines)

        val breakDay = LocalDate(2026, 12, 18)
        val breakCard = intakeItemCardView(breaks, emptyList(), breakDay, "ru")
        assertEquals("", breakCard.heading)
        assertEquals(listOf("Снова с 24 декабря"), breakCard.lines)

        val resumeCard = intakeItemCardView(breaks, emptyList(), LocalDate(2026, 12, 24), "ru")
        assertEquals("Принимаете", resumeCard.heading)
    }

    @Test
    fun itemViewFlagsPausedAndFinished() {
        val pausedItem = item(pauses = listOf(IntakePause(LocalDate(2026, 12, 20), null)))
        val paused = intakeItemView(
            pausedItem,
            emptyList(),
            emptyList(),
            december,
            today,
            "ru",
        )
        assertTrue(paused.paused)
        assertFalse(paused.finished)
        assertEquals("Железо", paused.name)

        val finishedItem = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        )
        val finished = intakeItemView(
            finishedItem,
            emptyList(),
            emptyList(),
            december,
            today,
            "ru",
        )
        assertFalse(finished.paused)
        assertTrue(finished.finished)
    }
}
