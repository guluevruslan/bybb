package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import kotlinx.datetime.LocalDate

/** Texts shown as messages of the body writes. */
data class BodyMessages(
    val checkMarked: String,
    val enterNumber: String,
    val saved: String,
    val measureNumberNeeded: String,
    val measureNumberInvalid: String,
    val deleted: String,
)

/**
 * Validates and writes body records: the entry screen, the measurement sheet
 * and the delete button of the sheet. One busy flag blocks a second tap for
 * all three writes.
 */
internal class BodyController(
    private val state: AppState,
    private val actions: () -> BodyActions,
    private val writer: WriteRunner,
    private val messages: () -> BodyMessages,
    private val showMessage: (String) -> Unit,
    private val today: () -> LocalDate,
    private val unit: () -> WeightUnit,
    private val records: () -> List<BodyRecord>,
) {
    private val busy = BusyFlag()

    fun saveEntry(draft: BodyEntryDraft) {
        if (busy.on) return
        val weightUnit = unit()
        if (bodyEntryHasErrors(draft, weightUnit)) {
            showMessage(messages().checkMarked)
            return
        }
        val values = bodyEntrySaveValues(draft, weightUnit)
        if (values.isEmpty()) {
            showMessage(messages().enterNumber)
            return
        }
        val day = today()
        writer.launch(
            busy,
            write = { actions().save(draft.day, values, day) },
            after = {
                if (state.screen == AppScreen.BodyEntry && state.body.entry != null) {
                    state.closeBodyEntry()
                }
                showMessage(messages().saved)
            },
        )
    }

    fun saveMeasure(draft: BodyMeasureDraft) {
        if (busy.on) return
        if (bodyMeasureFilledTexts(draft).isEmpty()) {
            showMessage(messages().measureNumberNeeded)
            return
        }
        val weightUnit = unit()
        if (bodyMeasureHasErrors(draft, weightUnit)) {
            showMessage(messages().measureNumberInvalid)
            return
        }
        val values = bodyMeasureSaveValues(draft, weightUnit)
        if (values.isEmpty()) {
            showMessage(messages().measureNumberInvalid)
            return
        }
        val day = today()
        writer.launch(
            busy,
            write = { actions().save(draft.day, values, day) },
            after = {
                val current = state.body.measure
                if (
                    current != null &&
                    current.metric == draft.metric &&
                    current.editing == draft.editing &&
                    current.day == draft.day
                ) {
                    state.body.closeMeasure()
                }
                showMessage(messages().saved)
            },
        )
    }

    fun deleteMeasure(draft: BodyMeasureDraft) {
        if (busy.on) return
        if (!draft.editing) return
        val metric = draft.metric
        val day = draft.day
        writer.launch(
            busy,
            write = { actions().delete(metric, day) },
            after = {
                val current = state.body.measure
                if (
                    current != null &&
                    current.metric == metric &&
                    current.editing &&
                    current.day == day
                ) {
                    state.body.closeMeasure()
                }
                val pageMetric = state.body.metric
                if (state.screen == AppScreen.BodyMetric && pageMetric != null) {
                    val remaining = records().filterNot {
                        it.metric == metric && it.day == day
                    }
                    if (!bodyMetricHasRecords(remaining, pageMetric)) {
                        state.closeBodyMetric()
                    }
                }
                showMessage(messages().deleted)
            },
        )
    }
}
