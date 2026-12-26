package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FoodUnitTest {
    private val egg = FoodUnit(FoodUnitKind.PIECE, 550) // 55 g
    private val spoon = FoodUnit(FoodUnitKind.TEASPOON, 50) // 5 g
    private val glass = FoodUnit(FoodUnitKind.GLASS, 2000) // 200 g

    @Test
    fun gramIsAlwaysTen() {
        assertEquals(10, FoodUnit.GRAM.amount)
        assertFailsWith<IllegalArgumentException> { FoodUnit(FoodUnitKind.GRAM, 11) }
        assertFailsWith<IllegalArgumentException> { FoodUnit(FoodUnitKind.PIECE, 0) }
        assertFailsWith<IllegalArgumentException> { FoodUnit(FoodUnitKind.PIECE, 100000) }
    }

    @Test
    fun amountOfRoundsHalfUp() {
        assertEquals(1375, amountOf(egg, 250)) // 2.5 pieces = 137.5 g
        assertEquals(550, amountOf(egg, 100))
        // A zero count still gives at least one tenth of a gram.
        assertEquals(1, amountOf(egg, 0))
        // 1 hundredth of a 30 g slice is 0.3 g = 3 tenths.
        assertEquals(3, amountOf(FoodUnit(FoodUnitKind.SLICE, 300), 1))
        // half up: 5 * 0.5? unit 1 tenth (0.1 g), count 5 hundredths -> 0.05 tenths -> 1
        assertEquals(1, amountOf(FoodUnit(FoodUnitKind.PIECE, 1), 5))
        // 5 tenths * 10 hundredths / 100 = 0.5 -> half up gives 1
        assertEquals(1, amountOf(FoodUnit(FoodUnitKind.PIECE, 5), 10))
        // 15 tenths * 10 hundredths / 100 = 1.5 -> half up gives 2
        assertEquals(2, amountOf(FoodUnit(FoodUnitKind.PIECE, 15), 10))
        assertFailsWith<IllegalArgumentException> { amountOf(egg, -1) }
    }

    @Test
    fun countOfIsInverseOfAmountOf() {
        assertEquals(250, countOf(egg, 1375))
        assertEquals(100, countOf(egg, 550))
        assertEquals(100, countOf(spoon, 50))
        assertEquals(100, countOf(glass, 2000))
        assertEquals(100, countOf(FoodUnit.GRAM, 10))
        // 100 g of 55 g pieces = 1.818 pieces = 182 hundredths
        assertEquals(182, countOf(egg, 1000))
        assertFailsWith<IllegalArgumentException> { countOf(egg, 0) }
    }

    @Test
    fun startAmountIsTheFirstNaturalUnitOrHundredGrams() {
        assertEquals(550, startAmount(listOf(egg, FoodUnit.GRAM)))
        assertEquals(50, startAmount(listOf(spoon, FoodUnit(FoodUnitKind.TABLESPOON, 140), FoodUnit.GRAM)))
        assertEquals(FoodLimits.DEFAULT_AMOUNT, startAmount(listOf(FoodUnit.GRAM)))
        assertEquals(FoodLimits.DEFAULT_AMOUNT, startAmount(emptyList()))
        assertEquals(1000, FoodLimits.DEFAULT_AMOUNT)
    }

    @Test
    fun startAmountTakesTenSmallUnits() {
        // One almond weighs 1.2 g, so ten of them are 12 g.
        assertEquals(120, startAmount(listOf(FoodUnit(FoodUnitKind.PIECE, 12), FoodUnit.GRAM)))
        assertEquals(140, startAmount(listOf(FoodUnit(FoodUnitKind.PIECE, 14), FoodUnit.GRAM)))
        assertEquals(160, startAmount(listOf(FoodUnit(FoodUnitKind.PIECE, 16), FoodUnit.GRAM)))
        // 2 g is not small anymore.
        assertEquals(20, startAmount(listOf(FoodUnit(FoodUnitKind.PIECE, 20), FoodUnit.GRAM)))
    }
}
