package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class BodyEntryDraftTest {
    private val today = LocalDate(2026, 12, 22)
    private val recent = LocalDate(2026, 12, 21)
    private val earlier = LocalDate(2026, 12, 19)
    private val older = LocalDate(2026, 12, 18)

    private val records = listOf(
        BodyRecord(BodyMetric.WATER, recent, 510),
        BodyRecord(BodyMetric.FAT, earlier, 250),
        BodyRecord(BodyMetric.FAT, older, 260),
        BodyRecord(BodyMetric.WATER, earlier, 520),
        BodyRecord(BodyMetric.MUSCLE, earlier, 27_400),
        BodyRecord(BodyMetric.CHEST, earlier, 920),
        BodyRecord(BodyMetric.WAIST, earlier, 720),
        BodyRecord(BodyMetric.BICEPS_RIGHT, earlier, 295),
        BodyRecord(BodyMetric.BICEPS_LEFT, earlier, 290),
        BodyRecord(BodyMetric.CHEST, older, 930),
    )

    @Test
    fun metricsFollowTheEnumOrderOfThePart(): Unit {
        assertEquals(
            listOf(BodyMetric.FAT, BodyMetric.WATER, BodyMetric.MUSCLE),
            bodyPartMetrics(BodyPart.COMPOSITION),
        )
        assertEquals(
            listOf(
                BodyMetric.NECK,
                BodyMetric.SHOULDERS,
                BodyMetric.CHEST,
                BodyMetric.WAIST,
                BodyMetric.HIPS,
                BodyMetric.BICEPS_RIGHT,
                BodyMetric.BICEPS_LEFT,
                BodyMetric.THIGH_RIGHT,
                BodyMetric.THIGH_LEFT,
                BodyMetric.CALF_RIGHT,
                BodyMetric.CALF_LEFT,
            ),
            bodyPartMetrics(BodyPart.GIRTH),
        )
    }

    @Test
    fun newDraftStartsTodayEmptyWithPreviousValues(): Unit {
        val draft = newBodyEntryDraft(BodyPart.GIRTH, today, records, ',')
        assertEquals(today, draft.day)
        assertTrue(draft.values.isEmpty())
        assertEquals(0, bodyEntryFilledCount(draft))
        assertEquals(920, bodyPreviousValue(records, BodyMetric.CHEST, today))
        assertEquals(930, bodyPreviousValue(records, BodyMetric.CHEST, earlier))
        assertNull(bodyPreviousValue(records, BodyMetric.CHEST, older))
        assertEquals(250, bodyPreviousValue(records, BodyMetric.FAT, today))
    }

    @Test
    fun draftFillsRecordsOfToday(): Unit {
        val withToday = records + listOf(
            BodyRecord(BodyMetric.CHEST, today, 915),
            BodyRecord(BodyMetric.WAIST, today, 715),
        )
        val draft = newBodyEntryDraft(BodyPart.GIRTH, today, withToday, ',')
        assertEquals(mapOf(BodyMetric.CHEST to "91,5", BodyMetric.WAIST to "71,5"), draft.values)
        assertEquals(setOf(BodyMetric.CHEST, BodyMetric.WAIST), draft.saved.keys)
        assertFalse(bodyEntryDirty(draft))
        assertEquals(2, bodyEntryFilledCount(draft))
    }

    @Test
    fun dayChangeKeepsTypedAndTakesRecordsOfUntouched(): Unit {
        val todayRecords = records + listOf(
            BodyRecord(BodyMetric.CHEST, today, 915),
            BodyRecord(BodyMetric.WAIST, today, 715),
        )
        var draft = newBodyEntryDraft(BodyPart.GIRTH, today, todayRecords, ',')
        // Typed chest and cleared waist; the other fields stay untouched.
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "91")
        draft = bodyEntrySetText(draft, BodyMetric.WAIST, "")
        assertEquals("91", draft.values[BodyMetric.CHEST])
        assertNull(draft.values[BodyMetric.WAIST])
        assertTrue(BodyMetric.CHEST in draft.touched)
        assertTrue(BodyMetric.WAIST in draft.touched)

        val moved = changeBodyEntryDay(draft, earlier, todayRecords, ',')
        assertEquals(earlier, moved.day)
        // Typed chest stays, cleared waist stays empty even though the day has a record.
        assertEquals("91", moved.values[BodyMetric.CHEST])
        assertNull(moved.values[BodyMetric.WAIST])
        // Untouched fields take the records of the new day.
        assertEquals("29,5", moved.values[BodyMetric.BICEPS_RIGHT])
        assertEquals("29", moved.values[BodyMetric.BICEPS_LEFT])
        assertNull(moved.values[BodyMetric.NECK])
        assertEquals(setOf(BodyMetric.CHEST, BodyMetric.WAIST), moved.touched)
        assertFalse(moved.calendarOpen)

        // A day without records clears untouched fields.
        val emptyDay = LocalDate(2026, 12, 20)
        val other = changeBodyEntryDay(draft, emptyDay, todayRecords, ',')
        assertEquals("91", other.values[BodyMetric.CHEST])
        assertNull(other.values[BodyMetric.BICEPS_RIGHT])
        assertNull(other.values[BodyMetric.WAIST])
    }

    @Test
    fun untouchedFieldsAreFilledFromTheNewDay(): Unit {
        val first = newBodyEntryDraft(BodyPart.GIRTH, earlier, records, ',')
        assertEquals("92", first.values[BodyMetric.CHEST])
        assertEquals("72", first.values[BodyMetric.WAIST])
        val moved = changeBodyEntryDay(first, older, records, ',')
        assertEquals("93", moved.values[BodyMetric.CHEST])
        assertNull(moved.values[BodyMetric.WAIST])
        assertNull(moved.values[BodyMetric.BICEPS_RIGHT])
        // The old draft is not changed.
        assertEquals("92", first.values[BodyMetric.CHEST])
    }

    @Test
    fun countFollowsFilledFields(): Unit {
        var draft = newBodyEntryDraft(BodyPart.COMPOSITION, today, records, ',')
        assertEquals(0, bodyEntryFilledCount(draft))
        draft = bodyEntrySetText(draft, BodyMetric.FAT, "25")
        assertEquals(1, bodyEntryFilledCount(draft))
        draft = bodyEntrySetText(draft, BodyMetric.MUSCLE, "70,3")
        assertEquals(2, bodyEntryFilledCount(draft))
        // A broken number still counts as filled.
        draft = bodyEntrySetText(draft, BodyMetric.WATER, "999")
        assertEquals(3, bodyEntryFilledCount(draft))
        draft = bodyEntrySetText(draft, BodyMetric.FAT, "")
        assertEquals(2, bodyEntryFilledCount(draft))
    }

    @Test
    fun errorsAreOnlyForNonEmptyOutOfRangeOrBrokenText(): Unit {
        assertFalse(bodyEntryFieldError("", BodyMetric.CHEST))
        assertFalse(bodyEntryFieldError("92", BodyMetric.CHEST))
        assertFalse(bodyEntryFieldError("92,5", BodyMetric.CHEST))
        assertTrue(bodyEntryFieldError("300", BodyMetric.CHEST))
        assertTrue(bodyEntryFieldError("5", BodyMetric.CHEST))
        assertFalse(bodyEntryFieldError("75", BodyMetric.FAT))
        assertTrue(bodyEntryFieldError("76", BodyMetric.FAT))
        assertTrue(bodyEntryFieldError("9,9", BodyMetric.CHEST))

        var draft = newBodyEntryDraft(BodyPart.COMPOSITION, today, records, ',')
        draft = bodyEntrySetText(draft, BodyMetric.FAT, "250")
        assertTrue(bodyEntryHasErrors(draft))
        draft = bodyEntrySetText(draft, BodyMetric.FAT, "25,0")
        assertFalse(bodyEntryHasErrors(draft))
    }

    @Test
    fun textIsCleanedAndKeptAsTyped(): Unit {
        var draft = newBodyEntryDraft(BodyPart.GIRTH, today, records, ',')
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "9a2,55см")
        assertEquals("92,5", draft.values[BodyMetric.CHEST])
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "92,5")
        assertTrue(BodyMetric.CHEST in draft.touched)
    }

    @Test
    fun dirtyComparesTypedValuesWithStoredRecords(): Unit {
        val withToday = records + listOf(
            BodyRecord(BodyMetric.CHEST, today, 915),
        )
        var draft = newBodyEntryDraft(BodyPart.GIRTH, today, withToday, ',')
        assertFalse(bodyEntryDirty(draft))
        // Typing the same value as stored is not a change.
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "91,5")
        assertFalse(bodyEntryDirty(draft))
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "91")
        assertTrue(bodyEntryDirty(draft))
        // Clearing a field that had a record is not a pending value.
        val cleared = bodyEntrySetText(draft, BodyMetric.CHEST, "")
        assertFalse(bodyEntryDirty(cleared))
        // A new value on a field without a record is a change.
        val added = bodyEntrySetText(draft, BodyMetric.WAIST, "71")
        assertTrue(bodyEntryDirty(added))
    }

    @Test
    fun saveValuesContainOnlyFilledFields(): Unit {
        var draft = newBodyEntryDraft(BodyPart.GIRTH, earlier, records, ',')
        draft = bodyEntrySetText(draft, BodyMetric.BICEPS_LEFT, "")
        assertEquals(
            mapOf(
                BodyMetric.CHEST to 920,
                BodyMetric.WAIST to 720,
                BodyMetric.BICEPS_RIGHT to 295,
            ),
            bodyEntrySaveValues(draft),
        )
        // The record of the cleared field is still stored on the day.
        assertEquals(290, draft.saved[BodyMetric.BICEPS_LEFT])
        assertFalse(bodyEntryDirty(draft))

        val changed = bodyEntrySetText(draft, BodyMetric.CHEST, "91,5")
        assertEquals(915, bodyEntrySaveValues(changed)[BodyMetric.CHEST])
        assertTrue(bodyEntryDirty(changed))
    }

    @Test
    fun entryInPoundsKeepsTheStoredGramsWhenUntouched(): Unit {
        val poundRecords = listOf(
            BodyRecord(BodyMetric.MUSCLE, earlier, 70_000),
            BodyRecord(BodyMetric.MUSCLE, today, 80_000),
            BodyRecord(BodyMetric.FAT, today, 250),
        )
        val draft = newBodyEntryDraft(
            BodyPart.COMPOSITION,
            today,
            poundRecords,
            ',',
            WeightUnit.LB,
        )
        // 80 kg is shown as 176,4 lb; without a change the stored grams stay.
        assertEquals("176,4", draft.values[BodyMetric.MUSCLE])
        assertEquals(80_000, draft.saved[BodyMetric.MUSCLE])
        assertFalse(bodyEntryDirty(draft))
        assertEquals(
            mapOf(BodyMetric.MUSCLE to 80_000, BodyMetric.FAT to 250),
            bodyEntrySaveValues(draft, WeightUnit.LB),
        )
        // Parsing the shown text alone would store slightly other grams.
        assertEquals(80_014, bodyEntryParsed("176,4", BodyMetric.MUSCLE, WeightUnit.LB))

        // A typed value saves the exact grams of the pounds text.
        val typed = bodyEntrySetText(draft, BodyMetric.MUSCLE, "176,5")
        assertTrue(bodyEntryDirty(typed))
        assertEquals(80_059, bodyEntrySaveValues(typed, WeightUnit.LB)[BodyMetric.MUSCLE])
        assertEquals(250, bodyEntrySaveValues(typed, WeightUnit.LB)[BodyMetric.FAT])

        // Typing the shown text back is not a change: the stored grams win again.
        val back = bodyEntrySetText(typed, BodyMetric.MUSCLE, "176,4")
        assertFalse(bodyEntryDirty(back))
        assertEquals(80_000, bodyEntrySaveValues(back, WeightUnit.LB)[BodyMetric.MUSCLE])
    }

    @Test
    fun typedKilogramsBackToOldTextSurviveAChangeToAnotherDay(): Unit {
        val dayRecords = listOf(
            BodyRecord(BodyMetric.WEIGHT, earlier, 80_000),
            BodyRecord(BodyMetric.WEIGHT, older, 82_000),
        )
        var draft = newBodyEntryDraft(BodyPart.BASIC, earlier, dayRecords, ',')
        assertEquals("80", draft.values[BodyMetric.WEIGHT])
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "81")
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "80")

        val moved = changeBodyEntryDay(draft, older, dayRecords, ',')
        assertEquals("80", moved.values[BodyMetric.WEIGHT])
        assertEquals("82", moved.opened[BodyMetric.WEIGHT])
        assertTrue(bodyEntryDirty(moved))
        assertEquals(80_000, bodyEntrySaveValues(moved)[BodyMetric.WEIGHT])
    }

    @Test
    fun typedPoundsBackToOldTextKeepTheTypedGramsOnAnotherDay(): Unit {
        val dayRecords = listOf(
            BodyRecord(BodyMetric.WEIGHT, earlier, 80_000),
            BodyRecord(BodyMetric.WEIGHT, older, 82_000),
        )
        var draft = newBodyEntryDraft(BodyPart.BASIC, earlier, dayRecords, ',', WeightUnit.LB)
        assertEquals("176,4", draft.values[BodyMetric.WEIGHT])
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "176,5")
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "176,4")

        val moved = changeBodyEntryDay(draft, older, dayRecords, ',', WeightUnit.LB)
        assertEquals("176,4", moved.values[BodyMetric.WEIGHT])
        assertEquals("180,8", moved.opened[BodyMetric.WEIGHT])
        assertTrue(bodyEntryDirty(moved))
        assertEquals(80_014, bodyEntrySaveValues(moved, WeightUnit.LB)[BodyMetric.WEIGHT])
    }

    @Test
    fun typedValueSurvivesAChangeToADayWithoutRecord(): Unit {
        val dayRecords = listOf(
            BodyRecord(BodyMetric.WEIGHT, earlier, 80_000),
            BodyRecord(BodyMetric.WEIGHT, older, 82_000),
        )
        var draft = newBodyEntryDraft(BodyPart.BASIC, earlier, dayRecords, ',')
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "80")

        val emptyDay = LocalDate(2026, 12, 17)
        val moved = changeBodyEntryDay(draft, emptyDay, dayRecords, ',')
        assertEquals("80", moved.values[BodyMetric.WEIGHT])
        assertNull(moved.opened[BodyMetric.WEIGHT])
        assertNull(moved.saved[BodyMetric.WEIGHT])
        assertTrue(bodyEntryDirty(moved))
        assertEquals(80_000, bodyEntrySaveValues(moved)[BodyMetric.WEIGHT])
    }

    @Test
    fun touchedTextEqualToTheNewDaysTextKeepsItsStoredGrams(): Unit {
        val dayRecords = listOf(
            BodyRecord(BodyMetric.WEIGHT, earlier, 80_000),
            BodyRecord(BodyMetric.WEIGHT, older, 82_000),
        )
        var draft = newBodyEntryDraft(BodyPart.BASIC, earlier, dayRecords, ',')
        draft = bodyEntrySetText(draft, BodyMetric.WEIGHT, "82")

        val moved = changeBodyEntryDay(draft, older, dayRecords, ',')
        assertEquals("82", moved.values[BodyMetric.WEIGHT])
        assertEquals("82", moved.opened[BodyMetric.WEIGHT])
        assertFalse(bodyEntryDirty(moved))
        assertEquals(82_000, bodyEntrySaveValues(moved)[BodyMetric.WEIGHT])
    }

    @Test
    fun markedDaysAndPreviousValuesUseOnlyThePart(): Unit {
        assertEquals(setOf(earlier, older), bodyMarkedDays(records, BodyPart.GIRTH))
        assertEquals(
            setOf(recent, earlier, older),
            bodyMarkedDays(records, BodyPart.COMPOSITION),
        )
        val weightOnly = listOf(BodyRecord(BodyMetric.WEIGHT, today, 68_000))
        assertTrue(bodyMarkedDays(weightOnly, BodyPart.GIRTH).isEmpty())
        assertNull(bodyPreviousValue(weightOnly, BodyMetric.CHEST, today))
    }

    @Test
    fun typedSeparatorTakesTheLanguageSeparator(): Unit {
        var draft = newBodyEntryDraft(BodyPart.GIRTH, today, records, ',')
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "91.5", ',')
        assertEquals("91,5", draft.values[BodyMetric.CHEST])
        draft = bodyEntrySetText(draft, BodyMetric.CHEST, "91,5", '.')
        assertEquals("91.5", draft.values[BodyMetric.CHEST])
        assertEquals(915, bodyEntryParsed(draft.values[BodyMetric.CHEST].orEmpty(), BodyMetric.CHEST))
    }
}
