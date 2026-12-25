package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemDraftTest {
    private fun draft(kind: ItemKind = ItemKind.WEIGHT) = ItemDraft(exerciseId = "row", kind = kind)

    @Test
    fun itemKindMapping() {
        assertEquals(ItemKind.ACTIVITY, itemKind(CatalogSection.ACTIVITY, SetKind.TIME))
        assertEquals(ItemKind.ACTIVITY, itemKind(CatalogSection.ACTIVITY, SetKind.WEIGHT_REPS))
        assertEquals(ItemKind.ACTIVITY, itemKind(CatalogSection.ACTIVITY, SetKind.REPS))
        assertEquals(ItemKind.ACTIVITY, itemKind(CatalogSection.ACTIVITY, SetKind.DISTANCE_TIME))
        assertEquals(ItemKind.WEIGHT, itemKind(CatalogSection.EXERCISE, SetKind.WEIGHT_REPS))
        assertEquals(ItemKind.REPS, itemKind(CatalogSection.EXERCISE, SetKind.REPS))
        assertEquals(ItemKind.TIMED, itemKind(CatalogSection.EXERCISE, SetKind.TIME))
        assertEquals(ItemKind.TIMED, itemKind(CatalogSection.EXERCISE, SetKind.DISTANCE_TIME))
    }

    @Test
    fun defaults() {
        val d = draft()
        assertEquals(90, d.restSeconds)
        assertEquals(2500, d.stepGrams)
        assertNull(d.ownStep)
        assertEquals(5, d.prepSeconds)
        assertEquals(30, d.minutes)
        assertNull(d.restBeforeOff)
        assertEquals(listOf(500, 1000, 1250, 2500, 5000), ItemDraft.STEPS)
    }

    @Test
    fun restLimits() {
        assertEquals(100, draft().restBy(10).restSeconds)
        assertEquals(110, draft().restBy(10).restBy(10).restSeconds)
        assertEquals(80, draft().restBy(-10).restSeconds)
        assertEquals(80, draft().restBy(-1000).restSeconds)
        assertEquals(100, draft().restBy(1000).restSeconds)
        var lowered = draft()
        repeat(20) { lowered = lowered.restBy(-10) }
        assertEquals(0, lowered.restSeconds)
        assertEquals(0, draft().restSeconds(0).restBy(-10).restSeconds)
        assertEquals(600, draft().restSeconds(600).restBy(10).restSeconds)
    }

    @Test
    fun restChangesByTenSeconds() {
        assertEquals(100, draft().restSeconds(95).restBy(1).restSeconds)
        assertEquals(90, draft().restSeconds(95).restBy(-1).restSeconds)
        assertEquals(100, draft().restSeconds(90).restBy(1).restSeconds)
        assertEquals(80, draft().restSeconds(90).restBy(-1).restSeconds)
        assertEquals(10, draft().restSeconds(0).restBy(1).restSeconds)
        assertEquals(0, draft().restSeconds(5).restBy(-1).restSeconds)
        assertEquals(0, draft().restSeconds(10).restBy(-1).restSeconds)
        assertEquals(600, draft().restSeconds(595).restBy(1).restSeconds)
        assertEquals(590, draft().restSeconds(600).restBy(-1).restSeconds)
        assertEquals(95, draft().restSeconds(95).restBy(0).restSeconds)
    }

    @Test
    fun restTimerSwitchKeepsThePreviousValue() {
        val off = draft().withRestTimer(false)
        assertEquals(0, off.restSeconds)
        assertEquals(90, off.restBeforeOff)
        assertEquals(90, off.withRestTimer(true).restSeconds)

        val custom = draft().restSeconds(130).withRestTimer(false)
        assertEquals(0, custom.restSeconds)
        assertEquals(130, custom.restBeforeOff)
        assertEquals(130, custom.withRestTimer(true).restSeconds)

        val stillOff = custom.withRestTimer(false)
        assertEquals(0, stillOff.restSeconds)
        assertEquals(130, stillOff.restBeforeOff)
        assertEquals(130, stillOff.withRestTimer(true).restSeconds)
    }

    @Test
    fun zeroFromTheWheelsTurnsTheTimerOff() {
        val off = draft().restSeconds(140).withRest(0)
        assertEquals(0, off.restSeconds)
        assertEquals(140, off.restBeforeOff)
        assertEquals(140, off.withRestTimer(true).restSeconds)

        assertEquals(120, draft().withRest(120).restSeconds)
        assertEquals(5, draft().withRest(5).restSeconds)
    }

    @Test
    fun storedZeroStartsWithTheTimerOff() {
        val stored = draft().restSeconds(0)
        assertEquals(0, stored.restSeconds)
        assertNull(stored.restBeforeOff)
        assertEquals(90, stored.withRestTimer(true).restSeconds)
        assertEquals(120, stored.withRestTimer(true, defaultRestSeconds = 120).restSeconds)
    }

    @Test
    fun restTimerSwitchUsesSettingsDefaultWithoutRememberedValue() {
        val off = draft().restSeconds(0).withRestTimer(true, defaultRestSeconds = 120)
        assertEquals(120, off.restSeconds)

        // A remembered value wins over the settings default.
        val remembered = off.withRestTimer(false).withRestTimer(true, defaultRestSeconds = 60)
        assertEquals(120, remembered.restSeconds)

        // A zero default starts off and switched on gives the standard 90 seconds.
        val zeroDefault = draft().restSeconds(0).withRestTimer(true, defaultRestSeconds = 0)
        assertEquals(90, zeroDefault.restSeconds)
    }

    @Test
    fun withRestLimits() {
        assertEquals(0, draft().withRest(-5).restSeconds)
        assertEquals(0, draft().withRest(0).restSeconds)
        assertEquals(95, draft().withRest(95).restSeconds)
        assertEquals(600, draft().withRest(600).restSeconds)
        assertEquals(600, draft().withRest(999).restSeconds)
    }

    @Test
    fun prepLimits() {
        assertEquals(6, draft().prepBy(1).prepSeconds)
        assertEquals(4, draft().prepBy(-1).prepSeconds)
        assertEquals(0, draft().prepBy(-100).prepSeconds)
        assertEquals(60, draft().prepBy(100).prepSeconds)
        assertEquals(0, draft().prepSeconds(0).prepBy(-1).prepSeconds)
        assertEquals(60, draft().prepSeconds(60).prepBy(1).prepSeconds)
    }

    @Test
    fun minutesLimits() {
        assertEquals(35, draft().minutesBy(5).minutes)
        assertEquals(25, draft().minutesBy(-5).minutes)
        assertEquals(5, draft().minutesBy(-100).minutes)
        assertEquals(600, draft().minutesBy(1000).minutes)
        assertEquals(5, draft().minutes(10).minutesBy(-5).minutes)
        assertEquals(600, draft().minutes(595).minutesBy(5).minutes)
    }

    @Test
    fun stepsAndOwnStepSelection() {
        val stepped = draft().withStep(5000)
        assertEquals(5000, stepped.stepGrams)
        assertNull(stepped.ownStep)
        assertEquals(5000, stepped.weightStepGrams)

        val own = draft().withOwnStep("1,5")
        assertEquals("1,5", own.ownStep)
        assertEquals(1500, own.weightStepGrams)

        val back = own.withStep(1250)
        assertNull(back.ownStep)
        assertEquals(1250, back.weightStepGrams)
    }

    @Test
    fun ownStepValidExamples() {
        assertEquals(1500, draft().withOwnStep("1,5").weightStepGrams)
        assertEquals(1500, draft().withOwnStep("1.5").weightStepGrams)
        assertEquals(750, draft().withOwnStep("0.75").weightStepGrams)
        assertEquals(750, draft().withOwnStep("0,75").weightStepGrams)
        assertEquals(100, draft().withOwnStep("0,1").weightStepGrams)
        assertEquals(100, draft().withOwnStep("0.10").weightStepGrams)
        assertEquals(1000, draft().withOwnStep("1").weightStepGrams)
        assertEquals(50_000, draft().withOwnStep("50").weightStepGrams)
        assertEquals(50_000, draft().withOwnStep("50,0").weightStepGrams)
        assertEquals(12_340, draft().withOwnStep("12,34").weightStepGrams)
    }

    @Test
    fun ownStepInvalidExamples() {
        assertNull(draft().withOwnStep("0,05").weightStepGrams)
        assertNull(draft().withOwnStep("50,01").weightStepGrams)
        assertNull(draft().withOwnStep("").weightStepGrams)
        assertNull(draft().withOwnStep("1,").weightStepGrams)
        assertNull(draft().withOwnStep("1.").weightStepGrams)
        assertNull(draft().withOwnStep(",5").weightStepGrams)
        assertNull(draft().withOwnStep("1,555").weightStepGrams)
        assertNull(draft().withOwnStep("123").weightStepGrams)
        assertNull(draft().withOwnStep("0").weightStepGrams)
        assertNull(draft().withOwnStep("51").weightStepGrams)
        assertNull(draft().withOwnStep("1,2,3").weightStepGrams)
        assertNull(draft().withOwnStep("abc").weightStepGrams)
        assertNull(draft().withOwnStep(" 1,5").weightStepGrams)
    }

    @Test
    fun weightStepOnlyForWeight() {
        for (kind in listOf(ItemKind.REPS, ItemKind.TIMED, ItemKind.ACTIVITY)) {
            assertNull(draft(kind).weightStepGrams)
            assertNull(draft(kind).withOwnStep("abc").weightStepGrams)
            assertNull(draft(kind).withOwnStep("1,5").weightStepGrams)
        }
    }

    @Test
    fun canSaveForEachKind() {
        assertTrue(draft(ItemKind.WEIGHT).canSave)
        assertTrue(draft(ItemKind.WEIGHT).withOwnStep("1,5").canSave)
        assertTrue(draft(ItemKind.WEIGHT).withOwnStep("50").canSave)
        assertFalse(draft(ItemKind.WEIGHT).withOwnStep("").canSave)
        assertFalse(draft(ItemKind.WEIGHT).withOwnStep("0,05").canSave)
        assertFalse(draft(ItemKind.WEIGHT).withOwnStep("50,01").canSave)
        assertFalse(draft(ItemKind.WEIGHT).withOwnStep("1,").canSave)
        assertTrue(draft(ItemKind.REPS).canSave)
        assertTrue(draft(ItemKind.REPS).withOwnStep("").canSave)
        assertTrue(draft(ItemKind.TIMED).canSave)
        assertTrue(draft(ItemKind.ACTIVITY).canSave)
        assertTrue(draft(ItemKind.ACTIVITY).withOwnStep("bad").canSave)
    }

    private fun ItemDraft.restSeconds(value: Int): ItemDraft = copy(restSeconds = value)

    private fun ItemDraft.prepSeconds(value: Int): ItemDraft = copy(prepSeconds = value)

    private fun ItemDraft.minutes(value: Int): ItemDraft = copy(minutes = value)
}
