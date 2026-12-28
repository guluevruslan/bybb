package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodStateTest {
    @Test
    fun checklistWithoutSavedListShowsAllMealsWithDefaultsMarked() {
        val items = checklistItems(emptyList(), "ru")
        assertEquals(
            listOf("Завтрак", "Второй завтрак", "Обед", "Полдник", "Ужин", "Перекус"),
            items.map { it.name },
        )
        assertEquals(
            listOf("Завтрак", "Обед", "Ужин", "Перекус"),
            items.filter { it.marked }.map { it.name },
        )

        val english = checklistItems(emptyList(), "en")
        assertEquals(
            listOf("Breakfast", "Lunch", "Dinner", "Snack"),
            english.filter { it.marked }.map { it.name },
        )
    }

    @Test
    fun checklistWithSavedListKeepsItsOrderAndOwnMeals() {
        val items = checklistItems(listOf("Обед", "Поздний ужин", "Завтрак"), "ru")
        assertEquals(
            listOf(
                "Обед",
                "Поздний ужин",
                "Завтрак",
                "Второй завтрак",
                "Полдник",
                "Ужин",
                "Перекус",
            ),
            items.map { it.name },
        )
        assertEquals(
            listOf("Обед", "Поздний ужин", "Завтрак"),
            items.filter { it.marked }.map { it.name },
        )
        // Duplicates in the saved list and blank entries are dropped.
        val cleaned = checklistItems(listOf(" Завтрак ", "", "завтрак", "Перекус"), "ru")
        assertEquals(6, cleaned.size)
        assertEquals(listOf("Завтрак", "Перекус", "Второй завтрак", "Обед", "Полдник", "Ужин"), cleaned.map { it.name })
        assertTrue(cleaned.take(2).all { it.marked })
        assertTrue(cleaned.drop(2).none { it.marked })
    }

    @Test
    fun mealsSummaryShowsSavedOrDefaultMeals() {
        assertEquals("Завтрак, Обед, Ужин, Перекус", mealsSummary(emptyList(), "ru"))
        assertEquals("Обед, Поздний ужин", mealsSummary(listOf(" Обед ", "Поздний ужин"), "ru"))
        assertEquals("Breakfast, Lunch, Dinner, Snack", mealsSummary(emptyList(), "en"))
    }

    @Test
    fun ownMealErrorChecksEmptinessLengthAndDuplicates() {
        val existing = listOf("Завтрак", "Поздний ужин")
        assertEquals(MealError.EMPTY, ownMealError("", existing))
        assertEquals(MealError.EMPTY, ownMealError("   ", existing))
        assertEquals(MealError.DUPLICATE, ownMealError(" завтрак ", existing))
        assertEquals(MealError.DUPLICATE, ownMealError("ПОЗДНИЙ УЖИН", existing))
        assertNull(ownMealError("a".repeat(40), existing))
        assertEquals(MealError.TOO_LONG, ownMealError("a".repeat(41), existing))
        assertNull(ownMealError("Второй обед", existing))
    }

    @Test
    fun checklistMarksMovesAndNeedsOneMarkedMeal() {
        val state = FoodState()
        state.openMeals(emptyList(), "ru", FoodScreen.FIRST)
        assertEquals(FoodScreen.MEALS, state.screen)
        assertTrue(state.canDone())
        assertEquals(listOf("Завтрак", "Обед", "Ужин", "Перекус"), state.markedMeals())

        for (name in state.markedMeals()) state.toggleMeal(name)
        assertFalse(state.canDone())
        assertTrue(state.markedMeals().isEmpty())

        state.toggleMeal("Обед")
        assertTrue(state.canDone())
        assertEquals(listOf("Обед"), state.markedMeals())

        state.moveMeal(2, 0)
        assertEquals("Обед", state.meals.first().name)
        state.moveMealById("Обед", 1)
        assertEquals("Обед", state.meals[1].name)
        state.moveMealById("Обед", 100)
        assertEquals("Обед", state.meals.last().name)
        state.moveMealById("Нет такого", -1)
        assertEquals("Обед", state.meals.last().name)
    }

    @Test
    fun ownMealSheetValidatesAndAddsAMarkedMeal() {
        val state = FoodState()
        state.openMeals(emptyList(), "ru", FoodScreen.FIRST)
        state.openMealSheet()
        assertTrue(state.mealSheetOpen)

        assertFalse(state.addOwnMeal())
        assertEquals(MealError.EMPTY, state.mealError)
        assertEquals(6, state.meals.size)

        state.changeMealDraft("обед")
        assertFalse(state.addOwnMeal())
        assertEquals(MealError.DUPLICATE, state.mealError)

        state.changeMealDraft("a".repeat(41))
        assertFalse(state.addOwnMeal())
        assertEquals(MealError.TOO_LONG, state.mealError)

        state.changeMealDraft("  Поздний ужин  ")
        assertTrue(state.addOwnMeal())
        assertFalse(state.mealSheetOpen)
        assertNull(state.mealError)
        assertEquals("", state.mealDraft)
        assertEquals(7, state.meals.size)
        assertEquals(MealChoice("Поздний ужин", true), state.meals.last())

        state.openMealSheet()
        state.changeMealDraft("Черновик")
        state.closeMealSheet()
        assertFalse(state.mealSheetOpen)
        assertEquals("", state.mealDraft)
        assertNull(state.mealError)
    }

    @Test
    fun backClosesSheetThenChecklistThenFirstEntry() {
        val state = FoodState()
        assertEquals(FoodScreen.FIRST, state.screen ?: FoodScreen.FIRST)
        assertTrue(state.openMealsAndReturn())
        state.openMealSheet()
        state.changeMealDraft("Текст")

        assertTrue(state.back())
        assertFalse(state.mealSheetOpen)
        assertEquals(FoodScreen.MEALS, state.screen)
        assertEquals("", state.mealDraft)

        assertTrue(state.back())
        assertEquals(FoodScreen.FIRST, state.screen)

        assertFalse(state.back())
    }

    @Test
    fun settingsOpenFromDiaryAndCloseBackOrAfterMeals() {
        val state = FoodState()
        state.showSettings()
        assertEquals(FoodScreen.SETTINGS, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.DIARY, state.screen)
        assertFalse(state.back())

        state.showSettings()
        state.openMeals(listOf("Обед", "Завтрак"), "ru", FoodScreen.SETTINGS)
        assertEquals(FoodScreen.MEALS, state.screen)
        assertEquals(listOf("Обед", "Завтрак"), state.meals.filter { it.marked }.map { it.name })
        assertTrue(state.back())
        assertEquals(FoodScreen.SETTINGS, state.screen)

        state.openMeals(listOf("Обед", "Завтрак"), "ru", FoodScreen.SETTINGS)
        state.mealsDone()
        assertEquals(FoodScreen.SETTINGS, state.screen)
        assertTrue(state.meals.isEmpty())
    }

    @Test
    fun writeGuardStopsASecondTap() {
        val state = FoodState()
        assertTrue(state.beginWrite())
        assertFalse(state.beginWrite())
        state.endWrite()
        assertTrue(state.beginWrite())
    }

    @Test
    fun saverKeepsUnsavedChecklistAndSheet() {
        val state = FoodState()
        state.openMeals(listOf("Завтрак", "Обед"), "ru", FoodScreen.SETTINGS)
        state.toggleMeal("Завтрак")
        state.moveMeal(0, 1)
        state.openMealSheet()
        state.changeMealDraft("Новый приём")
        state.addOwnMeal()
        state.openMealSheet()
        state.changeMealDraft("Ещё один")
        state.addOwnMeal()
        state.openMealSheet()
        state.changeMealDraft("Обед")
        state.addOwnMeal()
        assertEquals(MealError.DUPLICATE, state.mealError)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(FoodScreen.MEALS, restored.screen)
        assertEquals(FoodScreen.SETTINGS, restored.mealsOrigin)
        assertEquals(state.meals, restored.meals)
        assertTrue(restored.mealSheetOpen)
        assertEquals("Обед", restored.mealDraft)
        assertEquals(MealError.DUPLICATE, restored.mealError)
        assertFalse(restored.saving)
    }

    @Test
    fun daySheetDraftSurvivesRestoreAndBackClosesIt() {
        val day = LocalDate(2026, 12, 24)
        val state = FoodState()
        state.openDaySheet(day, DayChoice.Norm("n1"), null, "ml1")
        assertTrue(state.canGoBack())
        state.selectDaySheetChoice(DayChoice.Norm("n2"))
        state.selectDaySheetMeals("ml2", listOf("Завтрак", "Обед"))

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(
            DaySheetState(
                day = day,
                originalChoice = DayChoice.Norm("n1"),
                originalMeals = null,
                choice = DayChoice.Norm("n2"),
                meals = listOf("Завтрак", "Обед"),
                listId = "ml2",
                choiceTouched = true,
            ),
            restored.daySheet,
        )
        assertTrue(restored.canGoBack())
        assertTrue(restored.back())
        assertNull(restored.daySheet)
        assertFalse(restored.canGoBack())

        // A saved write moves the original choice so a retry does not repeat it.
        restored.openDaySheet(day, DayChoice.Norm("n1"), null, "ml1")
        restored.selectDaySheetChoice(DayChoice.Norm("n2"))
        restored.markDaySheetChoiceSaved()
        assertEquals(DayChoice.Norm("n2"), restored.daySheet?.originalChoice)
        restored.markDaySheetMealsSaved()
        assertNull(restored.daySheet?.originalMeals)
    }

    @Test
    fun daySheetChoiceTouchedIsSavedAndMissingKeyRestoresUntouched() {
        val day = LocalDate(2026, 12, 24)
        val state = FoodState()
        state.openDaySheet(day, null, null, "ml1")
        assertEquals(false, state.daySheet?.choiceTouched)
        state.selectDaySheetChoice(DayChoice.WithoutNorm)
        assertEquals(true, state.daySheet?.choiceTouched)

        val saved = state.saveValues()
        val daySheet = assertNotNull(saved["daySheet"] as? Map<*, *>)
        assertEquals(true, daySheet["choiceTouched"])
        val restored = FoodState.restore(state.saveValues())
        assertEquals(true, restored.daySheet?.choiceTouched)

        val old = HashMap(saved).also { map ->
            val sheet = HashMap(daySheet).also { it.remove("choiceTouched") }
            map["daySheet"] = sheet
        }
        assertEquals(false, FoodState.restore(old).daySheet?.choiceTouched)
    }

    @Test
    fun appStateSaverKeepsFoodStateInTheMiddle() {
        val state = AppState()
        state.openFood()
        state.food.openMeals(listOf("Завтрак"), "ru", FoodScreen.FIRST)
        state.food.toggleMeal("Обед")
        state.food.openMealSheet()
        state.food.changeMealDraft("Поздний ужин")

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(listOf("Home", "Home/Food"), restored.screenPaths)
        assertEquals(FoodScreen.MEALS, restored.food.screen)
        assertEquals(state.food.meals, restored.food.meals)
        assertTrue(restored.food.mealSheetOpen)
        assertEquals("Поздний ужин", restored.food.mealDraft)
    }

    @Test
    fun daySheetPastDayTapMarksTouchedAndSavedRowResetsIt() {
        val day = LocalDate(2026, 12, 23)
        val state = FoodState()
        state.openDaySheet(day, DayChoice.Norm("n1"), null, "ml1")
        state.selectDaySheetChoice(DayChoice.Norm("n1"))
        assertEquals(true, state.daySheet?.choiceTouched)
        assertEquals(DayChoice.Norm("n1"), state.daySheet?.choice)

        state.selectDaySheetChoice(DayChoice.WithoutNorm)
        assertEquals(DayChoice.WithoutNorm, state.daySheet?.choice)
        state.resetDaySheetChoice()
        assertEquals(DayChoice.Norm("n1"), state.daySheet?.choice)
        assertEquals(false, state.daySheet?.choiceTouched)
    }

    @Test
    fun statsAndCalendarSurviveRestoreAndOldListsStillLoad() {
        val today = LocalDate(2026, 12, 24)
        val state = FoodState()
        state.openStats(PeriodKind.MONTH, LocalDate(2026, 12, 1), fromCalendar = true)
        state.selectStatsDay(LocalDate(2026, 12, 21))
        state.changeCalendarMonth(YearMonth(2026, 11), today)
        state.selectCalendarDay(LocalDate(2026, 11, 9))

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(FoodScreen.TOTALS, restored.screen)
        assertEquals(
            StatsUi(
                kind = PeriodKind.MONTH,
                anchor = LocalDate(2026, 12, 1),
                selectedDay = LocalDate(2026, 12, 21),
                fromCalendar = true,
            ),
            restored.stats,
        )
        assertEquals(
            FoodCalendarUi(
                month = YearMonth(2026, 11),
                selectedDay = LocalDate(2026, 11, 9),
            ),
            restored.foodCalendar,
        )
        assertTrue(restored.diaryFromCalendar)
        assertFalse(restored.back())
        assertNotNull(restored.stats)
        assertEquals(FoodScreen.TOTALS, restored.screen)
        restored.leaveFood()
        assertNull(restored.stats)
        assertEquals(FoodScreen.DIARY, restored.screen)

        val oldValues = HashMap(saved as Map<*, *>).also { map ->
            map.remove("stats")
            map.remove("diaryBackToTotals")
            map.remove("diaryFromCalendar")
            map.remove("calendar")
        }
        val old = assertNotNull(FoodState.Saver.restore(oldValues))
        assertNull(old.stats)
        assertEquals(FoodCalendarUi(), old.foodCalendar)
        assertFalse(old.diaryBackToTotals)
    }

    @Test
    fun statsMonthSwitchKeepsTodayMonthWhenWeekCrossesBorder() {
        val today = LocalDate(2027, 1, 1)
        val state = FoodState()
        state.openStats(PeriodKind.WEEK, today, fromCalendar = false)
        state.selectStatsKind(PeriodKind.MONTH, today)
        assertEquals(LocalDate(2027, 1, 1), state.stats?.anchor)
    }

    private fun FoodState.openMealsAndReturn(): Boolean {
        openMeals(emptyList(), "ru", FoodScreen.FIRST)
        return screen == FoodScreen.MEALS
    }
}
