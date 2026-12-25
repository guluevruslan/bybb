package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MealListTest {
    private fun list(vararg meals: String) = MealList("m1", "Main", meals.toList())

    @Test
    fun rules() {
        assertEquals(listOf("Breakfast", "Lunch"), list("Breakfast", "Lunch").meals)
        assertFailsWith<IllegalArgumentException> { list() }
        assertFailsWith<IllegalArgumentException> { list(*Array(13) { "Meal $it" }) }
        // Unique after trim and ignoring case.
        assertFailsWith<IllegalArgumentException> { list("Lunch", " lunch ") }
        assertFailsWith<IllegalArgumentException> { list("Lunch", "LUNCH") }
        // Names 1..40 characters after trim.
        assertFailsWith<IllegalArgumentException> { list("   ") }
        assertFailsWith<IllegalArgumentException> { list("a".repeat(41)) }
        list("a".repeat(40))
        assertEquals(12, list(*Array(12) { "Meal $it" }).meals.size)
    }

    @Test
    fun rename() {
        val original = list("Breakfast", "Lunch")
        val renamed = original.rename(1, "  Dinner ")
        assertEquals(listOf("Breakfast", "Dinner"), renamed.meals)
        assertEquals(listOf("Breakfast", "Lunch"), original.meals)
        assertFailsWith<IllegalArgumentException> { original.rename(0, "lunch") }
        assertFailsWith<IllegalArgumentException> { original.rename(0, " ") }
        assertFailsWith<IllegalArgumentException> { original.rename(2, "Snack") }
    }

    @Test
    fun add() {
        val original = list("Breakfast", "Lunch")
        assertEquals(listOf("Breakfast", "Snack", "Lunch"), original.add(" Snack ", 1).meals)
        assertEquals(listOf("Breakfast", "Lunch", "Dinner"), original.add("Dinner").meals)
        assertFailsWith<IllegalArgumentException> { original.add("Lunch") }
        assertFailsWith<IllegalArgumentException> { original.add("Snack", 3) }
        val full = list(*Array(12) { "Meal $it" })
        assertFailsWith<IllegalArgumentException> { full.add("One more") }
    }

    @Test
    fun remove() {
        val original = list("Breakfast", "Lunch", "Dinner")
        assertEquals(listOf("Breakfast", "Dinner"), original.remove(1).meals)
        assertEquals(listOf("Breakfast", "Lunch", "Dinner"), original.meals)
        assertFailsWith<IllegalArgumentException> { original.remove(3) }
        assertFailsWith<IllegalArgumentException> { list("Only").remove(0) }
    }

    @Test
    fun move() {
        val original = list("A", "B", "C", "D")
        assertEquals(listOf("B", "C", "A", "D"), original.move(0, 2).meals)
        assertEquals(listOf("D", "A", "B", "C"), original.move(3, 0).meals)
        assertEquals(original, original.move(1, 1))
        assertFailsWith<IllegalArgumentException> { original.move(4, 0) }
        assertFailsWith<IllegalArgumentException> { original.move(0, 4) }
    }
}
