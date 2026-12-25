package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FoodUnitTest {
    private val egg = FoodUnit(FoodUnitKind.PIECE, 550) // 55 g
    private val portion = FoodUnit(FoodUnitKind.PORTION, 1800) // 180 g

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
        assertEquals(50, countOf(portion, 900))
        assertEquals(100, countOf(FoodUnit.GRAM, 10))
        // 100 g of 55 g pieces = 1.818 pieces = 182 hundredths
        assertEquals(182, countOf(egg, 1000))
        assertFailsWith<IllegalArgumentException> { countOf(egg, 0) }
    }

    @Test
    fun halfPortionAndPiecesAreFound() {
        val units = listOf(portion, egg, FoodUnit.GRAM)
        assertEquals(portion, bestUnit(units, 900)) // half a portion
        assertEquals(portion, bestUnit(units, 1800)) // one portion
        assertEquals(egg, bestUnit(units, 2750)) // 5 pieces
        assertEquals(egg, bestUnit(units, 1375)) // 2.5 pieces
        assertEquals(FoodUnit.GRAM, bestUnit(units, 1000)) // 100 g, not half a portion nor a piece
        assertEquals(FoodUnit.GRAM, bestUnit(listOf(FoodUnit.GRAM), 1000))
    }

    @Test
    fun bestUnitUsesTolerance() {
        val units = listOf(FoodUnit(FoodUnitKind.PORTION, 1800), FoodUnit.GRAM)
        // 90.2 g is 0.5011 portions, within 0.02 of a half.
        assertEquals(FoodUnitKind.PORTION, bestUnit(units, 902).kind)
        // 94 g is 0.5222 portions, outside the tolerance.
        assertEquals(FoodUnitKind.GRAM, bestUnit(units, 940).kind)
        assertTrue(bestUnit(units, 898).kind == FoodUnitKind.PORTION)
    }
}
