package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.HEIGHT_MAX_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.HEIGHT_MIN_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.age
import io.github.guluevruslan.bybb.core.body.latest
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Calculator
import io.github.guluevruslan.bybb.core.food.CalculatorInput
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.common.russianPlural
import kotlinx.datetime.LocalDate

/** The body values the calculator reads from My body. */
data class CalcParams(
    val sex: Sex? = null,
    val age: Int? = null,
    val heightMillimetres: Int? = null,
    val weightTenthsKg: Int? = null,
    val bodyFatTenthsPercent: Int? = null,
    val weightDay: LocalDate? = null,
    val bodyFatDay: LocalDate? = null,
    val weightGrams: Int? = null,
)

/** Reads the latest valid profile and body records for the calculator. */
fun calcParams(
    profile: BodyProfile,
    records: List<BodyRecord>,
    today: LocalDate,
): CalcParams {
    val years = profile.birthDate
        ?.let { age(it, today) }
        ?.takeIf { it in CalculatorInput.MIN_AGE_YEARS..CalculatorInput.MAX_AGE_YEARS }
    val height = profile.heightMillimetres
        ?.takeIf { it in HEIGHT_MIN_MILLIMETRES..HEIGHT_MAX_MILLIMETRES }
    val weightRecord = records.latest(BodyMetric.WEIGHT)
    val weightTenths = weightRecord
        ?.let { (it.value + 50) / 100 }
        ?.takeIf { it in CalculatorInput.MIN_WEIGHT_TENTHS..CalculatorInput.MAX_WEIGHT_TENTHS }
    val fatRecord = records.latest(BodyMetric.FAT)
    val fatTenths = fatRecord
        ?.value
        ?.takeIf { it in CalculatorInput.MIN_FAT_TENTHS..CalculatorInput.MAX_FAT_TENTHS }
    return CalcParams(
        sex = profile.sex,
        age = years,
        heightMillimetres = height,
        weightTenthsKg = weightTenths,
        bodyFatTenthsPercent = fatTenths,
        weightDay = if (weightTenths != null) weightRecord?.day else null,
        bodyFatDay = if (fatTenths != null) fatRecord?.day else null,
        weightGrams = if (weightTenths != null) weightRecord?.value else null,
    )
}

private fun decimalSeparator(language: String): Char = if (isRussian(language)) ',' else '.'

private fun weightUnitLabel(unit: WeightUnit, language: String): String = when (unit) {
    WeightUnit.KG -> if (isRussian(language)) "кг" else "kg"
    WeightUnit.LB -> "lb"
}

private fun weightTenthsInUnit(grams: Int, unit: WeightUnit): Int =
    when (unit) {
        WeightUnit.KG -> (grams + 50) / 100
        WeightUnit.LB -> ((unit.gramsToHundredths(grams.toLong()) + 5L) / 10L).toInt()
    }

private fun formatWeightGrams(grams: Int, unit: WeightUnit, language: String): String =
    BodyInput.format(grams, BodyMetric.WEIGHT, unit, decimalSeparator(language))

private fun tenthsKgAt(tenths: Int, unit: WeightUnit): Int {
    val grams = when (unit) {
        WeightUnit.KG -> tenths * 100L
        WeightUnit.LB -> unit.hundredthsToGrams(tenths * 10L)
    }
    return ((grams + 50L) / 100L).toInt()
}

internal fun calcWeightTenthsRange(unit: WeightUnit): IntRange {
    if (unit == WeightUnit.KG) {
        return CalculatorInput.MIN_WEIGHT_TENTHS..CalculatorInput.MAX_WEIGHT_TENTHS
    }
    var minTenths = (unit.gramsToHundredths(CalculatorInput.MIN_WEIGHT_TENTHS * 100L) / 10L).toInt()
    while (tenthsKgAt(minTenths, unit) < CalculatorInput.MIN_WEIGHT_TENTHS) minTenths += 1
    while (
        minTenths > 0 &&
        tenthsKgAt(minTenths - 1, unit) >= CalculatorInput.MIN_WEIGHT_TENTHS
    ) {
        minTenths -= 1
    }
    var maxTenths = (unit.gramsToHundredths(CalculatorInput.MAX_WEIGHT_TENTHS * 100L) / 10L).toInt()
    while (tenthsKgAt(maxTenths, unit) > CalculatorInput.MAX_WEIGHT_TENTHS) maxTenths -= 1
    while (tenthsKgAt(maxTenths + 1, unit) <= CalculatorInput.MAX_WEIGHT_TENTHS) maxTenths += 1
    return minTenths..maxTenths
}

internal fun defaultCalcWeightTenths(unit: WeightUnit): Int =
    weightTenthsInUnit(DEFAULT_CALC_WEIGHT_TENTHS * 100, unit)

/** Parses weight text in [unit] into grams; null when broken or outside the calculator limits. */
internal fun parseCalcWeightGrams(text: String, unit: WeightUnit = WeightUnit.KG): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val grams = BodyInput.parse(trimmed, BodyMetric.WEIGHT, unit) ?: return null
    val tenthsKg = (grams + 50) / 100
    if (tenthsKg !in CalculatorInput.MIN_WEIGHT_TENTHS..CalculatorInput.MAX_WEIGHT_TENTHS) {
        return null
    }
    return grams
}

/** Copies the parameters into the manual form fields. */
fun calcSeed(
    profile: BodyProfile,
    records: List<BodyRecord>,
    today: LocalDate,
    language: String,
    unit: WeightUnit = WeightUnit.KG,
): CalcSeed {
    val params = calcParams(profile, records, today)
    return CalcSeed(
        sex = params.sex,
        ageText = params.age?.toString() ?: "",
        heightText = params.heightMillimetres?.let { formatTenths(it, language) } ?: "",
        weightText = params.weightGrams
            ?.let { formatWeightGrams(it, unit, language) }
            ?: "",
        bodyFatText = params.bodyFatTenthsPercent
            ?.let { formatTenths(it, language) }
            ?: "",
    )
}

private data class CalcValues(
    val sex: Sex?,
    val age: Int?,
    val heightMillimetres: Int?,
    val weightTenthsKg: Int?,
    val bodyFatTenthsPercent: Int?,
    val goalTenthsKg: Int?,
    val weightDay: LocalDate?,
    val bodyFatDay: LocalDate?,
    val goalInvalid: Boolean,
    val bodyFatInvalid: Boolean = false,
    val weightGrams: Int? = null,
    val goalGrams: Int? = null,
)

private fun calcValues(
    calc: CalcUi,
    params: CalcParams,
    unit: WeightUnit,
): CalcValues {
    if (calc.source == CalcSource.HAND) {
        val age = parseCalcAge(calc.ageText)
        val height = parseCalcHeightMm(calc.heightText)
        val weightGrams = parseCalcWeightGrams(calc.weightText, unit)
        val weight = weightGrams?.let { (it + 50) / 100 }
        val bodyFatText = calc.bodyFatText.trim()
        val bodyFat = parseCalcBodyFatTenths(bodyFatText)
        val goalText = calc.goalWeightText.trim()
        val goalGrams = if (goalText.isEmpty()) {
            weightGrams
        } else {
            parseCalcWeightGrams(goalText, unit)
        }
        val goal = goalGrams?.let { (it + 50) / 100 }
        return CalcValues(
            sex = calc.sex,
            age = age,
            heightMillimetres = height,
            weightTenthsKg = weight,
            bodyFatTenthsPercent = bodyFat,
            goalTenthsKg = goal,
            weightDay = null,
            bodyFatDay = null,
            goalInvalid = goalText.isNotEmpty() && goalGrams == null,
            bodyFatInvalid = bodyFatText.isNotEmpty() && bodyFat == null,
            weightGrams = weightGrams,
            goalGrams = goalGrams,
        )
    }
    val weightGrams = params.weightGrams
        ?: params.weightTenthsKg?.let { it * 100 }
    val goalText = calc.goalWeightText.trim()
    val goalGrams = if (goalText.isEmpty()) {
        weightGrams
    } else {
        parseCalcWeightGrams(goalText, unit)
    }
    val goalTenths = if (goalText.isEmpty()) {
        params.weightTenthsKg
    } else {
        goalGrams?.let { (it + 50) / 100 }
    }
    return CalcValues(
        sex = params.sex,
        age = params.age,
        heightMillimetres = params.heightMillimetres,
        weightTenthsKg = params.weightTenthsKg,
        bodyFatTenthsPercent = params.bodyFatTenthsPercent,
        goalTenthsKg = goalTenths,
        weightDay = params.weightDay,
        bodyFatDay = params.bodyFatDay,
        goalInvalid = goalText.isNotEmpty() && goalGrams == null,
        weightGrams = weightGrams,
        goalGrams = goalGrams,
    )
}

/**
 * The body values written when a manual result is applied: only the values that differ
 * from [params], or null outside manual mode or when nothing changed. The weight is
 * written as the exact value typed in [unit], and an untouched seed is not written.
 */
fun calcBodyWrite(
    calc: CalcUi,
    params: CalcParams,
    today: LocalDate,
    unit: WeightUnit = WeightUnit.KG,
    language: String = "ru",
): BodyWrite? {
    if (calc.source != CalcSource.HAND) return null
    val sex = calc.sex?.takeIf { it != params.sex }
    val age = parseCalcAge(calc.ageText)
    val birthDate = if (age != null && age != params.age) birthDateForAge(age, today) else null
    val height = parseCalcHeightMm(calc.heightText)
        ?.takeIf { it != params.heightMillimetres }
    val weightText = calc.weightText.trim()
    val typedGrams = parseCalcWeightGrams(weightText, unit)
    val shownText = params.weightGrams?.let { formatWeightGrams(it, unit, language) }
    val untouched = weightText.isEmpty() ||
        (shownText != null && weightText.replace(',', '.') == shownText.replace(',', '.'))
    val weight = if (untouched || typedGrams == params.weightGrams) {
        null
    } else {
        typedGrams
    }
    val bodyFatText = calc.bodyFatText.trim()
    val typedFat = parseCalcBodyFatTenths(bodyFatText)
    val shownFatText = params.bodyFatTenthsPercent?.let { formatTenths(it, language) }
    val fatUntouched = bodyFatText.isEmpty() ||
        (shownFatText != null && bodyFatText.replace(',', '.') == shownFatText.replace(',', '.'))
    val bodyFat = if (fatUntouched || typedFat == params.bodyFatTenthsPercent) {
        null
    } else {
        typedFat
    }
    val write = BodyWrite(
        sex = sex,
        birthDate = birthDate,
        heightMillimetres = height,
        weightGrams = weight,
        bodyFatTenthsPercent = bodyFat,
        bodyDay = if (weight != null || bodyFat != null) today else null,
    )
    if (
        write.sex == null &&
        write.birthDate == null &&
        write.heightMillimetres == null &&
        write.weightGrams == null &&
        write.bodyFatTenthsPercent == null
    ) {
        return null
    }
    return write
}

/** One chip of the calculator. */
data class CalcOption<T>(
    val value: T,
    val label: String,
    val selected: Boolean,
)

/** One formula row of the calculator. */
data class CalcFormulaRow(
    val formula: Formula,
    val title: String,
    val subtitle: String,
    val selected: Boolean,
    val enabled: Boolean,
)

/** The result block of the calculator. */
data class CalcResultView(
    val macros: Macros,
    val targetText: String,
    val macrosText: String,
    val goalText: String,
    val restingText: String,
    val limitedText: String?,
)

/** Everything the calculator screen shows. */
data class CalcView(
    val parentTitle: String,
    val title: String,
    val sourceTitle: String,
    val sourceChips: List<CalcOption<CalcSource>>,
    val paramsCardTitle: String?,
    val paramsCardSubtitle: String?,
    val sexChips: List<CalcOption<Sex>>,
    val age: StepField?,
    val height: StepField?,
    val weight: StepField?,
    val bodyFat: StepField?,
    val goal: StepField,
    val showUpdateParams: Boolean,
    val updateParamsText: String,
    val updateParams: Boolean,
    val problem: String?,
    val activityTitle: String,
    val activityChips: List<CalcOption<Activity>>,
    val tempoTitle: String,
    val tempoChips: List<CalcOption<CalcTempo>>,
    val formulaTitle: String,
    val formulaRows: List<CalcFormulaRow>,
    val guideText: String,
    val minorNote: String?,
    val result: CalcResultView?,
    val takeText: String,
    val canTake: Boolean,
)

private fun calcStepField(
    label: String,
    value: String,
    placeholder: String,
    suffix: String?,
    language: String,
): StepField {
    val ru = isRussian(language)
    return StepField(
        label = label,
        labelHint = null,
        value = value,
        placeholder = placeholder,
        suffix = suffix ?: "",
        lessLabel = "$label: ${if (ru) "меньше" else "less"}",
        moreLabel = "$label: ${if (ru) "больше" else "more"}",
        inputLabel = "$label, ${if (ru) "число" else "number"}",
    )
}

private fun ageYearsText(age: Int, language: String): String =
    if (isRussian(language)) {
        "$age ${russianPlural(age, "год", "года", "лет")}"
    } else if (age == 1) {
        "1 year"
    } else {
        "$age years"
    }

private fun weeksText(weeks: Int, language: String): String =
    if (isRussian(language)) {
        "$weeks ${russianPlural(weeks, "неделя", "недели", "недель")}"
    } else if (weeks == 1) {
        "1 week"
    } else {
        "$weeks weeks"
    }

private val RU_MONTHS_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

private val EN_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private fun dayMonthText(day: LocalDate, today: LocalDate, language: String): String {
    val month = day.month.ordinal
    return if (isRussian(language)) {
        val base = "${day.day} ${RU_MONTHS_GENITIVE[month]}"
        if (day.year == today.year) base else "$base ${day.year}"
    } else {
        val base = "${EN_MONTHS[month]} ${day.day}"
        if (day.year == today.year) base else "$base, ${day.year}"
    }
}

private fun calcSummaryText(
    values: CalcValues,
    language: String,
    unit: WeightUnit,
): String {
    val ru = isRussian(language)
    val parts = mutableListOf<String>()
    values.sex?.let {
        parts += if (ru) {
            if (it == Sex.FEMALE) "Женщина" else "Мужчина"
        } else {
            if (it == Sex.FEMALE) "Female" else "Male"
        }
    }
    values.age?.let { parts += ageYearsText(it, language) }
    values.heightMillimetres?.let {
        parts += "${formatTenths(it, language)} ${if (ru) "см" else "cm"}"
    }
    values.weightGrams?.let {
        parts += "${formatWeightGrams(it, unit, language)} ${weightUnitLabel(unit, language)}"
    }
    if (parts.isEmpty()) return if (ru) "Нет данных" else "No data"
    return parts.joinToString(", ")
}

private fun calcDatesText(values: CalcValues, today: LocalDate, language: String): String? {
    val ru = isRussian(language)
    val weightDay = values.weightDay
    val fatDay = values.bodyFatDay
    val fat = values.bodyFatTenthsPercent
    val weightDate = weightDay?.let { dayMonthText(it, today, language) }
    val fatDate = fatDay?.let { dayMonthText(it, today, language) }
    return when {
        weightDay != null && fatDay != null && fat != null -> {
            val weightPart = if (ru) "Вес" else "Weight"
            val fatPart = if (ru) {
                "процент жира (${formatTenths(fat, language)}%)"
            } else {
                "body fat (${formatTenths(fat, language)}%)"
            }
            val from = if (ru) "от" else "from"
            if (weightDay == fatDay) {
                if (ru) {
                    "Вес и процент жира (${formatTenths(fat, language)}%) $from $weightDate"
                } else {
                    "Weight and body fat (${formatTenths(fat, language)}%) $from $weightDate"
                }
            } else {
                "$weightPart $from $weightDate, $fatPart $from $fatDate"
            }
        }
        weightDate != null -> {
            if (ru) "Вес от $weightDate" else "Weight from $weightDate"
        }
        fatDate != null && fat != null -> {
            if (ru) {
                "Процент жира (${formatTenths(fat, language)}%) от $fatDate"
            } else {
                "Body fat (${formatTenths(fat, language)}%) from $fatDate"
            }
        }
        else -> null
    }
}

private fun calcMacrosText(macros: Macros, language: String): String {
    val names = shortMacroNames(language)
    return "${names.first}\u00A0${macros.protein}  " +
        "${names.second}\u00A0${macros.fat}  " +
        "${names.third}\u00A0${macros.carbs}"
}

private fun calcGoalText(
    goalGrams: Int,
    weeks: Int?,
    language: String,
    unit: WeightUnit,
): String {
    val goal = "${formatWeightGrams(goalGrams, unit, language)} " +
        weightUnitLabel(unit, language)
    if (weeks == null) {
        return if (isRussian(language)) "Цель $goal" else "Goal $goal"
    }
    return if (isRussian(language)) {
        "Цель $goal примерно через ${weeksText(weeks, language)}"
    } else {
        "Goal $goal in about ${weeksText(weeks, language)}"
    }
}

private fun calcRestingText(restingKcal: Int, maintainKcal: Int, language: String): String {
    val ru = isRussian(language)
    val resting = if (ru) "Покой" else "Resting"
    val maintain = if (ru) "Поддержание" else "Maintaining"
    return "$resting ${kcalText(restingKcal, language)} · " +
        "$maintain ${kcalText(maintainKcal, language)}"
}

/** The calculator screen as mapping from its state, body parameters and language. */
fun calcView(
    calc: CalcUi,
    params: CalcParams,
    today: LocalDate,
    language: String,
    unit: WeightUnit = WeightUnit.KG,
): CalcView {
    val ru = isRussian(language)
    val hand = calc.source == CalcSource.HAND
    val values = calcValues(calc, params, unit)
    val katchEnabled = values.bodyFatTenthsPercent != null
    val formula = if (calc.formula == Formula.KATCH && !katchEnabled) {
        Formula.MIFFLIN
    } else {
        calc.formula
    }

    val requiredMissing = mutableListOf<String>()
    if (values.sex == null) requiredMissing += if (ru) "пол" else "sex"
    if (values.age == null) {
        requiredMissing += if (hand) {
            if (ru) "возраст" else "age"
        } else {
            if (ru) "дата рождения" else "date of birth"
        }
    }
    if (values.heightMillimetres == null) requiredMissing += if (ru) "рост" else "height"
    if (values.weightTenthsKg == null) requiredMissing += if (ru) "вес" else "weight"

    val goalLabel = if (ru) "желаемый вес" else "goal weight"
    val problem = when {
        requiredMissing.isNotEmpty() && hand ->
            "${if (ru) "Заполните" else "Fill in"}: ${requiredMissing.joinToString(", ")}"
        requiredMissing.isNotEmpty() ->
            if (ru) {
                "В «Состоянии тела» не хватает: ${requiredMissing.joinToString(", ")}"
            } else {
                "Missing in My body: ${requiredMissing.joinToString(", ")}"
            }
        values.bodyFatInvalid ->
            if (ru) "Проверьте процент жира" else "Check body fat"
        values.goalInvalid ->
            if (ru) "Проверьте $goalLabel" else "Check the $goalLabel"
        else -> null
    }

    val input = if (
        values.sex != null &&
        values.age != null &&
        values.heightMillimetres != null &&
        values.weightTenthsKg != null &&
        values.goalTenthsKg != null &&
        !values.bodyFatInvalid
    ) {
        runCatching {
            CalculatorInput(
                sex = values.sex,
                ageYears = values.age,
                heightMillimetres = values.heightMillimetres,
                weightTenthsKg = values.weightTenthsKg,
                bodyFatTenthsPercent = values.bodyFatTenthsPercent,
                activity = calc.activity,
                formula = formula,
                goalWeightTenthsKg = values.goalTenthsKg,
                tempoHundredthsKgPerWeek = calc.tempo.hundredthsKgPerWeek,
            )
        }.getOrNull()
    } else {
        null
    }
    val result = input?.let { runCatching { Calculator.calculate(it) }.getOrNull() }
    val goalGrams = values.goalGrams
    val resultView = if (result != null && goalGrams != null) {
        CalcResultView(
            macros = result.macros,
            targetText = kcalText(result.targetKcal, language),
            macrosText = calcMacrosText(result.macros, language),
            goalText = calcGoalText(goalGrams, result.weeks, language, unit),
            restingText = calcRestingText(result.restingKcal, result.maintainKcal, language),
            limitedText = if (result.limited) {
                if (ru) "Ниже покоя норма не опускается" else "The norm does not go below resting"
            } else {
                null
            },
        )
    } else {
        null
    }

    val unitLabel = weightUnitLabel(unit, language)
    val goalPlaceholder = values.weightGrams
        ?.let { formatWeightGrams(it, unit, language) }
        ?: "0"
    val goalField = calcStepField(
        label = if (ru) "Желаемый вес" else "Goal weight",
        value = calc.goalWeightText,
        placeholder = goalPlaceholder,
        suffix = unitLabel,
        language = language,
    )

    val paramsCardTitle = if (hand) null else calcSummaryText(values, language, unit)
    val paramsCardSubtitle = if (hand) null else calcDatesText(values, today, language)

    return CalcView(
        parentTitle = if (ru) "Ваша норма" else "Your norm",
        title = if (ru) "Калькулятор" else "Calculator",
        sourceTitle = if (ru) "Откуда взять данные" else "Data source",
        sourceChips = listOf(
            CalcOption(
                CalcSource.PARAMS,
                if (ru) "Состояние тела" else "My body",
                calc.source == CalcSource.PARAMS,
            ),
            CalcOption(
                CalcSource.HAND,
                if (ru) "Ввести вручную" else "Enter manually",
                calc.source == CalcSource.HAND,
            ),
        ),
        paramsCardTitle = paramsCardTitle,
        paramsCardSubtitle = paramsCardSubtitle,
        sexChips = if (hand) {
            listOf(
                CalcOption(Sex.FEMALE, if (ru) "Женщина" else "Female", calc.sex == Sex.FEMALE),
                CalcOption(Sex.MALE, if (ru) "Мужчина" else "Male", calc.sex == Sex.MALE),
            )
        } else {
            emptyList()
        },
        age = if (hand) {
            calcStepField(
                label = if (ru) "Возраст" else "Age",
                value = calc.ageText,
                placeholder = "0",
                suffix = null,
                language = language,
            )
        } else {
            null
        },
        height = if (hand) {
            calcStepField(
                label = if (ru) "Рост" else "Height",
                value = calc.heightText,
                placeholder = "0",
                suffix = if (ru) "см" else "cm",
                language = language,
            )
        } else {
            null
        },
        weight = if (hand) {
            calcStepField(
                label = if (ru) "Вес" else "Weight",
                value = calc.weightText,
                placeholder = "0",
                suffix = unitLabel,
                language = language,
            )
        } else {
            null
        },
        bodyFat = if (hand) {
            calcStepField(
                label = if (ru) "Процент жира" else "Body fat",
                value = calc.bodyFatText,
                placeholder = "–",
                suffix = "%",
                language = language,
            )
        } else {
            null
        },
        goal = goalField,
        showUpdateParams = hand,
        updateParamsText = if (ru) "Обновить и в «Состоянии тела»" else "Update My body too",
        updateParams = calc.updateParams,
        problem = problem,
        activityTitle = if (ru) "Активность" else "Activity",
        activityChips = Activity.entries.map { activity ->
            val label = when (activity) {
                Activity.LOW -> if (ru) "Низкая" else "Low"
                Activity.LIGHT -> if (ru) "Лёгкая" else "Light"
                Activity.MEDIUM -> if (ru) "Средняя" else "Medium"
                Activity.HIGH -> if (ru) "Высокая" else "High"
            }
            CalcOption(activity, label, calc.activity == activity)
        },
        tempoTitle = if (ru) "Темп" else "Pace",
        tempoChips = CalcTempo.entries.map { tempo ->
            val label = when (tempo) {
                CalcTempo.SLOW -> if (ru) "Спокойный" else "Slow"
                CalcTempo.NORMAL -> if (ru) "Обычный" else "Normal"
                CalcTempo.FAST -> if (ru) "Быстрый" else "Fast"
            }
            CalcOption(tempo, label, calc.tempo == tempo)
        },
        formulaTitle = if (ru) "Формула" else "Formula",
        formulaRows = Formula.entries.map { item ->
            val title = when (item) {
                Formula.MIFFLIN -> if (ru) "Миффлин – Сан-Жеор" else "Mifflin – St Jeor"
                Formula.HARRIS -> if (ru) "Харрис – Бенедикт" else "Harris – Benedict"
                Formula.KATCH -> if (ru) "Кетч – МакАрдл" else "Katch – McArdle"
            }
            val subtitle = when (item) {
                Formula.MIFFLIN -> if (ru) "Подходит большинству" else "Fits most people"
                Formula.HARRIS -> if (ru) "Старая и самая известная" else "Old and best known"
                Formula.KATCH -> when {
                    !katchEnabled && !hand ->
                        if (ru) {
                            "В «Состоянии тела» нет процента жира"
                        } else {
                            "No body fat in My body"
                        }
                    else -> if (ru) "Если известен процент жира" else "If body fat is known"
                }
            }
            CalcFormulaRow(
                formula = item,
                title = title,
                subtitle = subtitle,
                selected = formula == item,
                enabled = item != Formula.KATCH || katchEnabled,
            )
        },
        guideText = if (ru) {
            "Белки и жиры считаются от веса: 1,8 и 0,9 г на кг, а при снижении от желаемого веса. " +
                "Углеводы получают остаток калорий, не меньше 25%. Это ориентир, а не назначение врача. " +
                "Во время беременности и до 18 лет норму лучше подобрать со специалистом."
        } else {
            "Protein and fat are 1.8 and 0.9 g per kg of weight, or of the goal weight when losing weight. " +
                "Carbs take the rest of the calories, at least 25%. This is a guide, not medical advice. " +
                "During pregnancy and under 18, it is better to choose a norm with a specialist."
        },
        minorNote = if (result?.minor == true) {
            if (ru) {
                "Расчёт для взрослых. Если вам меньше 18 лет, норму лучше подобрать с врачом."
            } else {
                "The calculation is for adults. Under 18, please choose a norm with a doctor."
            }
        } else {
            null
        },
        result = resultView,
        takeText = if (ru) "Взять эту норму" else "Take this norm",
        canTake = resultView != null,
    )
}
