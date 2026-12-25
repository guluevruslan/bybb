package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class BodyMetricDraftTest {
    private val today = LocalDate(2026, 12, 22)
    private val day18 = LocalDate(2026, 12, 18)
    private val day19 = LocalDate(2026, 12, 19)
    private val day21 = LocalDate(2026, 12, 21)

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, day18, 68_400),
        BodyRecord(BodyMetric.WEIGHT, day19, 68_000),
        BodyRecord(BodyMetric.WEIGHT, day21, 67_500),
        BodyRecord(BodyMetric.BICEPS_RIGHT, day18, 290),
        BodyRecord(BodyMetric.BICEPS_RIGHT, day19, 295),
        BodyRecord(BodyMetric.BICEPS_LEFT, day19, 290),
    )

    @Test
    fun prefillTakesTheDayThenTheLastBeforeIt() {
        val draft = newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ',')
        assertEquals(today, draft.day)
        assertFalse(draft.editing)
        assertEquals("67,5", draft.values[BodyMetric.WEIGHT])

        val onDay = changeBodyMeasureDay(draft, day21, records, ',')
        assertEquals("67,5", onDay.values[BodyMetric.WEIGHT])
        val before = changeBodyMeasureDay(draft, LocalDate(2026, 12, 20), records, ',')
        assertEquals("68", before.values[BodyMetric.WEIGHT])
        val empty = changeBodyMeasureDay(draft, LocalDate(2026, 12, 1), records, ',')
        assertEquals("67,5", empty.values[BodyMetric.WEIGHT])

        val noRecords = newBodyMeasureDraft(BodyMetric.WATER, today, records, ',')
        assertEquals("", noRecords.values[BodyMetric.WATER])
    }

    @Test
    fun editDraftStartsWithTheStoredValue() {
        val draft = newBodyMeasureEdit(BodyMetric.BICEPS_RIGHT, day19, records, ',')
        assertTrue(draft.editing)
        assertEquals(listOf(BodyMetric.BICEPS_RIGHT), draft.metrics)
        assertNull(draft.pair)
        assertEquals("29,5", draft.values[BodyMetric.BICEPS_RIGHT])
        assertEquals(mapOf(BodyMetric.BICEPS_RIGHT to 295), draft.saved)
    }

    @Test
    fun pairDraftNormalizesToTheRightSideAndHasBothRows() {
        val draft = newBodyMeasureDraft(BodyMetric.BICEPS_LEFT, today, records, ',')
        assertEquals(BodyMetric.BICEPS_RIGHT, draft.metric)
        assertEquals(BodyPair.BICEPS, draft.pair)
        assertEquals(
            listOf(BodyMetric.BICEPS_RIGHT, BodyMetric.BICEPS_LEFT),
            draft.metrics,
        )
        assertEquals("29,5", draft.values[BodyMetric.BICEPS_RIGHT])
        assertEquals("29", draft.values[BodyMetric.BICEPS_LEFT])

        val on18 = changeBodyMeasureDay(draft, day18, records, ',')
        assertEquals("29", on18.values[BodyMetric.BICEPS_RIGHT])
        assertEquals("29", on18.values[BodyMetric.BICEPS_LEFT])
    }

    @Test
    fun dayChangeKeepsTouchedRowsAndPrefillsTheRest() {
        var draft = newBodyMeasureDraft(BodyMetric.BICEPS_RIGHT, today, records, ',')
        draft = bodyMeasureSetText(draft, BodyMetric.BICEPS_RIGHT, "30")
        val next = changeBodyMeasureDay(draft, day18, records, ',')
        assertEquals("30", next.values[BodyMetric.BICEPS_RIGHT])
        assertEquals("29", next.values[BodyMetric.BICEPS_LEFT])
        assertFalse(next.calendarOpen)
    }

    @Test
    fun stepsUseTheMetricStepAndStayInsideTheRange() {
        var draft = newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ',')
        draft = changeBodyMeasureDay(draft, LocalDate(2026, 12, 20), records, ',')
        assertEquals("68", draft.values[BodyMetric.WEIGHT])
        assertEquals("68,1", bodyMeasureStep(draft, BodyMetric.WEIGHT, 1, ',').values[BodyMetric.WEIGHT])
        assertEquals("67,9", bodyMeasureStep(draft, BodyMetric.WEIGHT, -1, ',').values[BodyMetric.WEIGHT])

        val fat = bodyMeasureSetText(
            newBodyMeasureDraft(BodyMetric.FAT, today, records, ','),
            BodyMetric.FAT,
            "25",
        )
        assertEquals("25,1", bodyMeasureStep(fat, BodyMetric.FAT, 1, ',').values[BodyMetric.FAT])

        val chest = bodyMeasureSetText(
            newBodyMeasureDraft(BodyMetric.CHEST, today, records, ','),
            BodyMetric.CHEST,
            "92",
        )
        assertEquals("92,5", bodyMeasureStep(chest, BodyMetric.CHEST, 1, ',').values[BodyMetric.CHEST])

        val atMax = bodyMeasureSetText(
            newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ','),
            BodyMetric.WEIGHT,
            "400",
        )
        assertEquals("400", bodyMeasureStep(atMax, BodyMetric.WEIGHT, 1, ',').values[BodyMetric.WEIGHT])
        val atMin = bodyMeasureSetText(
            newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ','),
            BodyMetric.WEIGHT,
            "20",
        )
        assertEquals("20", bodyMeasureStep(atMin, BodyMetric.WEIGHT, -1, ',').values[BodyMetric.WEIGHT])

        val aboveMax = bodyMeasureSetText(
            newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ','),
            BodyMetric.WEIGHT,
            "450",
        )
        assertEquals("400", bodyMeasureStep(aboveMax, BodyMetric.WEIGHT, 1, ',').values[BodyMetric.WEIGHT])

        val empty = newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ',')
        val emptyDraft = bodyMeasureSetText(empty, BodyMetric.WEIGHT, "")
        assertEquals("20,1", bodyMeasureStep(emptyDraft, BodyMetric.WEIGHT, 1, ',').values[BodyMetric.WEIGHT])
        assertEquals("20", bodyMeasureStep(emptyDraft, BodyMetric.WEIGHT, -1, ',').values[BodyMetric.WEIGHT])
    }

    @Test
    fun saveValuesCountOnlyFilledRowsAndErrorsMarkBadNumbers() {
        var draft = newBodyMeasureDraft(BodyMetric.BICEPS_RIGHT, today, records, ',')
        assertEquals(
            mapOf(BodyMetric.BICEPS_RIGHT to 295, BodyMetric.BICEPS_LEFT to 290),
            bodyMeasureSaveValues(draft),
        )
        assertTrue(bodyMeasureMarkedDays(records, draft).containsAll(listOf(day18, day19)))

        draft = bodyMeasureSetText(draft, BodyMetric.BICEPS_LEFT, "")
        assertEquals(mapOf(BodyMetric.BICEPS_RIGHT to 295), bodyMeasureSaveValues(draft))
        assertFalse(bodyMeasureHasErrors(draft))

        draft = bodyMeasureSetText(draft, BodyMetric.BICEPS_LEFT, "99")
        assertTrue(bodyMeasureHasErrors(draft))
        assertTrue(bodyMeasureFieldError("99", BodyMetric.BICEPS_LEFT))
        assertTrue(bodyMeasureFieldError("abc", BodyMetric.BICEPS_LEFT))
        assertFalse(bodyMeasureFieldError("", BodyMetric.BICEPS_LEFT))
        assertFalse(bodyMeasureFieldError("29,5", BodyMetric.BICEPS_LEFT))

        assertEquals("", bodyMeasureSetText(draft, BodyMetric.BICEPS_LEFT, "x").values[BodyMetric.BICEPS_LEFT])
    }

    @Test
    fun pageHelpersUseThePairAndThePeriod() {
        assertEquals(BodyMetric.BICEPS_RIGHT, bodyPageTargetMetric(BodyMetric.BICEPS_LEFT))
        assertEquals(BodyMetric.WEIGHT, bodyPageTargetMetric(BodyMetric.WEIGHT))
        assertTrue(bodyMetricHasRecords(records, BodyMetric.BICEPS_LEFT))
        assertFalse(bodyMetricHasRecords(records, BodyMetric.WATER))
        assertEquals(day21, bodyMetricLatestDay(records, BodyMetric.WEIGHT))
        assertEquals(day19, bodyMetricLatestDay(records, BodyMetric.BICEPS_RIGHT))
    }
}
