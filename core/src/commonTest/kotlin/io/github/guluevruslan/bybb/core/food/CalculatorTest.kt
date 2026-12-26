package io.github.guluevruslan.bybb.core.food

import io.github.guluevruslan.bybb.core.body.Sex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalculatorTest {
    // Male, 30 years, 180 cm, 80 kg.
    private fun male(
        formula: Formula = Formula.MIFFLIN,
        activity: Activity = Activity.LOW,
        bodyFat: Int? = null,
        goal: Int = 800, // 80.0 kg
        tempo: Int = 50, // hundredths of a kilogram a week: 0.5 kg
        age: Int = 30,
    ) = CalculatorInput(
        sex = Sex.MALE,
        ageYears = age,
        heightMillimetres = 1800,
        weightTenthsKg = 800,
        bodyFatTenthsPercent = bodyFat,
        activity = activity,
        formula = formula,
        goalWeightTenthsKg = goal,
        tempoHundredthsKgPerWeek = tempo,
    )

    @Test
    fun mifflinMale() {
        // 10*80 + 6.25*180 - 5*30 + 5 = 800 + 1125 - 150 + 5 = 1780.
        // Maintain LOW: 1780 * 1.2 = 2136.
        val result = Calculator.calculate(male())
        assertEquals(1780, result.restingKcal)
        assertEquals(2136, result.maintainKcal)
        assertEquals(2136, result.targetKcal)
    }

    @Test
    fun mifflinFemale() {
        // 10*80 + 6.25*180 - 5*30 - 161 = 800 + 1125 - 150 - 161 = 1614.
        val input = male().copy(sex = Sex.FEMALE)
        assertEquals(1614, Calculator.calculate(input).restingKcal)
    }

    @Test
    fun harrisMale() {
        // 88.362 + 13.397*80 + 4.799*180 - 5.677*30
        // = 88.362 + 1071.76 + 863.82 - 170.31 = 1853.632 -> 1854.
        assertEquals(1854, Calculator.calculate(male(formula = Formula.HARRIS)).restingKcal)
    }

    @Test
    fun harrisFemale() {
        // 447.593 + 9.247*80 + 3.098*180 - 4.330*30
        // = 447.593 + 739.76 + 557.64 - 129.9 = 1615.093 -> 1615.
        val input = male(formula = Formula.HARRIS).copy(sex = Sex.FEMALE)
        assertEquals(1615, Calculator.calculate(input).restingKcal)
    }

    @Test
    fun katchUsesBodyFat() {
        // 370 + 21.6 * 80 * (1 - 20/100) = 370 + 1728 * 0.8 = 370 + 1382.4 = 1752.4 -> 1752.
        val result = Calculator.calculate(male(formula = Formula.KATCH, bodyFat = 200))
        assertEquals(1752, result.restingKcal)
        // Maintain: 1752.4 * 1.2 = 2102.88 -> 2103.
        assertEquals(2103, result.maintainKcal)
        // The formula ignores sex.
        val female = male(formula = Formula.KATCH, bodyFat = 200).copy(sex = Sex.FEMALE)
        assertEquals(1752, Calculator.calculate(female).restingKcal)
    }

    @Test
    fun katchNeedsBodyFat() {
        assertFailsWith<IllegalArgumentException> {
            Calculator.calculate(male(formula = Formula.KATCH, bodyFat = null))
        }
    }

    @Test
    fun activityFactors() {
        // 1780 * 1.375 = 2447.5 -> 2448; 1780 * 1.55 = 2759; 1780 * 1.725 = 3070.5 -> 3071.
        assertEquals(2448, Calculator.calculate(male(activity = Activity.LIGHT)).maintainKcal)
        assertEquals(2759, Calculator.calculate(male(activity = Activity.MEDIUM)).maintainKcal)
        assertEquals(3071, Calculator.calculate(male(activity = Activity.HIGH)).maintainKcal)
        assertEquals(2136, Calculator.calculate(male(activity = Activity.LOW)).maintainKcal)
    }

    @Test
    fun targetIsLimitedByRestingRate() {
        // Mifflin LOW: maintain 2136, eating 0.5 kg a week takes 0.5 * 1100 = 550:
        // 2136 - 550 = 1586, below the resting 1780, so the target is 1780.
        // Real pace: (2136 - 1780) / 1100 = 356 / 1100 kg a week.
        // Weeks for 5 kg: ceil(5 * 1100 / 356) = ceil(15.449) = 16.
        val result = Calculator.calculate(male(goal = 750, tempo = 50))
        assertEquals(1780, result.restingKcal)
        assertEquals(2136, result.maintainKcal)
        assertEquals(1780, result.targetKcal)
        assertTrue(result.limited)
        // Protein 1.8*80 = 144, fat 0.9*80 = 72,
        // carbs = (1780 - 4*144 - 9*72) / 4 = (1780 - 576 - 648) / 4 = 139.
        assertEquals(Macros(144, 72, 139), result.macros)
        assertEquals(16, result.weeks)
    }

    @Test
    fun targetAboveRestingIsUsedAsIs() {
        // Gain: maintain 2136 + 550 = 2686. Pace 0.5 kg a week, 5 kg -> 10 weeks.
        // Carbs = (2686 - 576 - 648) / 4 = 1462 / 4 = 365.5 -> 366, kcal 2688.
        val result = Calculator.calculate(male(goal = 850, tempo = 50))
        assertEquals(2686, result.targetKcal)
        assertFalse(result.limited)
        assertEquals(Macros(144, 72, 366), result.macros)
        assertEquals(2688, result.macros.kcal)
        assertEquals(10, result.weeks)
    }

    @Test
    fun noDirectionGivesNoWeeks() {
        // The goal equals the weight: the target is the maintain rate, no weeks.
        val result = Calculator.calculate(male(goal = 800, tempo = 50))
        assertEquals(2136, result.targetKcal)
        assertNull(result.weeks)
        assertFalse(result.limited)
    }

    @Test
    fun zeroTempoGivesNoWeeks() {
        // Without a pace the target is the maintain rate and there is no pace above 0.05.
        val result = Calculator.calculate(male(goal = 750, tempo = 0))
        assertEquals(2136, result.targetKcal)
        assertNull(result.weeks)
        assertFalse(result.limited)
    }

    @Test
    fun weeksRoundUp() {
        // tempo 0.2 kg a week: 0.2 * 1100 = 220, target 2136 - 220 = 1916 > 1780,
        // pace 0.2, 5 kg -> ceil(25) = 25.
        val result = Calculator.calculate(male(goal = 750, tempo = 20))
        assertEquals(1916, result.targetKcal)
        assertFalse(result.limited)
        assertEquals(25, result.weeks)
        // A 1 kg goal at 0.2 kg a week: ceil(5) = 5.
        assertEquals(5, Calculator.calculate(male(goal = 790, tempo = 20)).weeks)
    }

    @Test
    fun paceHundredthsAreNotRounded() {
        // Mifflin MEDIUM: maintaining 1780 * 1.55 = 2759, resting 1780.
        // 0.25 kg a week: 0.25 * 1100 = 275, target 2759 - 275 = 2484.
        val slow = Calculator.calculate(male(activity = Activity.MEDIUM, goal = 750, tempo = 25))
        assertEquals(2759, slow.maintainKcal)
        assertEquals(2484, slow.targetKcal)
        assertFalse(slow.limited)
        assertEquals(20, slow.weeks)
        // 0.75 kg a week: 0.75 * 1100 = 825, target 2759 - 825 = 1934.
        val fast = Calculator.calculate(male(activity = Activity.MEDIUM, goal = 750, tempo = 75))
        assertEquals(1934, fast.targetKcal)
        assertFalse(fast.limited)
        assertEquals(7, fast.weeks)
        // 0.25 and 0.75 give different numbers.
        assertTrue(slow.targetKcal > fast.targetKcal)
    }

    @Test
    fun carbsAreNeverNegative() {
        // Katch, 300 kg, 70 % fat: 370 + 21.6 * 300 * 0.3 = 370 + 1944 = 2314.
        // Maintain LOW: 2314 * 1.2 = 2776.8 -> 2777.
        // Protein 1.8*300 = 540, fat 0.9*300 = 270: 4*540 + 9*270 = 4590 > 2777, carbs 0.
        val input = CalculatorInput(
            sex = Sex.MALE,
            ageYears = 30,
            heightMillimetres = 1800,
            weightTenthsKg = 3000,
            bodyFatTenthsPercent = 700,
            activity = Activity.LOW,
            formula = Formula.KATCH,
            goalWeightTenthsKg = 3000,
            tempoHundredthsKgPerWeek = 0,
        )
        val result = Calculator.calculate(input)
        assertEquals(2314, result.restingKcal)
        assertEquals(2777, result.maintainKcal)
        assertEquals(Macros(540, 270, 0), result.macros)
    }

    @Test
    fun minorFlagBelowEighteen() {
        assertTrue(Calculator.calculate(male(age = 17)).minor)
        assertFalse(Calculator.calculate(male(age = 18)).minor)
        // Nothing else changes for a minor.
        val minor = Calculator.calculate(male(age = 17))
        val adult = Calculator.calculate(male(age = 18))
        // 10*80 + 1125 - 5*17 + 5 = 1845, age 18: 1925 - 90 + 5 = 1840.
        assertEquals(1845, minor.restingKcal)
        assertEquals(1840, adult.restingKcal)
        assertEquals(6, minor.maintainKcal - adult.maintainKcal) // 2214 - 2208
    }

    @Test
    fun inputRangeIsChecked() {
        assertFailsWith<IllegalArgumentException> { male(age = 9) }
        assertFailsWith<IllegalArgumentException> { male(age = 121) }
        assertFailsWith<IllegalArgumentException> { male().copy(weightTenthsKg = 299) }
        assertFailsWith<IllegalArgumentException> { male().copy(weightTenthsKg = 3001) }
        assertFailsWith<IllegalArgumentException> { male(bodyFat = 29) }
        assertFailsWith<IllegalArgumentException> { male(bodyFat = 701) }
        assertFailsWith<IllegalArgumentException> { male(tempo = -1) }
    }
}
