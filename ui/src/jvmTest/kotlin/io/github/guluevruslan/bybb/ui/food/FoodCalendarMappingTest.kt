package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodDaySum
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodCalendarMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val macros = Macros(150, 70, 230)
    private val macros2 = Macros(180, 80, 280)
    private val usual = SavedNorm("Обычная", 0x1F3FD6, macros)
    private val bulk = SavedNorm("Для набора", 0xFFC61A, macros2)
    private val noTraining: (LocalDate) -> Boolean = { false }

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

    private fun sum(day: LocalDate, kcal: Int, saved: SavedNorm): FoodDaySum =
        FoodDaySum(day = day, eaten = eaten(kcal), saved = SavedDay.WithNorm(saved))

    private fun norm(
        id: String,
        saved: SavedNorm,
        days: NormDays,
        taken: Long,
    ): Norm = Norm(
        id = id,
        name = saved.name,
        color = saved.color,
        macros = saved.macros,
        mealListId = "ml1",
        days = days,
        taken = taken,
    )

    @Test
    fun pastDaysKeepSavedNormEvenWhenRenamedOrDeleted() {
        val days = listOf(
            sum(LocalDate(2026, 12, 21), 2000, usual),
            sum(LocalDate(2026, 12, 22), 2400, bulk),
        )
        val renamed = norm(
            id = "n1",
            saved = usual.copy(name = "Новая"),
            days = NormDays.None,
            taken = 1L,
        )
        val data = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = days,
            todayChoice = null,
            norms = listOf(renamed),
            isTraining = noTraining,
        )
        val view = calendarView(
            data = data,
            today = today,
            selectedDay = LocalDate(2026, 12, 22),
            language = "ru",
        )
        val first = view.cells[20]
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), first.norm)
        assertEquals(
            "Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»",
            first.description,
        )
        val second = view.cells[21]
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), second.norm)
        assertEquals(
            "Вт, 22 декабря: 2\u00A0400\u00A0ккал, меньше на 160\u00A0ккал, норма «Для набора»",
            second.description,
        )
        assertEquals(
            listOf(
                CalendarNorm("Обычная", 0x1F3FD6),
                CalendarNorm("Для набора", 0xFFC61A),
            ),
            view.normLegend,
        )
        // Deleted norms do not remove the saved norm of a past day.
        val deleted = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = days,
            todayChoice = null,
            norms = emptyList(),
            isTraining = noTraining,
        )
        val deletedView = calendarView(
            data = deleted,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), deletedView.cells[20].norm)
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), deletedView.cells[21].norm)
    }

    @Test
    fun pastDayWithoutRecordsHasNoNorm() {
        val dayWithSnapshot = FoodDaySum(
            day = LocalDate(2026, 12, 21),
            eaten = Eaten.ZERO,
            saved = SavedDay.WithNorm(usual),
        )
        val data = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = listOf(dayWithSnapshot),
            todayChoice = null,
            norms = emptyList(),
            isTraining = noTraining,
        )
        val view = calendarView(
            data = data,
            today = today,
            selectedDay = LocalDate(2026, 12, 21),
            language = "ru",
        )
        val cell = view.cells[20]
        assertEquals(CalendarTone.EMPTY, cell.tone)
        assertNull(cell.norm)
        assertEquals("Пн, 21 декабря: нет записей", cell.description)
        assertTrue(view.normLegend.isEmpty())
        assertEquals("Пн, 21 декабря", view.card?.title)
        assertEquals("нет записей", view.card?.value)
        assertEquals("Без нормы", view.card?.subtitle)
    }

    @Test
    fun todayUsesItsChoiceAndFutureDaysIgnoreIt() {
        val usualNorm = norm("n1", usual, NormDays.EveryDay, 1L)
        val bulkNorm = norm("n2", bulk, NormDays.None, 2L)
        val sums = listOf(
            FoodDaySum(day = today, eaten = eaten(1000), saved = null),
        )
        val chosen = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = sums,
            todayChoice = DayChoice.Norm("n2"),
            norms = listOf(usualNorm, bulkNorm),
            isTraining = noTraining,
        )
        val chosenView = calendarView(
            data = chosen,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        val todayCell = chosenView.cells[23]
        assertTrue(todayCell.isToday)
        assertTrue(todayCell.selected)
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), todayCell.norm)
        assertEquals(
            "Сегодня: 1\u00A0000\u00A0ккал, день идёт, норма «Для набора»",
            todayCell.description,
        )
        assertEquals(2560, chosen.normKcalByDay[today])
        // A choice for today does not change future days.
        val tomorrow = chosenView.cells[24]
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), tomorrow.norm)
        assertEquals("", tomorrow.secondaryText)
        assertEquals(
            "Пт, 25 декабря: 2\u00A0150\u00A0ккал, норма «Обычная»",
            tomorrow.description,
        )
        assertEquals(2150, chosen.normKcalByDay[LocalDate(2026, 12, 25)])

        val without = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = sums,
            todayChoice = DayChoice.WithoutNorm,
            norms = listOf(usualNorm, bulkNorm),
            isTraining = noTraining,
        )
        val withoutView = calendarView(
            data = without,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertNull(withoutView.cells[23].norm)
        assertEquals(
            "Сегодня: 1\u00A0000\u00A0ккал, день идёт",
            withoutView.cells[23].description,
        )

        val scheduled = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = listOf(usualNorm, bulkNorm),
            isTraining = noTraining,
        )
        val scheduledView = calendarView(
            data = scheduled,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), scheduledView.cells[23].norm)
        assertEquals(
            "Сегодня: нет записей, норма «Обычная»",
            scheduledView.cells[23].description,
        )
        assertEquals("Сегодня", scheduledView.card?.title)
        assertEquals("нет записей", scheduledView.card?.value)
        assertEquals("Норма 2\u00A0150", scheduledView.card?.subtitle)
    }

    @Test
    fun todayKeepsItsMarkWhenAnotherDayOrTodayIsChosen() {
        val data = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = listOf(FoodDaySum(day = today, eaten = eaten(1000), saved = null)),
            todayChoice = null,
            norms = emptyList(),
            isTraining = noTraining,
        )
        val other = calendarView(
            data = data,
            today = today,
            selectedDay = LocalDate(2026, 12, 21),
            language = "ru",
        )
        assertTrue(other.cells[23].isToday)
        assertFalse(other.cells[23].selected)
        assertTrue(other.cells[20].selected)
        assertFalse(other.cells[20].isToday)
        assertEquals("Пн, 21 декабря", other.card?.title)
        assertEquals("нет записей", other.card?.value)

        val todaySelected = calendarView(
            data = data,
            today = today,
            selectedDay = today,
            language = "ru",
        )
        assertTrue(todaySelected.cells[23].isToday)
        assertTrue(todaySelected.cells[23].selected)
    }

    @Test
    fun futureDaysFollowWeekdaysAndWorkouts() {
        val weekdays = listOf(
            norm(
                id = "n1",
                saved = usual,
                days = NormDays.Weekdays(
                    setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                ),
                taken = 1L,
            ),
            norm(
                id = "n2",
                saved = bulk,
                days = NormDays.Weekdays(
                    setOf(
                        DayOfWeek.TUESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.SATURDAY,
                        DayOfWeek.SUNDAY,
                    ),
                ),
                taken = 2L,
            ),
        )
        val weekdaysData = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = weekdays,
            isTraining = noTraining,
        )
        val weekdaysView = calendarView(
            data = weekdaysData,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), weekdaysView.cells[24].norm)
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), weekdaysView.cells[25].norm)
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), weekdaysView.cells[26].norm)
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), weekdaysView.cells[27].norm)
        assertTrue(weekdaysView.cells.drop(24).all { it.secondaryText.isEmpty() })
        assertEquals(
            listOf(
                CalendarNorm("Для набора", 0xFFC61A),
                CalendarNorm("Обычная", 0x1F3FD6),
            ),
            weekdaysView.normLegend,
        )

        val nextMonth = calendarData(
            month = YearMonth(2027, 1),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = weekdays,
            isTraining = noTraining,
        )
        val nextView = calendarView(
            data = nextMonth,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(
            listOf(
                CalendarNorm("Обычная", 0x1F3FD6),
                CalendarNorm("Для набора", 0xFFC61A),
            ),
            nextView.normLegend,
        )

        val byTraining = listOf(
            norm(
                id = "n1",
                saved = usual,
                days = NormDays.ByTraining(training = true, rest = false),
                taken = 1L,
            ),
            norm(
                id = "n2",
                saved = bulk,
                days = NormDays.ByTraining(training = false, rest = true),
                taken = 2L,
            ),
        )
        val trainingDates = setOf(LocalDate(2026, 12, 26), LocalDate(2026, 12, 28))
        val trainingData = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = byTraining,
            isTraining = { it in trainingDates },
        )
        val trainingView = calendarView(
            data = trainingData,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), trainingView.cells[24].norm)
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), trainingView.cells[25].norm)
        assertEquals(CalendarNorm("Для набора", 0xFFC61A), trainingView.cells[26].norm)
        assertEquals(CalendarNorm("Обычная", 0x1F3FD6), trainingView.cells[27].norm)
    }

    @Test
    fun legendTellsNormsApartByColourAndName() {
        val usualBlue = norm(
            id = "n1",
            saved = usual,
            days = NormDays.Dates(setOf(LocalDate(2026, 12, 25), LocalDate(2026, 12, 28))),
            taken = 1L,
        )
        val usualYellow = norm(
            id = "n2",
            saved = SavedNorm("Обычная", 0xFFC61A, macros),
            days = NormDays.Dates(setOf(LocalDate(2026, 12, 26))),
            taken = 2L,
        )
        val bulkBlue = norm(
            id = "n3",
            saved = SavedNorm("Для набора", 0x1F3FD6, macros2),
            days = NormDays.Dates(setOf(LocalDate(2026, 12, 27))),
            taken = 3L,
        )
        val data = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = listOf(usualBlue, usualYellow, bulkBlue),
            isTraining = noTraining,
        )
        val view = calendarView(
            data = data,
            today = today,
            selectedDay = null,
            language = "ru",
        )
        assertEquals(
            listOf(
                CalendarNorm("Обычная", 0x1F3FD6),
                CalendarNorm("Обычная", 0xFFC61A),
                CalendarNorm("Для набора", 0x1F3FD6),
            ),
            view.normLegend,
        )

        val english = calendarData(
            month = YearMonth(2026, 12),
            today = today,
            sums = emptyList(),
            todayChoice = null,
            norms = listOf(norm("n1", SavedNorm("Bulk", 0x1F3FD6, macros), NormDays.EveryDay, 1L)),
            isTraining = noTraining,
        )
        val englishView = calendarView(
            data = english,
            today = today,
            selectedDay = null,
            language = "en",
        )
        assertEquals(
            "Fri, Dec 25: 2,150\u00A0kcal, norm \u201CBulk\u201D",
            englishView.cells[24].description,
        )
    }
}
