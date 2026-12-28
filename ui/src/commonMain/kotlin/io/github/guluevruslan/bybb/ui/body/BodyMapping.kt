package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.BodyUnit
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.age
import io.github.guluevruslan.bybb.core.body.change
import io.github.guluevruslan.bybb.core.body.latest
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_add
import io.github.guluevruslan.bybb.ui.generated.resources.body_age_years
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth_sub
import io.github.guluevruslan.bybb.ui.generated.resources.body_height
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_biceps
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_calf
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_chest
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_hips
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_neck
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_shoulders
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_thigh
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_waist
import io.github.guluevruslan.bybb.ui.generated.resources.body_hint_weight
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_left
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_left_f
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_left_m
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_right
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_right_f
import io.github.guluevruslan.bybb.ui.generated.resources.body_legend_right_m
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_biceps
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_biceps_left
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_biceps_right
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_calf
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_calf_left
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_calf_right
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_chest
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_fat
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_hips
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_muscle
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_neck
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_shoulders
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_sub
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_thigh
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_thigh_left
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_thigh_right
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_waist
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_water
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_weight
import io.github.guluevruslan.bybb.ui.generated.resources.body_pair_sub
import io.github.guluevruslan.bybb.ui.generated.resources.body_set
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_female
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_male
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_optional
import io.github.guluevruslan.bybb.ui.generated.resources.body_unit_cm
import io.github.guluevruslan.bybb.ui.generated.resources.body_unit_percent
import io.github.guluevruslan.bybb.ui.generated.resources.body_weight
import io.github.guluevruslan.bybb.ui.generated.resources.body_yesterday
import io.github.guluevruslan.bybb.ui.generated.resources.date_day_month_year
import io.github.guluevruslan.bybb.ui.generated.resources.months
import io.github.guluevruslan.bybb.ui.generated.resources.status_today
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

enum class BodyRowKind {
    SEX,
    BIRTH_DATE,
    HEIGHT,
    WEIGHT,
    METRIC,
}

data class BodyRow(
    val kind: BodyRowKind,
    val metric: BodyMetric?,
    val title: String,
    val subtitle: String,
    val value: String,
    val link: Boolean,
)

data class BodyPartState(
    val sex: BodyRow,
    val birthDate: BodyRow,
    val height: BodyRow,
    val weight: BodyRow,
    val composition: List<BodyRow>,
    val girth: List<BodyRow>,
    val compositionEmpty: Boolean,
    val girthEmpty: Boolean,
)

private val GirthSingles = listOf(
    BodyMetric.NECK,
    BodyMetric.SHOULDERS,
    BodyMetric.CHEST,
    BodyMetric.WAIST,
    BodyMetric.HIPS,
)

/** The value text of [metric] in its unit, without the unit itself. */
fun metricValueText(
    value: Int,
    metric: BodyMetric,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): String = BodyInput.format(value, metric, unit, decimalSeparator)

/** The change with a sign, converted from the exact difference in grams. */
fun signedChangeText(
    change: Int?,
    metric: BodyMetric,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): String? {
    if (change == null || change == 0) return null
    val sign = if (change > 0) "+" else "\u2212"
    val magnitude = if (change < 0) -change.toLong() else change.toLong()
    val text = BodyInput.format(magnitude.toInt(), metric, unit, decimalSeparator)
    return sign + text
}

/** '29,5 / 29' with '–' for a missing side. */
fun pairValueText(
    right: Int?,
    left: Int?,
    pair: BodyPair,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): String {
    val rightText = right?.let { BodyInput.format(it, pair.right, unit, decimalSeparator) } ?: "–"
    val leftText = left?.let { BodyInput.format(it, pair.left, unit, decimalSeparator) } ?: "–"
    return "$rightText / $leftText"
}

/** Height in centimetres from millimetres: 1680 -> '168', 1685 -> '168,5'. */
fun formatHeight(millimetres: Int, decimalSeparator: Char): String {
    val negative = millimetres < 0
    val abs = if (negative) -millimetres.toLong() else millimetres.toLong()
    val whole = abs / 10
    val fraction = (abs % 10).toInt()
    val sign = if (negative && abs != 0L) "-" else ""
    return if (fraction == 0) "$sign$whole" else "$sign$whole$decimalSeparator$fraction"
}

/**
 * Parses height text in centimetres into millimetres.
 * Accepts '.', ',' or no separator and at most one digit after the separator.
 */
fun parseHeightMillimetres(text: String): Int? {
    if (text.isEmpty()) return null
    val intPart = StringBuilder()
    val fracPart = StringBuilder()
    var seenSeparator = false
    for (c in text) {
        when {
            c in '0'..'9' -> if (seenSeparator) fracPart.append(c) else intPart.append(c)
            c == '.' || c == ',' -> {
                if (seenSeparator) return null
                seenSeparator = true
            }
            else -> return null
        }
    }
    if (intPart.length > 4 || (intPart.isEmpty() && fracPart.isEmpty())) return null
    if (fracPart.length > 1) return null
    val whole = if (intPart.isEmpty()) 0L else intPart.toString().toLongOrNull() ?: return null
    val fraction = if (fracPart.isEmpty()) 0L else (fracPart[0] - '0').toLong()
    val millimetres = whole * 10 + fraction
    if (millimetres > Int.MAX_VALUE) return null
    return millimetres.toInt()
}

/** Filters a height field while typing: digits and one separator, at most 5 digits. */
fun cleanHeightText(text: String, decimalSeparator: Char? = null): String =
    BodyInput.clean(text, decimalSeparator)

@Composable
fun bodyState(
    profile: BodyProfile,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): BodyPartState {
    val setText = stringResource(Res.string.body_set)
    val sexRow = BodyRow(
        kind = BodyRowKind.SEX,
        metric = null,
        title = stringResource(Res.string.body_sex),
        subtitle = stringResource(Res.string.body_sex_optional),
        value = sexText(profile.sex) ?: setText,
        link = profile.sex == null,
    )
    val birthRow = birthRow(profile, today, setText)
    val heightRow = BodyRow(
        kind = BodyRowKind.HEIGHT,
        metric = null,
        title = stringResource(Res.string.body_height),
        subtitle = "",
        value = profile.heightMillimetres?.let {
            "${formatHeight(it, decimalSeparator)} ${stringResource(Res.string.body_unit_cm)}"
        } ?: setText,
        link = profile.heightMillimetres == null,
    )
    val weightRow = weightRow(records, today, decimalSeparator, unit)
    val composition = listOfNotNull(
        metricRow(BodyMetric.FAT, records, today, decimalSeparator, unit),
        metricRow(BodyMetric.WATER, records, today, decimalSeparator, unit),
        metricRow(BodyMetric.MUSCLE, records, today, decimalSeparator, unit),
    )
    val girth = GirthSingles.mapNotNull { metricRow(it, records, today, decimalSeparator, unit) } +
        BodyPair.entries.mapNotNull { pairRow(it, records, today, decimalSeparator, unit) }
    val girthRecords = records.any { it.metric.part == BodyPart.GIRTH }
    return BodyPartState(
        sex = sexRow,
        birthDate = birthRow,
        height = heightRow,
        weight = weightRow,
        composition = composition,
        girth = girth,
        compositionEmpty = composition.isEmpty(),
        girthEmpty = !girthRecords,
    )
}

@Composable
private fun birthRow(profile: BodyProfile, today: LocalDate, setText: String): BodyRow {
    val birthDate = profile.birthDate
    if (birthDate == null) {
        return BodyRow(
            kind = BodyRowKind.BIRTH_DATE,
            metric = null,
            title = stringResource(Res.string.body_birth),
            subtitle = stringResource(Res.string.body_birth_sub),
            value = setText,
            link = true,
        )
    }
    val years = age(birthDate, today)
    return BodyRow(
        kind = BodyRowKind.BIRTH_DATE,
        metric = null,
        title = stringResource(Res.string.body_birth),
        subtitle = dayMonthYear(birthDate),
        value = pluralStringResource(Res.plurals.body_age_years, years, years),
        link = false,
    )
}

@Composable
private fun weightRow(
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    weightUnit: WeightUnit,
): BodyRow {
    val last = records.latest(BodyMetric.WEIGHT)
    val unit = unitText(BodyUnit.KILOGRAM, weightUnit)
    return if (last == null) {
        BodyRow(
            kind = BodyRowKind.WEIGHT,
            metric = BodyMetric.WEIGHT,
            title = stringResource(Res.string.body_weight),
            subtitle = "",
            value = stringResource(Res.string.body_add),
            link = true,
        )
    } else {
        val changeText = signedChangeText(
            records.change(BodyMetric.WEIGHT),
            BodyMetric.WEIGHT,
            decimalSeparator,
            weightUnit,
        )
        val sub = if (changeText == null) {
            formatDate(last.day, today)
        } else {
            stringResource(Res.string.body_metric_sub, formatDate(last.day, today), changeText)
        }
        BodyRow(
            kind = BodyRowKind.WEIGHT,
            metric = BodyMetric.WEIGHT,
            title = stringResource(Res.string.body_weight),
            subtitle = sub,
            value = "${metricValueText(last.value, BodyMetric.WEIGHT, decimalSeparator, weightUnit)} $unit",
            link = false,
        )
    }
}

@Composable
private fun metricRow(
    metric: BodyMetric,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    weightUnit: WeightUnit,
): BodyRow? {
    val last = records.latest(metric) ?: return null
    val changeText = signedChangeText(records.change(metric), metric, decimalSeparator, weightUnit)
    val date = formatDate(last.day, today)
    val sub = if (changeText == null) {
        date
    } else {
        stringResource(Res.string.body_metric_sub, date, changeText)
    }
    val unit = unitText(metric.unit, weightUnit)
    return BodyRow(
        kind = BodyRowKind.METRIC,
        metric = metric,
        title = metricName(metric),
        subtitle = sub,
        value = "${metricValueText(last.value, metric, decimalSeparator, weightUnit)} $unit",
        link = false,
    )
}

@Composable
private fun pairRow(
    pair: BodyPair,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    weightUnit: WeightUnit,
): BodyRow? {
    val right = records.latest(pair.right)
    val left = records.latest(pair.left)
    val last = listOfNotNull(right, left).maxByOrNull { it.day } ?: return null
    val unit = unitText(pair.right.unit, weightUnit)
    val value = pairValueText(right?.value, left?.value, pair, decimalSeparator, weightUnit)
    return BodyRow(
        kind = BodyRowKind.METRIC,
        metric = pair.right,
        title = metricName(pair.right),
        subtitle = stringResource(Res.string.body_pair_sub, formatDate(last.day, today)),
        value = "$value $unit",
        link = false,
    )
}

@Composable
private fun sexText(sex: Sex?): String? = when (sex) {
    Sex.FEMALE -> stringResource(Res.string.body_sex_female)
    Sex.MALE -> stringResource(Res.string.body_sex_male)
    null -> null
}

@Composable
internal fun metricName(metric: BodyMetric): String = when (metric) {
    BodyMetric.WEIGHT -> stringResource(Res.string.body_metric_weight)
    BodyMetric.FAT -> stringResource(Res.string.body_metric_fat)
    BodyMetric.WATER -> stringResource(Res.string.body_metric_water)
    BodyMetric.MUSCLE -> stringResource(Res.string.body_metric_muscle)
    BodyMetric.NECK -> stringResource(Res.string.body_metric_neck)
    BodyMetric.SHOULDERS -> stringResource(Res.string.body_metric_shoulders)
    BodyMetric.CHEST -> stringResource(Res.string.body_metric_chest)
    BodyMetric.WAIST -> stringResource(Res.string.body_metric_waist)
    BodyMetric.HIPS -> stringResource(Res.string.body_metric_hips)
    BodyMetric.BICEPS_RIGHT, BodyMetric.BICEPS_LEFT -> stringResource(Res.string.body_metric_biceps)
    BodyMetric.THIGH_RIGHT, BodyMetric.THIGH_LEFT -> stringResource(Res.string.body_metric_thigh)
    BodyMetric.CALF_RIGHT, BodyMetric.CALF_LEFT -> stringResource(Res.string.body_metric_calf)
}

/** The name of [metric] on the entry screen, right and left as separate rows. */
@Composable
internal fun entryMetricName(metric: BodyMetric): String = when (metric) {
    BodyMetric.BICEPS_RIGHT -> stringResource(Res.string.body_metric_biceps_right)
    BodyMetric.BICEPS_LEFT -> stringResource(Res.string.body_metric_biceps_left)
    BodyMetric.THIGH_RIGHT -> stringResource(Res.string.body_metric_thigh_right)
    BodyMetric.THIGH_LEFT -> stringResource(Res.string.body_metric_thigh_left)
    BodyMetric.CALF_RIGHT -> stringResource(Res.string.body_metric_calf_right)
    BodyMetric.CALF_LEFT -> stringResource(Res.string.body_metric_calf_left)
    else -> metricName(metric)
}

@Composable
internal fun unitText(unit: BodyUnit, weightUnit: WeightUnit = WeightUnit.KG): String = when (unit) {
    BodyUnit.KILOGRAM -> weightUnitLabel(weightUnit)
    BodyUnit.PERCENT -> stringResource(Res.string.body_unit_percent)
    BodyUnit.CENTIMETRE -> stringResource(Res.string.body_unit_cm)
}

@Composable
private fun dayMonthYear(date: LocalDate): String {
    val month = stringArrayResource(Res.array.months)[date.month.ordinal]
    return stringResource(Res.string.date_day_month_year, date.day, month, date.year)
}

/** 'Today', 'Yesterday' or the date without a leading zero. */
@Composable
internal fun bodyRelativeDate(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(Res.string.status_today)
    today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.body_yesterday)
    else -> formatDate(date, today)
}

/** The hint how to measure one metric. */
@Composable
internal fun bodyMetricHint(metric: BodyMetric): String = when (metric) {
    BodyMetric.WEIGHT -> stringResource(Res.string.body_hint_weight)
    BodyMetric.FAT, BodyMetric.WATER, BodyMetric.MUSCLE ->
        stringResource(Res.string.body_hint_composition)
    BodyMetric.NECK -> stringResource(Res.string.body_hint_neck)
    BodyMetric.SHOULDERS -> stringResource(Res.string.body_hint_shoulders)
    BodyMetric.CHEST -> stringResource(Res.string.body_hint_chest)
    BodyMetric.WAIST -> stringResource(Res.string.body_hint_waist)
    BodyMetric.HIPS -> stringResource(Res.string.body_hint_hips)
    BodyMetric.BICEPS_RIGHT, BodyMetric.BICEPS_LEFT ->
        stringResource(Res.string.body_hint_biceps)
    BodyMetric.THIGH_RIGHT, BodyMetric.THIGH_LEFT ->
        stringResource(Res.string.body_hint_thigh)
    BodyMetric.CALF_RIGHT, BodyMetric.CALF_LEFT ->
        stringResource(Res.string.body_hint_calf)
}

/** The legend labels of a pair: the right side first, then the left one. */
@Composable
internal fun bodyPairLegendLabels(pair: BodyPair): Pair<String, String> = when (pair) {
    BodyPair.BICEPS -> stringResource(Res.string.body_legend_right) to
        stringResource(Res.string.body_legend_left)
    BodyPair.THIGH -> stringResource(Res.string.body_legend_right_m) to
        stringResource(Res.string.body_legend_left_m)
    BodyPair.CALF -> stringResource(Res.string.body_legend_right_f) to
        stringResource(Res.string.body_legend_left_f)
}
