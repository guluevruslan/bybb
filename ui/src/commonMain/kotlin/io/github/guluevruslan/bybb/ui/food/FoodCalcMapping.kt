package io.github.guluevruslan.bybb.ui.food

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
import kotlinx.datetime.LocalDate

/** The body values the calculator reads from My parameters. */
data class CalcParams(
    val sex: Sex? = null,
    val age: Int? = null,
    val heightMillimetres: Int? = null,
    val weightTenthsKg: Int? = null,
    val bodyFatTenthsPercent: Int? = null,
    val weightDay: LocalDate? = null,
    val bodyFatDay: LocalDate? = null,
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
    )
}

/** Copies the parameters into the manual form fields. */
fun calcSeed(
    profile: BodyProfile,
    records: List<BodyRecord>,
    today: LocalDate,
    language: String,
): CalcSeed {
    val params = calcParams(profile, records, today)
    return CalcSeed(
        sex = params.sex,
        ageText = params.age?.toString() ?: "",
        heightText = params.heightMillimetres?.let { formatTenths(it, language) } ?: "",
        weightText = params.weightTenthsKg?.let { formatTenths(it, language) } ?: "",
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
)

private fun calcValues(calc: CalcUi, params: CalcParams): CalcValues {
    if (calc.source == CalcSource.HAND) {
        val age = parseCalcAge(calc.ageText)
        val height = parseCalcHeightMm(calc.heightText)
        val weight = parseCalcWeightTenths(calc.weightText)
        val goalText = calc.goalWeightText.trim()
        val goal = if (goalText.isEmpty()) weight else parseCalcWeightTenths(goalText)
        return CalcValues(
            sex = calc.sex,
            age = age,
            heightMillimetres = height,
            weightTenthsKg = weight,
            bodyFatTenthsPercent = null,
            goalTenthsKg = goal,
            weightDay = null,
            bodyFatDay = null,
            goalInvalid = goalText.isNotEmpty() && goal == null,
        )
    }
    val goalText = calc.goalWeightText.trim()
    val goal = if (goalText.isEmpty()) {
        params.weightTenthsKg
    } else {
        parseCalcWeightTenths(goalText)
    }
    return CalcValues(
        sex = params.sex,
        age = params.age,
        heightMillimetres = params.heightMillimetres,
        weightTenthsKg = params.weightTenthsKg,
        bodyFatTenthsPercent = params.bodyFatTenthsPercent,
        goalTenthsKg = goal,
        weightDay = params.weightDay,
        bodyFatDay = params.bodyFatDay,
        goalInvalid = goalText.isNotEmpty() && goal == null,
    )
}

/**
 * The body values written when a manual result is applied: only the values that differ
 * from [params], or null outside manual mode or when nothing changed.
 */
fun calcBodyWrite(calc: CalcUi, params: CalcParams, today: LocalDate): BodyWrite? {
    if (calc.source != CalcSource.HAND) return null
    val sex = calc.sex?.takeIf { it != params.sex }
    val age = parseCalcAge(calc.ageText)
    val birthDate = if (age != null && age != params.age) birthDateForAge(age, today) else null
    val height = parseCalcHeightMm(calc.heightText)
        ?.takeIf { it != params.heightMillimetres }
    val weight = parseCalcWeightTenths(calc.weightText)
        ?.takeIf { it != params.weightTenthsKg }
    val write = BodyWrite(
        sex = sex,
        birthDate = birthDate,
        heightMillimetres = height,
        weightGrams = weight?.let { it * 100 },
        weightDay = if (weight != null) today else null,
    )
    if (
        write.sex == null &&
        write.birthDate == null &&
        write.heightMillimetres == null &&
        write.weightGrams == null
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

private fun russianForms(count: Int, one: String, few: String, many: String): String {
    val lastTwo = count % 100
    val last = count % 10
    return when {
        lastTwo in 11..14 -> many
        last == 1 -> one
        last in 2..4 -> few
        else -> many
    }
}

private fun ageYearsText(age: Int, language: String): String =
    if (isRussian(language)) {
        "$age ${russianForms(age, "год", "года", "лет")}"
    } else if (age == 1) {
        "1 year"
    } else {
        "$age years"
    }

private fun weeksText(weeks: Int, language: String): String =
    if (isRussian(language)) {
        "$weeks ${russianForms(weeks, "неделя", "недели", "недель")}"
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

private fun calcSummaryText(values: CalcValues, language: String): String {
    val ru = isRussian(language)
    val parts = mutableListOf<String>()
    values.sex?.let { parts += if (ru) (if (it == Sex.FEMALE) "Женщина" else "Мужчина") else (if (it == Sex.FEMALE) "Female" else "Male") }
    values.age?.let { parts += ageYearsText(it, language) }
    values.heightMillimetres?.let {
        parts += "${formatTenths(it, language)} ${if (ru) "см" else "cm"}"
    }
    values.weightTenthsKg?.let {
        parts += "${formatTenths(it, language)} ${if (ru) "кг" else "kg"}"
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

private fun calcGoalText(goalTenthsKg: Int, weeks: Int?, language: String): String {
    val goal = "${formatTenths(goalTenthsKg, language)} ${if (isRussian(language)) "кг" else "kg"}"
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
): CalcView {
    val ru = isRussian(language)
    val hand = calc.source == CalcSource.HAND
    val values = calcValues(calc, params)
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
                "В «Моих параметрах» не хватает: ${requiredMissing.joinToString(", ")}"
            } else {
                "Missing in My parameters: ${requiredMissing.joinToString(", ")}"
            }
        values.goalInvalid ->
            if (ru) "Проверьте $goalLabel" else "Check the $goalLabel"
        else -> null
    }

    val input = if (
        values.sex != null &&
        values.age != null &&
        values.heightMillimetres != null &&
        values.weightTenthsKg != null &&
        values.goalTenthsKg != null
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
    val goalTenths = values.goalTenthsKg
    val resultView = if (result != null && goalTenths != null) {
        CalcResultView(
            macros = result.macros,
            targetText = kcalText(result.targetKcal, language),
            macrosText = calcMacrosText(result.macros, language),
            goalText = calcGoalText(goalTenths, result.weeks, language),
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

    val goalPlaceholder = values.weightTenthsKg?.let { formatTenths(it, language) } ?: "0"
    val goalField = calcStepField(
        label = if (ru) "Желаемый вес" else "Goal weight",
        value = calc.goalWeightText,
        placeholder = goalPlaceholder,
        suffix = if (ru) "кг" else "kg",
        language = language,
    )

    val paramsCardTitle = if (hand) null else calcSummaryText(values, language)
    val paramsCardSubtitle = if (hand) null else calcDatesText(values, today, language)

    return CalcView(
        parentTitle = if (ru) "Ваша норма" else "Your norm",
        title = if (ru) "Калькулятор" else "Calculator",
        sourceTitle = if (ru) "Откуда взять данные" else "Data source",
        sourceChips = listOf(
            CalcOption(
                CalcSource.PARAMS,
                if (ru) "Мои параметры" else "My parameters",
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
                suffix = if (ru) "кг" else "kg",
                language = language,
            )
        } else {
            null
        },
        goal = goalField,
        showUpdateParams = hand,
        updateParamsText = if (ru) "Обновить и в моих параметрах" else "Update My parameters too",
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
                Formula.KATCH -> if (ru) "Если известен процент жира" else "If body fat is known"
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
            "Это ориентир, а не назначение врача. Во время беременности и до 18 лет " +
                "норму лучше подобрать со специалистом."
        } else {
            "This is a guide, not medical advice. During pregnancy and under 18, " +
                "it is better to choose a norm with a specialist."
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
