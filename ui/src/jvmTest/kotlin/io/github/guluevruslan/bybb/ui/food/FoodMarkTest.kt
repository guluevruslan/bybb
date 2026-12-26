package io.github.guluevruslan.bybb.ui.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoodMarkTest {
    @Test
    fun brandStartFindsTheTailAfterASpace(): Unit {
        assertEquals(7, brandStart("Кетчуп Heinz", "Heinz"))
        assertEquals(5, brandStart("Соус Heinz Tomato", "Heinz Tomato"))
        assertEquals(7, brandStart("Кетчуп Heinz", "  Heinz  "))
        assertNull(brandStart("Кетчуп Heinz", "Ketchup"))
        assertNull(brandStart("Кетчуп Heinz", "Heinz Ketchup"))
    }

    @Test
    fun brandStartIgnoresCase(): Unit {
        assertEquals(7, brandStart("Кетчуп HeInz", "heinz"))
        assertEquals(7, brandStart("Кетчуп heinz", "HEINZ"))
        assertEquals(8, brandStart("Ketchup HEINZ", "Heinz"))
    }

    @Test
    fun brandStartRejectsOnlyTheBrandAndWordParts(): Unit {
        // The title is only the brand.
        assertNull(brandStart("Heinz", "Heinz"))
        assertNull(brandStart("Heinz", "heinz"))
        // The brand is inside a word.
        assertNull(brandStart("Супермакс", "макс"))
        assertNull(brandStart("КетчупHeinz", "Heinz"))
    }

    @Test
    fun brandStartRejectsBlankInput(): Unit {
        assertNull(brandStart("Кетчуп Heinz", ""))
        assertNull(brandStart("Кетчуп Heinz", "   "))
        assertNull(brandStart("Кетчуп Heinz", null))
        assertNull(brandStart("", "Heinz"))
        assertNull(brandStart("   ", "   "))
    }
}
