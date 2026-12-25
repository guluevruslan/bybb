package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MacrosTest {
    @Test
    fun kcalIsFourFourNine() {
        // 10 g protein = 40, 20 g fat = 180, 30 g carbs = 120: total 340.
        assertEquals(340, Macros(10, 20, 30).kcal)
        assertEquals(0, Macros.ZERO.kcal)
        assertEquals(4 * 999 + 9 * 999 + 4 * 999, Macros(999, 999, 999).kcal)
    }

    @Test
    fun valuesMustBeZeroTo999() {
        assertFailsWith<IllegalArgumentException> { Macros(-1, 0, 0) }
        assertFailsWith<IllegalArgumentException> { Macros(0, -1, 0) }
        assertFailsWith<IllegalArgumentException> { Macros(0, 0, -1) }
        assertFailsWith<IllegalArgumentException> { Macros(1000, 0, 0) }
        assertFailsWith<IllegalArgumentException> { Macros(0, 1000, 0) }
        assertFailsWith<IllegalArgumentException> { Macros(0, 0, 1000) }
    }
}
