package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.bodyPartScreen
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_title
import io.github.guluevruslan.bybb.ui.originTitle
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BodyPages(
    state: AppState,
    controller: BodyController,
    profile: BodyProfile,
    records: List<BodyRecord>,
    today: LocalDate,
    separator: Char,
    weightUnit: WeightUnit,
) {
    when (state.screen) {
        AppScreen.Body -> {
            BodyScreen(
                backTitle = originTitle(state.originOf(AppScreen.Body)),
                onBack = state::back,
                onPart = state::openBodyPart,
                onRecord = { part ->
                    state.openBodyEntry(
                        newBodyEntryDraft(part, today, records, separator, weightUnit),
                    )
                },
            )
        }

        AppScreen.BodyBasics,
        AppScreen.BodyComposition,
        AppScreen.BodyGirths,
        -> {
            val part = BodyPart.entries.first { bodyPartScreen(it) == state.screen }
            BodyPartScreen(
                part = part,
                state = bodyState(profile, records, today, separator, weightUnit),
                backTitle = stringResource(Res.string.body_title),
                onBack = state::back,
                onSex = {
                    state.openBodySheet(BodySheetState.sex(profile))
                },
                onBirthDate = {
                    state.openBodySheet(BodySheetState.birth(profile))
                },
                onHeight = {
                    state.openBodySheet(BodySheetState.height(profile, separator))
                },
                onMetric = { metric ->
                    if (bodyMetricHasRecords(records, metric)) {
                        state.openBodyMetric(metric)
                    } else {
                        state.openBodyMeasure(
                            newBodyMeasureDraft(metric, today, records, separator, weightUnit),
                        )
                    }
                },
                onRecord = if (part == BodyPart.BASIC) {
                    null
                } else {
                    {
                        state.openBodyEntry(
                            newBodyEntryDraft(part, today, records, separator, weightUnit),
                        )
                    }
                },
                modifier = Modifier.hiddenWhen(
                    state.body.sheet.sheet != BodySheet.NONE ||
                        state.body.measure != null,
                ),
            )
        }

        AppScreen.BodyEntry -> {
            val draft = state.body.entry
            if (draft != null) {
                BodyEntryScreen(
                    draft = draft,
                    records = records,
                    today = today,
                    decimalSeparator = separator,
                    backTitle = bodyBackTitle(state.bodyOrigin),
                    onBack = state::back,
                    onOpenDate = {
                        state.body.entry?.let { current ->
                            state.body.changeEntry(
                                current.copy(
                                    calendarOpen = true,
                                    calendarMonth = YearMonth.of(current.day),
                                ),
                            )
                        }
                    },
                    onField = { metric, text ->
                        state.body.entry?.let { current ->
                            state.body.changeEntry(
                                bodyEntrySetText(current, metric, text, separator),
                            )
                        }
                    },
                    onSave = {
                        state.body.entry?.let { current -> controller.saveEntry(current) }
                    },
                    modifier = Modifier.hiddenWhen(draft.ask || draft.calendarOpen),
                    unit = weightUnit,
                )
            }
        }

        AppScreen.BodyMetric -> {
            val metric = state.body.metric
            if (metric != null) {
                BodyMetricScreen(
                    metric = metric,
                    records = records,
                    today = today,
                    period = state.body.period,
                    selectedDay = state.body.day,
                    decimalSeparator = separator,
                    backTitle = bodyBackTitle(state.bodyOrigin),
                    onBack = state::back,
                    onPeriod = state::chooseBodyPeriod,
                    onSelectDay = state::selectBodyDay,
                    onAdd = {
                        state.openBodyMeasure(
                            newBodyMeasureDraft(metric, today, records, separator, weightUnit),
                        )
                    },
                    onEdit = { rowMetric, day ->
                        state.openBodyMeasure(
                            newBodyMeasureEdit(rowMetric, day, records, separator, weightUnit),
                        )
                    },
                    modifier = Modifier.hiddenWhen(
                        state.body.measure != null ||
                            state.body.sheet.sheet != BodySheet.NONE,
                    ),
                    unit = weightUnit,
                )
            }
        }

        else -> Unit
    }
}

/** The title of the screen below a body entry or metric page, shown as its back label. */
@Composable
private fun bodyBackTitle(origin: AppScreen): String {
    val body = stringResource(Res.string.body_title)
    val basic = stringResource(Res.string.body_basic)
    val composition = stringResource(Res.string.body_composition)
    val girth = stringResource(Res.string.body_girth)
    return when (origin) {
        AppScreen.BodyBasics -> basic
        AppScreen.BodyComposition -> composition
        AppScreen.BodyGirths -> girth
        else -> body
    }
}
