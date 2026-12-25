package io.github.guluevruslan.bybb.ui.settings

import io.github.guluevruslan.bybb.core.settings.AppSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsDraftTest {
    @Test
    fun restSheetStartsFromSettingsAndTogglesOffAndOn() {
        val fromZero = SettingsDraft.forRest(AppSettings(restSeconds = 0))
        assertEquals(SettingsSheet.REST, fromZero.sheet)
        assertEquals(0, fromZero.restSeconds)
        assertNull(fromZero.restBeforeOff)
        val on = fromZero.withRestTimer(true)
        assertEquals(90, on.restSeconds)

        val fromRest = SettingsDraft.forRest(AppSettings(restSeconds = 120))
        assertEquals(120, fromRest.restSeconds)
        val off = fromRest.withRestTimer(false)
        assertEquals(0, off.restSeconds)
        assertEquals(120, off.restBeforeOff)
        assertEquals(120, off.withRestTimer(true).restSeconds)

        val stillOff = off.withRestTimer(false)
        assertEquals(0, stillOff.restSeconds)
        assertEquals(120, stillOff.restBeforeOff)
    }

    @Test
    fun restDraftStepsAndWheelLimits() {
        val draft = SettingsDraft.forRest(AppSettings(restSeconds = 90))
        assertEquals(100, draft.restBy(10).restSeconds)
        assertEquals(80, draft.restBy(-10).restSeconds)
        assertEquals(100, draft.copy(restSeconds = 95).restBy(10).restSeconds)
        assertEquals(90, draft.copy(restSeconds = 95).restBy(-10).restSeconds)
        assertEquals(600, draft.copy(restSeconds = 600).restBy(10).restSeconds)
        assertEquals(0, draft.copy(restSeconds = 5).restBy(-10).restSeconds)
        assertEquals(0, draft.withRest(0).restSeconds)
        assertEquals(90, draft.withRest(0).restBeforeOff)
        assertEquals(165, draft.withRest(165).restSeconds)
        assertEquals(5, draft.withRest(5).restSeconds)
        assertEquals(600, draft.withRest(999).restSeconds)
        assertEquals(0, draft.withRest(-1).restSeconds)
    }

    @Test
    fun restOffFromWheelKeepsThePreviousValue() {
        val draft = SettingsDraft.forRest(AppSettings(restSeconds = 140))
        val off = draft.withRest(0)
        assertEquals(0, off.restSeconds)
        assertEquals(140, off.restBeforeOff)
        assertEquals(140, off.withRestTimer(true).restSeconds)
    }

    @Test
    fun extendDraftPresetsAndOwnValue() {
        val preset = SettingsDraft.forExtend(AppSettings(extendSeconds = 15))
        assertEquals(SettingsSheet.EXTEND, preset.sheet)
        assertEquals(15, preset.extendPreset)
        assertEquals("", preset.extendOwn)
        assertEquals(15, preset.extendValue)
        assertTrue(preset.extendValid)
        assertEquals(20, preset.withExtendPreset(20).extendValue)

        val custom = SettingsDraft.forExtend(AppSettings(extendSeconds = 7))
        assertNull(custom.extendPreset)
        assertEquals("7", custom.extendOwn)
        assertEquals(7, custom.extendValue)
        assertTrue(custom.extendValid)

        val own = preset.withExtendOwn("45")
        assertEquals(45, own.extendValue)
        assertTrue(own.extendValid)
        assertEquals(1, preset.withExtendOwn("1").extendValue)
        assertEquals(300, preset.withExtendOwn("300").extendValue)
        assertEquals(12, preset.withExtendOwn(" 12 ").extendValue)
        assertEquals(5, preset.withExtendPreset(5).extendValue)

        for (bad in listOf("", "0", "301", "-1", "abc", "1.5", " ")) {
            val invalid = preset.withExtendOwn(bad)
            assertNull(invalid.extendValue, "Extend '$bad' should be invalid")
            assertFalse(invalid.extendValid)
        }
    }

    @Test
    fun stepDraftPresetsAndOwnValue() {
        val preset = SettingsDraft.forStep(AppSettings(weightStepGrams = 2500), ',')
        assertEquals(SettingsSheet.STEP, preset.sheet)
        assertEquals(2500, preset.stepGrams)
        assertNull(preset.ownStep)
        assertEquals(2500, preset.stepValue)
        assertTrue(preset.stepValid)
        assertEquals(5000, preset.withStepPreset(5000).stepValue)
        assertNull(preset.withStepPreset(5000).ownStep)

        val custom = SettingsDraft.forStep(AppSettings(weightStepGrams = 3000), ',')
        assertEquals(2500, custom.stepGrams)
        assertEquals("3", custom.ownStep)
        assertEquals(3000, custom.stepValue)
        assertTrue(custom.stepValid)

        val ru = SettingsDraft.forStep(AppSettings(weightStepGrams = 1250), ',')
        // 1.25 is a preset, so it opens on the chip.
        assertNull(ru.ownStep)
        assertEquals(1250, ru.stepGrams)

        val own = preset.withOwnStep("1,5")
        assertEquals(1500, own.stepValue)
        assertTrue(own.stepValid)
        assertEquals(100, preset.withOwnStep("0,1").stepValue)
        assertEquals(50_000, preset.withOwnStep("50").stepValue)

        for (bad in listOf("", "0,05", "51", "50,01", "1,", ",5", "abc", "1,234")) {
            val invalid = preset.withOwnStep(bad)
            assertNull(invalid.stepValue, "Step '$bad' should be invalid")
            assertFalse(invalid.stepValid)
        }
    }

    @Test
    fun prepDraftLimits() {
        val draft = SettingsDraft.forPrep(AppSettings(prepSeconds = 5))
        assertEquals(SettingsSheet.PREP, draft.sheet)
        assertEquals(5, draft.prepSeconds)
        assertEquals(6, draft.prepBy(1).prepSeconds)
        assertEquals(4, draft.prepBy(-1).prepSeconds)
        assertEquals(0, draft.prepBy(-100).prepSeconds)
        assertEquals(60, draft.prepBy(100).prepSeconds)
        assertEquals(5, draft.withRest(0).prepSeconds)
    }
}
