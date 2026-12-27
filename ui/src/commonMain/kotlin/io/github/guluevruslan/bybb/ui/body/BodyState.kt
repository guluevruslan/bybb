package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import kotlinx.datetime.LocalDate

/**
 * The state of My body: the open sheet, the entry draft, the metric page
 * with its period and day, and the measurement sheet. It holds values only;
 * the stack of screens stays in AppState.
 */
@Stable
class BodyState(
    sheet: BodySheetState = BodySheetState(),
    entry: BodyEntryDraft? = null,
    metric: BodyMetric? = null,
    period: BodyPeriod = BodyPeriod.THREE_MONTHS,
    day: LocalDate? = null,
    measure: BodyMeasureDraft? = null,
) {
    var sheet: BodySheetState by mutableStateOf(sheet)
        private set

    var entry: BodyEntryDraft? by mutableStateOf(entry)
        private set

    var metric: BodyMetric? by mutableStateOf(metric)
        private set

    var period: BodyPeriod by mutableStateOf(period)
        private set

    var day: LocalDate? by mutableStateOf(day)
        private set

    var measure: BodyMeasureDraft? by mutableStateOf(measure)
        private set

    /** True while a sheet covers My body or a measurement is open. */
    val overlayOpen: Boolean
        get() = sheet.sheet != BodySheet.NONE || measure != null

    fun openSheet(sheet: BodySheetState) {
        if (this.sheet.sheet != BodySheet.NONE) return
        this.sheet = sheet
    }

    fun changeSheet(sheet: BodySheetState) {
        if (this.sheet.sheet == BodySheet.NONE) return
        this.sheet = sheet
    }

    fun closeSheet() {
        sheet = BodySheetState()
    }

    fun openEntry(entry: BodyEntryDraft) {
        if (this.entry != null) return
        this.entry = entry
    }

    fun changeEntry(entry: BodyEntryDraft) {
        if (this.entry == null) return
        this.entry = entry
    }

    fun closeEntry() {
        entry = null
    }

    fun openMetric(target: BodyMetric) {
        metric = target
        period = BodyPeriod.THREE_MONTHS
        day = null
    }

    fun closeMetric() {
        metric = null
        period = BodyPeriod.THREE_MONTHS
        day = null
    }

    fun choosePeriod(period: BodyPeriod) {
        this.period = period
        day = null
    }

    fun selectDay(day: LocalDate) {
        this.day = day
    }

    fun openMeasure(measure: BodyMeasureDraft) {
        if (this.measure != null) return
        this.measure = measure
    }

    fun changeMeasure(measure: BodyMeasureDraft) {
        if (this.measure == null) return
        this.measure = measure
    }

    fun closeMeasure() {
        measure = null
    }

    fun reset() {
        sheet = BodySheetState()
        entry = null
        metric = null
        period = BodyPeriod.THREE_MONTHS
        day = null
        measure = null
    }

    /**
     * Closes the top body overlay on Back: the calendar of the measurement,
     * the measurement, a sheet, the question of the entry, the calendar of
     * the entry. True when something was closed.
     */
    fun backOverlay(): Boolean {
        val currentMeasure = measure
        when {
            currentMeasure?.calendarOpen == true -> {
                measure = currentMeasure.copy(calendarOpen = false)
                return true
            }
            currentMeasure != null -> {
                measure = null
                return true
            }
            sheet.sheet != BodySheet.NONE -> {
                sheet = BodySheetState()
                return true
            }
            entry?.ask == true -> {
                entry = entry?.copy(ask = false)
                return true
            }
            entry?.calendarOpen == true -> {
                entry = entry?.copy(calendarOpen = false)
                return true
            }
            else -> return false
        }
    }
}
