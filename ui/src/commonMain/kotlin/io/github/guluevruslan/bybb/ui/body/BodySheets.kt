package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.cleanBirthDate
import io.github.guluevruslan.bybb.core.body.isValidHeight
import io.github.guluevruslan.bybb.core.body.parseBirthDate
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth_why
import io.github.guluevruslan.bybb.ui.generated.resources.body_error_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_error_height
import io.github.guluevruslan.bybb.ui.generated.resources.body_height
import io.github.guluevruslan.bybb.ui.generated.resources.body_unit_cm
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BodySheets(
    state: AppState,
    controller: BodyController,
    actions: BodyActions,
    records: () -> List<BodyRecord>,
    today: LocalDate,
    separator: Char,
    weightUnit: WeightUnit,
    writeSetting: (suspend () -> Unit, () -> Unit) -> Unit,
    settingsBusy: () -> Boolean,
) {
    val bodySheetDraft = state.body.sheet
    if (
        state.screen == AppScreen.BodyBasics &&
        bodySheetDraft.sheet != BodySheet.NONE
    ) {
        when (bodySheetDraft.sheet) {
            BodySheet.SEX -> {
                BodySexSheet(
                    draft = bodySheetDraft,
                    onSelect = { chosen ->
                        if (chosen == bodySheetDraft.sex) {
                            if (!settingsBusy()) state.body.closeSheet()
                        } else {
                            writeSetting(
                                { actions.setSex(chosen) },
                                state.body::closeSheet,
                            )
                        }
                    },
                    onClose = state::back,
                )
            }

            BodySheet.HEIGHT -> {
                BodyNumberSheet(
                    title = stringResource(Res.string.body_height),
                    text = bodySheetDraft.input,
                    unit = stringResource(Res.string.body_unit_cm),
                    hint = null,
                    error = if (bodySheetDraft.error) {
                        stringResource(Res.string.body_error_height)
                    } else {
                        null
                    },
                    fieldWidth = 140.dp,
                    keyboardType = KeyboardType.Decimal,
                    clean = { cleanHeightText(it, separator) },
                    onText = { raw ->
                        state.body.changeSheet(
                            bodySheetDraft.copy(
                                input = raw,
                                error = false,
                            ),
                        )
                    },
                    onSave = {
                        val value = if (bodySheetDraft.input.isEmpty()) {
                            null
                        } else {
                            parseHeightMillimetres(bodySheetDraft.input)
                                ?.takeIf(::isValidHeight)
                        }
                        if (bodySheetDraft.input.isNotEmpty() && value == null) {
                            state.body.changeSheet(bodySheetDraft.copy(error = true))
                        } else {
                            writeSetting(
                                { actions.setHeight(value) },
                                state.body::closeSheet,
                            )
                        }
                    },
                    onClose = state::back,
                )
            }

            BodySheet.BIRTH -> {
                val currentToday = { today }
                BodyNumberSheet(
                    title = stringResource(Res.string.body_birth),
                    text = bodySheetDraft.input,
                    unit = null,
                    hint = stringResource(Res.string.body_birth_why),
                    error = if (bodySheetDraft.error) {
                        stringResource(Res.string.body_error_birth)
                    } else {
                        null
                    },
                    fieldWidth = 230.dp,
                    keyboardType = KeyboardType.Number,
                    clean = ::cleanBirthDate,
                    onText = { raw ->
                        state.body.changeSheet(
                            bodySheetDraft.copy(
                                input = raw,
                                error = false,
                            ),
                        )
                    },
                    onSave = {
                        val value = if (bodySheetDraft.input.isEmpty()) {
                            null
                        } else {
                            parseBirthDate(bodySheetDraft.input, currentToday())
                        }
                        if (bodySheetDraft.input.isNotEmpty() && value == null) {
                            state.body.changeSheet(bodySheetDraft.copy(error = true))
                        } else {
                            writeSetting(
                                { actions.setBirthDate(value) },
                                state.body::closeSheet,
                            )
                        }
                    },
                    onClose = state::back,
                )
            }

            BodySheet.NONE -> Unit
        }
    }

    val bodyMeasureDraft = state.body.measure
    if (
        bodyMeasureDraft != null &&
        (
            state.screen == AppScreen.BodyBasics ||
                state.screen == AppScreen.BodyComposition ||
                state.screen == AppScreen.BodyGirths ||
                state.screen == AppScreen.BodyMetric
            )
    ) {
        val currentRecords = records()
        BodyMeasureSheet(
            draft = bodyMeasureDraft,
            records = currentRecords,
            today = today,
            decimalSeparator = separator,
            onDraft = state.body::changeMeasure,
            onOpenDate = {
                state.body.measure?.let { current ->
                    state.body.changeMeasure(
                        current.copy(
                            calendarOpen = true,
                            calendarMonth = YearMonth.of(current.day),
                        ),
                    )
                }
            },
            onSave = { controller.saveMeasure(bodyMeasureDraft) },
            onDelete = { controller.deleteMeasure(bodyMeasureDraft) },
            onClose = state::back,
            modifier = Modifier.hiddenWhen(bodyMeasureDraft.calendarOpen),
            unit = weightUnit,
        )
    }

    if (bodyMeasureDraft != null && bodyMeasureDraft.calendarOpen) {
        val currentRecords = records()
        DateSheet(
            today = today,
            selected = bodyMeasureDraft.day,
            marked = bodyMeasureMarkedDays(currentRecords, bodyMeasureDraft),
            month = bodyMeasureDraft.calendarMonth ?: YearMonth.of(bodyMeasureDraft.day),
            onMonth = { target ->
                state.body.measure?.let { current ->
                    state.body.changeMeasure(current.copy(calendarMonth = target))
                }
            },
            onSelect = { day ->
                state.body.measure?.let { current ->
                    state.body.changeMeasure(
                        changeBodyMeasureDay(current, day, currentRecords, separator, weightUnit),
                    )
                }
            },
            onClose = {
                state.body.measure?.let { current ->
                    state.body.changeMeasure(current.copy(calendarOpen = false))
                }
            },
        )
    }

    val bodyEntryDraft = state.body.entry
    if (
        state.screen == AppScreen.BodyEntry &&
        bodyEntryDraft != null &&
        bodyEntryDraft.calendarOpen
    ) {
        val currentRecords = records()
        DateSheet(
            today = today,
            selected = bodyEntryDraft.day,
            marked = bodyMarkedDays(currentRecords, bodyEntryDraft.part),
            month = bodyEntryDraft.calendarMonth ?: YearMonth.of(bodyEntryDraft.day),
            onMonth = { target ->
                state.body.entry?.let { current ->
                    state.body.changeEntry(current.copy(calendarMonth = target))
                }
            },
            onSelect = { day ->
                state.body.entry?.let { current ->
                    state.body.changeEntry(
                        changeBodyEntryDay(current, day, currentRecords, separator, weightUnit),
                    )
                }
            },
            onClose = {
                state.body.entry?.let { current ->
                    state.body.changeEntry(current.copy(calendarOpen = false))
                }
            },
        )
    }

    if (
        state.screen == AppScreen.BodyEntry &&
        bodyEntryDraft != null &&
        bodyEntryDraft.ask
    ) {
        BodyEntryAskSheet(
            onSave = {
                val current = state.body.entry
                if (current != null) {
                    state.body.changeEntry(current.copy(ask = false))
                    controller.saveEntry(current)
                }
            },
            onDiscard = { state.closeBodyEntry() },
            onClose = { state.back() },
        )
    }
}
