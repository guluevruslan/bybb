package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DaySummaryTest {
    // 100 g protein (400), 40 g fat (360), 60 g carbs (240): 1000 kcal.
    private val norm = SavedNorm("Norm", 0, Macros(100, 40, 60))

    private fun eaten(kcal: Int = 0, protein: Int = 0, fat: Int = 0, carbs: Int = 0, incomplete: Int = 0) =
        Eaten(
            kcal = kcal * 10_000L,
            protein = protein * 10_000L,
            fat = fat * 10_000L,
            carbs = carbs * 10_000L,
            incomplete = incomplete,
        )

    @Test
    fun emptyDayWithNorm() {
        val summary = daySummary(
            entries = emptyList(),
            plannedMeals = listOf("Завтрак", "Обед"),
            skippedMeals = emptyList(),
            norm = norm,
        )
        assertEquals(DayStatus.BELOW, summary.state.status)
        assertEquals(1000, summary.remainingKcal)
        assertEquals(0, summary.protein.eaten)
        assertEquals(100, summary.protein.target)
        assertEquals(0.0, summary.protein.fraction)
        assertEquals(0, summary.incompleteEntries)
        assertNull(summary.shares)
        assertEquals(listOf("Завтрак", "Обед"), summary.meals.map { it.name })
        assertTrue(summary.meals.all { it.planned && it.entryCount == 0 && !it.skipped })
        assertEquals(listOf("Завтрак", "Обед"), summary.openMeals)
        assertEquals(100, summary.proteinLeft)
        assertEquals(false, summary.hasEntries)
    }

    @Test
    fun emptyDayWithoutNorm() {
        val summary = daySummary(
            entries = emptyList(),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = listOf("Завтрак"),
            norm = null,
        )
        assertEquals(DayStatus.NONE, summary.state.status)
        assertEquals(0, summary.remainingKcal)
        assertEquals(0, summary.proteinLeft)
        assertNull(summary.shares)
        assertEquals(emptyList(), summary.openMeals)
        assertEquals(listOf("Завтрак"), summary.skippedMeals)
        assertEquals(0, summary.meals.single().eaten.kcal)
    }

    @Test
    fun overTheNormGivesNegativeRemainingAndClampedFraction() {
        val summary = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(2000, 130, 50, 70))),
            plannedMeals = listOf("Завтрак", "Обед"),
            skippedMeals = emptyList(),
            norm = norm,
        )
        assertEquals(DayStatus.ABOVE, summary.state.status)
        assertEquals(-1000, summary.remainingKcal)
        assertEquals(130, summary.protein.eaten)
        assertEquals(100, summary.protein.target)
        assertEquals(1.0, summary.protein.fraction)
        assertEquals(0, summary.proteinLeft)
        assertEquals(listOf("Обед"), summary.openMeals)
    }

    @Test
    fun fivePercentBorders() {
        val atLow = daySummary(listOf(MealEntry("Завтрак", eaten(kcal = 950))), listOf("Завтрак"), emptyList(), norm)
        assertEquals(DayStatus.WITHIN, atLow.state.status)
        val below = daySummary(listOf(MealEntry("Завтрак", eaten(kcal = 949))), listOf("Завтрак"), emptyList(), norm)
        assertEquals(DayStatus.BELOW, below.state.status)
        val atHigh = daySummary(listOf(MealEntry("Завтрак", eaten(kcal = 1050))), listOf("Завтрак"), emptyList(), norm)
        assertEquals(DayStatus.WITHIN, atHigh.state.status)
        val above = daySummary(listOf(MealEntry("Завтрак", eaten(kcal = 1051))), listOf("Завтрак"), emptyList(), norm)
        assertEquals(DayStatus.ABOVE, above.state.status)
    }

    @Test
    fun entriesWithoutMacrosAreCountedAndGiveNoShares() {
        val summary = daySummary(
            entries = listOf(
                MealEntry("Завтрак", eaten(kcal = 300, incomplete = 1)),
                MealEntry("Обед", eaten(kcal = 200, incomplete = 1)),
            ),
            plannedMeals = listOf("Завтрак", "Обед"),
            skippedMeals = emptyList(),
            norm = null,
        )
        assertEquals(2, summary.incompleteEntries)
        assertNull(summary.shares)
        assertEquals(500, summary.eaten.kcalRounded())
        assertEquals(DayStatus.NONE, summary.state.status)
    }

    @Test
    fun sharesOfCaloriesUseFourNineFourAndAddUpToOneHundred() {
        val summary = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(kcal = 1050, protein = 100, fat = 50, carbs = 50))),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = emptyList(),
            norm = null,
        )
        // 400 : 450 : 200 kcal: 38.09, 42.86, 19.05 -> largest remainder goes to fat.
        val shares = summary.shares!!
        assertEquals(MacroShares(protein = 38, fat = 43, carbs = 19), shares)
        assertEquals(100, shares.protein + shares.fat + shares.carbs)
    }

    @Test
    fun sharesRoundTiesInMacroOrder() {
        val summary = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(kcal = 17, protein = 1, fat = 1, carbs = 1))),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = emptyList(),
            norm = null,
        )
        // 4 : 9 : 4 kcal of 17: 23.5, 52.9, 23.5 -> fat +1, then protein wins the tie.
        val shares = summary.shares!!
        assertEquals(MacroShares(protein = 24, fat = 53, carbs = 23), shares)
        assertEquals(100, shares.protein + shares.fat + shares.carbs)
    }

    @Test
    fun sharesAreNullWithNormAndWithoutMacroCalories() {
        val withNorm = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(kcal = 400, protein = 100))),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = emptyList(),
            norm = norm,
        )
        assertNull(withNorm.shares)

        val zeroMacros = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(kcal = 100, incomplete = 1))),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = emptyList(),
            norm = null,
        )
        assertNull(zeroMacros.shares)
    }

    @Test
    fun skippedMealsAndExtraMealsKeepOrder() {
        val summary = daySummary(
            entries = listOf(
                MealEntry("Завтрак", eaten(300, 20, 10, 20)),
                MealEntry("Второй обед", eaten(400, 30, 10, 40)),
            ),
            plannedMeals = listOf("Завтрак", "Обед", "Ужин"),
            skippedMeals = listOf("Завтрак", "Обед"),
            norm = norm,
        )
        assertEquals(listOf("Завтрак", "Обед", "Ужин", "Второй обед"), summary.meals.map { it.name })
        val breakfast = summary.meals[0]
        assertTrue(breakfast.planned)
        assertEquals(1, breakfast.entryCount)
        assertEquals(false, breakfast.skipped)

        val lunch = summary.meals[1]
        assertTrue(lunch.planned)
        assertEquals(0, lunch.entryCount)
        assertTrue(lunch.skipped)

        val extra = summary.meals[3]
        assertEquals(false, extra.planned)
        assertEquals(1, extra.entryCount)
        assertEquals(false, extra.skipped)
        assertEquals(400, extra.eaten.kcalRounded())

        // A skipped meal with entries is not skipped; "Обед" is skipped and open no more.
        assertEquals(listOf("Обед"), summary.skippedMeals)
        assertEquals(listOf("Ужин"), summary.openMeals)
        // Protein target 100 minus eaten 50, an open meal exists.
        assertEquals(50, summary.proteinLeft)
    }

    @Test
    fun proteinLeftIsZeroWithoutOpenMeal() {
        val summary = daySummary(
            entries = listOf(MealEntry("Завтрак", eaten(300, 20, 10, 20))),
            plannedMeals = listOf("Завтрак"),
            skippedMeals = emptyList(),
            norm = norm,
        )
        assertEquals(emptyList(), summary.openMeals)
        assertEquals(0, summary.proteinLeft)
    }

    @Test
    fun plannedMealsPreferOwnListThenNormThenPlain() {
        val plain = listOf("A", "B")
        val normList = listOf("C", "D")
        val own = listOf("E")
        assertEquals(own, plannedMeals(own, normList, plain))
        assertEquals(normList, plannedMeals(null, normList, plain))
        assertEquals(plain, plannedMeals(null, null, plain))
    }

    @Test
    fun mealNamesMatchIgnoringCaseAndSpaces() {
        val summary = daySummary(
            entries = listOf(MealEntry(" завтрак ", eaten(300, 20, 10, 20))),
            plannedMeals = listOf("Завтрак", "Обед"),
            skippedMeals = listOf("ОБЕД"),
            norm = norm,
        )
        assertEquals(listOf("Завтрак", "Обед"), summary.meals.map { it.name })
        assertEquals(1, summary.meals[0].entryCount)
        assertTrue(summary.meals[1].skipped)
        assertEquals(emptyList(), summary.openMeals)
    }
}
