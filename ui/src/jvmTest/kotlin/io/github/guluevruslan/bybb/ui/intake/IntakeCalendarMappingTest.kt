package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeCalendarMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val month = YearMonth(2026, 12)

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        from: LocalDate = LocalDate(2026, 12, 1),
        times: List<LocalTime> = listOf(LocalTime(8, 0)),
        meal: MealRelation = MealRelation.ANY,
    ): IntakeItem = IntakeItem(
        id = id,
        name = name,
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(
                from = from,
                start = from,
                repeat = IntakeRepeat.EveryDay,
                end = CourseEnd.Never,
                times = times.map { IntakeTime(it, 1000, meal) },
            ),
        ),
    )

    private fun record(
        day: Int,
        time: LocalTime = LocalTime(8, 0),
        status: IntakeStatus = IntakeStatus.TAKEN,
        itemId: String = "i1",
        month: Int = 12,
    ): IntakeRecord = IntakeRecord(
        itemId = itemId,
        day = LocalDate(2026, month, day),
        time = time,
        status = status,
        amountMilli = 1000,
        takenAt = if (status == IntakeStatus.TAKEN) {
            LocalDateTime(LocalDate(2026, month, day), time)
        } else {
            null
        },
    )

    private fun view(
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        selected: LocalDate? = null,
        language: String = "ru",
        shownMonth: YearMonth = month,
    ): IntakeCalendarView = intakeCalendarView(
        items = items,
        records = records,
        month = shownMonth,
        today = today,
        selectedDay = selected,
        language = language,
    )

    @Test
    fun allTakenDayIsGreenAndCanOpen() {
        val result = view(
            items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = listOf(
                record(21, LocalTime(8, 0)),
                record(21, LocalTime(20, 0)),
            ),
            selected = LocalDate(2026, 12, 21),
        )
        val cell = result.cells[20]
        assertEquals(IntakeMonthTone.TAKEN, cell.tone)
        assertEquals("", cell.label)
        assertEquals("21 декабря, принято 2 из 2", cell.description)
        assertTrue(cell.enabled)
        assertTrue(cell.selected)
        assertFalse(cell.future)
        val day = assertNotNull(result.day)
        assertEquals(LocalDate(2026, 12, 21), day.day)
        assertEquals("21 декабря", day.title)
        assertEquals("Принято 2 из 2", day.summary)
        assertTrue(day.canOpen)
        assertEquals(
            listOf(
                IntakeCalendarRowView(
                    itemId = "i1",
                    time = "08:00",
                    name = "Железо",
                    subtitle = "1\u00A0таблетка",
                    mark = IntakeMark.TAKEN,
                    stateText = "Принято в 08:00",
                ),
                IntakeCalendarRowView(
                    itemId = "i1",
                    time = "20:00",
                    name = "Железо",
                    subtitle = "1\u00A0таблетка",
                    mark = IntakeMark.TAKEN,
                    stateText = "Принято в 20:00",
                ),
            ),
            day.rows,
        )
    }

    @Test
    fun pastDayShowsTakenSkippedAndUnmarkedRowsWithRelation() {
        val result = view(
            items = listOf(item(meal = MealRelation.BEFORE, times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = listOf(
                record(22, LocalTime(8, 0)),
                record(22, LocalTime(20, 0), IntakeStatus.SKIPPED),
            ),
            selected = LocalDate(2026, 12, 22),
        )
        val cell = result.cells[21]
        assertEquals(IntakeMonthTone.MISSED, cell.tone)
        assertEquals("1/2", cell.label)
        assertEquals("22 декабря, принято 1 из 2", cell.description)
        val day = assertNotNull(result.day)
        assertEquals("22 декабря", day.title)
        assertEquals("Принято 1 из 2, пропущено 1", day.summary)
        assertEquals(listOf("08:00", "20:00"), day.rows.map { it.time })
        assertEquals(
            listOf(IntakeMark.TAKEN, IntakeMark.SKIPPED),
            day.rows.map { it.mark },
        )
        assertEquals(
            listOf("Принято в 08:00", "Пропущено"),
            day.rows.map { it.stateText },
        )
        assertEquals(
            listOf("1\u00A0таблетка, до еды", "1\u00A0таблетка, до еды"),
            day.rows.map { it.subtitle },
        )

        val unmarked = view(
            items = listOf(item(meal = MealRelation.BEFORE, times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = emptyList(),
            selected = LocalDate(2026, 12, 22),
        )
        val unmarkedDay = assertNotNull(unmarked.day)
        assertEquals("Принято 0 из 2", unmarkedDay.summary)
        assertEquals(
            listOf("Не отмечено", "Не отмечено"),
            unmarkedDay.rows.map { it.stateText },
        )
        assertTrue(unmarkedDay.canOpen)
    }

    @Test
    fun nothingTakenDayShowsCross() {
        val result = view(
            items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = emptyList(),
            selected = LocalDate(2026, 12, 23),
        )
        val cell = result.cells[22]
        assertEquals(IntakeMonthTone.MISSED, cell.tone)
        assertEquals("×", cell.label)
        assertEquals("23 декабря, принято 0 из 2", cell.description)
        assertTrue(cell.enabled)
        assertEquals("Принято 0 из 2", result.day?.summary)
    }

    @Test
    fun todayIsOpenWhileWaitingAndShowsTodayTitle() {
        val result = view(
            items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = listOf(record(24, LocalTime(8, 0))),
            selected = today,
        )
        val cell = result.cells[23]
        assertEquals(IntakeMonthTone.NONE, cell.tone)
        assertEquals("", cell.label)
        assertEquals("24 декабря, принято 1 из 2", cell.description)
        assertTrue(cell.enabled)
        assertTrue(cell.isToday)
        assertTrue(cell.selected)
        val day = assertNotNull(result.day)
        assertEquals("Сегодня, 24 декабря", day.title)
        assertEquals("Принято 1 из 2", day.summary)
        assertEquals(
            listOf("Принято в 08:00", null),
            day.rows.map { it.stateText },
        )
        assertEquals(listOf(IntakeMark.TAKEN, IntakeMark.WAITING), day.rows.map { it.mark })
        assertTrue(day.canOpen)

        val english = view(
            items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = listOf(
                record(24, LocalTime(8, 0)),
                record(24, LocalTime(20, 0), IntakeStatus.SKIPPED),
            ),
            selected = today,
            language = "en",
        )
        assertEquals("Today, December 24", english.day?.title)
        assertEquals("Taken 1 of 2, 1 skipped", english.day?.summary)
        assertEquals(
            listOf("Taken at 08:00", "Skipped"),
            english.day?.rows?.map { it.stateText },
        )
    }

    @Test
    fun todayIsShownByDefaultWithoutSelection() {
        val result = view(
            items = listOf(item()),
            records = listOf(record(24)),
            selected = null,
        )
        val cell = result.cells[23]
        assertEquals(IntakeMonthTone.TAKEN, cell.tone)
        assertTrue(cell.enabled)
        assertTrue(cell.isToday)
        assertFalse(cell.selected)
        val day = assertNotNull(result.day)
        assertEquals(today, day.day)
        assertEquals("Сегодня, 24 декабря", day.title)
        assertEquals("Принято 1 из 1", day.summary)
        assertEquals(listOf("08:00"), day.rows.map { it.time })
        assertTrue(day.canOpen)
    }

    @Test
    fun otherMonthWithoutSelectionHasNoDayList() {
        val result = view(
            items = listOf(item(from = LocalDate(2026, 11, 1))),
            records = emptyList(),
            selected = null,
            shownMonth = YearMonth(2026, 11),
        )
        assertNull(result.day)
        assertTrue(result.cells.none { it.isToday })
        assertTrue(result.cells.none { it.selected })

        val selected = view(
            items = listOf(item(from = LocalDate(2026, 11, 1))),
            records = listOf(record(18, month = 11)),
            selected = LocalDate(2026, 11, 18),
            shownMonth = YearMonth(2026, 11),
        )
        assertEquals("18 ноября", selected.day?.title)
        assertEquals("Принято 1 из 1", selected.day?.summary)
    }

    @Test
    fun futureDayShowsPlannedSummaryAndNoState() {
        val result = view(
            items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            records = emptyList(),
            selected = LocalDate(2026, 12, 25),
        )
        val cell = result.cells[24]
        assertEquals(IntakeMonthTone.PLANNED, cell.tone)
        assertEquals("", cell.label)
        assertTrue(cell.future)
        assertTrue(cell.enabled)
        assertTrue(cell.selected)
        assertEquals("25 декабря, по плану 2 приёма", cell.description)
        val day = assertNotNull(result.day)
        assertEquals("25 декабря", day.title)
        assertEquals("По плану: 2 приёма", day.summary)
        assertNull(day.emptyText)
        assertFalse(day.canOpen)
        assertEquals(listOf("08:00", "20:00"), day.rows.map { it.time })
        assertEquals(listOf("Железо", "Железо"), day.rows.map { it.name })
        assertEquals(listOf("1\u00A0таблетка", "1\u00A0таблетка"), day.rows.map { it.subtitle })
        assertTrue(day.rows.all { it.mark == IntakeMark.WAITING })
        assertTrue(day.rows.all { it.stateText == null })
    }

    @Test
    fun futurePlannedTextUsesPluralFormsAndEnglish() {
        val one = view(listOf(item()), emptyList(), selected = LocalDate(2026, 12, 25), language = "en")
        assertEquals(IntakeMonthTone.PLANNED, one.cells[24].tone)
        assertEquals("December 25", one.day?.title)
        assertEquals("Planned: 1 intake", one.day?.summary)
        assertEquals("December 25, 1 intake planned", one.cells[24].description)
        assertFalse(one.day?.canOpen ?: true)
        val two = view(
            listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0)))),
            emptyList(),
            selected = LocalDate(2026, 12, 25),
        )
        assertEquals("По плану: 2 приёма", two.day?.summary)
        val five = view(
            listOf(item(times = (8..12).map { hour -> LocalTime(hour, 0) })),
            emptyList(),
            selected = LocalDate(2026, 12, 25),
        )
        assertEquals("По плану: 5 приёмов", five.day?.summary)
    }

    @Test
    fun futureBreakAndAfterEndHaveNoDotAndAreDisabled() {
        val paused = IntakeItem(
            id = "i1",
            name = "Железо",
            unit = DoseUnit.TABLET,
            plans = listOf(
                IntakePlan(
                    from = LocalDate(2026, 12, 1),
                    start = LocalDate(2026, 12, 1),
                    repeat = IntakeRepeat.EveryDay,
                    end = CourseEnd.Until(LocalDate(2026, 12, 26)),
                    times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
                ),
            ),
            pauses = listOf(
                io.github.guluevruslan.bybb.core.intake.IntakePause(
                    LocalDate(2026, 12, 25),
                    LocalDate(2026, 12, 25),
                ),
            ),
        )
        val result = view(listOf(paused), emptyList(), selected = LocalDate(2026, 12, 25))
        val pausedCell = result.cells[24]
        assertEquals(IntakeMonthTone.NONE, pausedCell.tone)
        assertFalse(pausedCell.enabled)
        assertEquals("25 декабря", pausedCell.description)
        assertNull(result.day)
        val afterEnd = result.cells[26]
        assertEquals(IntakeMonthTone.NONE, afterEnd.tone)
        assertFalse(afterEnd.enabled)
        assertEquals("27 декабря", afterEnd.description)
        val planned = result.cells[25]
        assertEquals(IntakeMonthTone.PLANNED, planned.tone)
        assertTrue(planned.enabled)
    }

    @Test
    fun pastDayWithoutLinesIsSelectableAndShowsEmptyText() {
        val result = view(
            items = listOf(item(from = LocalDate(2026, 12, 10))),
            records = emptyList(),
            selected = LocalDate(2026, 12, 9),
        )
        val cell = result.cells[8]
        assertEquals(IntakeMonthTone.NONE, cell.tone)
        assertEquals("", cell.label)
        assertEquals("9 декабря", cell.description)
        assertTrue(cell.enabled)
        assertFalse(cell.isToday)
        val day = assertNotNull(result.day)
        assertEquals(LocalDate(2026, 12, 9), day.day)
        assertEquals("9 декабря", day.title)
        assertNull(day.summary)
        assertTrue(day.canOpen)
        assertEquals("В этот день приёмов нет", day.emptyText)
        assertTrue(day.rows.isEmpty())
    }

    @Test
    fun todayWithoutLinesShowsTodayEmptyText() {
        val result = view(
            items = listOf(item(from = LocalDate(2026, 12, 25))),
            records = emptyList(),
            selected = null,
        )
        val day = assertNotNull(result.day)
        assertEquals(today, day.day)
        assertEquals("Сегодня, 24 декабря", day.title)
        assertNull(day.summary)
        assertTrue(day.canOpen)
        assertEquals("Сегодня приёмов нет", day.emptyText)

        val english = view(
            items = listOf(item(from = LocalDate(2026, 12, 25))),
            records = emptyList(),
            selected = null,
            language = "en",
        )
        assertEquals("No intakes today", english.day?.emptyText)
    }

    @Test
    fun severalItemsAreSummedOnOneDay() {
        val items = listOf(
            item(id = "i1", times = listOf(LocalTime(8, 0), LocalTime(20, 0))),
            item(id = "i2", name = "Витамин D", times = listOf(LocalTime(9, 0))),
        )
        val records = listOf(
            record(21, LocalTime(8, 0), itemId = "i1"),
            record(21, LocalTime(9, 0), itemId = "i2"),
            record(21, LocalTime(20, 0), IntakeStatus.SKIPPED, itemId = "i1"),
        )
        val result = view(items, records, selected = LocalDate(2026, 12, 21))
        val cell = result.cells[20]
        assertEquals(IntakeMonthTone.MISSED, cell.tone)
        assertEquals("2/3", cell.label)
        assertEquals("21 декабря, принято 2 из 3", cell.description)
        assertEquals("Принято 2 из 3, пропущено 1", result.day?.summary)
        assertEquals(
            listOf("i1", "i2", "i1"),
            result.day?.rows?.map { it.itemId },
        )
        assertEquals(listOf("08:00", "09:00", "20:00"), result.day?.rows?.map { it.time })
    }

    @Test
    fun skippedWithoutTakenShowsCrossWhenTodayFinished() {
        val result = view(
            items = listOf(item()),
            records = listOf(record(24, status = IntakeStatus.SKIPPED)),
            selected = today,
        )
        val cell = result.cells[23]
        assertEquals(IntakeMonthTone.MISSED, cell.tone)
        assertEquals("×", cell.label)
        assertEquals("Принято 0 из 1, пропущено 1", result.day?.summary)
    }

    @Test
    fun monthLimitsFollowEarliestItemAndTwelveMonthsAhead() {
        val items = listOf(
            item(id = "i1", from = LocalDate(2026, 11, 10)),
            item(id = "i2", from = LocalDate(2026, 10, 20)),
        )
        val december = view(items, emptyList())
        assertTrue(december.canPrevious)
        assertTrue(december.canNext)
        assertEquals("Декабрь 2026", december.title)

        val november = view(items, emptyList(), shownMonth = YearMonth(2026, 11))
        assertTrue(november.canPrevious)
        assertTrue(november.canNext)

        val october = view(items, emptyList(), shownMonth = YearMonth(2026, 10))
        assertFalse(october.canPrevious)
        assertTrue(october.canNext)

        val decemberNextYear = view(items, emptyList(), shownMonth = YearMonth(2027, 12))
        assertTrue(decemberNextYear.canPrevious)
        assertFalse(decemberNextYear.canNext)

        val laterItem = listOf(item(from = LocalDate(2026, 12, 1)))
        val current = view(laterItem, emptyList())
        assertFalse(current.canPrevious)
        assertTrue(current.canNext)
    }

    @Test
    fun noItemsHaveNoTonesNoLimitsAndNoDayList() {
        val result = view(
            items = emptyList(),
            records = emptyList(),
            selected = LocalDate(2026, 12, 21),
            shownMonth = YearMonth(2025, 1),
        )
        assertEquals(31, result.cells.size)
        assertTrue(result.cells.all { it.tone == IntakeMonthTone.NONE && !it.enabled })
        assertFalse(result.canPrevious)
        assertFalse(result.canNext)
        assertTrue(result.cells.all { it.description == formatLongDate(it.date, "ru") })
        assertNull(result.day)
        assertEquals("Январь 2025", result.title)
    }

    @Test
    fun todayKeepsItsMarkWhenAnotherDayOrTodayIsChosen() {
        val noSelection = view(
            items = listOf(item()),
            records = listOf(record(24)),
            selected = null,
        )
        assertTrue(noSelection.cells[23].isToday)
        assertFalse(noSelection.cells[23].selected)

        val otherSelected = view(
            items = listOf(item()),
            records = listOf(record(24)),
            selected = LocalDate(2026, 12, 22),
        )
        assertTrue(otherSelected.cells[23].isToday)
        assertFalse(otherSelected.cells[23].selected)
        assertTrue(otherSelected.cells[21].selected)

        val todaySelected = view(
            items = listOf(item()),
            records = listOf(record(24)),
            selected = today,
        )
        assertTrue(todaySelected.cells[23].isToday)
        assertTrue(todaySelected.cells[23].selected)
    }

    @Test
    fun selectedDayOutsideShownMonthHasNoDayList() {
        val result = view(
            items = listOf(item()),
            records = listOf(record(21)),
            selected = LocalDate(2026, 11, 21),
        )
        assertNull(result.day)
        assertTrue(result.cells.none { it.selected })
    }
}
