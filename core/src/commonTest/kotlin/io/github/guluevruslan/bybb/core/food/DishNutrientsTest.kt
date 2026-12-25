package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DishNutrientsTest {
    @Test
    fun sumsPartsForTheTotalWeight() {
        // 200 g of 143 kcal/100 g + 100 g of 52 kcal/100 g = 338 kcal in 300 g -> 112.7 per 100 g.
        val dish = dishNutrients(
            listOf(
                DishPart(Nutrients(1430, 126, 95, 7), 2000),
                DishPart(Nutrients(520, 109, 2, 7), 1000),
            ),
        )
        assertEquals(1127, dish.kcal) // 112.7 rounded
        assertEquals(120, dish.protein) // 12.0 g/100 g: (252 + 109) / 3
        assertTrue(dish.complete)
    }

    @Test
    fun roundsHalfUpAndUsesCookedWeight() {
        // Two parts of 100 g: 100 kcal/100 g and 200 kcal/100 g, cooked weight 300 g -> 100 kcal/100 g.
        val parts = listOf(
            DishPart(Nutrients(1000, 100, 100, 100), 1000),
            DishPart(Nutrients(2000, 200, 200, 200), 1000),
        )
        val withWeight = dishNutrients(parts, totalWeight = 3000)
        assertEquals(1000, withWeight.kcal)
        assertEquals(100, withWeight.protein)
        val bySum = dishNutrients(parts)
        assertEquals(1500, bySum.kcal)
        assertEquals(150, bySum.protein)
        // 50 g of 10.0 kcal/100 g + 50 g of 11.1 kcal/100 g = 10.55 -> 10.6 half up.
        val half = dishNutrients(
            listOf(
                DishPart(Nutrients(100), 500),
                DishPart(Nutrients(111), 500),
            ),
        )
        assertEquals(106, half.kcal)
    }

    @Test
    fun incompletePartRemovesMacros() {
        val dish = dishNutrients(
            listOf(
                DishPart(Nutrients(1430, 126, 95, 7), 1000),
                DishPart(Nutrients(500), 1000),
            ),
        )
        assertFalse(dish.complete)
        assertEquals(965, dish.kcal)
        assertEquals(null, dish.protein)
    }

    @Test
    fun rejectsEmptyDishAndBadWeight() {
        assertFailsWith<IllegalArgumentException> { dishNutrients(emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            dishNutrients(listOf(DishPart(Nutrients(100), 100)), totalWeight = 0)
        }
        assertFailsWith<IllegalArgumentException> { DishPart(Nutrients(100), 0) }
    }

    @Test
    fun limitsValuesInsteadOfThrowingAndReportsWhenWeightFits() {
        val parts = listOf(DishPart(Nutrients(9000, 1000, 1000, 1000), 1000))
        assertFalse(dishWeightFits(parts, totalWeight = 500))
        val clamped = dishNutrients(parts, totalWeight = 500)
        assertEquals(Nutrients.MAX_KCAL, clamped.kcal)
        assertEquals(Nutrients.MAX_MACRO, clamped.protein)
        assertEquals(Nutrients.MAX_MACRO, clamped.fat)
        assertEquals(Nutrients.MAX_MACRO, clamped.carbs)

        assertTrue(dishWeightFits(parts, totalWeight = 1000))
        assertEquals(9000, dishNutrients(parts, totalWeight = 1000).kcal)
        assertTrue(dishWeightFits(parts))

        // An incomplete part is limited in calories too.
        val incomplete = listOf(DishPart(Nutrients(9000), 1000))
        assertFalse(dishWeightFits(incomplete, totalWeight = 500))
        val clampedIncomplete = dishNutrients(incomplete, totalWeight = 500)
        assertEquals(Nutrients.MAX_KCAL, clampedIncomplete.kcal)
        assertFalse(clampedIncomplete.complete)

        assertFalse(dishWeightFits(emptyList()))
        assertFalse(dishWeightFits(parts, totalWeight = 0))
        assertFalse(dishWeightFits(parts, totalWeight = 100_000))
    }
}
