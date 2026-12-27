package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.duration_seconds
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.reps_word
import io.github.guluevruslan.bybb.ui.generated.resources.result_reps
import io.github.guluevruslan.bybb.ui.generated.resources.set_distance
import io.github.guluevruslan.bybb.ui.generated.resources.unit_kilometers
import io.github.guluevruslan.bybb.ui.generated.resources.unit_meters
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Text of one set. Activities show time in seconds or rounded minutes instead of a clock. */
@Composable
fun setText(
    kind: SetKind,
    values: SetValues,
    activity: Boolean = false,
    unit: WeightUnit = LocalWeightUnit.current,
): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    if (activity) {
        val seconds = values.seconds ?: 0
        return if (seconds < 60) {
            stringResource(Res.string.duration_seconds, seconds)
        } else {
            val minutes = (seconds + 30) / 60
            pluralStringResource(Res.plurals.minutes_count, minutes, minutes)
        }
    }
    return when (kind) {
        SetKind.WEIGHT_REPS -> Format.set(values.weightGrams ?: 0, values.reps ?: 0, separator, unit)
        SetKind.REPS -> (values.reps ?: 0).toString()
        SetKind.TIME -> Format.duration(values.seconds ?: 0)
        SetKind.DISTANCE_TIME -> stringResource(
            Res.string.set_distance,
            distanceText(values.meters ?: 0),
            Format.duration(values.seconds ?: 0),
        )
    }
}

/** Text of the working sets of an item, joined with commas. */
@Composable
fun resultText(
    kind: SetKind,
    sets: List<WorkoutSet>,
    activity: Boolean = false,
    unit: WeightUnit = LocalWeightUnit.current,
): String {
    val working = sets.filter { !it.warmUp }
    if (working.isEmpty()) return ""
    if (
        !activity &&
        kind == SetKind.DISTANCE_TIME &&
        working.size > 1 &&
        working.all { it.values.meters == working.first().values.meters }
    ) {
        val meters = working.first().values.meters ?: 0
        val times = working
            .map { Format.duration(it.values.seconds ?: 0) }
            .joinToString(", ")
        return stringResource(Res.string.set_distance, distanceText(meters), times)
    }
    val joined = working
        .map { setText(kind, it.values, activity, unit) }
        .joinToString(", ")
    if (!activity && kind == SetKind.REPS) {
        val last = working.last().values.reps ?: 0
        val word = pluralStringResource(Res.plurals.reps_word, last)
        return stringResource(Res.string.result_reps, joined, word)
    }
    return joined
}

@Composable
private fun distanceText(meters: Int): String {
    if (meters < 1000) return stringResource(Res.string.unit_meters, meters)
    val separator = stringResource(Res.string.decimal_separator).first()
    return stringResource(Res.string.unit_kilometers, Format.thousandths(meters, separator))
}
