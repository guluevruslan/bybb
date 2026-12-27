package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MealKindTest {
    @Test
    fun breakfastByRussianAndEnglishNames() {
        assertEquals(MealKind.BREAKFAST, mealKind("Завтрак"))
        assertEquals(MealKind.BREAKFAST, mealKind("Второй завтрак"))
        assertEquals(MealKind.BREAKFAST, mealKind("завтрак 2"))
        assertEquals(MealKind.BREAKFAST, mealKind("Breakfast"))
        assertEquals(MealKind.BREAKFAST, mealKind("Second breakfast"))
    }

    @Test
    fun lunchByRussianAndEnglishNames() {
        assertEquals(MealKind.LUNCH, mealKind("Обед"))
        assertEquals(MealKind.LUNCH, mealKind("Второй обед"))
        assertEquals(MealKind.LUNCH, mealKind("Lunch"))
    }

    @Test
    fun dinnerByRussianAndEnglishNames() {
        assertEquals(MealKind.DINNER, mealKind("Ужин"))
        assertEquals(MealKind.DINNER, mealKind("Dinner"))
    }

    @Test
    fun snackAndUnknownNames() {
        assertEquals(MealKind.SNACK, mealKind("Полдник"))
        assertEquals(MealKind.SNACK, mealKind("Перекус 2"))
        assertEquals(MealKind.SNACK, mealKind("Snack"))
        assertEquals(MealKind.SNACK, mealKind("Afternoon snack"))
        assertEquals(MealKind.SNACK, mealKind("Перед сном"))
        assertEquals(MealKind.SNACK, mealKind(""))
    }

    @Test
    fun defaultMealsAndPresets() {
        assertEquals(
            listOf("Завтрак", "Второй завтрак", "Обед", "Полдник", "Ужин", "Перекус"),
            mealChecklist("ru"),
        )
        assertEquals(
            listOf("Завтрак", "Обед", "Ужин", "Перекус"),
            defaultMeals("ru"),
        )
        assertEquals(listOf("Завтрак", "Обед", "Ужин"), defaultMeals("ru", 3))
        assertEquals(mealChecklist("ru"), defaultMeals("ru", 6))
        assertEquals(
            listOf("Breakfast", "Lunch", "Dinner", "Snack"),
            defaultMeals("en"),
        )
        assertEquals(listOf("Breakfast", "Lunch", "Dinner"), defaultMeals("en", 3))
        assertEquals(mealChecklist("en"), defaultMeals("en", 6))
        assertEquals(6, mealChecklist("en").distinct().size)
        assertFailsWith<IllegalArgumentException> { defaultMeals("ru", 5) }
    }

    @Test
    fun everyDefaultMealHasItsGuessAsKind() {
        for (language in listOf("ru", "en")) {
            for (name in mealChecklist(language)) {
                val kind = defaultMealKind(name)
                assertNotNull(kind, "no kind for $name")
                assertEquals(mealKind(name), kind, name)
            }
        }
        assertNull(defaultMealKind("Brunch"))
    }
}
