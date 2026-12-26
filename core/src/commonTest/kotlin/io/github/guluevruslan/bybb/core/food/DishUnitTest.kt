package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DishUnitTest {
    @Test
    fun partWeightIsTotalWeightDividedByServingsRoundedHalfUp() {
        // 3000 g in 8 parts = 375 g = 3750 tenths.
        assertEquals(3750, dishPartWeight(30000, 8))
        // 100.4 g in 8 parts = 12.55 g -> 12.6 g = 126 tenths (half up).
        assertEquals(126, dishPartWeight(1004, 8))
        // 100.3 g in 8 parts = 12.5375 g -> 12.5 g = 125 tenths.
        assertEquals(125, dishPartWeight(1003, 8))
        assertNull(dishPartWeight(30000, null))
        assertNull(dishPartWeight(30000, 0))
        assertNull(dishPartWeight(30000, 100))
        // One tenth of a gram in 99 parts rounds to zero, which is not offered.
        assertNull(dishPartWeight(1, 99))
    }

    @Test
    fun dishUnitsOfferPartWholeAndGramsOnlyWhenValid() {
        // Cooked weight and parts.
        assertEquals(
            listOf(FoodUnit(FoodUnitKind.PART, 3750), FoodUnit.GRAM),
            dishUnits(totalWeight = 30000, partsSum = 20000, servings = 8),
        )
        // Parts only: W is the sum of the raw parts.
        assertEquals(
            listOf(FoodUnit(FoodUnitKind.PART, 3750), FoodUnit.GRAM),
            dishUnits(totalWeight = null, partsSum = 30000, servings = 8),
        )
        // Cooked weight only: grams only, no whole dish.
        assertEquals(
            listOf(FoodUnit.GRAM),
            dishUnits(totalWeight = 30000, partsSum = 20000, servings = null),
        )
        // Neither: the whole dish weighs the sum of the parts.
        assertEquals(
            listOf(FoodUnit(FoodUnitKind.WHOLE, 30000), FoodUnit.GRAM),
            dishUnits(totalWeight = null, partsSum = 30000, servings = null),
        )
    }

    @Test
    fun unitsOutOfLimitsAreNotOffered() {
        // A part lighter than one tenth of a gram is not offered.
        assertEquals(
            listOf(FoodUnit.GRAM),
            dishUnits(totalWeight = 1, partsSum = 1, servings = 99),
        )
        // The largest amount is offered.
        assertEquals(
            listOf(FoodUnit(FoodUnitKind.PART, FoodLimits.MAX_AMOUNT), FoodUnit.GRAM),
            dishUnits(totalWeight = FoodLimits.MAX_AMOUNT, partsSum = 1, servings = 1),
        )
        // The sum of many parts can exceed the largest amount: no whole dish.
        assertEquals(
            listOf(FoodUnit.GRAM),
            dishUnits(totalWeight = null, partsSum = FoodLimits.MAX_AMOUNT + 1, servings = null),
        )
        // A wrong number of parts reads as not given.
        assertEquals(
            listOf(FoodUnit.GRAM),
            dishUnits(totalWeight = 30000, partsSum = 30000, servings = 0),
        )
        assertEquals(
            listOf(FoodUnit(FoodUnitKind.WHOLE, 30000), FoodUnit.GRAM),
            dishUnits(totalWeight = null, partsSum = 30000, servings = 100),
        )
    }

    @Test
    fun builtInBaseDoesNotAcceptPartOrWholeUnits() {
        assertFailsWith<IllegalArgumentException> {
            parseFoodLine("dish|Блюдо|Dish|100|10|5|10|part:100|", FoodGroup.MEAT)
        }
        assertFailsWith<IllegalArgumentException> {
            parseFoodLine("dish|Блюдо|Dish|100|10|5|10|whole:100|", FoodGroup.MEAT)
        }
        val product = parseFoodLine("egg|Яйцо|Egg|143|12.6|9.5|0.7|piece:55|", FoodGroup.EGGS_DAIRY)
        assertEquals(listOf(FoodUnitKind.PIECE, FoodUnitKind.GRAM), product.units.map { it.kind })
    }

    @Test
    fun exampleDishHas40KcalPer100gAnd151KcalPerPart() {
        val parts = listOf(
            // Beef 500 g, 650 kcal -> 130 kcal per 100 g.
            DishPart(Nutrients(1300, 208, 45, 0), 5000),
            // Potato 400 g, 308 kcal -> 77 kcal per 100 g.
            DishPart(Nutrients(770, 20, 1, 175), 4000),
            // Oil 28 g, 252 kcal -> 900 kcal per 100 g.
            DishPart(Nutrients(9000, 0, 1000, 0), 280),
        )
        val dish = dishNutrients(parts, totalWeight = 30000)
        // 1210 kcal in 3000 g = 40.3 kcal per 100 g (40 kcal rounded for display).
        assertEquals(403, dish.kcal)
        val partUnit = dishUnits(totalWeight = 30000, partsSum = 9280, servings = 8)
            .first { it.kind == FoodUnitKind.PART }
        assertEquals(3750, partUnit.amount) // 375 g
        // The whole pot has 1210 kcal and one part of 375 g has 151 kcal.
        val total = Eaten.sum(parts.map { eaten(it.nutrients, it.amount) })
        assertEquals(1210, total.kcalRounded())
        val perPart = (total.kcal + 5000L * 8) / (10_000L * 8)
        assertEquals(151, perPart)
        assertTrue(dish.complete)
    }
}
