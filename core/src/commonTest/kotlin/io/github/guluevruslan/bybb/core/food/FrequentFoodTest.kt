package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals

class FrequentFoodTest {
    private val today = LocalDate(2026, 12, 25)

    private fun day(ago: Int) = today.minus(DatePeriod(days = ago))

    @Test
    fun countsMostFrequentInMealKindAndKeepsLastAmount() {
        val history = listOf(
            UsedFood("oat", "Завтрак", day(1), 400),
            UsedFood("egg", "Завтрак", day(1), 1100),
            UsedFood("oat", "Второй завтрак", day(2), 500),
            UsedFood("egg", "Second breakfast", day(3), 1000),
            UsedFood("oat", "Завтрак", today, 450),
            UsedFood("egg", "Lunch", day(1), 2000),
        )
        val result = frequentFood(history, MealKind.BREAKFAST, today, 5)
        assertEquals(listOf(FrequentFood("oat", 450), FrequentFood("egg", 1100)), result)
    }

    @Test
    fun tiesGoToTheLatestDay() {
        val history = listOf(
            UsedFood("old", "breakfast", day(5), 100),
            UsedFood("recent", "breakfast", day(1), 200),
            UsedFood("newest", "breakfast", today, 300),
        )
        assertEquals(
            listOf(FrequentFood("newest", 300), FrequentFood("recent", 200), FrequentFood("old", 100)),
            frequentFood(history, MealKind.BREAKFAST, today, 3),
        )
    }

    @Test
    fun onlyLastSixtyDaysAndNotTheFuture() {
        val history = listOf(
            UsedFood("too-old", "breakfast", day(61), 100),
            UsedFood("edge", "breakfast", day(60), 100),
            UsedFood("future", "breakfast", LocalDate(2026, 12, 26), 100),
            UsedFood("today", "breakfast", today, 100),
        )
        assertEquals(
            listOf(FrequentFood("today", 100), FrequentFood("edge", 100)),
            frequentFood(history, MealKind.BREAKFAST, today, 10),
        )
    }

    @Test
    fun keepsTheUnitOfTheLatestEntry() {
        val history = listOf(
            UsedFood("egg", "breakfast", day(2), 1100, FoodUnitKind.PIECE),
            UsedFood("egg", "breakfast", day(1), 550, FoodUnitKind.PIECE),
            UsedFood("egg", "breakfast", today, 100, null),
        )
        assertEquals(
            listOf(FrequentFood("egg", 100, null)),
            frequentFood(history, MealKind.BREAKFAST, today, 5),
        )
        val pieces = history.take(2)
        assertEquals(
            listOf(FrequentFood("egg", 550, FoodUnitKind.PIECE)),
            frequentFood(pieces, MealKind.BREAKFAST, today, 5),
        )
    }

    @Test
    fun limitAndEmptyCases() {
        val history = listOf(
            UsedFood("a", "breakfast", day(1), 100),
            UsedFood("b", "breakfast", day(2), 100),
            UsedFood("c", "breakfast", day(2), 100),
            UsedFood("d", "breakfast", day(3), 100),
        )
        assertEquals(
            listOf("a", "b"),
            frequentFood(history, MealKind.BREAKFAST, today, 2).map { it.ref },
        )
        assertEquals(emptyList(), frequentFood(history, MealKind.BREAKFAST, today, 0))
        assertEquals(emptyList(), frequentFood(history, MealKind.DINNER, today, 10))
        assertEquals(emptyList(), frequentFood(emptyList(), MealKind.BREAKFAST, today, 10))
    }
}
