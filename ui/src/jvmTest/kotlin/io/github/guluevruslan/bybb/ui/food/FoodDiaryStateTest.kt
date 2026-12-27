package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodDiaryStateTest {
    private val today = LocalDate(2026, 12, 24)

    @Test
    fun arrowsMoveBetweenDaysAndStopAtTheLimits() {
        val state = FoodState()
        assertEquals(today, state.currentDay(today))
        assertTrue(state.canPrevious(today))
        assertFalse(state.canNext(today))

        state.goNext(today)
        assertEquals(today, state.currentDay(today))
        assertTrue(state.followToday)

        state.goPrevious(today)
        val yesterday = LocalDate(2026, 12, 23)
        assertEquals(yesterday, state.currentDay(today))
        assertFalse(state.followToday)
        assertTrue(state.canPrevious(today))
        assertTrue(state.canNext(today))

        state.goNext(today)
        assertEquals(today, state.currentDay(today))
        assertTrue(state.followToday)
        assertNull(state.selectedDay)

        state.goPrevious(today)
        state.goPrevious(today)
        val twoDaysAgo = LocalDate(2026, 12, 22)
        assertEquals(twoDaysAgo, state.currentDay(today))
        state.goNext(today)
        assertEquals(yesterday, state.currentDay(today))
    }

    @Test
    fun theFirstDayIsTheYearTwoThousand() {
        val first = LocalDate(2000, 1, 1)
        val second = LocalDate(2000, 1, 2)
        val state = FoodState()
        state.goPrevious(second)
        assertEquals(first, state.currentDay(second))
        assertFalse(state.canPrevious(second))
        state.goPrevious(second)
        assertEquals(first, state.currentDay(second))
        assertFalse(state.followToday)

        val atFirst = FoodState(followToday = false, selectedDay = first)
        assertFalse(atFirst.canPrevious(second))
        atFirst.goPrevious(second)
        assertEquals(first, atFirst.currentDay(second))
    }

    @Test
    fun todayMovesAtMidnightWhileAPastDayStaysOpen() {
        val following = LocalDate(2026, 12, 25)
        val state = FoodState()
        assertEquals(today, state.currentDay(today))
        assertEquals(following, state.currentDay(following))

        state.goPrevious(today)
        val yesterday = LocalDate(2026, 12, 23)
        assertEquals(yesterday, state.currentDay(today))
        assertEquals(yesterday, state.currentDay(following))
        val later = LocalDate(2026, 12, 26)
        assertEquals(yesterday, state.currentDay(later))
    }

    @Test
    fun changingTheDayCollapsesOpenMeals() {
        val state = FoodState()
        state.toggleMealOpen("Завтрак")
        state.goPrevious(today)
        assertTrue(state.expandedMeals.isEmpty())

        state.toggleMealOpen("Обед")
        assertTrue(state.isMealOpen("Обед"))
        state.goNext(today)
        assertTrue(state.expandedMeals.isEmpty())
    }

    @Test
    fun mealOpensAndCollapses() {
        val state = FoodState()
        assertFalse(state.isMealOpen("Завтрак"))
        state.toggleMealOpen("Завтрак")
        assertTrue(state.isMealOpen("Завтрак"))
        assertTrue(state.isMealOpen(" завтрак "))
        state.toggleMealOpen("завтрак")
        assertFalse(state.isMealOpen("Завтрак"))
        state.toggleMealOpen("Обед")
        state.toggleMealOpen("Ужин")
        state.collapseMeals()
        assertTrue(state.expandedMeals.isEmpty())
    }

    @Test
    fun addMealSheetValidatesEmptyAndDuplicates() {
        val state = FoodState()
        state.openAddMealSheet()
        assertTrue(state.addMealSheetOpen)
        assertNull(state.validateAddMeal(listOf("Завтрак")))
        assertEquals(MealError.EMPTY, state.addMealError)

        state.changeAddMealDraft(" завтрак ")
        assertNull(state.addMealError)
        assertNull(state.validateAddMeal(listOf("Завтрак")))
        assertEquals(MealError.DUPLICATE, state.addMealError)

        state.changeAddMealDraft("a".repeat(60))
        assertEquals(40, state.addMealDraft.length)
        assertEquals("a".repeat(40), state.validateAddMeal(listOf("Завтрак")))
        state.addMealDone()
        assertFalse(state.addMealSheetOpen)
        assertEquals("", state.addMealDraft)
        assertNull(state.addMealError)
    }

    @Test
    fun backClosesSheetsAndTheAddTargetFirst() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAddMealSheet()
        state.changeAddMealDraft("Черновик")
        assertTrue(state.back())
        assertFalse(state.addMealSheetOpen)
        assertEquals("", state.addMealDraft)
        assertEquals(FoodScreen.DIARY, state.screen)

        state.openAdd(today, "Обед")
        assertEquals(FoodAddTarget(today, "Обед"), state.addTarget)
        assertTrue(state.back())
        assertNull(state.addTarget)
        assertEquals(FoodScreen.DIARY, state.screen)
        assertFalse(state.back())
    }

    @Test
    fun undoIdsCanBeShownAndCleared() {
        val state = FoodState()
        state.showUndo(listOf("a", "b"))
        assertEquals(listOf("a", "b"), state.undoIds)
        state.clearUndo()
        assertTrue(state.undoIds.isEmpty())
    }

    @Test
    fun saverKeepsTheDiaryState() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.goPrevious(today)
        state.toggleMealOpen("Завтрак")
        state.openAddMealSheet()
        state.changeAddMealDraft("Мой приём")
        state.validateAddMeal(listOf("Мой приём"))
        state.openAdd(LocalDate(2026, 12, 23), "Обед")
        state.showUndo(listOf("e1", "e2"))

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(FoodScreen.DIARY, restored.screen)
        assertFalse(restored.followToday)
        assertEquals(LocalDate(2026, 12, 23), restored.selectedDay)
        assertEquals(setOf("завтрак"), restored.expandedMeals)
        assertTrue(restored.addMealSheetOpen)
        assertEquals("Мой приём", restored.addMealDraft)
        assertEquals(MealError.DUPLICATE, restored.addMealError)
        assertEquals(FoodAddTarget(LocalDate(2026, 12, 23), "Обед"), restored.addTarget)
        assertEquals(listOf("e1", "e2"), restored.undoIds)
    }

    @Test
    fun saverIgnoresBrokenDates() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.goPrevious(today)
        state.openAdd(today, "Обед")
        val values = state.saveValues().toMutableMap()
        values["selectedDay"] = 12345
        values["addTarget"] = mapOf("day" to "not-a-date", "meal" to "Обед")
        val restored = FoodState.restore(values)
        assertNull(restored.selectedDay)
        assertNull(restored.addTarget)
    }

    @Test
    fun appStateSaverKeepsTheDiaryState() {
        val state = AppState()
        state.openFood()
        state.food = FoodState(screen = FoodScreen.DIARY)
        state.food.goPrevious(today)
        state.food.toggleMealOpen("Обед")
        state.food.openAddMealSheet()
        state.food.changeAddMealDraft("Поздний ужин")

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(FoodScreen.DIARY, restored.food.screen)
        assertFalse(restored.food.followToday)
        assertEquals(LocalDate(2026, 12, 23), restored.food.selectedDay)
        assertEquals(setOf("обед"), restored.food.expandedMeals)
        assertTrue(restored.food.addMealSheetOpen)
        assertEquals("Поздний ужин", restored.food.addMealDraft)
    }
}
