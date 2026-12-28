package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Calculator
import io.github.guluevruslan.bybb.core.food.CalculatorInput
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodCalcMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private val profile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 1, 19),
        heightMillimetres = 1680,
    )

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2025, 12, 1), 70000),
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 1, 19), 68000),
        BodyRecord(BodyMetric.FAT, LocalDate(2026, 1, 19), 250),
    )

    private fun paramsCalc(
        source: CalcSource = CalcSource.PARAMS,
        formula: Formula = Formula.MIFFLIN,
        tempo: CalcTempo = CalcTempo.NORMAL,
        goal: String = "62",
    ) = CalcUi(
        origin = CalcOrigin.SETUP,
        source = source,
        sex = Sex.FEMALE,
        ageText = "30",
        heightText = "168",
        weightText = "68",
        goalWeightText = goal,
        activity = Activity.LIGHT,
        tempo = tempo,
        formula = formula,
    )

    @Test
    fun paramsReadLatestValidRecordsWithDates() {
        val params = calcParams(profile, records, today)
        assertEquals(Sex.FEMALE, params.sex)
        assertEquals(30, params.age)
        assertEquals(1680, params.heightMillimetres)
        assertEquals(680, params.weightTenthsKg)
        assertEquals(250, params.bodyFatTenthsPercent)
        assertEquals(LocalDate(2026, 1, 19), params.weightDay)
        assertEquals(LocalDate(2026, 1, 19), params.bodyFatDay)

        // Records outside the calculator limits count as missing.
        val bad = listOf(
            BodyRecord(BodyMetric.WEIGHT, today, 20000),
            BodyRecord(BodyMetric.FAT, today, 750),
        )
        val empty = calcParams(BodyProfile(), bad, today)
        assertNull(empty.sex)
        assertNull(empty.age)
        assertNull(empty.heightMillimetres)
        assertNull(empty.weightTenthsKg)
        assertNull(empty.bodyFatTenthsPercent)
        assertNull(empty.weightDay)
        assertNull(empty.bodyFatDay)
    }

    @Test
    fun seedCopiesParametersIntoTextFields() {
        val seed = calcSeed(profile, records, today, "ru")
        assertEquals(Sex.FEMALE, seed.sex)
        assertEquals("30", seed.ageText)
        assertEquals("168", seed.heightText)
        assertEquals("68", seed.weightText)
        assertEquals("25", seed.bodyFatText)
        val empty = calcSeed(BodyProfile(), emptyList(), today, "ru")
        assertNull(empty.sex)
        assertEquals("", empty.ageText)
        assertEquals("", empty.heightText)
        assertEquals("", empty.weightText)
        assertEquals("", empty.bodyFatText)
    }

    @Test
    fun viewFromParametersShowsCardResultAndWeeks() {
        val view = calcView(paramsCalc(), calcParams(profile, records, today), today, "ru")
        assertEquals("Ваша норма", view.parentTitle)
        assertEquals("Калькулятор", view.title)
        assertEquals("Женщина, 30 лет, 168 см, 68 кг", view.paramsCardTitle)
        assertEquals("Вес и процент жира (25%) от 19 января", view.paramsCardSubtitle)
        assertNull(view.problem)
        assertEquals("Взять эту норму", view.takeText)
        assertTrue(view.canTake)
        assertNull(view.minorNote)
        val result = assertNotNull(view.result)
        assertEquals(Macros(122, 61, 95), result.macros)
        assertEquals("1\u00A0419\u00A0ккал", result.targetText)
        assertEquals("Б\u00A0122  Ж\u00A061  У\u00A095", result.macrosText)
        assertEquals("Цель 62 кг примерно через 13 недель", result.goalText)
        assertEquals(
            "Покой 1\u00A0419\u00A0ккал · Поддержание 1\u00A0951\u00A0ккал",
            result.restingText,
        )
        assertEquals("Ниже покоя норма не опускается", result.limitedText)
        val mifflin = view.formulaRows.first { it.formula == Formula.MIFFLIN }
        val katch = view.formulaRows.first { it.formula == Formula.KATCH }
        assertTrue(mifflin.selected)
        assertTrue(katch.enabled)
        assertFalse(katch.selected)
        assertEquals("Миффлин – Сан-Жеор", mifflin.title)
        assertEquals("Подходит большинству", mifflin.subtitle)
        assertEquals("Кетч – МакАрдл", katch.title)
        assertEquals("Если известен процент жира", katch.subtitle)
    }

    @Test
    fun viewInEnglishUsesEnglishTexts() {
        val view = calcView(paramsCalc(), calcParams(profile, records, today), today, "en")
        assertEquals("Your norm", view.parentTitle)
        assertEquals("Calculator", view.title)
        assertEquals("Female, 30 years, 168 cm, 68 kg", view.paramsCardTitle)
        assertEquals("Weight and body fat (25%) from January 19", view.paramsCardSubtitle)
        val result = assertNotNull(view.result)
        assertEquals("1,419\u00A0kcal", result.targetText)
        assertEquals("P\u00A0122  F\u00A061  C\u00A095", result.macrosText)
        assertEquals("Goal 62 kg in about 13 weeks", result.goalText)
        assertEquals("Resting 1,419\u00A0kcal · Maintaining 1,951\u00A0kcal", result.restingText)
        assertEquals("The norm does not go below resting", result.limitedText)
        assertEquals("Take this norm", view.takeText)
        assertEquals("Slow", view.tempoChips.first().label)
    }

    @Test
    fun handCalculationMatchesParameters() {
        val view = calcView(paramsCalc(source = CalcSource.HAND), CalcParams(), today, "ru")
        assertNull(view.paramsCardTitle)
        assertNull(view.problem)
        assertEquals(2, view.sexChips.size)
        assertNotNull(view.age)
        assertNotNull(view.height)
        assertNotNull(view.weight)
        assertTrue(view.showUpdateParams)
        assertTrue(view.updateParams)
        assertEquals("Обновить и в «Состоянии тела»", view.updateParamsText)
        val result = assertNotNull(view.result)
        assertEquals("1\u00A0419\u00A0ккал", result.targetText)
        assertEquals("Ниже покоя норма не опускается", result.limitedText)
        assertEquals(Macros(122, 61, 95), result.macros)
        // Body fat is unknown in the manual form, so Katch-McArdle is dimmed.
        val katch = view.formulaRows.first { it.formula == Formula.KATCH }
        assertFalse(katch.enabled)
        assertFalse(katch.selected)
    }

    @Test
    fun missingDataIsNamedAndBlocksTheResult() {
        val params = calcView(paramsCalc(), CalcParams(), today, "ru")
        assertEquals("Нет данных", params.paramsCardTitle)
        assertNull(params.paramsCardSubtitle)
        assertEquals("В «Состоянии тела» не хватает: пол, дата рождения, рост, вес", params.problem)
        assertNull(params.result)
        assertFalse(params.canTake)
        val katch = params.formulaRows.first { it.formula == Formula.KATCH }
        assertFalse(katch.enabled)
        assertTrue(params.formulaRows.first { it.formula == Formula.MIFFLIN }.selected)

        val hand = calcView(
            paramsCalc(source = CalcSource.HAND).copy(ageText = "", heightText = "", weightText = ""),
            CalcParams(),
            today,
            "ru",
        )
        assertEquals("Заполните: возраст, рост, вес", hand.problem)
        assertNull(hand.result)
        assertFalse(hand.canTake)

        // An unknown sex selects no chip and is named as missing.
        val noSex = calcView(
            paramsCalc(source = CalcSource.HAND).copy(sex = null),
            CalcParams(),
            today,
            "ru",
        )
        assertEquals("Заполните: пол", noSex.problem)
        assertNull(noSex.result)
        assertTrue(noSex.sexChips.none { it.selected })

        val badGoal = calcView(paramsCalc(goal = "999"), calcParams(profile, records, today), today, "ru")
        assertEquals("Проверьте желаемый вес", badGoal.problem)
        assertNull(badGoal.result)

        val en = calcView(paramsCalc(), CalcParams(), today, "en")
        assertEquals("Missing in My body: sex, date of birth, height, weight", en.problem)
    }

    @Test
    fun katchIsDimmedWithoutFatAndUsedWithIt() {
        val noFat = records.filterNot { it.metric == BodyMetric.FAT }
        val dimmed = calcView(
            paramsCalc(formula = Formula.KATCH),
            calcParams(profile, noFat, today),
            today,
            "ru",
        )
        val katch = dimmed.formulaRows.first { it.formula == Formula.KATCH }
        assertFalse(katch.enabled)
        assertFalse(katch.selected)
        assertEquals("В «Состоянии тела» нет процента жира", katch.subtitle)
        assertTrue(dimmed.formulaRows.first { it.formula == Formula.MIFFLIN }.selected)
        assertEquals("1\u00A0419\u00A0ккал", assertNotNull(dimmed.result).targetText)

        val dimmedEn = calcView(
            paramsCalc(formula = Formula.KATCH),
            calcParams(profile, noFat, today),
            today,
            "en",
        )
        assertEquals(
            "No body fat in My body",
            dimmedEn.formulaRows.first { it.formula == Formula.KATCH }.subtitle,
        )

        val enabled = calcView(
            paramsCalc(formula = Formula.KATCH),
            calcParams(profile, records, today),
            today,
            "ru",
        )
        val katchOn = enabled.formulaRows.first { it.formula == Formula.KATCH }
        assertTrue(katchOn.enabled)
        assertTrue(katchOn.selected)
        assertFalse(enabled.formulaRows.first { it.formula == Formula.MIFFLIN }.selected)
        val result = assertNotNull(enabled.result)
        assertEquals("1\u00A0473\u00A0ккал", result.targetText)
        assertEquals(Macros(122, 61, 108), result.macros)
        assertNull(result.limitedText)
    }

    @Test
    fun tempoChoicesChangeTargetAndWeeks() {
        assertEquals(25, CalcTempo.SLOW.hundredthsKgPerWeek)
        assertEquals(50, CalcTempo.NORMAL.hundredthsKgPerWeek)
        assertEquals(75, CalcTempo.FAST.hundredthsKgPerWeek)

        val slow = calcView(
            paramsCalc(tempo = CalcTempo.SLOW),
            calcParams(profile, records, today),
            today,
            "ru",
        )
        val result = assertNotNull(slow.result)
        assertEquals("1\u00A0676\u00A0ккал", result.targetText)
        assertEquals("Цель 62 кг примерно через 24 недели", result.goalText)
        assertNull(result.limitedText)

        // The fast pace is stopped by resting, so the limited line is shown.
        val fast = calcView(
            paramsCalc(tempo = CalcTempo.FAST),
            calcParams(profile, records, today),
            today,
            "ru",
        )
        val fastResult = assertNotNull(fast.result)
        assertEquals("1\u00A0419\u00A0ккал", fastResult.targetText)
        assertEquals("Ниже покоя норма не опускается", fastResult.limitedText)
    }

    @Test
    fun emptyGoalMeansCurrentWeightAndNoWeeks() {
        val view = calcView(
            paramsCalc(goal = ""),
            calcParams(profile, records, today),
            today,
            "ru",
        )
        val result = assertNotNull(view.result)
        assertEquals("1\u00A0951\u00A0ккал", result.targetText)
        assertEquals("Цель 68 кг", result.goalText)
        assertNull(result.limitedText)
    }

    @Test
    fun datesOnDifferentDaysAreNamedSeparately() {
        val other = listOf(
            BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 1, 19), 68000),
            BodyRecord(BodyMetric.FAT, LocalDate(2026, 2, 3), 250),
        )
        val view = calcView(paramsCalc(), calcParams(profile, other, today), today, "ru")
        assertEquals("Вес от 19 января, процент жира (25%) от 3 февраля", view.paramsCardSubtitle)
        val onlyWeight = calcView(
            paramsCalc(),
            calcParams(profile, records.filterNot { it.metric == BodyMetric.FAT }, today),
            today,
            "ru",
        )
        assertEquals("Вес от 19 января", onlyWeight.paramsCardSubtitle)
    }

    @Test
    fun datesOfAnotherYearShowTheYear() {
        val old = listOf(
            BodyRecord(BodyMetric.WEIGHT, LocalDate(2025, 1, 19), 68000),
            BodyRecord(BodyMetric.FAT, LocalDate(2025, 2, 3), 250),
        )
        val view = calcView(paramsCalc(), calcParams(profile, old, today), today, "ru")
        assertEquals(
            "Вес от 19 января 2025, процент жира (25%) от 3 февраля 2025",
            view.paramsCardSubtitle,
        )
        val onlyWeight = calcView(
            paramsCalc(),
            calcParams(profile, old.filterNot { it.metric == BodyMetric.FAT }, today),
            today,
            "en",
        )
        assertEquals("Weight from January 19, 2025", onlyWeight.paramsCardSubtitle)
    }

    @Test
    fun minorAgeShowsTheAdultNote() {
        val minorProfile = profile.copy(birthDate = LocalDate(2009, 1, 1))
        val view = calcView(paramsCalc(), calcParams(minorProfile, records, today), today, "ru")
        assertNotNull(view.result)
        assertEquals(
            "Расчёт для взрослых. Если вам меньше 18 лет, норму лучше подобрать с врачом.",
            view.minorNote,
        )
        val adult = calcView(paramsCalc(), calcParams(profile, records, today), today, "ru")
        assertNull(adult.minorNote)
    }

    @Test
    fun inputHelpersCleanParseAndStep() {
        assertEquals("123", cleanCalcInt("12a34"))
        assertEquals("42", cleanCalcInt(" 4 2 "))
        assertEquals(30, parseCalcAge("30"))
        assertNull(parseCalcAge("9"))
        assertNull(parseCalcAge("121"))
        assertNull(parseCalcAge(""))
        assertEquals(1680, parseCalcHeightMm("168"))
        assertEquals(1685, parseCalcHeightMm("168,5"))
        assertEquals(1685, parseCalcHeightMm("168.5"))
        assertNull(parseCalcHeightMm("79"))
        assertNull(parseCalcHeightMm("250,1"))
        assertEquals(680, parseCalcWeightTenths("68"))
        assertEquals(685, parseCalcWeightTenths("68,5"))
        assertEquals(300, parseCalcWeightTenths("30"))
        assertNull(parseCalcWeightTenths("29,9"))
        assertNull(parseCalcWeightTenths("300,1"))

        // A step from an empty field starts from a sensible value.
        assertEquals("30", stepCalcAge("", 1))
        assertEquals("30", stepCalcAge("", -1))
        assertEquals("10", stepCalcAge("10", -1))
        assertEquals("120", stepCalcAge("120", 1))
        assertEquals("170", stepCalcHeightMm("", 1, "ru"))
        assertEquals("170", stepCalcHeightMm("", -1, "ru"))
        assertEquals("80", stepCalcHeightMm("80", -1, "ru"))
        assertEquals("169", stepCalcHeightMm("168", 1, "ru"))
        assertEquals("167,5", stepCalcHeightMm("168,5", -1, "ru"))
        assertEquals("70", stepCalcWeightTenths("", 1, "ru"))
        assertEquals("70", stepCalcWeightTenths("", -1, "ru"))
        assertEquals("30", stepCalcWeightTenths("30", -1, "ru"))
        assertEquals("67", stepCalcWeightTenths("68", -1, "ru"))
        assertEquals("68.5", stepCalcWeightTenths("68.5", 0, "en"))

        // The goal starts from the weight its placeholder shows, then +/- 1.
        assertEquals("69", stepCalcGoalTenths("", "68", 1, "ru"))
        assertEquals("67", stepCalcGoalTenths("", "68", -1, "ru"))
        assertEquals("71", stepCalcGoalTenths("", "0", 1, "ru"))
        assertEquals("61", stepCalcGoalTenths("62", "68", -1, "ru"))
        assertEquals("30", stepCalcGoalTenths("30", "68", -1, "ru"))
        assertEquals("300", stepCalcGoalTenths("300", "68", 1, "ru"))

        // Body fat: empty is unknown, one percent steps, the first step from empty is 20.
        assertEquals("20", stepCalcBodyFatTenths("", 1, "ru"))
        assertEquals("20", stepCalcBodyFatTenths("", -1, "ru"))
        assertEquals("21", stepCalcBodyFatTenths("20", 1, "ru"))
        assertEquals("19,5", stepCalcBodyFatTenths("20,5", -1, "ru"))
        assertNull(parseCalcBodyFatTenths(""))
        assertNull(parseCalcBodyFatTenths("2"))
        assertNull(parseCalcBodyFatTenths("71"))
        assertEquals(200, parseCalcBodyFatTenths("20"))
        assertEquals(205, parseCalcBodyFatTenths("20.5"))

        // A typed separator takes the separator of the language.
        assertEquals("82,7", cleanOwnInput("82.7", "ru"))
        assertEquals("82.7", cleanOwnInput("82,7", "en"))
    }

    @Test
    fun handBodyFatEnablesKatchAndIsWrittenWhenChanged() {
        val params = calcParams(profile, records, today)
        val hand = paramsCalc(source = CalcSource.HAND)

        // An empty body fat is unknown, not a problem.
        val empty = calcView(hand, params, today, "ru")
        assertNull(empty.problem)
        val emptyField = assertNotNull(empty.bodyFat)
        assertEquals("Процент жира", emptyField.label)
        assertEquals("не знаю", emptyField.placeholder)
        assertEquals("%", emptyField.suffix)
        assertEquals("", emptyField.value)
        assertFalse(empty.formulaRows.first { it.formula == Formula.KATCH }.enabled)
        assertNotNull(empty.result)

        // A typed value enables Katch and gives the same result as the core calculator.
        val typed = hand.copy(bodyFatText = "20", formula = Formula.KATCH)
        val view = calcView(typed, params, today, "ru")
        assertNull(view.problem)
        val katch = view.formulaRows.first { it.formula == Formula.KATCH }
        assertTrue(katch.enabled)
        assertTrue(katch.selected)
        val expected = Calculator.calculate(
            CalculatorInput(
                sex = Sex.FEMALE,
                ageYears = 30,
                heightMillimetres = 1680,
                weightTenthsKg = 680,
                bodyFatTenthsPercent = 200,
                activity = Activity.LIGHT,
                formula = Formula.KATCH,
                goalWeightTenthsKg = 620,
                tempoHundredthsKgPerWeek = 50,
            ),
        )
        val result = assertNotNull(view.result)
        assertEquals(expected.macros, result.macros)
        assertEquals(kcalText(expected.targetKcal, "ru"), result.targetText)

        // An out-of-range value is one problem text.
        val tooHigh = calcView(hand.copy(bodyFatText = "80"), params, today, "ru")
        assertEquals("Проверьте процент жира", tooHigh.problem)
        assertNull(tooHigh.result)
        val tooLow = calcView(hand.copy(bodyFatText = "2"), params, today, "en")
        assertEquals("Check body fat", tooLow.problem)

        // The write carries fat only when the typed value differs from the parameters.
        assertNull(calcBodyWrite(hand, params, today))
        assertNull(calcBodyWrite(hand.copy(bodyFatText = "25"), params, today))
        assertEquals(
            BodyWrite(bodyFatTenthsPercent = 220, bodyDay = today),
            calcBodyWrite(hand.copy(bodyFatText = "22"), params, today),
        )
    }

    @Test
    fun birthDateForAgeAndBodyWrite() {
        assertEquals(LocalDate(1996, 12, 24), birthDateForAge(30, today))
        assertEquals(
            LocalDate(2018, 2, 28),
            birthDateForAge(10, LocalDate(2028, 2, 29)),
        )
        val params = calcParams(profile, records, today)
        val hand = paramsCalc(source = CalcSource.HAND)
        // Nothing changed: no write.
        assertNull(calcBodyWrite(hand, params, today))
        // Unchanged age keeps the exact birth date: only the changed weight is written.
        assertEquals(
            BodyWrite(weightGrams = 69000, bodyDay = today),
            calcBodyWrite(hand.copy(weightText = "69"), params, today),
        )
        // A changed age writes the birth date computed from the age.
        assertEquals(
            BodyWrite(birthDate = LocalDate(1995, 12, 24)),
            calcBodyWrite(hand.copy(ageText = "31"), params, today),
        )
        // A changed sex and height are written.
        assertEquals(
            BodyWrite(sex = Sex.MALE, heightMillimetres = 1700),
            calcBodyWrite(hand.copy(sex = Sex.MALE, heightText = "170"), params, today),
        )
        assertNull(calcBodyWrite(paramsCalc(source = CalcSource.PARAMS), params, today))
        assertNull(calcBodyWrite(hand.copy(sex = null), params, today))
    }

    @Test
    fun poundsCalculationGivesTheSameCaloriesAsKilograms() {
        // 149,9 lb and 136,7 lb are the same tenths of a kilogram as 68 and 62.
        val kilograms = calcView(paramsCalc(source = CalcSource.HAND), CalcParams(), today, "ru")
        val pounds = calcView(
            paramsCalc(source = CalcSource.HAND).copy(weightText = "149,9", goalWeightText = "136,7"),
            CalcParams(),
            today,
            "ru",
            WeightUnit.LB,
        )
        val kgResult = assertNotNull(kilograms.result)
        val lbResult = assertNotNull(pounds.result)
        assertEquals(kgResult.targetText, lbResult.targetText)
        assertEquals(kgResult.macros, lbResult.macros)
        assertEquals(kgResult.macrosText, lbResult.macrosText)
        assertEquals(kgResult.restingText, lbResult.restingText)
        assertEquals("1 419 ккал", lbResult.targetText)
        // The goal date text names the weight in pounds.
        assertEquals("Цель 136,7 lb примерно через 13 недель", lbResult.goalText)
        // A weight that rounds to the same tenths gives the same calories.
        val rounded = calcView(
            paramsCalc(source = CalcSource.HAND).copy(weightText = "150", goalWeightText = "136,7"),
            CalcParams(),
            today,
            "ru",
            WeightUnit.LB,
        )
        assertEquals(lbResult.targetText, assertNotNull(rounded.result).targetText)

        // The fields and the card show pounds.
        assertEquals("lb", pounds.weight?.suffix)
        assertEquals("lb", pounds.goal.suffix)
        assertEquals("149,9", pounds.goal.placeholder)
        val params = calcParams(profile, records, today)
        val paramsInPounds = calcView(paramsCalc(), params, today, "ru", WeightUnit.LB)
        assertEquals("Женщина, 30 лет, 168 см, 149,9 lb", paramsInPounds.paramsCardTitle)
        assertEquals(
            "Female, 30 years, 168 cm, 149.9 lb",
            calcView(paramsCalc(), params, today, "en", WeightUnit.LB).paramsCardTitle,
        )
        val en = calcView(
            paramsCalc(source = CalcSource.HAND).copy(weightText = "149,9", goalWeightText = "136,7"),
            CalcParams(),
            today,
            "en",
            WeightUnit.LB,
        )
        assertEquals("Goal 136.7 lb in about 13 weeks", assertNotNull(en.result).goalText)
        assertEquals("lb", en.weight?.suffix)

        // The seed copies the stored weight as pounds.
        assertEquals("149,9", calcSeed(profile, records, today, "ru", WeightUnit.LB).weightText)
        assertEquals("68", calcSeed(profile, records, today, "ru", WeightUnit.KG).weightText)
    }

    @Test
    fun poundsStepsAndRangesStayInsideTheCalculatorLimits() {
        // The step is one pound; the empty field starts from 70 kg in pounds.
        assertEquals("150,9", stepCalcWeightTenths("149,9", 1, "ru", WeightUnit.LB))
        assertEquals("148,9", stepCalcWeightTenths("149,9", -1, "ru", WeightUnit.LB))
        assertEquals("154,3", stepCalcWeightTenths("", 1, "ru", WeightUnit.LB))
        assertEquals("66,1", stepCalcWeightTenths("66,1", -1, "ru", WeightUnit.LB))
        assertEquals("661,4", stepCalcWeightTenths("661,4", 1, "ru", WeightUnit.LB))
        assertEquals(661..6614, calcWeightTenthsRange(WeightUnit.LB))
        assertEquals(300..3000, calcWeightTenthsRange(WeightUnit.KG))
        assertEquals(1543, defaultCalcWeightTenths(WeightUnit.LB))
        assertEquals(700, defaultCalcWeightTenths(WeightUnit.KG))

        // The goal steps from its placeholder in pounds.
        assertEquals("150,9", stepCalcGoalTenths("", "149,9", 1, "ru", WeightUnit.LB))
        assertEquals("148,9", stepCalcGoalTenths("", "149,9", -1, "ru", WeightUnit.LB))
        // Parsing accepts both separators and keeps the calculator limits.
        assertEquals(67_993, parseCalcWeightGrams("149,9", WeightUnit.LB))
        assertEquals(68_039, parseCalcWeightGrams("150", WeightUnit.LB))
        assertNull(parseCalcWeightGrams("66", WeightUnit.LB))
        assertNull(parseCalcWeightGrams("662", WeightUnit.LB))
        assertNull(parseCalcWeightGrams("abc", WeightUnit.LB))
    }

    @Test
    fun poundsBodyWriteKeepsTheExactTypedGrams() {
        val params = calcParams(profile, records, today)
        val hand = paramsCalc(source = CalcSource.HAND)
        // The untouched seed is not written again.
        assertNull(
            calcBodyWrite(hand.copy(weightText = "149,9"), params, today, WeightUnit.LB, "ru"),
        )
        // The exact value typed in pounds, not the tenths of a kilogram behind it.
        assertEquals(
            BodyWrite(weightGrams = 68_084, bodyDay = today),
            calcBodyWrite(hand.copy(weightText = "150,1"), params, today, WeightUnit.LB, "ru"),
        )
        // Changed age and height are still written with the unit-independent values.
        assertEquals(
            BodyWrite(birthDate = LocalDate(1995, 12, 24)),
            calcBodyWrite(
                hand.copy(weightText = "149,9", ageText = "31"),
                params,
                today,
                WeightUnit.LB,
                "ru",
            ),
        )
    }
}
