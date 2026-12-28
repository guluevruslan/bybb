package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.core.food.startAmount
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.OwnProduct
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodAddMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private fun entry(
        id: String,
        day: LocalDate,
        meal: String,
        name: String,
        state: String? = null,
        amount: Int? = 1000,
        kcal: Int = 1000,
        protein: Int? = 100,
        fat: Int? = 50,
        carbs: Int? = 100,
        position: Int = 0,
        foodRef: String? = null,
        totals: FoodTotals? = null,
        unit: FoodUnitKind? = null,
    ): FoodLogEntry = FoodLogEntry(
        id = id,
        day = day,
        meal = meal,
        position = position,
        foodRef = foodRef,
        name = name,
        state = state,
        amount = if (totals != null) null else amount,
        nutrients = if (totals != null) null else Nutrients(kcal, protein, fat, carbs),
        totals = totals,
        createdAt = 0L,
        unit = unit,
    )

    private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

    @Test
    fun nameIncludesStateAndSubtitleUsesTheAmount() {
        assertEquals("Яйцо варёное", foodDisplayName("Яйцо", "варёное", "ru"))
        assertEquals("Egg boiled", foodDisplayName("Egg", "boiled", "en"))
        assertEquals("Без названия", foodDisplayName("", null, "ru"))
        assertEquals("Unnamed", foodDisplayName("  ", null, "en"))

        // Amounts are always shown in grams: 50 g of egg-boiled is 78 kcal.
        assertEquals(
            "50\u00A0г, 78\u00A0ккал, Б\u00A06 Ж\u00A05 У\u00A01",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 500,
                language = "ru",
                hasNorm = true,
            ),
        )
        assertEquals(
            "50\u00A0г, 78\u00A0ккал",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 500,
                language = "ru",
                hasNorm = false,
            ),
        )
        // 100 g of egg-boiled: 155 kcal, 12.6 g protein, 10.6 g fat, 1.1 g carbs.
        assertEquals(
            "100\u00A0g, 155\u00A0kcal, P\u00A013 F\u00A011 C\u00A01",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 1000,
                language = "en",
                hasNorm = true,
            ),
        )
    }

    @Test
    fun frequentFoodOrderAndDefaults() {
        val history = listOf(
            UsedFood("banana", "Завтрак", today, 1200),
            UsedFood("banana", "Завтрак", yesterday, 1200),
            UsedFood("banana", "Завтрак", LocalDate(2026, 12, 22), 1200),
            UsedFood("egg-boiled", "Завтрак", today, 1000),
        )
        val entries = foodEntries("ru", emptyList(), emptyList())
        val rows = frequentRows(
            history = history,
            kind = MealKind.BREAKFAST,
            today = today,
            allEntries = entries,
            language = "ru",
            hasNorm = true,
            recordedRefs = emptySet(),
        )
        assertEquals(
            listOf("banana", "egg-boiled", "oatmeal", "curd-5", "buckwheat", "coffee"),
            rows.map { it.ref },
        )
        // History keeps the last amount in grams; defaults start at the natural unit or 100 g.
        assertEquals(1200, rows[0].amount)
        assertEquals("120\u00A0г, 107\u00A0ккал, Б\u00A01 Ж\u00A00 У\u00A027", rows[0].subtitle)
        assertEquals(1000, rows[1].amount)
        assertEquals("100\u00A0г, 155\u00A0ккал, Б\u00A013 Ж\u00A011 У\u00A01", rows[1].subtitle)
        // Defaults use the start amount: oatmeal, curd-5 and buckwheat are grams only.
        assertEquals(1000, rows[2].amount)
        assertEquals(1000, rows[3].amount)
        assertEquals(1000, rows[4].amount)
        assertEquals(2000, rows[5].amount)
        // Only six rows stay even with more history.
        val many = (1..8).map { index ->
            UsedFood("apple", "Перекус", today.minusDays(index), 1800)
        }
        val snack = frequentRows(
            history = many,
            kind = MealKind.SNACK,
            today = today,
            allEntries = entries,
            language = "ru",
            hasNorm = true,
            recordedRefs = setOf("apple"),
        )
        assertEquals(6, snack.size)
        assertEquals("apple", snack.first().ref)
        assertTrue(snack.first().checked)
        assertTrue(snack.drop(1).none { it.ref == "apple" })
        assertEquals(defaultFoodKeys(MealKind.SNACK).drop(1), snack.drop(1).map { it.ref })
        assertEquals(
            listOf("chicken-breast", "rice", "buckwheat", "beef-stewed", "cod", "cucumber"),
            defaultFoodKeys(MealKind.LUNCH),
        )
        assertEquals(defaultFoodKeys(MealKind.LUNCH), defaultFoodKeys(MealKind.DINNER))
    }

    @Test
    fun searchFindsInBothLanguagesAndNothingFound() {
        val entries = foodEntries("ru", emptyList(), emptyList())
        val ruResults = searchFood(entries, "рис")
        assertTrue(ruResults.any { it.ref == "rice" })
        assertTrue(ruResults.any { it.ref == "rice-dry" })
        val ruEnglishQuery = searchFood(entries, "rice")
        assertTrue(ruEnglishQuery.any { it.ref == "rice" })

        val englishEntries = foodEntries("en", emptyList(), emptyList())
        val enResults = searchFood(englishEntries, "rice")
        assertTrue(enResults.any { it.ref == "rice" })
        val enRussianQuery = searchFood(englishEntries, "рис")
        assertTrue(enRussianQuery.any { it.ref == "rice" })

        val empty = emptyDay(today)
        val foundView = foodAddView(
            day = today,
            meal = "Обед",
            data = empty,
            previous = null,
            today = today,
            hasNorm = true,
            allEntries = entries,
            history = emptyList(),
            query = "rice",
            searchResults = ruEnglishQuery,
            language = "ru",
        )
        assertTrue(foundView.searching)
        assertFalse(foundView.notFound)
        assertEquals("Нашлось", foundView.resultsTitle)
        assertTrue(foundView.results.any { it.ref == "rice" })
        assertEquals("Рис белый варёный", foundView.results.first { it.ref == "rice" }.title)

        val nothing = foodAddView(
            day = today,
            meal = "Обед",
            data = empty,
            previous = null,
            today = today,
            hasNorm = true,
            allEntries = entries,
            history = emptyList(),
            query = "щщщ",
            searchResults = searchFood(entries, "щщщ"),
            language = "ru",
        )
        assertTrue(nothing.notFound)
        assertTrue(nothing.results.isEmpty())
        assertEquals("Добавить свой продукт «щщщ»", nothing.addOwnText)
        assertEquals("Добавить свой продукт «rice»", foundView.addOwnText)

        val pending = foodAddView(
            day = today,
            meal = "Обед",
            data = empty,
            previous = null,
            today = today,
            hasNorm = true,
            allEntries = entries,
            history = emptyList(),
            query = "щщщ",
            searchResults = emptyList(),
            language = "ru",
            resultsReady = false,
        )
        assertTrue(pending.searching)
        assertFalse(pending.notFound)
        assertTrue(pending.results.isEmpty())

        val foundEn = foodAddView(
            day = today,
            meal = "Lunch",
            data = empty,
            previous = null,
            today = today,
            hasNorm = true,
            allEntries = englishEntries,
            history = emptyList(),
            query = "rice",
            searchResults = enResults,
            language = "en",
        )
        assertEquals("Found", foundEn.resultsTitle)
        assertTrue(foundEn.results.any { it.title == "White rice cooked" })
    }

    @Test
    fun repeatOfferForNeighbouringAndOlderDay() {
        val previous = FoodDay(
            day = yesterday,
            entries = listOf(
                entry(
                    "p1", yesterday, "Завтрак", "Овсянка на молоке", "готовая",
                    amount = 2000, kcal = 1000, protein = 40, fat = 30, carbs = 130,
                ),
                entry(
                    "p2", yesterday, "Завтрак", "Банан",
                    amount = 2000, kcal = 1150, protein = 10, fat = 3, carbs = 250,
                    position = 1,
                ),
            ),
            choice = null,
            meals = null,
            skippedMeals = emptyList(),
            saved = null,
        )
        val empty = emptyDay(today)
        val offer = repeatOffer(today, today, empty, previous, "Завтрак", "ru")
        assertNotNull(offer)
        assertEquals("Как вчера, 430\u00A0ккал", offer.title)
        assertEquals("овсянка на молоке готовая, банан", offer.subtitle)

        // A past day says "как накануне" for the day right before it.
        val pastEmpty = emptyDay(yesterday)
        val pastOffer = repeatOffer(
            yesterday,
            today,
            pastEmpty,
            previous.copy(day = LocalDate(2026, 12, 22)),
            "Завтрак",
            "ru",
        )
        assertNotNull(pastOffer)
        assertEquals("Как накануне, 430\u00A0ккал", pastOffer.title)
        val pastOfferEn = repeatOffer(
            yesterday,
            today,
            pastEmpty,
            previous.copy(day = LocalDate(2026, 12, 22)),
            "Завтрак",
            "en",
        )
        assertEquals("Like the day before, 430\u00A0kcal", pastOfferEn?.title)

        val older = previous.copy(day = LocalDate(2026, 12, 20))
        val olderOffer = repeatOffer(today, today, empty, older, "Завтрак", "ru")
        assertNotNull(olderOffer)
        assertEquals("Как в прошлый раз, 430\u00A0ккал", olderOffer.title)
        assertEquals("Like last time, 430\u00A0kcal", repeatOffer(today, today, empty, older, "Завтрак", "en")?.title)

        val filled = empty.copy(entries = listOf(entry("x", today, "Завтрак", "Сыр")))
        assertNull(repeatOffer(today, today, filled, previous, "Завтрак", "ru"))
        assertNull(repeatOffer(today, today, empty, previous, "Обед", "ru"))
    }

    @Test
    fun onlyNumbersCalculateCaloriesAndTotals() {
        val totals = numbersTotals("20", "10", "30")
        assertNotNull(totals)
        assertEquals(FoodTotals(2900, 200, 100, 300), totals)
        assertEquals(
            "290\u00A0ккал",
            numbersView(NumbersSheet(today, "Обед", protein = "20", fat = "10", carbs = "30"), "ru", true).kcalText,
        )
        assertTrue(numbersHasValue("0", "0", "0,5"))
        assertFalse(numbersHasValue("0", "0", "0"))
        assertNull(numbersTotals("", "", "").takeIf { numbersHasValue("", "", "") })
        assertEquals(125, parseMacroTenths("12,5"))
        assertEquals(125, parseMacroTenths("12.5"))
        assertEquals(0, parseMacroTenths(""))
        assertNull(parseMacroTenths("1,25"))
        assertNull(numbersTotals("999,9", "999,9", "999,9"))
        assertEquals("20,5", formatTenths(205, "ru"))
        assertEquals("21", stepMacroText("20", 1, "ru"))
        assertEquals("19", stepMacroText("20", -1, "ru"))
        assertEquals("0", stepMacroText("", -1, "ru"))
        // Macro fields never get thousands separators either: "999" + 1 g clamps to 999,9.
        assertEquals("999,9", stepMacroText("999", 1, "ru"))
        assertEquals("999.9", stepMacroText("999", 1, "en"))
        assertEquals("998,9", stepMacroText("999,9", -1, "ru"))
        assertEquals("1234,5", formatTenths(12345, "ru"))
        assertEquals("1234.5", formatTenths(12345, "en"))
        assertEquals(9999, parseMacroTenths(formatTenths(9999, "ru")))
        assertEquals(9999, parseMacroTenths(formatTenths(9999, "en")))
        val numbers = numbersView(NumbersSheet(today, "Обед", name = "Творог"), "ru", false)
        assertFalse(numbers.canConfirm)
    }

    @Test
    fun amountSheetStepsConvertsUnitsAndShowsNutrients() {
        val eggBoiled = FoodUnit(FoodUnitKind.PIECE, 500)
        val units = listOf(eggBoiled, FoodUnit.GRAM)
        assertEquals(250, parseFoodCount("2,5"))
        assertEquals(250, parseFoodCount("2.5"))
        assertNull(parseFoodCount("2,555"))
        assertEquals("2,5", formatFoodCount(250, "ru"))
        assertEquals("2.05", formatFoodCount(205, "en"))
        assertEquals("2,5", stepFoodCount(eggBoiled, "2", 1, "ru"))
        assertEquals("1,5", stepFoodCount(eggBoiled, "2", -1, "ru"))
        assertEquals("110", stepFoodCount(FoodUnit.GRAM, "100", 1, "ru"))
        assertEquals("90", stepFoodCount(FoodUnit.GRAM, "100", -1, "ru"))
        assertEquals("100", changeFoodUnit(units, FoodUnitKind.PIECE, "2", FoodUnitKind.GRAM, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "50", FoodUnitKind.PIECE, "ru"))

        // Minus never goes below one step and plus adds the step to an odd value.
        assertEquals("0,5", stepFoodCount(eggBoiled, "0,5", -1, "ru"))
        assertEquals("0,5", stepFoodCount(eggBoiled, "0,3", -1, "ru"))
        assertEquals("0,5", stepFoodCount(eggBoiled, "0,7", -1, "ru"))
        assertEquals("0,5", stepFoodCount(eggBoiled, "1", -1, "ru"))
        assertEquals("1,7", stepFoodCount(eggBoiled, "1,2", 1, "ru"))
        assertEquals("0,8", stepFoodCount(eggBoiled, "0,3", 1, "ru"))
        assertEquals("10", stepFoodCount(FoodUnit.GRAM, "10", -1, "ru"))
        assertEquals("10", stepFoodCount(FoodUnit.GRAM, "15", -1, "ru"))
        assertEquals("10", stepFoodCount(FoodUnit.GRAM, "20", -1, "ru"))
        assertEquals("25", stepFoodCount(FoodUnit.GRAM, "15", 1, "ru"))

        // Input texts have no thousands separators, in both languages.
        assertEquals("1000", stepFoodCount(FoodUnit.GRAM, "990", 1, "ru"))
        assertEquals("1010", stepFoodCount(FoodUnit.GRAM, "1000", 1, "ru"))
        assertEquals("1000", stepFoodCount(FoodUnit.GRAM, "1010", -1, "ru"))
        assertEquals("990", stepFoodCount(FoodUnit.GRAM, "1000", -1, "ru"))
        assertEquals("1000", stepFoodCount(FoodUnit.GRAM, "990", 1, "en"))
        assertEquals("1010", stepFoodCount(FoodUnit.GRAM, "1000", 1, "en"))
        assertEquals("1000", stepFoodCount(FoodUnit.GRAM, "1010", -1, "en"))
        assertEquals("990", stepFoodCount(FoodUnit.GRAM, "1000", -1, "en"))
        assertEquals("1000", formatFoodCount(100000, "ru"))
        assertEquals("1000", formatFoodCount(100000, "en"))
        assertEquals(100000, parseFoodCount(formatFoodCount(100000, "ru")))
        assertEquals(100000, parseFoodCount(formatFoodCount(100000, "en")))

        val sheet = newAmountSheet(
            day = today,
            meal = "Завтрак",
            ref = "egg-boiled",
            name = "Яйцо",
            state = "варёное",
            nutrients = Nutrients(1550, 126, 106, 11),
            units = units,
            amount = 500,
            language = "ru",
        )
        assertEquals(FoodUnitKind.GRAM, sheet.unitKind)
        assertEquals("50", sheet.countText)
        assertEquals(500, sheet.amount())
        val view = amountView(sheet, hasNorm = true, language = "ru")
        assertEquals("Яйцо варёное", view.title)
        assertEquals(listOf("г", "шт, 50\u00A0г"), view.chips.map { it.label })
        assertTrue(view.chips.first().selected)
        assertEquals("50\u00A0г", view.hint)
        assertEquals(
            listOf("78", "6,3", "5,3", "0,6"),
            view.nutrients.map { it.value },
        )
        assertEquals(listOf("ккал", "белки", "жиры", "углеводы"), view.nutrients.map { it.label })
        assertEquals("Добавить", view.confirmText)
        assertTrue(view.canConfirm)

        val noNorm = amountView(sheet, hasNorm = false, language = "ru")
        assertEquals(1, noNorm.nutrients.size)
        assertEquals("78", noNorm.nutrients.first().value)
        assertEquals("ккал", noNorm.nutrients.first().label)

        val pieces = sheet.copy(unitKind = FoodUnitKind.PIECE, countText = "1")
        val piecesView = amountView(pieces, hasNorm = true, language = "ru")
        assertEquals("шт, это 50\u00A0г", piecesView.hint)
        assertEquals(500, pieces.amount())

        val gramOnly = sheet.copy(units = listOf(FoodUnit.GRAM), countText = "100")
        val gramOnlyView = amountView(gramOnly, hasNorm = true, language = "ru")
        assertTrue(gramOnlyView.chips.isEmpty())
        assertEquals("100\u00A0г", gramOnlyView.hint)

        val recorded = entryAmountSheet(
            entry = entry("e1", today, "Завтрак", "Яйцо", "варёное", amount = 1500, foodRef = "egg-boiled"),
            day = today,
            meal = "Завтрак",
            units = units,
            language = "ru",
        )
        assertEquals("e1", recorded.entryId)
        assertEquals(FoodUnitKind.GRAM, recorded.unitKind)
        assertEquals("150", recorded.countText)
        val recordedView = amountView(recorded, hasNorm = true, language = "ru")
        assertEquals("Сохранить", recordedView.confirmText)
        assertTrue(recordedView.removable)

        // A recorded 1000 g entry opens with "1000", not "1 000" or "1,000".
        val heavyEntry = entry("e2", today, "Завтрак", "Крупа", amount = 10000, foodRef = null)
        val heavyRu = entryAmountSheet(
            entry = heavyEntry,
            day = today,
            meal = "Завтрак",
            units = listOf(FoodUnit.GRAM),
            language = "ru",
        )
        assertEquals("1000", heavyRu.countText)
        assertEquals(10000, heavyRu.amount())
        val heavyEn = entryAmountSheet(
            entry = heavyEntry,
            day = today,
            meal = "Завтрак",
            units = listOf(FoodUnit.GRAM),
            language = "en",
        )
        assertEquals("1000", heavyEn.countText)
        assertEquals(10000, heavyEn.amount())
        assertEquals("1010", stepFoodCount(FoodUnit.GRAM, heavyRu.countText, 1, "ru"))
        assertEquals("1\u00A0000\u00A0г", amountView(heavyRu, hasNorm = false, language = "ru").hint)

        val totals = AmountSheet(
            entryId = "n1",
            day = today,
            meal = "Обед",
            name = "",
            totals = FoodTotals(2900, 200, 100, 300),
        )
        val totalsView = amountView(totals, hasNorm = true, language = "ru")
        assertTrue(totalsView.isTotals)
        assertEquals("Без названия", totalsView.title)
        assertTrue(totalsView.removable)
        assertFalse(totalsView.canConfirm)
        assertEquals(listOf("290", "20", "10", "30"), totalsView.nutrients.map { it.value })
    }

    @Test
    fun changeFoodUnitKeepsNumberBetweenUnitsAndConvertsWeights() {
        val partial = FoodUnit(FoodUnitKind.PART, 5000)
        val units = listOf(
            FoodUnit(FoodUnitKind.TEASPOON, 50),
            FoodUnit(FoodUnitKind.TABLESPOON, 160),
            FoodUnit(FoodUnitKind.PIECE, 550),
            FoodUnit(FoodUnitKind.GLASS, 2000),
            partial,
            FoodUnit.GRAM,
        )
        val paste = FoodBase.find("tomato-paste")!!.units
        val almonds = FoodBase.find("almonds")!!.units

        // The same unit never changes the text.
        assertEquals("2,5", changeFoodUnit(units, FoodUnitKind.TEASPOON, "2,5", FoodUnitKind.TEASPOON, "ru"))
        assertEquals("", changeFoodUnit(units, FoodUnitKind.GRAM, "", FoodUnitKind.GRAM, "en"))

        // Unit to another unit: the number stays, in both languages.
        assertEquals("1", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "1", FoodUnitKind.TABLESPOON, "ru"))
        assertEquals("1", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "1", FoodUnitKind.TABLESPOON, "en"))
        assertEquals("2", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "2", FoodUnitKind.TABLESPOON, "ru"))
        assertEquals("2,5", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "2,5", FoodUnitKind.TABLESPOON, "ru"))
        assertEquals("2.5", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "2.5", FoodUnitKind.TABLESPOON, "en"))
        assertEquals("2,5", changeFoodUnit(units, FoodUnitKind.PIECE, "2,5", FoodUnitKind.GLASS, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GLASS, "1", FoodUnitKind.PART, "ru"))
        assertEquals("3", changeFoodUnit(units, FoodUnitKind.PART, "3", FoodUnitKind.TEASPOON, "en"))

        // Unit to another unit is limited by the largest count of the new unit.
        assertEquals("19,99", changeFoodUnit(units, FoodUnitKind.TEASPOON, "50", FoodUnitKind.PART, "ru"))
        assertEquals("19.99", changeFoodUnit(units, FoodUnitKind.TEASPOON, "50", FoodUnitKind.PART, "en"))
        assertEquals("19,99", changeFoodUnit(units, FoodUnitKind.PIECE, "19,99", FoodUnitKind.PART, "ru"))

        // Unit to grams shows the weight.
        assertEquals("16", changeFoodUnit(paste, FoodUnitKind.TABLESPOON, "1", FoodUnitKind.GRAM, "ru"))
        assertEquals("16", changeFoodUnit(paste, FoodUnitKind.TABLESPOON, "1", FoodUnitKind.GRAM, "en"))
        assertEquals("5", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "1", FoodUnitKind.GRAM, "ru"))
        assertEquals("110", changeFoodUnit(units, FoodUnitKind.PIECE, "2", FoodUnitKind.GRAM, "ru"))
        assertEquals("82,5", changeFoodUnit(units, FoodUnitKind.PIECE, "1,5", FoodUnitKind.GRAM, "ru"))
        assertEquals("82.5", changeFoodUnit(units, FoodUnitKind.PIECE, "1.5", FoodUnitKind.GRAM, "en"))
        assertEquals("200", changeFoodUnit(units, FoodUnitKind.GLASS, "1", FoodUnitKind.GRAM, "ru"))
        assertEquals("500", changeFoodUnit(units, FoodUnitKind.PART, "1", FoodUnitKind.GRAM, "ru"))

        // Grams to a unit keep a whole or half number of units.
        assertEquals("2", changeFoodUnit(units, FoodUnitKind.GRAM, "110", FoodUnitKind.PIECE, "ru"))
        assertEquals("2", changeFoodUnit(units, FoodUnitKind.GRAM, "110", FoodUnitKind.PIECE, "en"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "55", FoodUnitKind.PIECE, "ru"))
        assertEquals("1,5", changeFoodUnit(units, FoodUnitKind.GRAM, "82,5", FoodUnitKind.PIECE, "ru"))
        assertEquals("1.5", changeFoodUnit(units, FoodUnitKind.GRAM, "82.5", FoodUnitKind.PIECE, "en"))
        assertEquals("2,5", changeFoodUnit(units, FoodUnitKind.GRAM, "137,5", FoodUnitKind.PIECE, "ru"))
        assertEquals("10", changeFoodUnit(almonds, FoodUnitKind.GRAM, "12", FoodUnitKind.PIECE, "ru"))
        assertEquals("10", changeFoodUnit(almonds, FoodUnitKind.GRAM, "12", FoodUnitKind.PIECE, "en"))
        assertEquals("1", changeFoodUnit(paste, FoodUnitKind.GRAM, "16", FoodUnitKind.TABLESPOON, "ru"))

        // Any other gram weight gives one unit.
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "50", FoodUnitKind.PIECE, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "100", FoodUnitKind.PIECE, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "27,5", FoodUnitKind.PIECE, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "1", FoodUnitKind.TABLESPOON, "ru"))
        assertEquals("1", changeFoodUnit(paste, FoodUnitKind.GRAM, "16", FoodUnitKind.TEASPOON, "ru"))

        // An empty or zero count becomes one for a unit and stays empty for grams.
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "", FoodUnitKind.PIECE, "ru"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.PIECE, "", FoodUnitKind.GLASS, "en"))
        assertEquals("1", changeFoodUnit(units, FoodUnitKind.GRAM, "0", FoodUnitKind.PIECE, "en"))
        assertEquals("1", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "0", FoodUnitKind.TABLESPOON, "ru"))
        assertEquals("", changeFoodUnit(units, FoodUnitKind.PIECE, "0", FoodUnitKind.GRAM, "ru"))
        assertEquals("", changeFoodUnit(units, FoodUnitKind.PIECE, "", FoodUnitKind.GRAM, "en"))
        assertEquals("", changeFoodUnit(paste, FoodUnitKind.TEASPOON, "0", FoodUnitKind.GRAM, "ru"))

        // Pieces, grams and pieces again keep the number.
        val grams = changeFoodUnit(units, FoodUnitKind.PIECE, "2", FoodUnitKind.GRAM, "ru")
        assertEquals("110", grams)
        assertEquals("2", changeFoodUnit(units, FoodUnitKind.GRAM, grams, FoodUnitKind.PIECE, "ru"))
        val halfGrams = changeFoodUnit(units, FoodUnitKind.PIECE, "1,5", FoodUnitKind.GRAM, "ru")
        assertEquals("82,5", halfGrams)
        assertEquals("1,5", changeFoodUnit(units, FoodUnitKind.GRAM, halfGrams, FoodUnitKind.PIECE, "ru"))
        val twoHalfGrams = changeFoodUnit(units, FoodUnitKind.PIECE, "2,5", FoodUnitKind.GRAM, "ru")
        assertEquals("137,5", twoHalfGrams)
        assertEquals("2,5", changeFoodUnit(units, FoodUnitKind.GRAM, twoHalfGrams, FoodUnitKind.PIECE, "ru"))
    }

    @Test
    fun gramsOnlyFoodStartsAt100OrLastAmountAndHasNoChips() {
        val entries = foodEntries("ru", emptyList(), emptyList())
        val buckwheat = entries.first { it.ref == "buckwheat" }
        val none = searchRows(
            results = listOf(buckwheat),
            history = emptyList(),
            kind = MealKind.LUNCH,
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        ).single()
        assertEquals(1000, none.amount)
        val sheet = newAmountSheet(
            day = today,
            meal = "Обед",
            ref = buckwheat.ref,
            name = buckwheat.name,
            state = buckwheat.state,
            nutrients = buckwheat.nutrients,
            units = buckwheat.units,
            amount = none.amount,
            language = "ru",
        )
        assertEquals("100", sheet.countText)
        assertTrue(amountView(sheet, hasNorm = false, language = "ru").chips.isEmpty())

        val history = listOf(UsedFood("buckwheat", "Ужин", yesterday, 600))
        val logged = searchRows(
            results = listOf(buckwheat),
            history = history,
            kind = MealKind.LUNCH,
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        ).single()
        assertEquals(600, logged.amount)
        val loggedSheet = newAmountSheet(
            day = today,
            meal = "Обед",
            ref = buckwheat.ref,
            name = buckwheat.name,
            state = buckwheat.state,
            nutrients = buckwheat.nutrients,
            units = buckwheat.units,
            amount = logged.amount,
            language = "ru",
        )
        assertEquals("60", loggedSheet.countText)
        assertEquals("60\u00A0г", amountView(loggedSheet, false, "ru").hint)
    }

    @Test
    fun lastUsedAmountPrefersSameMealThenAnyMealThenStart() {
        val egg = FoodBase.find("egg")!!.units
        val history = listOf(
            UsedFood("egg", "Ужин", today, 1100),
            UsedFood("egg", "Завтрак", yesterday, 550),
        )
        assertEquals(550, lastUsedAmount(history, "egg", MealKind.BREAKFAST, egg))
        assertEquals(1100, lastUsedAmount(history, "egg", MealKind.LUNCH, egg))
        assertEquals(550, lastUsedAmount(emptyList(), "egg", MealKind.BREAKFAST, egg))

        val oil = FoodBase.find("oil-sunflower")!!.units
        val oilRow = searchRows(
            results = listOf(FoodBase.find("oil-sunflower")!!.toEntry("ru")),
            history = emptyList(),
            kind = MealKind.LUNCH,
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        ).single()
        // Oil starts with one teaspoon, 5 g.
        assertEquals(50, oilRow.amount)
        assertEquals(50, startAmount(oil))
        assertEquals("5\u00A0г, 44\u00A0ккал", oilRow.subtitle)
    }

    @Test
    fun eggOpensInGramsAndPiecesDoubleTheWeight() {
        val egg = FoodBase.find("egg")!!
        val amount = startAmount(egg.units)
        assertEquals(550, amount)
        val sheet = newAmountSheet(
            day = today,
            meal = "Завтрак",
            ref = egg.key,
            name = egg.nameRu,
            state = egg.stateRu,
            nutrients = egg.nutrients,
            units = egg.units,
            amount = amount,
            language = "ru",
        )
        assertEquals(FoodUnitKind.GRAM, sheet.unitKind)
        assertEquals("55", sheet.countText)
        assertEquals(550, sheet.amount())
        val view = amountView(sheet, hasNorm = false, language = "ru")
        assertEquals(listOf("г", "шт, 55\u00A0г"), view.chips.map { it.label })

        val piecesText = changeFoodUnit(egg.units, FoodUnitKind.GRAM, sheet.countText, FoodUnitKind.PIECE, "ru")
        assertEquals("1", piecesText)
        val pieces = sheet.copy(unitKind = FoodUnitKind.PIECE, countText = piecesText)
        assertEquals(550, pieces.amount())
        val two = pieces.copy(countText = "2")
        assertEquals(1100, two.amount())
    }

    @Test
    fun oilChipsNameTeaspoonAndTablespoonWeights() {
        val oil = FoodBase.find("oil-sunflower")!!
        val sheet = newAmountSheet(
            day = today,
            meal = "Обед",
            ref = oil.key,
            name = oil.nameRu,
            state = oil.stateRu,
            nutrients = oil.nutrients,
            units = oil.units,
            amount = startAmount(oil.units),
            language = "ru",
        )
        assertEquals("5", sheet.countText)
        val view = amountView(sheet, hasNorm = false, language = "ru")
        assertEquals(
            listOf("г", "ч. л., 5\u00A0г", "ст. л., 14\u00A0г"),
            view.chips.map { it.label },
        )
        val enView = amountView(sheet, hasNorm = false, language = "en")
        assertEquals(listOf("g", "tsp, 5\u00A0g", "tbsp, 14\u00A0g"), enView.chips.map { it.label })
    }

    @Test
    fun lastUsedStartUsesUnitFromSameMealAnotherMealNoneOrRemovedUnit() {
        val egg = FoodBase.find("egg")!!
        val history = listOf(
            UsedFood("egg", "Ужин", today, 1100, FoodUnitKind.PIECE),
            UsedFood("egg", "Завтрак", yesterday, 550, FoodUnitKind.PIECE),
        )
        assertEquals(
            FoodStart(550, FoodUnitKind.PIECE),
            lastUsedStart(history, "egg", MealKind.BREAKFAST, egg.units),
        )
        assertEquals(
            FoodStart(1100, FoodUnitKind.PIECE),
            lastUsedStart(history, "egg", MealKind.LUNCH, egg.units),
        )

        val anotherMeal = listOf(UsedFood("egg", "Ужин", today, 1100, FoodUnitKind.PIECE))
        assertEquals(
            FoodStart(1100, FoodUnitKind.PIECE),
            lastUsedStart(anotherMeal, "egg", MealKind.BREAKFAST, egg.units),
        )

        assertEquals(
            FoodStart(startAmount(egg.units), null),
            lastUsedStart(emptyList(), "egg", MealKind.BREAKFAST, egg.units),
        )

        val removedUnit = listOf(UsedFood("egg", "Завтрак", today, 1100, FoodUnitKind.SLICE))
        assertEquals(
            FoodStart(1100, null),
            lastUsedStart(removedUnit, "egg", MealKind.BREAKFAST, egg.units),
        )

        val gramUnit = listOf(UsedFood("egg", "Завтрак", today, 1000, FoodUnitKind.GRAM))
        assertEquals(
            FoodStart(1000, null),
            lastUsedStart(gramUnit, "egg", MealKind.BREAKFAST, egg.units),
        )
    }

    @Test
    fun rowsAndSheetsKeepTheUnitOfTheLastUse() {
        val egg = FoodBase.find("egg")!!
        val eggEntry = egg.toEntry("ru")
        val history = listOf(UsedFood("egg", "Завтрак", yesterday, 1100, FoodUnitKind.PIECE))

        val row = searchRows(
            results = listOf(eggEntry),
            history = history,
            kind = MealKind.BREAKFAST,
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        ).single()
        assertEquals(1100, row.amount)
        assertEquals(FoodUnitKind.PIECE, row.unitKind)
        assertEquals("2\u00A0шт, 110\u00A0г, 157\u00A0ккал", row.subtitle)

        val frequent = frequentRows(
            history = history,
            kind = MealKind.BREAKFAST,
            today = today,
            allEntries = foodEntries("ru", emptyList(), emptyList()),
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        ).first { it.ref == "egg" }
        assertEquals(1100, frequent.amount)
        assertEquals(FoodUnitKind.PIECE, frequent.unitKind)
        assertEquals("2\u00A0шт, 110\u00A0г, 157\u00A0ккал", frequent.subtitle)

        val newSheet = newAmountSheet(
            day = today,
            meal = "Завтрак",
            ref = eggEntry.ref,
            name = eggEntry.name,
            state = eggEntry.state,
            nutrients = eggEntry.nutrients,
            units = eggEntry.units,
            amount = row.amount,
            language = "ru",
            unitKind = row.unitKind,
        )
        assertEquals(FoodUnitKind.PIECE, newSheet.unitKind)
        assertEquals("2", newSheet.countText)
        assertEquals(1100, newSheet.amount())
        assertEquals("шт, это 110\u00A0г", amountView(newSheet, false, "ru").hint)

        val recorded = entryAmountSheet(
            entry = entry(
                "e1", today, "Завтрак", "Яйцо", amount = 1100, foodRef = "egg",
                unit = FoodUnitKind.PIECE,
            ),
            day = today,
            meal = "Завтрак",
            units = eggEntry.units,
            language = "ru",
        )
        assertEquals(FoodUnitKind.PIECE, recorded.unitKind)
        assertEquals("2", recorded.countText)
        assertEquals(1100, recorded.amount())
        assertEquals("шт, это 110\u00A0г", amountView(recorded, false, "ru").hint)

        // The recorded row shows the count and the weight too.
        val recordRow = recordRows(
            entries = listOf(
                entry(
                    "e1", today, "Завтрак", "Яйцо", amount = 1100, foodRef = "egg",
                    unit = FoodUnitKind.PIECE,
                ),
            ),
            allEntries = foodEntries("ru", emptyList(), emptyList()),
            language = "ru",
            hasNorm = false,
        ).single()
        assertEquals("2\u00A0шт, 110\u00A0г, 110\u00A0ккал", recordRow.subtitle)

        // When the product no longer has the unit, the sheet opens in grams with the same weight.
        val removed = newAmountSheet(
            day = today,
            meal = "Завтрак",
            ref = eggEntry.ref,
            name = eggEntry.name,
            state = eggEntry.state,
            nutrients = eggEntry.nutrients,
            units = eggEntry.units,
            amount = 1100,
            language = "ru",
            unitKind = FoodUnitKind.SLICE,
        )
        assertEquals(FoodUnitKind.GRAM, removed.unitKind)
        assertEquals("110", removed.countText)
        assertEquals(1100, removed.amount())
    }

    @Test
    fun dayWithoutNormShowsOnlyCalories() {
        val data = emptyDay(today)
        val entries = foodEntries("ru", emptyList(), emptyList())
        val rows = frequentRows(
            history = emptyList(),
            kind = MealKind.BREAKFAST,
            today = today,
            allEntries = entries,
            language = "ru",
            hasNorm = false,
            recordedRefs = emptySet(),
        )
        assertTrue(rows.all { 'Б' !in it.subtitle && 'Ж' !in it.subtitle && 'У' !in it.subtitle })
        assertEquals("50\u00A0г, 78\u00A0ккал", rows.first { it.ref == "egg-boiled" }.subtitle)

        val view = foodAddView(
            day = today,
            meal = "Завтрак",
            data = data.copy(
                entries = listOf(
                    entry(
                        "t1", today, "Завтрак", "Омлет",
                        kcal = 1720, protein = 75, fat = 63, carbs = 12,
                        position = 0,
                    ),
                ),
            ),
            previous = null,
            today = today,
            hasNorm = false,
            allEntries = entries,
            history = emptyList(),
            query = "",
            searchResults = emptyList(),
            language = "ru",
        )
        assertEquals("Омлет", view.recorded.first().title)
        assertEquals("100\u00A0г, 172\u00A0ккал", view.recorded.first().subtitle)
        assertEquals("Готово, 172\u00A0ккал", view.doneText)
        assertTrue(view.frequent.none { it.ref == "egg-boiled" && it.checked } || view.frequent.isEmpty())
    }

    @Test
    fun recordedNumbersAndDoneText() {
        val data = emptyDay(today).copy(
            entries = listOf(
                entry(
                    "n1", today, "Обед", "",
                    position = 0,
                    totals = FoodTotals(2900, 200, 100, 300),
                ),
            ),
        )
        val view = foodAddView(
            day = today,
            meal = "Обед",
            data = data,
            previous = null,
            today = today,
            hasNorm = true,
            allEntries = emptyList(),
            history = emptyList(),
            query = "",
            searchResults = emptyList(),
            language = "ru",
        )
        val row = view.recorded.single()
        assertEquals("Без названия", row.title)
        assertEquals("290\u00A0ккал, Б\u00A020 Ж\u00A010 У\u00A030", row.subtitle)
        assertEquals("Готово, 290\u00A0ккал", view.doneText)
        assertEquals(290, view.totalKcal)
        assertNull(row.entry.amount)
    }

    private fun LocalDate.minusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() - days)

    private val dishNutrients = Nutrients(1000, 100, 100, 100)

    private fun dish(
        id: String,
        name: String,
        totalWeight: Int?,
        partsSum: Int = 30000,
        servings: Int?,
    ): Dish = Dish(
        id = id,
        name = name,
        totalWeight = totalWeight,
        parts = listOf(DishPart("egg", "Яйцо", partsSum, dishNutrients)),
        servings = servings,
    )

    private fun sheetFor(
        entry: io.github.guluevruslan.bybb.core.food.FoodEntry,
        language: String,
        history: List<UsedFood> = emptyList(),
        kind: MealKind = MealKind.BREAKFAST,
    ): AmountSheet {
        val row = searchRows(listOf(entry), history, kind, language, hasNorm = true, recordedRefs = emptySet()).single()
        return newAmountSheet(
            day = today,
            meal = "Завтрак",
            ref = row.ref,
            name = row.name,
            state = row.state,
            nutrients = row.nutrients,
            units = row.units,
            amount = row.amount,
            language = language,
            unitKind = row.unitKind,
            dish = row.dish,
        )
    }

    @Test
    fun dishAmountSheetHasFourStartCasesInRussianAndEnglish() {
        val dishes = listOf(
            dish("dish:servings", "Суп", totalWeight = null, servings = 8),
            dish("dish:weight", "Каша", totalWeight = 30000, servings = null),
            dish("dish:both", "Плов", totalWeight = 30000, servings = 8),
            dish("dish:nothing", "Салат", totalWeight = null, partsSum = 3000, servings = null),
        )
        val ruEntries = foodEntries("ru", emptyList(), dishes).filter { it.dish != null }.associateBy { it.ref }
        val enEntries = foodEntries("en", emptyList(), dishes).filter { it.dish != null }.associateBy { it.ref }

        // 1. Parts only: starts with 1 part, chip without grams, no cooked weight.
        val ruServings = sheetFor(assertNotNull(ruEntries["dish:servings"]), "ru")
        assertEquals(FoodUnitKind.PART, ruServings.unitKind)
        assertEquals("1", ruServings.countText)
        assertEquals(3750, ruServings.amount())
        val ruServingsView = amountView(ruServings, hasNorm = true, language = "ru")
        assertEquals(listOf("часть", "г"), ruServingsView.chips.map { it.label })
        assertEquals(listOf(true, false), ruServingsView.chips.map { it.selected })
        assertEquals("1 из 8 частей", ruServingsView.hint)
        assertNull(ruServingsView.warningText)
        assertTrue(ruServingsView.showStepper)
        // In grams without a cooked weight the visible warning and the editor action appear.
        val ruServingsGrams = ruServings.copy(unitKind = FoodUnitKind.GRAM, countText = "375")
        val ruServingsGramsView = amountView(ruServingsGrams, hasNorm = true, language = "ru")
        assertEquals("375\u00A0г", ruServingsGramsView.hint)
        assertEquals(
            "Готовый вес не указан, поэтому считаем по весу сырых продуктов. " +
                "Для супа или каши точнее выбрать долю.",
            ruServingsGramsView.warningText,
        )
        assertEquals("Указать вес или части", ruServingsGramsView.editDishText)
        val enServingsView = amountView(sheetFor(assertNotNull(enEntries["dish:servings"]), "en"), true, "en")
        assertEquals(listOf("part", "g"), enServingsView.chips.map { it.label })
        assertEquals("1 of 8 parts", enServingsView.hint)
        val enServingsGrams = amountView(
            sheetFor(assertNotNull(enEntries["dish:servings"]), "en")
                .copy(unitKind = FoodUnitKind.GRAM, countText = "375"),
            true,
            "en",
        )
        assertEquals(
            "The cooked weight is not given, so the raw weight is used. " +
                "For a soup or porridge a share is more exact.",
            enServingsGrams.warningText,
        )
        assertEquals("Enter weight or parts", enServingsGrams.editDishText)

        // 2. Cooked weight only: grams, 100 g, no chips, no warning.
        val ruWeight = sheetFor(assertNotNull(ruEntries["dish:weight"]), "ru")
        assertEquals(FoodUnitKind.GRAM, ruWeight.unitKind)
        assertEquals("100", ruWeight.countText)
        val ruWeightView = amountView(ruWeight, hasNorm = true, language = "ru")
        assertTrue(ruWeightView.chips.isEmpty())
        assertEquals("100\u00A0г", ruWeightView.hint)
        assertNull(ruWeightView.warningText)
        val enWeightView = amountView(sheetFor(assertNotNull(enEntries["dish:weight"]), "en"), true, "en")
        assertTrue(enWeightView.chips.isEmpty())
        assertEquals("100\u00A0g", enWeightView.hint)

        // 3. Both: starts with 1 part, chip names the part weight, hint adds the grams.
        val ruBoth = sheetFor(assertNotNull(ruEntries["dish:both"]), "ru")
        assertEquals(FoodUnitKind.PART, ruBoth.unitKind)
        assertEquals("1", ruBoth.countText)
        val ruBothView = amountView(ruBoth, hasNorm = true, language = "ru")
        assertEquals(listOf("часть, 375\u00A0г", "г"), ruBothView.chips.map { it.label })
        assertEquals(listOf(true, false), ruBothView.chips.map { it.selected })
        assertEquals("1 из 8 частей, это 375\u00A0г", ruBothView.hint)
        assertNull(ruBothView.warningText)
        val ruBothGrams = amountView(ruBoth.copy(unitKind = FoodUnitKind.GRAM, countText = "375"), true, "ru")
        assertNull(ruBothGrams.warningText)
        assertEquals("375\u00A0г", ruBothGrams.hint)
        val enBothView = amountView(sheetFor(assertNotNull(enEntries["dish:both"]), "en"), true, "en")
        assertEquals(listOf("part, 375\u00A0g", "g"), enBothView.chips.map { it.label })
        assertEquals("1 of 8 parts, 375\u00A0g", enBothView.hint)

        // 4. Neither: grams and 100 g, chips g, all, quarter, half, warning in grams.
        val ruNothing = sheetFor(assertNotNull(ruEntries["dish:nothing"]), "ru")
        assertEquals(FoodUnitKind.GRAM, ruNothing.unitKind)
        assertEquals("100", ruNothing.countText)
        val ruNothingView = amountView(ruNothing, hasNorm = true, language = "ru")
        assertEquals(listOf("г", "Всё", "Четверть", "Половина"), ruNothingView.chips.map { it.label })
        assertEquals(listOf(true, false, false, false), ruNothingView.chips.map { it.selected })
        assertEquals("100\u00A0г", ruNothingView.hint)
        assertNotNull(ruNothingView.warningText)
        assertEquals("Указать вес или части", ruNothingView.editDishText)
        assertTrue(ruNothingView.showStepper)
        // A share hides the field and the buttons and shows the weight of the share.
        val quarter = ruNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "0,25")
        assertEquals(750, quarter.amount())
        val quarterView = amountView(quarter, hasNorm = true, language = "ru")
        assertFalse(quarterView.showStepper)
        assertEquals("Четверть блюда", quarterView.shareWeightText)
        assertEquals("", quarterView.hint)
        assertEquals(listOf(false, false, true, false), quarterView.chips.map { it.selected })
        assertNull(quarterView.warningText)
        assertEquals(
            "Половина блюда",
            amountView(
                ruNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "0,5"),
                hasNorm = true,
                language = "ru",
            ).shareWeightText,
        )
        assertEquals(
            "Всё блюдо",
            amountView(
                ruNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "1"),
                hasNorm = true,
                language = "ru",
            ).shareWeightText,
        )
        assertEquals(3000, ruNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "1").amount())
        assertEquals(1500, ruNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "0,5").amount())
        val enNothing = sheetFor(assertNotNull(enEntries["dish:nothing"]), "en")
        val enNothingView = amountView(
            enNothing,
            true,
            "en",
        )
        assertEquals(listOf("g", "All", "Quarter", "Half"), enNothingView.chips.map { it.label })
        assertEquals("100\u00A0g", enNothingView.hint)
        assertNotNull(enNothingView.warningText)
        assertEquals("Enter weight or parts", enNothingView.editDishText)
        assertEquals(
            "Quarter of the dish",
            amountView(
                enNothing.copy(unitKind = FoodUnitKind.WHOLE, countText = "0.25"),
                hasNorm = true,
                language = "en",
            ).shareWeightText,
        )
    }

    @Test
    fun dishPartStepsByHalfAndAcceptsFractions() {
        val entry = foodEntries(
            "ru",
            emptyList(),
            listOf(dish("dish:1", "Суп", totalWeight = 30000, servings = 8)),
        ).single { it.dish != null }
        val sheet = sheetFor(entry, "ru")
        val part = assertNotNull(sheet.units.firstOrNull { it.kind == FoodUnitKind.PART })
        assertEquals("1,5", stepFoodCount(part, sheet.countText, 1, "ru"))
        assertEquals("0,5", stepFoodCount(part, sheet.countText, -1, "ru"))
        assertEquals(33, parseFoodCount("0,33"))
        val typed = sheet.copy(countText = "0,33")
        assertEquals(1238, typed.amount())
        val view = amountView(typed, hasNorm = true, language = "ru")
        assertEquals("0,33 из 8 частей, это 123,8\u00A0г", view.hint)
        // Typed input keeps the digits and decimal separator.
        assertEquals("0,33", cleanDecimalInput("-0,33"))
        assertEquals("1,5", cleanDecimalInput("1a,5"))
    }

    @Test
    fun entryTextsUsePluralsPartsAndWholeShares() {
        fun partEntry(amount: Int, weighted: Boolean = true) = FoodLogEntry(
            id = "e1",
            day = today,
            meal = "Завтрак",
            position = 0,
            foodRef = "dish:1",
            name = "Суп",
            state = null,
            amount = amount,
            nutrients = dishNutrients,
            totals = null,
            createdAt = 0L,
            unit = FoodUnitKind.PART,
            unitAmount = 3750,
            unitWeighted = weighted,
        )
        fun wholeEntry(amount: Int) = partEntry(amount).copy(
            unit = FoodUnitKind.WHOLE,
            unitAmount = 30000,
        )
        assertEquals("1\u00A0часть, 375\u00A0г", entryAmountText(partEntry(3750), "ru"))
        assertEquals("2\u00A0части, 750\u00A0г", entryAmountText(partEntry(7500), "ru"))
        assertEquals("5\u00A0частей, 1\u00A0875\u00A0г", entryAmountText(partEntry(18750), "ru"))
        assertEquals("1,5\u00A0части, 562,5\u00A0г", entryAmountText(partEntry(5625), "ru"))
        assertEquals("1\u00A0часть", entryAmountText(partEntry(3750, weighted = false), "ru"))
        assertEquals("1\u00A0part, 375\u00A0g", entryAmountText(partEntry(3750), "en"))
        assertEquals("2\u00A0parts, 750\u00A0g", entryAmountText(partEntry(7500), "en"))
        assertEquals("5\u00A0parts, 1,875\u00A0g", entryAmountText(partEntry(18750), "en"))
        assertEquals("1.5\u00A0parts, 562.5\u00A0g", entryAmountText(partEntry(5625), "en"))
        assertEquals("1\u00A0part", entryAmountText(partEntry(3750, weighted = false), "en"))

        assertEquals("всё блюдо", entryAmountText(wholeEntry(30000), "ru"))
        assertEquals("половина блюда", entryAmountText(wholeEntry(15000), "ru"))
        assertEquals("четверть блюда", entryAmountText(wholeEntry(7500), "ru"))
        assertEquals("whole dish", entryAmountText(wholeEntry(30000), "en"))
        assertEquals("half of the dish", entryAmountText(wholeEntry(15000), "en"))
        assertEquals("quarter of the dish", entryAmountText(wholeEntry(7500), "en"))

        // The diary shows the same text and the old entry keeps it when the dish changed.
        val oldDish = dish("dish:1", "Суп", totalWeight = 30000, servings = 8)
        val changedDish = dish("dish:1", "Суп", totalWeight = 50000, partsSum = 40000, servings = 8)
        val data = FoodDay(today, listOf(partEntry(3750)), null, null, emptyList(), null)
        val view = diaryView(
            day = today,
            today = today,
            data = data,
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак"),
            previous = null,
            products = emptyList(),
            dishes = listOf(changedDish),
            language = "ru",
        )
        assertEquals("1\u00A0часть, 375\u00A0г", view.meals.single().entries.single().amountText)
        val changedWhole = diaryView(
            day = today,
            today = today,
            data = FoodDay(today, listOf(wholeEntry(7500)), null, null, emptyList(), null),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак"),
            previous = null,
            products = emptyList(),
            dishes = listOf(oldDish, changedDish),
            language = "ru",
        )
        assertEquals("четверть блюда", changedWhole.meals.single().entries.single().amountText)
    }

    @Test
    fun dishStartsFromHistoryWithTheWeightOfToday() {
        val history = listOf(
            UsedFood(
                ref = "dish:1",
                mealKind = "Завтрак",
                day = yesterday,
                amount = 3750,
                unit = FoodUnitKind.PART,
                unitAmount = 3750,
            ),
        )
        val todayServings = dish("dish:1", "Суп", totalWeight = 40000, servings = 8)
        val entry = foodEntries("ru", emptyList(), listOf(todayServings)).single { it.dish != null }
        // The old 1 part of 375 g becomes 1 part of the new pot, 500 g.
        val row = searchRows(listOf(entry), history, MealKind.BREAKFAST, "ru", hasNorm = false, emptySet()).single()
        assertEquals(FoodUnitKind.PART, row.unitKind)
        assertEquals(5000, row.amount)
        assertEquals(5000, row.unitAmount)
        assertTrue(row.unitWeighted)
        assertTrue(row.subtitle.startsWith("1\u00A0часть, 500\u00A0г"))
        val sheet = sheetFor(entry, "ru", history)
        assertEquals(FoodUnitKind.PART, sheet.unitKind)
        assertEquals("1", sheet.countText)
        assertEquals(5000, sheet.amount())
        // The same count of 1.5 parts keeps its count.
        val oneAndHalf = history.map { it.copy(amount = 5625) }
        val sheetOneAndHalf = sheetFor(entry, "ru", oneAndHalf)
        assertEquals("1,5", sheetOneAndHalf.countText)
        assertEquals(7500, sheetOneAndHalf.amount())

        // A quarter of the old pot stays a quarter of the new one.
        val nothingToday = dish("dish:2", "Салат", totalWeight = null, partsSum = 4000, servings = null)
        val nothingEntry = foodEntries("ru", emptyList(), listOf(nothingToday)).single { it.dish != null }
        val wholeHistory = listOf(
            UsedFood(
                ref = "dish:2",
                mealKind = "Завтрак",
                day = yesterday,
                amount = 750,
                unit = FoodUnitKind.WHOLE,
                unitAmount = 3000,
            ),
        )
        val quarterSheet = sheetFor(nothingEntry, "ru", wholeHistory)
        assertEquals(FoodUnitKind.WHOLE, quarterSheet.unitKind)
        assertEquals("0,25", quarterSheet.countText)
        assertEquals(1000, quarterSheet.amount())
        val quarterView = amountView(quarterSheet, hasNorm = true, language = "ru")
        assertFalse(quarterView.showStepper)
        assertEquals("Четверть блюда", quarterView.shareWeightText)

        // The dish no longer offers the part: the start of point 4 applies.
        val weightOnlyToday = dish("dish:1", "Суп", totalWeight = 40000, servings = null)
        val weightOnlyEntry = foodEntries("ru", emptyList(), listOf(weightOnlyToday)).single { it.dish != null }
        val fallbackSheet = sheetFor(weightOnlyEntry, "ru", history)
        assertEquals(FoodUnitKind.GRAM, fallbackSheet.unitKind)
        assertEquals("100", fallbackSheet.countText)
        assertEquals(1000, fallbackSheet.amount())
        // Missing old unit weight also falls back to the default start.
        val noWeightHistory = history.map { it.copy(unitAmount = null) }
        val noWeightSheet = sheetFor(entry, "ru", noWeightHistory)
        assertEquals(FoodUnitKind.PART, noWeightSheet.unitKind)
        assertEquals("1", noWeightSheet.countText)
        assertEquals(5000, noWeightSheet.amount())

        // A recorded entry keeps its unit weight of the past when the dish changed.
        val oldEntry = entry(
            "e1", today, "Завтрак", "Суп", amount = 3750,
            foodRef = "dish:1", unit = FoodUnitKind.PART,
        ).copy(unitAmount = 3750, unitWeighted = true)
        val editSheet = entryAmountSheet(
            entry = oldEntry,
            day = today,
            meal = "Завтрак",
            units = entry.units,
            language = "ru",
            dish = entry.dish,
        )
        assertEquals(FoodUnitKind.PART, editSheet.unitKind)
        assertEquals("1", editSheet.countText)
        assertEquals(3750, editSheet.amount())
        assertTrue(editSheet.stalePart)
        assertEquals("1\u00A0часть, 375\u00A0г", amountView(editSheet, hasNorm = true, language = "ru").hint)
    }

    @Test
    fun oldPartEntryKeepsItsWeightWithoutTheTotalCount() {
        val changedDish = dish("dish:1", "Суп", totalWeight = 30000, servings = 6)
        val entryToday = foodEntries("ru", emptyList(), listOf(changedDish)).single { it.dish != null }
        val oldEntry = entry(
            "e1", today, "Завтрак", "Суп", amount = 3750,
            foodRef = "dish:1", unit = FoodUnitKind.PART,
        ).copy(unitAmount = 3750, unitWeighted = true)
        val sheet = entryAmountSheet(
            entry = oldEntry,
            day = today,
            meal = "Завтрак",
            units = entryToday.units,
            language = "ru",
            dish = entryToday.dish,
        )
        assertEquals(FoodUnitKind.PART, sheet.unitKind)
        assertEquals("1", sheet.countText)
        assertTrue(sheet.stalePart)
        val view = amountView(sheet, hasNorm = true, language = "ru")
        assertEquals("часть, 375\u00A0г", view.chips.first().label)
        assertEquals("1\u00A0часть, 375\u00A0г", view.hint)
        assertNull(view.warningText)

        // The entry was logged without a cooked weight: no grams in the label or hint.
        val noWeightDish = dish("dish:1", "Суп", totalWeight = null, partsSum = 30000, servings = 6)
        val noWeightToday = foodEntries("ru", emptyList(), listOf(noWeightDish)).single { it.dish != null }
        val unweightedSheet = entryAmountSheet(
            entry = oldEntry.copy(unitWeighted = false),
            day = today,
            meal = "Завтрак",
            units = noWeightToday.units,
            language = "ru",
            dish = noWeightToday.dish,
        )
        assertTrue(unweightedSheet.stalePart)
        val unweightedView = amountView(unweightedSheet, hasNorm = true, language = "ru")
        assertEquals("часть", unweightedView.chips.first().label)
        assertEquals("1\u00A0часть", unweightedView.hint)
    }

    @Test
    fun partCountTwentyOneTakesGenitiveSingular() {
        val manyDish = dish("dish:3", "Суп", totalWeight = 30000, servings = 21)
        val entry = foodEntries("ru", emptyList(), listOf(manyDish)).single { it.dish != null }
        val view = amountView(sheetFor(entry, "ru"), hasNorm = true, language = "ru")
        assertEquals("1 из 21 части, это 142,9\u00A0г", view.hint)
    }

    @Test
    fun brandIsShownAfterNameOnceAndKeepsItsLetters() {
        assertEquals("Кетчуп Heinz", foodDisplayName("Кетчуп", "Heinz", "ru"))
        assertEquals("Кетчуп HeInz", foodDisplayName("Кетчуп", "HeInz", "ru"))
        assertEquals("Ketchup Heinz", foodDisplayName("Ketchup", "Heinz", "en"))
        // A name that already ends with the brand does not repeat it.
        assertEquals("Кетчуп Heinz", foodDisplayName("Кетчуп Heinz", "Heinz", "ru"))
        assertEquals("Кетчуп Heinz", foodDisplayName("Кетчуп Heinz", "heinz", "ru"))
        assertEquals("Ketchup Heinz", foodDisplayName("Ketchup Heinz", "HEINZ", "en"))
        // Built-in states are still joined.
        assertEquals("Яйцо варёное", foodDisplayName("Яйцо", "варёное", "ru"))
    }

    @Test
    fun ownProductIsFoundByBrandInBothLanguages() {
        val products = listOf(
            OwnProduct(
                id = "own:1",
                name = "Кетчуп",
                nutrients = Nutrients(1010, 10, 1, 274),
                brand = "Heinz",
            ),
            OwnProduct(
                id = "own:2",
                name = "Кетчуп",
                nutrients = Nutrients(850, 8, 0, 220),
                brand = "Махеевъ",
            ),
        )
        for (language in listOf("ru", "en")) {
            val entries = foodEntries(language, products, emptyList())
            assertEquals(listOf("own:1"), searchFood(entries, "heinz").map { it.ref })
            assertEquals(listOf("own:1"), searchFood(entries, "кетчуп heinz").map { it.ref })
            assertEquals(
                setOf("own:1", "own:2", "ketchup"),
                searchFood(entries, "кетчуп").map { it.ref }.toSet(),
            )
            val row = searchRows(
                results = searchFood(entries, "heinz"),
                history = emptyList(),
                kind = MealKind.LUNCH,
                language = language,
                hasNorm = true,
                recordedRefs = emptySet(),
            ).single()
            assertEquals("Кетчуп Heinz", row.title)
            assertEquals(if (language == "ru") "свой продукт" else "own product", row.mark)
        }
    }

    @Test
    fun markIsOnlyOnOwnFoods() {
        val products = listOf(
            OwnProduct(
                id = "own:1",
                name = "Кетчуп",
                nutrients = Nutrients(1010, 10, 1, 274),
                brand = "Heinz",
            ),
        )
        val dishes = listOf(dish("dish:1", "Салат", totalWeight = null, servings = null))
        val entries = foodEntries("ru", products, dishes)
        val rows = searchRows(
            results = searchFood(entries, "салат") + searchFood(entries, "кетчуп") +
                searchFood(entries, "яйцо"),
            history = emptyList(),
            kind = MealKind.LUNCH,
            language = "ru",
            hasNorm = true,
            recordedRefs = emptySet(),
        ).associateBy { it.ref }
        assertEquals("своё блюдо", assertNotNull(rows["dish:1"]).mark)
        assertEquals("свой продукт", assertNotNull(rows["own:1"]).mark)
        assertNull(assertNotNull(rows["egg"]).mark)
        assertEquals("own dish", ownFoodMark(own = true, dish = true, language = "en"))
        assertEquals("own product", ownFoodMark(own = true, dish = false, language = "en"))
        assertNull(ownFoodMark(own = false, dish = false, language = "ru"))

        // Recorded rows take the mark from the reference.
        val recorded = recordRows(
            entries = listOf(
                entry("r1", today, "Обед", "Кетчуп", state = "Heinz", foodRef = "own:1"),
                entry("r2", today, "Обед", "Яйцо", state = "варёное", position = 1, foodRef = "egg"),
                entry("r3", today, "Обед", "Салат", position = 2, foodRef = "dish:1"),
            ),
            allEntries = entries,
            language = "ru",
            hasNorm = true,
        ).associateBy { it.id }
        assertEquals("Кетчуп Heinz", assertNotNull(recorded["r1"]).title)
        assertEquals("свой продукт", assertNotNull(recorded["r1"]).mark)
        assertEquals("Яйцо варёное", assertNotNull(recorded["r2"]).title)
        assertNull(assertNotNull(recorded["r2"]).mark)
        assertEquals("своё блюдо", assertNotNull(recorded["r3"]).mark)
    }

    @Test
    fun brandComesOnlyFromOwnProductsInAddRowsRecordsAndAmountSheets() {
        val products = listOf(
            OwnProduct(
                id = "own:1",
                name = "Кетчуп",
                nutrients = Nutrients(1010, 10, 1, 274),
                brand = "Heinz",
            ),
        )
        val dishes = listOf(dish("dish:1", "Салат", totalWeight = null, servings = null))
        val entries = foodEntries("ru", products, dishes)
        val ownEntry = entries.single { it.ref == "own:1" }
        val eggEntry = entries.single { it.ref == "egg-boiled" }
        val dishEntry = entries.single { it.ref == "dish:1" }

        // Search and frequent rows: own products have the brand, built-in foods and dishes do not.
        val rows = searchRows(
            results = listOf(ownEntry, eggEntry, dishEntry),
            history = emptyList(),
            kind = MealKind.LUNCH,
            language = "ru",
            hasNorm = true,
            recordedRefs = emptySet(),
        ).associateBy { it.ref }
        assertEquals("Heinz", assertNotNull(rows["own:1"]).brand)
        assertEquals("Кетчуп Heinz", assertNotNull(rows["own:1"]).title)
        assertNull(assertNotNull(rows["egg-boiled"]).brand)
        assertEquals("Яйцо варёное", assertNotNull(rows["egg-boiled"]).title)
        assertNull(assertNotNull(rows["dish:1"]).brand)
        val frequent = frequentRows(
            history = emptyList(),
            kind = MealKind.BREAKFAST,
            today = today,
            allEntries = entries,
            language = "ru",
            hasNorm = true,
            recordedRefs = emptySet(),
        )
        assertNull(frequent.single { it.ref == "egg-boiled" }.brand)

        // Recorded rows: the own state is a brand even when the product is gone; built-in and dishes are not.
        val recordedEntries = listOf(
            entry("r1", today, "Обед", "Кетчуп", state = "Heinz", foodRef = "own:1"),
            entry("r2", today, "Обед", "Яйцо", state = "варёное", position = 1, foodRef = "egg-boiled"),
            entry("r3", today, "Обед", "Салат", state = "Heinz", position = 2, foodRef = "dish:1"),
            entry("r4", today, "Обед", "Кетчуп", state = "Heinz", position = 3, foodRef = "own:99"),
            entry("r5", today, "Обед", "Кетчуп Heinz", state = "Heinz", position = 4, foodRef = null),
        )
        val recorded = recordRows(recordedEntries, entries, "ru", hasNorm = true).associateBy { it.id }
        assertEquals("Heinz", assertNotNull(recorded["r1"]).brand)
        assertEquals("Кетчуп Heinz", assertNotNull(recorded["r1"]).title)
        assertNull(assertNotNull(recorded["r2"]).brand)
        assertNull(assertNotNull(recorded["r3"]).brand)
        assertEquals("Heinz", assertNotNull(recorded["r4"]).brand)
        assertNull(assertNotNull(recorded["r5"]).brand)

        // Amount sheets follow the same rule.
        assertEquals("Heinz", amountView(sheetFor(ownEntry, "ru"), hasNorm = true, language = "ru").brand)
        val eggView = amountView(sheetFor(eggEntry, "ru"), hasNorm = true, language = "ru")
        assertEquals("Яйцо варёное", eggView.title)
        assertNull(eggView.brand)
        assertNull(amountView(sheetFor(dishEntry, "ru"), hasNorm = true, language = "ru").brand)
        val pastSheet = entryAmountSheet(
            entry = recordedEntries[3],
            day = today,
            meal = "Обед",
            units = emptyList(),
            language = "ru",
        )
        assertEquals("Heinz", amountView(pastSheet, hasNorm = true, language = "ru").brand)
    }
}
