package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.ExerciseResult
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.Record
import io.github.guluevruslan.bybb.core.workout.records
import io.github.guluevruslan.bybb.core.workout.workoutTotals
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.summary_activities
import io.github.guluevruslan.bybb.ui.generated.resources.summary_finished
import io.github.guluevruslan.bybb.ui.generated.resources.summary_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.summary_record
import io.github.guluevruslan.bybb.ui.generated.resources.summary_record_weight
import io.github.guluevruslan.bybb.ui.generated.resources.summary_sets
import io.github.guluevruslan.bybb.ui.generated.resources.thousands_separator
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.home.firstFigureMove
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import io.github.guluevruslan.bybb.ui.workout.resultText
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

data class SummaryRow(
    val id: String,
    val name: String,
    val result: String,
)

data class SummaryState(
    val name: String,
    val color: ProgramColor,
    val whenText: String,
    val figure: FigureMove?,
    val number: String,
    val numberLabel: String,
    val kg: String?,
    val minutes: String,
    val minutesLabel: String,
    val records: List<String>,
    val rows: List<SummaryRow>,
    val note: String,
    val past: Boolean = false,
)

@Composable
fun summaryState(
    workout: FinishedWorkout,
    best: Map<String, Int>,
    library: ExerciseLibrary,
    language: String,
    today: LocalDate,
    fromHistory: Boolean = false,
    programMove: FigureMove? = null,
): SummaryState {
    val separator = stringResource(Res.string.decimal_separator).first()
    val thousands = stringResource(Res.string.thousands_separator)
    val unit = LocalWeightUnit.current
    val unknownName = stringResource(Res.string.unknown_exercise)
    val entries = workout.items.map { item ->
        library.display(item.exerciseId, language, unknownName, item.sets.map { it.values }) to item
    }
    val results = entries.map { (entry, item) ->
        ExerciseResult(
            exerciseId = item.exerciseId,
            kind = entry.kind,
            activity = entry.section == CatalogSection.ACTIVITY,
            sets = item.sets.map { LoggedSet(it.values, it.warmUp) },
        )
    }
    val totals = workoutTotals(results)
    val bestRecords = records(results, best)
    val activitiesOnly = totals.sets == 0 && totals.activities > 0
    val number = if (activitiesOnly) totals.activities.toString() else totals.sets.toString()
    val numberLabel = if (activitiesOnly) {
        pluralStringResource(Res.plurals.summary_activities, totals.activities)
    } else {
        pluralStringResource(Res.plurals.summary_sets, totals.sets)
    }
    val kg = if (totals.hasWeight) {
        val whole = unit.gramsToWholeUnits(totals.volumeGrams)
        groupDigits(whole, thousands)
    } else {
        null
    }
    val figureEntries = entries.filter { (_, item) -> item.sets.isNotEmpty() }
    val rows = entries.mapNotNull { (entry, item) ->
        if (item.sets.isEmpty()) return@mapNotNull null
        val activity = entry.section == CatalogSection.ACTIVITY
        val result = resultText(entry.kind, item.sets, activity)
            .ifEmpty { stringResource(Res.string.log_warm_up) }
        SummaryRow(
            id = item.id,
            name = entry.name,
            result = result,
        )
    }
    val recordLines = bestRecords.map { record ->
        val name = library.byId(record.exerciseId)?.name(language) ?: unknownName
        val current = recordValue(record, record.value, withUnit = true, separator, unit)
        val previous = recordValue(record, record.previous, withUnit = false, separator, unit)
        stringResource(Res.string.summary_record, name, current, previous)
    }
    val dateText = formatDate(workout.date, today)
    return SummaryState(
        name = workout.name,
        color = workout.color,
        whenText = if (fromHistory) dateText else stringResource(Res.string.summary_finished, dateText),
        figure = if (programMove != null) {
            programMove
        } else if (figureEntries.isEmpty()) {
            null
        } else {
            firstFigureMove(figureEntries.map { (entry, _) -> figureMove(entry.move) })
        },
        number = number,
        numberLabel = numberLabel,
        kg = kg,
        minutes = workout.minutes.toString(),
        minutesLabel = pluralStringResource(Res.plurals.summary_minutes, workout.minutes),
        records = recordLines,
        rows = rows,
        note = workout.note,
        past = fromHistory,
    )
}

@Composable
private fun recordValue(
    record: Record,
    value: Int,
    withUnit: Boolean,
    separator: Char,
    unit: WeightUnit,
): String = when (record.kind) {
    SetKind.WEIGHT_REPS -> {
        val weight = Format.weight(value, separator, unit)
        if (withUnit) {
            stringResource(Res.string.summary_record_weight, weight, weightUnitLabel(unit))
        } else {
            weight
        }
    }
    SetKind.REPS -> value.toString()
    SetKind.TIME -> Format.duration(value)
    SetKind.DISTANCE_TIME -> ""
}

/** Whole digits grouped by three, from the right. */
internal fun groupDigits(value: Long, separator: String): String {
    val digits = value.toString()
    val result = StringBuilder()
    for (index in digits.indices) {
        if (index > 0 && (digits.length - index) % 3 == 0) result.append(separator)
        result.append(digits[index])
    }
    return result.toString()
}
