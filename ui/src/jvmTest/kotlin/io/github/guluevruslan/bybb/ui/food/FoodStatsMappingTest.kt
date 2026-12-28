package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.DayFood
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.PeriodTotals
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.period
import io.github.guluevruslan.bybb.core.food.periodTotals
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodDaySum
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodStatsMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val normMacros = Macros(150, 70, 230)
    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = normMacros,
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )
    private val saved = SavedNorm("Обычная", 0x1F3FD6, normMacros)

    private fun eaten(
        kcal: Int,
        protein: Int = 0,
        fat: Int = 0,
        carbs: Int = 0,
    ): Eaten = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    private fun sum(day: LocalDate, kcal: Int, p: Int, f: Int, c: Int): FoodDaySum =
        FoodDaySum(
            day = day,
            eaten = eaten(kcal, p, f, c),
            saved = SavedDay.WithNorm(saved),
        )

    private val sums = listOf(
        sum(LocalDate(2026, 12, 21), 2000, 120, 60, 200),
        sum(LocalDate(2026, 12, 22), 2150, 150, 70, 230),
        sum(LocalDate(2026, 12, 23), 2600, 180, 90, 300),
        FoodDaySum(day = today, eaten = eaten(1000, 50, 30, 70), saved = null),
    )

    private fun weekEntries(): List<DayFood> = totalsEntries(
        period = period(PeriodKind.WEEK, today),
        today = today,
        sums = sums,
        todayChoice = null,
        norms = listOf(norm),
        isTraining = { false },
    )

    private fun assertClose(expected: Float, actual: Float) {
        assertTrue(abs(expected - actual) < 0.002f, "Expected $expected, was $actual")
    }

    @Test
    fun weekTotalsComeFromCoreAverages() {
        val week = period(PeriodKind.WEEK, today)
        assertEquals(LocalDate(2026, 12, 21), week.start)
        assertEquals(LocalDate(2026, 12, 27), week.end)
        val entries = weekEntries()
        assertEquals(7, entries.size)
        assertEquals(saved, entries.first().norm)
        assertEquals(normMacros, entries[today.day - 21].norm?.macros)
        assertEquals(normMacros, entries.last().norm?.macros)

        val core = periodTotals(week, entries, today)
        assertEquals(2250.0, core.averageKcal)
        val view = statsView(
            period = week,
            days = entries,
            today = today,
            selectedDay = LocalDate(2026, 12, 21),
            language = "ru",
        )
        assertEquals(PeriodKind.WEEK, view.kind)
        assertEquals("21–27 декабря", view.title)
        assertEquals(numberText(core.averageKcal!!.toInt(), "ru"), view.averageNumber)
        assertEquals("По 3 дням с записями, без сегодняшнего", view.averageCaption)
        assertFalse(view.empty)
        assertFalse(view.canNext)
        assertTrue(view.hasNormLines)
        assertEquals(StatsCounts(within = 1, above = 1, below = 1), view.counts)
        assertEquals(7, view.bars.size)
        assertEquals(4, view.rows.size)

        val first = view.bars[0]
        assertEquals("Пн, 21 дек: 2\u00A0000\u00A0ккал, меньше на 150", first.description)
        assertEquals("Пн", first.label)
        assertClose(2000f / 3000f, first.blueFraction)
        assertEquals(0f, first.overFraction)
        assertNotNull(first.normFraction)
        assertClose(2150f / 3000f, first.normFraction!!)
        assertTrue(first.selected)

        assertEquals(
            "Вт, 22 дек: 2\u00A0150\u00A0ккал, в норме",
            view.bars[1].description,
        )
        assertEquals(
            "Вчера: 2\u00A0600\u00A0ккал, больше на 450",
            view.bars[2].description,
        )
        assertClose(2150f / 3000f, view.bars[2].blueFraction)
        assertClose(450f / 3000f, view.bars[2].overFraction)
        assertEquals(
            "Сегодня: 1\u00A0000\u00A0ккал, день идёт",
            view.bars[3].description,
        )
        assertEquals("Пт, 25 дек: не записано", view.bars[4].description)

        val selected = assertNotNull(view.selected)
        assertEquals("Пн, 21 дек", selected.title)
        assertEquals("2\u00A0000\u00A0ккал", selected.value)
        assertEquals("Норма 2\u00A0150, меньше на 150", selected.subtitle)
        assertTrue(selected.canOpen)

        assertEquals("150", view.macros[0].valueText)
        assertEquals(" из\u00A0150\u00A0г", view.macros[0].detailText)
        assertEquals("73", view.macros[1].valueText)
        assertEquals("243", view.macros[2].valueText)
        assertClose(1f, view.macros[0].fraction)

        assertEquals("Пн, 21 дек", view.rows[0].label)
        assertEquals("меньше на 150", view.rows[0].detail)
        assertEquals("2\u00A0000", view.rows[0].value)
        assertEquals("Сегодня", view.rows[3].label)
        assertEquals("день идёт", view.rows[3].detail)
    }

    @Test
    fun selectedFutureDayCannotOpenAndWeekBounds() {
        val week = period(PeriodKind.WEEK, today)
        val view = statsView(
            period = week,
            days = weekEntries(),
            today = today,
            selectedDay = LocalDate(2026, 12, 25),
            language = "ru",
        )
        val selected = assertNotNull(view.selected)
        assertEquals("Пт, 25 дек", selected.title)
        assertEquals("не записано", selected.value)
        assertEquals("Норма 2\u00A0150", selected.subtitle)
        assertFalse(selected.canOpen)
    }

    @Test
    fun todayNormUsesCurrentRulesButPastUsesSaved() {
        val changed = norm.copy(macros = Macros(100, 50, 100))
        val entries = totalsEntries(
            period = period(PeriodKind.WEEK, today),
            today = today,
            sums = sums,
            todayChoice = DayChoice.WithoutNorm,
            norms = listOf(changed),
            isTraining = { false },
        )
        val past = entries.first { it.day == LocalDate(2026, 12, 21) }
        assertEquals(normMacros, past.norm?.macros)
        val todayEntry = entries.first { it.day == today }
        assertNull(todayEntry.norm)
        val future = entries.first { it.day == LocalDate(2026, 12, 25) }
        assertEquals(changed.macros, future.norm?.macros)
        assertFalse(future.hasRecords)
    }

    @Test
    fun monthTotalsAreByWeeks() {
        val month = period(PeriodKind.MONTH, today)
        val entries = totalsEntries(
            period = month,
            today = today,
            sums = sums,
            todayChoice = null,
            norms = listOf(norm),
            isTraining = { false },
        )
        val view = statsView(
            period = month,
            days = entries,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals("Декабрь 2026", view.title)
        assertEquals(31, view.bars.size)
        assertEquals("1", view.bars[0].label)
        assertEquals("5", view.bars[4].label)
        assertEquals("10", view.bars[9].label)
        assertEquals("", view.bars[10].label)
        assertEquals("", view.bars[1].label)
        assertEquals(1, view.rows.size)
        assertEquals("21–27 декабря", view.rows[0].label)
        assertEquals("в среднем", view.rows[0].detail)
        assertEquals("2\u00A0250", view.rows[0].value)
        assertNull(view.selected)
        assertFalse(view.canNext)
    }

    @Test
    fun emptyPeriodAndNoNorms() {
        val week = period(PeriodKind.WEEK, today)
        val empty = statsView(
            period = week,
            days = emptyList(),
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertTrue(empty.empty)
        assertNull(empty.averageNumber)
        assertNull(empty.counts)
        assertFalse(empty.hasNormLines)
        assertEquals("Сегодня: день идёт", empty.bars[3].description)

        val plainSums = sums.map { it.copy(saved = null) }
            .map { if (it.day == today) it.copy(eaten = eaten(1000, 50, 30, 70)) else it }
        val entries = totalsEntries(
            period = week,
            today = today,
            sums = plainSums,
            todayChoice = DayChoice.WithoutNorm,
            norms = emptyList(),
            isTraining = { false },
        )
        val view = statsView(
            period = week,
            days = entries,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertNull(view.counts)
        assertFalse(view.hasNormLines)
        assertEquals(
            "Пн, 21 дек: 2\u00A0000\u00A0ккал, без нормы",
            view.bars[0].description,
        )
        assertNull(view.bars[0].normFraction)
        assertEquals(0f, view.bars[0].overFraction)
        assertEquals("\u00A0г", view.macros[0].detailText)
        assertTrue(view.macros[0].fraction > 0f)
    }

    @Test
    fun englishTexts() {
        val view = statsView(
            period = period(PeriodKind.WEEK, today),
            days = weekEntries(),
            today = today,
            selectedDay = LocalDate(2026, 12, 21),
            language = "en",
        )
        assertEquals("Dec 21–27", view.title)
        assertEquals("2,250", view.averageNumber)
        assertEquals("Over 3 days with records, today excluded", view.averageCaption)
        assertEquals("Mon, 21 Dec: 2,000\u00A0kcal, 150 under", view.bars[0].description)
        assertEquals("Today: 1,000\u00A0kcal, day in progress", view.bars[3].description)
        val selectedEn = assertNotNull(view.selected)
        assertEquals("Mon, 21 Dec", selectedEn.title)
        assertEquals("2,000\u00A0kcal", selectedEn.value)
        assertEquals("Norm 2,150, 150 under", selectedEn.subtitle)
    }

    @Test
    fun periodTitlesAcrossMonths() {
        val week = period(PeriodKind.WEEK, LocalDate(2026, 12, 31))
        assertEquals("28 декабря – 3 января", periodTitle(week, "ru"))
        assertEquals("Dec 28 – Jan 3", periodTitle(week, "en"))
        assertEquals("Декабрь 2026", periodTitle(period(PeriodKind.MONTH, today), "ru"))
        assertEquals("December 2026", periodTitle(period(PeriodKind.MONTH, today), "en"))
    }

    @Test
    fun calendarCellsAndCard() {
        val month = YearMonth(2026, 12)
        val changed = norm.copy(macros = Macros(100, 50, 100))
        val data = calendarData(
            month = month,
            today = today,
            sums = sums,
            todayChoice = null,
            norms = listOf(changed),
            isTraining = { false },
        )
        val view = calendarView(
            data = data,
            today = today,
            selectedDay = LocalDate(2026, 12, 21),
            language = "ru",
        )
        assertEquals("Декабрь 2026", view.monthTitle)
        assertEquals(1, view.leadingEmpty)
        assertEquals(31, view.cells.size)

        val below = view.cells[20]
        assertEquals(LocalDate(2026, 12, 21), below.date)
        assertEquals(CalendarTone.BELOW, below.tone)
        assertEquals("↓2\u00A0000", below.secondaryText)
        assertEquals(
            "Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»",
            below.description,
        )
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), below.norm)
        assertTrue(below.selected)

        val within = view.cells[21]
        assertEquals(CalendarTone.WITHIN, within.tone)
        assertEquals("2\u00A0150", within.secondaryText)
        assertEquals(
            "Вт, 22 декабря: 2\u00A0150\u00A0ккал, в норме, норма «Обычная»",
            within.description,
        )

        val above = view.cells[22]
        assertEquals(CalendarTone.ABOVE, above.tone)
        assertEquals("↑2\u00A0600", above.secondaryText)
        assertEquals(
            "Ср, 23 декабря: 2\u00A0600\u00A0ккал, больше на 450\u00A0ккал, норма «Обычная»",
            above.description,
        )

        val todayCell = view.cells[23]
        assertEquals(CalendarTone.NEUTRAL, todayCell.tone)
        assertEquals("1\u00A0000", todayCell.secondaryText)
        assertEquals(
            "Сегодня: 1\u00A0000\u00A0ккал, день идёт, норма «Обычная»",
            todayCell.description,
        )

        val empty = view.cells[6]
        assertEquals(CalendarTone.EMPTY, empty.tone)
        assertEquals("", empty.secondaryText)
        assertEquals("Пн, 7 декабря: нет записей", empty.description)
        assertNull(empty.norm)

        val planned = view.cells[24]
        assertEquals(CalendarTone.PLANNED, planned.tone)
        assertEquals("", planned.secondaryText)
        assertEquals(
            "Пт, 25 декабря: 1\u00A0250\u00A0ккал, норма «Обычная»",
            planned.description,
        )
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), planned.norm)

        val card = assertNotNull(view.card)
        assertEquals("Пн, 21 декабря", card.title)
        assertEquals("2\u00A0000\u00A0ккал", card.value)
        assertEquals("Норма 2\u00A0150, меньше на 150\u00A0ккал", card.subtitle)
        assertTrue(card.canOpen)
        assertTrue(todayCell.isToday)
        assertFalse(todayCell.selected)
        assertFalse(below.isToday)
    }

    @Test
    fun calendarTodayCardAndMonthWithoutRecords() {
        val month = YearMonth(2026, 12)
        val data = calendarData(
            month = month,
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = listOf(norm),
            isTraining = { false },
        )
        val current = calendarView(
            data = data,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        val todayCard = assertNotNull(current.card)
        assertEquals(LocalDate(2026, 12, 24), todayCard.day)
        assertEquals("Сегодня", todayCard.title)
        assertEquals("нет записей", todayCard.value)
        assertEquals("Норма 2\u00A0150", todayCard.subtitle)
        assertTrue(todayCard.canOpen)
        assertTrue(current.cells[23].isToday)
        assertTrue(current.cells[23].selected)

        val november = calendarData(
            month = YearMonth(2026, 11),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = listOf(norm),
            isTraining = { false },
        )
        val emptyMonth = calendarView(
            data = november,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals("Ноябрь 2026", emptyMonth.monthTitle)
        assertTrue(emptyMonth.cells.all { it.tone == CalendarTone.EMPTY })
        assertNull(emptyMonth.card)
        val selected = calendarView(
            data = november,
            today = today,
            selectedDay = LocalDate(2026, 11, 6),
            language = "ru",
        )
        val card = assertNotNull(selected.card)
        assertEquals("Пт, 6 ноября", card.title)
        assertEquals("нет записей", card.value)
        assertEquals("Без нормы", card.subtitle)
        assertTrue(card.canOpen)
    }

    @Test
    fun todayRowShowsDayInProgressWithoutRecords() {
        val week = period(PeriodKind.WEEK, today)
        val view = statsView(
            period = week,
            days = emptyList(),
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(1, view.rows.size)
        assertEquals("Сегодня", view.rows[0].label)
        assertEquals("день идёт", view.rows[0].detail)
        assertEquals("Сегодня: день идёт", view.bars[3].description)
    }

    @Test
    fun standaloneSubtitleStartsWithCapitalLetter() {
        val week = period(PeriodKind.WEEK, today)
        val todayRu = statsView(week, emptyList(), today, today, "ru")
        assertEquals("День идёт", assertNotNull(todayRu.selected).subtitle)
        val todayEn = statsView(week, emptyList(), today, today, "en")
        assertEquals("Day in progress", assertNotNull(todayEn.selected).subtitle)
        val past = LocalDate(2026, 12, 22)
        val pastRu = statsView(week, emptyList(), today, past, "ru")
        assertEquals("Без нормы", assertNotNull(pastRu.selected).subtitle)
        val pastEn = statsView(week, emptyList(), today, past, "en")
        assertEquals("No norm", assertNotNull(pastEn.selected).subtitle)
    }

    @Test
    fun calendarKindParsing() {
        assertEquals(CalendarKind.WORKOUTS, CalendarKind.fromStored(null))
        assertEquals(CalendarKind.WORKOUTS, CalendarKind.fromStored("unknown"))
        assertEquals(CalendarKind.NUTRITION, CalendarKind.fromStored("NUTRITION"))
        assertEquals(CalendarKind.WORKOUTS, CalendarKind.fromStored("WORKOUTS"))
    }

    @Test
    fun periodTotalsAreReusedForAverageCheck() {
        val week = period(PeriodKind.WEEK, today)
        val totals: PeriodTotals = periodTotals(week, weekEntries(), today)
        val view = statsView(week, weekEntries(), today, null, "ru")
        assertEquals(
            numberText(totals.averageKcal!!.toInt(), "ru"),
            assertNotNull(view.averageNumber),
        )
    }
}
