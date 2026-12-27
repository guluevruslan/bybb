package io.github.guluevruslan.bybb.core.settings

import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppSettingsTest {
    @Test
    fun defaults() {
        val settings = AppSettings()
        assertEquals(90, settings.restSeconds)
        assertEquals(10, settings.extendSeconds)
        assertEquals(2500, settings.weightStepGrams)
        assertEquals(5, settings.prepSeconds)
        assertEquals(ThemeChoice.SYSTEM, settings.theme)
        assertEquals(WeightUnit.KG, settings.weightUnit)
    }

    @Test
    fun limitsAndPresets() {
        assertEquals(0, AppSettings.MIN_REST_SECONDS)
        assertEquals(600, AppSettings.MAX_REST_SECONDS)
        assertEquals(1, AppSettings.MIN_EXTEND_SECONDS)
        assertEquals(300, AppSettings.MAX_EXTEND_SECONDS)
        assertEquals(listOf(5, 10, 15, 20, 30), AppSettings.EXTEND_PRESETS)
        assertEquals(100, AppSettings.MIN_WEIGHT_STEP_GRAMS)
        assertEquals(50_000, AppSettings.MAX_WEIGHT_STEP_GRAMS)
        assertEquals(listOf(500, 1000, 1250, 2500, 5000), AppSettings.WEIGHT_STEP_PRESETS)
        assertEquals(0, AppSettings.MIN_PREP_SECONDS)
        assertEquals(60, AppSettings.MAX_PREP_SECONDS)
    }

    @Test
    fun valuesOutOfLimitsAreRejected() {
        assertFailsWith<IllegalArgumentException> { AppSettings(restSeconds = -1) }
        assertFailsWith<IllegalArgumentException> { AppSettings(restSeconds = 601) }
        assertFailsWith<IllegalArgumentException> { AppSettings(extendSeconds = 0) }
        assertFailsWith<IllegalArgumentException> { AppSettings(extendSeconds = 301) }
        assertFailsWith<IllegalArgumentException> { AppSettings(weightStepGrams = 99) }
        assertFailsWith<IllegalArgumentException> { AppSettings(weightStepGrams = 50_001) }
        assertFailsWith<IllegalArgumentException> { AppSettings(prepSeconds = -1) }
        assertFailsWith<IllegalArgumentException> { AppSettings(prepSeconds = 61) }
    }

    @Test
    fun parsersFallBackToDefaults() {
        assertEquals(120, AppSettings.restSecondsOr("120"))
        assertEquals(0, AppSettings.restSecondsOr("0"))
        assertEquals(1, AppSettings.restSecondsOr("1"))
        assertEquals(600, AppSettings.restSecondsOr("600"))
        assertEquals(5, AppSettings.restSecondsOr("5"))
        assertEquals(90, AppSettings.restSecondsOr(null))
        assertEquals(90, AppSettings.restSecondsOr(""))
        assertEquals(90, AppSettings.restSecondsOr("abc"))
        assertEquals(90, AppSettings.restSecondsOr("-1"))
        assertEquals(90, AppSettings.restSecondsOr("601"))

        assertEquals(15, AppSettings.extendSecondsOr("15"))
        assertEquals(10, AppSettings.extendSecondsOr(null))
        assertEquals(10, AppSettings.extendSecondsOr("0"))
        assertEquals(10, AppSettings.extendSecondsOr("301"))

        assertEquals(3000, AppSettings.weightStepGramsOr("3000"))
        assertEquals(2500, AppSettings.weightStepGramsOr(null))
        assertEquals(2500, AppSettings.weightStepGramsOr("99"))
        assertEquals(2500, AppSettings.weightStepGramsOr("50001"))

        assertEquals(0, AppSettings.prepSecondsOr("0"))
        assertEquals(60, AppSettings.prepSecondsOr("60"))
        assertEquals(5, AppSettings.prepSecondsOr(null))
        assertEquals(5, AppSettings.prepSecondsOr("-1"))
        assertEquals(5, AppSettings.prepSecondsOr("61"))

        assertEquals(ThemeChoice.DARK, AppSettings.themeOr("DARK"))
        assertEquals(ThemeChoice.SYSTEM, AppSettings.themeOr(null))
        assertEquals(ThemeChoice.SYSTEM, AppSettings.themeOr("dark"))
        assertEquals(ThemeChoice.SYSTEM, AppSettings.themeOr("BLUE"))

        assertEquals(WeightUnit.LB, AppSettings.weightUnitOr("LB"))
        assertEquals(WeightUnit.KG, AppSettings.weightUnitOr("KG"))
        assertEquals(WeightUnit.KG, AppSettings.weightUnitOr(null))
        assertEquals(WeightUnit.KG, AppSettings.weightUnitOr("lb"))
        assertEquals(WeightUnit.KG, AppSettings.weightUnitOr("STONES"))
    }
}
