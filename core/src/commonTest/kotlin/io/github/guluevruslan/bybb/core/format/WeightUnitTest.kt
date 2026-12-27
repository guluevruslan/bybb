package io.github.guluevruslan.bybb.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class WeightUnitTest {
    @Test
    fun kilogramsUseTenthsOfAGram() {
        assertEquals(100L, WeightUnit.KG.hundredthsToGrams(10))
        assertEquals(60_000L, WeightUnit.KG.gramsToHundredths(600_000))
        assertEquals(6000L, WeightUnit.KG.gramsToHundredths(60_000))
        assertEquals(5L, WeightUnit.KG.gramsToHundredths(50))
        assertEquals(1L, WeightUnit.KG.gramsToHundredths(5))
        assertEquals(60L, WeightUnit.KG.gramsToWholeUnits(60_499))
        assertEquals(61L, WeightUnit.KG.gramsToWholeUnits(60_500))
    }

    @Test
    fun poundsUseExactIntegerConversions() {
        assertEquals(454L, WeightUnit.LB.hundredthsToGrams(100))
        assertEquals(1134L, WeightUnit.LB.hundredthsToGrams(250))
        assertEquals(2268L, WeightUnit.LB.hundredthsToGrams(500))
        assertEquals(4536L, WeightUnit.LB.hundredthsToGrams(1000))
        assertEquals(11_340L, WeightUnit.LB.hundredthsToGrams(2500))
        assertEquals(5L, WeightUnit.LB.hundredthsToGrams(1))
        assertEquals(13_500L, WeightUnit.LB.gramsToHundredths(61_235))
        assertEquals(227L, WeightUnit.LB.gramsToWholeUnits(102_965))
        assertEquals(228L, WeightUnit.LB.gramsToWholeUnits(103_419))
        assertEquals(1L, WeightUnit.LB.gramsToWholeUnits(454))
    }

    @Test
    fun everyTypedHundredthRoundTripsExactly() {
        for (hundredths in 0L..220_462L) {
            val grams = WeightUnit.LB.hundredthsToGrams(hundredths)
            assertEquals(
                hundredths,
                WeightUnit.LB.gramsToHundredths(grams),
                "hundredths=$hundredths grams=$grams",
            )
        }
    }

    @Test
    fun stepsMapPresetsToTheirPartners() {
        assertEquals(454, stepIn(500, WeightUnit.LB))
        assertEquals(1134, stepIn(1000, WeightUnit.LB))
        assertEquals(1134, stepIn(1250, WeightUnit.LB))
        assertEquals(2268, stepIn(2500, WeightUnit.LB))
        assertEquals(4536, stepIn(5000, WeightUnit.LB))

        assertEquals(500, stepIn(454, WeightUnit.KG))
        assertEquals(1250, stepIn(1134, WeightUnit.KG))
        assertEquals(2500, stepIn(2268, WeightUnit.KG))
        assertEquals(5000, stepIn(4536, WeightUnit.KG))
        assertEquals(10_000, stepIn(11_340, WeightUnit.KG))
    }

    @Test
    fun ownPresetsShowThemselvesAndUnknownStepsConvert() {
        for (preset in listOf(500, 1000, 1250, 2500, 5000)) {
            assertEquals(preset, stepIn(preset, WeightUnit.KG))
        }
        for (preset in listOf(454, 1134, 2268, 4536, 11_340)) {
            assertEquals(preset, stepIn(preset, WeightUnit.LB))
        }
        assertEquals(1134, stepIn(1134, WeightUnit.LB))
        assertEquals(7000, stepIn(7000, WeightUnit.KG))
        assertEquals(6999, stepIn(7000, WeightUnit.LB))
        assertEquals(2268, WeightUnit.LB.defaultStepGrams)
        assertEquals(2500, WeightUnit.KG.defaultStepGrams)
    }

    @Test
    fun presetsAndOwnLimits() {
        assertEquals(listOf(500, 1000, 1250, 2500, 5000), WeightUnit.KG.presetStepsGrams)
        assertEquals(listOf(454, 1134, 2268, 4536, 11_340), WeightUnit.LB.presetStepsGrams)
        assertEquals(100, WeightUnit.KG.minOwnStepGrams)
        assertEquals(50_000, WeightUnit.KG.maxOwnStepGrams)
        assertEquals(113, WeightUnit.LB.minOwnStepGrams)
        assertEquals(49_895, WeightUnit.LB.maxOwnStepGrams)
    }

    @Test
    fun formatAndSetUseTheUnit() {
        assertEquals("61.25", Format.weight(61_250))
        assertEquals("132.28", Format.weight(60_000, '.', WeightUnit.LB))
        assertEquals("132,28", Format.weight(60_000, ',', WeightUnit.LB))
        assertEquals("135", Format.weight(61_235, '.', WeightUnit.LB))
        assertEquals("5", Format.weight(2268, '.', WeightUnit.LB))
        assertEquals("132.28×8", Format.set(60_000, 8, '.', WeightUnit.LB))
        assertEquals("1.5", Format.thousandths(1_500))
    }
}
