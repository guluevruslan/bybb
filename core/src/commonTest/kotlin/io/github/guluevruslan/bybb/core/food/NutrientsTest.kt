package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NutrientsTest {
    @Test
    fun nutrientsRequireAllMacrosOrNone() {
        val complete = Nutrients(1430, 126, 95, 7)
        assertTrue(complete.complete)
        val incomplete = Nutrients(100)
        assertFalse(incomplete.complete)
        assertEquals(null, incomplete.protein)
        assertFailsWith<IllegalArgumentException> { Nutrients(100, 10) }
        assertFailsWith<IllegalArgumentException> { Nutrients(100, 10, 10, null) }
        assertFailsWith<IllegalArgumentException> { Nutrients(-1) }
        assertFailsWith<IllegalArgumentException> { Nutrients(9001) }
        assertFailsWith<IllegalArgumentException> { Nutrients(100, 1001, 0, 0) }
        assertFailsWith<IllegalArgumentException> { Nutrients(100, 0, -1, 0) }
    }

    @Test
    fun eatenIsExact() {
        // 100 g of 12.6 g/100 g protein: 1260 tenths.
        val egg = Nutrients(1430, 126, 95, 7)
        val one = eaten(egg, 1000)
        assertEquals(1_430_000L, one.kcal) // 1430 tenths * 1000 tenths
        assertEquals(126 * 1000L, one.protein)
        assertEquals(95 * 1000L, one.fat)
        assertEquals(7 * 1000L, one.carbs)
        assertEquals(0, one.incomplete)
        // 143.0 kcal for 100 g.
        assertEquals(143, one.kcalRounded())
        assertEquals(126, one.proteinTenths())
        assertEquals(13, one.proteinGrams())
    }

    @Test
    fun hundredSmallPortionsDoNotDrift() {
        val egg = Nutrients(1430, 126, 95, 7)
        var total = Eaten.ZERO
        repeat(100) { total += eaten(egg, 1) } // 100 * 0.1 g = 10 g
        val once = eaten(egg, 100)
        assertEquals(once, total)
        assertEquals(12_600L, total.protein) // 1.26 g in 1/10000 g
        assertEquals(13, total.proteinTenths())
        assertEquals(1, total.proteinGrams())
        assertEquals(14, total.kcalRounded()) // 1430 * 100 = 143000 -> 14.3 kcal
        assertEquals(143_000L, once.kcal)
    }

    @Test
    fun sumOfListEqualsRepeatedPlus() {
        val egg = Nutrients(1430, 126, 95, 7)
        val items = listOf(eaten(egg, 550), eaten(egg, 175), eaten(Nutrients(500), 250))
        val summed = Eaten.sum(items)
        assertEquals(items[0] + items[1] + items[2], summed)
        assertEquals(items[0].kcal + items[1].kcal + items[2].kcal, summed.kcal)
        assertEquals(1, summed.incomplete)
        assertEquals(0L, items[2].protein)
        assertEquals(Eaten.ZERO, Eaten.sum(emptyList()))
    }

    @Test
    fun incompleteProductsCountWithoutMacros() {
        val product = Nutrients(2000)
        val e = eaten(product, 1500) // 150 g
        assertEquals(3_000_000L, e.kcal) // 300.0 kcal
        assertEquals(0L, e.protein)
        assertEquals(1, e.incomplete)
        assertEquals(300, e.kcalRounded())
        assertEquals(0, e.proteinGrams())
    }

    @Test
    fun roundingIsHalfUp() {
        val exact = Eaten(15_000, 15_000, 15_000, 15_000, 0)
        assertEquals(2, exact.kcalRounded())
        assertEquals(15, exact.proteinTenths())
        assertEquals(2, exact.proteinGrams())
        assertEquals(15, exact.fatTenths())
        assertEquals(2, exact.fatGrams())
        assertEquals(15, exact.carbsTenths())
        assertEquals(2, exact.carbsGrams())

        val below = Eaten(14_999, 14_999, 14_999, 14_999, 0)
        assertEquals(1, below.kcalRounded())
        assertEquals(15, below.proteinTenths()) // 14.999 tenths -> 15
        assertEquals(1, below.proteinGrams())
    }

    @Test
    fun amountRangeIsChecked() {
        val product = Nutrients(1000, 100, 100, 100)
        assertFailsWith<IllegalArgumentException> { eaten(product, 0) }
        assertFailsWith<IllegalArgumentException> { eaten(product, 100000) }
        assertEquals(1000L * 99999, eaten(product, 99999).kcal)
    }

    @Test
    fun foodTotalsAllowLargeMealsAndConvertExactly() {
        val lunch = FoodTotals(12000, 500, 400, 1500)
        assertTrue(lunch.complete)
        val eatenLunch = lunch.toEaten()
        assertEquals(12_000_000L, eatenLunch.kcal)
        assertEquals(1_500_000L, eatenLunch.carbs)
        assertEquals(1200, eatenLunch.kcalRounded())
        assertEquals(150, eatenLunch.carbsGrams())
        assertEquals(0, eatenLunch.incomplete)

        val onlyKcal = FoodTotals(99_999)
        assertFalse(onlyKcal.complete)
        assertEquals(1, onlyKcal.toEaten().incomplete)
        assertEquals(10_000, onlyKcal.toEaten().kcalRounded())

        assertFailsWith<IllegalArgumentException> { FoodTotals(100_000) }
        assertFailsWith<IllegalArgumentException> { FoodTotals(-1) }
        assertFailsWith<IllegalArgumentException> { FoodTotals(100, 10_000, 0, 0) }
        assertFailsWith<IllegalArgumentException> { FoodTotals(100, 10) }
    }
}
