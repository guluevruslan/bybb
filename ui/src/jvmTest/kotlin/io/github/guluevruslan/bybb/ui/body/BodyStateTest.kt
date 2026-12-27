package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyProfile
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BodyStateTest {
    private val today = LocalDate(2026, 12, 22)

    private fun entry(ask: Boolean = false, calendarOpen: Boolean = false) = BodyEntryDraft(
        part = BodyPart.COMPOSITION,
        day = today,
        ask = ask,
        calendarOpen = calendarOpen,
    )

    private fun measure(calendarOpen: Boolean = false) = BodyMeasureDraft(
        metric = BodyMetric.WEIGHT,
        editing = false,
        day = today,
        calendarOpen = calendarOpen,
    )

    private fun sexSheet() = BodySheetState.sex(BodyProfile())

    @Test
    fun defaultsAreEmpty() {
        val state = BodyState()
        assertEquals(BodySheetState(), state.sheet)
        assertNull(state.entry)
        assertNull(state.metric)
        assertEquals(BodyPeriod.THREE_MONTHS, state.period)
        assertNull(state.day)
        assertNull(state.measure)
        assertFalse(state.overlayOpen)
    }

    @Test
    fun sheetOpensChangesAndCloses() {
        val state = BodyState()
        val first = sexSheet()
        state.changeSheet(first)
        assertEquals(BodySheetState(), state.sheet)

        state.openSheet(first)
        assertSame(first, state.sheet)
        assertTrue(state.overlayOpen)

        val changed = first.copy(input = "180")
        state.changeSheet(changed)
        assertSame(changed, state.sheet)

        val other = BodySheetState(sheet = BodySheet.HEIGHT, input = "175")
        state.openSheet(other)
        assertSame(changed, state.sheet)

        state.closeSheet()
        assertEquals(BodySheetState(), state.sheet)
        assertFalse(state.overlayOpen)
    }

    @Test
    fun entryOpensChangesAndCloses() {
        val state = BodyState()
        val first = entry()
        state.changeEntry(first)
        assertNull(state.entry)

        state.openEntry(first)
        assertSame(first, state.entry)

        val changed = first.copy(ask = true)
        state.changeEntry(changed)
        assertSame(changed, state.entry)

        val other = BodyEntryDraft(part = BodyPart.GIRTH, day = today)
        state.openEntry(other)
        assertSame(changed, state.entry)

        state.closeEntry()
        assertNull(state.entry)
        state.closeEntry()
        assertNull(state.entry)
    }

    @Test
    fun metricSetsAndClearsMetricPeriodAndDay() {
        val state = BodyState(day = today, period = BodyPeriod.YEAR)
        state.openMetric(BodyMetric.WEIGHT)
        assertEquals(BodyMetric.WEIGHT, state.metric)
        assertEquals(BodyPeriod.THREE_MONTHS, state.period)
        assertNull(state.day)

        state.selectDay(today)
        assertEquals(today, state.day)
        state.choosePeriod(BodyPeriod.ALL)
        assertEquals(BodyPeriod.ALL, state.period)
        assertNull(state.day)

        state.selectDay(today)
        state.closeMetric()
        assertNull(state.metric)
        assertEquals(BodyPeriod.THREE_MONTHS, state.period)
        assertNull(state.day)
    }

    @Test
    fun periodClearsTheDay() {
        val state = BodyState(
            metric = BodyMetric.WEIGHT,
            period = BodyPeriod.THREE_MONTHS,
            day = today,
        )
        state.choosePeriod(BodyPeriod.YEAR)
        assertEquals(BodyPeriod.YEAR, state.period)
        assertNull(state.day)
    }

    @Test
    fun measureOpensChangesAndCloses() {
        val state = BodyState()
        val first = measure()
        state.changeMeasure(first)
        assertNull(state.measure)

        state.openMeasure(first)
        assertSame(first, state.measure)
        assertTrue(state.overlayOpen)

        val changed = first.copy(calendarOpen = true)
        state.changeMeasure(changed)
        assertSame(changed, state.measure)

        val other = measure(calendarOpen = true)
        state.openMeasure(other)
        assertSame(changed, state.measure)

        state.closeMeasure()
        assertNull(state.measure)
        assertFalse(state.overlayOpen)
    }

    @Test
    fun resetClearsAllSixValues() {
        val state = BodyState(
            sheet = sexSheet(),
            entry = entry(),
            metric = BodyMetric.WEIGHT,
            period = BodyPeriod.YEAR,
            day = today,
            measure = measure(),
        )
        state.reset()
        assertEquals(BodySheetState(), state.sheet)
        assertNull(state.entry)
        assertNull(state.metric)
        assertEquals(BodyPeriod.THREE_MONTHS, state.period)
        assertNull(state.day)
        assertNull(state.measure)
        assertFalse(state.overlayOpen)
        assertFalse(state.backOverlay())
    }

    @Test
    fun overlayOpenWhenOnlyTheSheetOrTheMeasureIsOpen() {
        val withSheet = BodyState(sheet = sexSheet())
        assertTrue(withSheet.overlayOpen)

        val withMeasure = BodyState(measure = measure())
        assertTrue(withMeasure.overlayOpen)

        val withEntry = BodyState(entry = entry(ask = true, calendarOpen = true))
        assertFalse(withEntry.overlayOpen)
    }

    @Test
    fun backOverlayClosesInTheFullOrder() {
        val state = BodyState(
            sheet = sexSheet(),
            entry = entry(ask = true, calendarOpen = true),
            metric = BodyMetric.WEIGHT,
            day = today,
            measure = measure(calendarOpen = true),
        )

        assertTrue(state.backOverlay())
        assertEquals(measure(calendarOpen = false), state.measure)

        assertTrue(state.backOverlay())
        assertNull(state.measure)

        assertTrue(state.backOverlay())
        assertEquals(BodySheetState(), state.sheet)

        assertTrue(state.backOverlay())
        assertEquals(entry(ask = false, calendarOpen = true), state.entry)

        assertTrue(state.backOverlay())
        assertEquals(entry(ask = false, calendarOpen = false), state.entry)

        assertFalse(state.backOverlay())
        assertEquals(entry(ask = false, calendarOpen = false), state.entry)
        assertEquals(BodyMetric.WEIGHT, state.metric)
        assertEquals(today, state.day)
    }

    @Test
    fun backOverlayWithOnlyAnEntryClosesItsQuestionAndThenItsCalendar() {
        val state = BodyState(entry = entry(ask = false, calendarOpen = true))
        assertTrue(state.backOverlay())
        assertEquals(entry(ask = false, calendarOpen = false), state.entry)
        assertFalse(state.backOverlay())
    }
}
