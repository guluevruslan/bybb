package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals

class DayStateTest {
    // 100 g protein (400), 40 g fat (360), 60 g carbs (240): 1000 kcal.
    private val macros = Macros(100, 40, 60)
    private val target = DayTarget("n1", "Norm", 0, macros)

    // Eaten values are in 1/10000 of a gram or a kilocalorie: whole units times 10000.
    private fun eaten(kcal: Int = 0, protein: Int = 0, fat: Int = 0, carbs: Int = 0) = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    @Test
    fun noNormGivesNone() {
        val state = dayState(null, eaten(500, 10, 10, 10))
        assertEquals(DayStatus.NONE, state.status)
        assertEquals(0, state.remainingKcal)
        assertEquals(0, state.remainingProtein)
        assertEquals(0, state.remainingFat)
        assertEquals(0, state.remainingCarbs)
    }

    @Test
    fun fivePercentBordersAreInclusive() {
        // 1000 kcal: 5 % is 50, so 950 and 1050 stay WITHIN.
        val atLow = dayState(target, eaten(kcal = 950))
        assertEquals(DayStatus.WITHIN, atLow.status)
        assertEquals(DayStatus.BELOW, dayState(target, eaten(kcal = 949)).status)
        val atHigh = dayState(target, eaten(kcal = 1050))
        assertEquals(DayStatus.WITHIN, atHigh.status)
        assertEquals(DayStatus.ABOVE, dayState(target, eaten(kcal = 1051)).status)
        assertEquals(DayStatus.WITHIN, dayState(target, eaten(kcal = 1000)).status)
    }

    @Test
    fun remainingMayBeNegative() {
        val state = dayState(target, eaten(1200, 120, 50, 70))
        assertEquals(DayStatus.ABOVE, state.status)
        assertEquals(-200, state.remainingKcal)
        assertEquals(-20, state.remainingProtein)
        assertEquals(-10, state.remainingFat)
        assertEquals(-10, state.remainingCarbs)

        val left = dayState(target, eaten(300, 30, 10, 20))
        assertEquals(DayStatus.BELOW, left.status)
        assertEquals(700, left.remainingKcal)
        assertEquals(70, left.remainingProtein)
        assertEquals(30, left.remainingFat)
        assertEquals(40, left.remainingCarbs)
    }

    @Test
    fun borderWithFractionalFivePercent() {
        // 1250 kcal: 5 % is 62.5, so 1188 (<= 1312.5 and >= 1187.5) is WITHIN.
        val t = DayTarget("n", "Norm", 0, Macros(100, 50, 100))
        assertEquals(1250, t.macros.kcal)
        assertEquals(DayStatus.BELOW, dayState(t, eaten(kcal = 1187)).status)
        assertEquals(DayStatus.WITHIN, dayState(t, eaten(kcal = 1188)).status)
        assertEquals(DayStatus.WITHIN, dayState(t, eaten(kcal = 1312)).status)
        assertEquals(DayStatus.ABOVE, dayState(t, eaten(kcal = 1313)).status)
    }

    @Test
    fun moreThan999GramsAreCounted() {
        // 1200 g of carbohydrates: no Macros limit throws, remaining carbs are negative.
        val eatenCarbs = Eaten(kcal = 0L, protein = 0L, fat = 0L, carbs = 1200L * 10_000L, incomplete = 0)
        val state = dayState(target, eatenCarbs)
        assertEquals(DayStatus.BELOW, state.status)
        assertEquals(1000, state.remainingKcal)
        assertEquals(100, state.remainingProtein)
        assertEquals(40, state.remainingFat)
        assertEquals(60 - 1200, state.remainingCarbs)
    }

    @Test
    fun eatenIsRoundedHalfUp() {
        // 949.5 kcal rounds to 950, which is WITHIN; 949.4 rounds to 949, BELOW.
        assertEquals(DayStatus.WITHIN, dayState(target, Eaten(949L * 10_000L + 5_000L, 0, 0, 0, 0)).status)
        assertEquals(DayStatus.BELOW, dayState(target, Eaten(949L * 10_000L + 4_999L, 0, 0, 0, 0)).status)
    }
}
