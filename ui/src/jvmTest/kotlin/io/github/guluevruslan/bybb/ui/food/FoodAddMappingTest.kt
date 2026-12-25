package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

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
    )

    private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

    @Test
    fun nameIncludesStateAndSubtitleUsesTheAmount() {
        assertEquals("Яйцо варёное", foodDisplayName("Яйцо", "варёное", "ru"))
        assertEquals("Egg boiled", foodDisplayName("Egg", "boiled", "en"))
        assertEquals("Без названия", foodDisplayName("", null, "ru"))
        assertEquals("Unnamed", foodDisplayName("  ", null, "en"))

        val egg = FoodUnit(FoodUnitKind.PIECE, 500)
        // 1 piece = 50 g: 78 kcal, 6 g protein, 5 g fat, 1 g carbs.
        assertEquals(
            "1\u00A0штука, 78\u00A0ккал, Б\u00A06 Ж\u00A05 У\u00A01",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 500,
                units = listOf(egg, FoodUnit.GRAM),
                language = "ru",
                hasNorm = true,
            ),
        )
        assertEquals(
            "1\u00A0штука, 78\u00A0ккал",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 500,
                units = listOf(egg, FoodUnit.GRAM),
                language = "ru",
                hasNorm = false,
            ),
        )
        // 100 g of egg-boiled: 155 kcal, 12.6 g protein, 10.6 g fat, 1.1 g carbs.
        assertEquals(
            "2\u00A0pieces, 155\u00A0kcal, P\u00A013 F\u00A011 C\u00A01",
            foodItemSubtitle(
                nutrients = Nutrients(1550, 126, 106, 11),
                amount = 1000,
                units = listOf(egg, FoodUnit.GRAM),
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
        // The last used amount of banana is 120 g = 1 piece; egg-boiled is 100 g = 2 pieces.
        assertEquals(1200, rows[0].amount)
        assertEquals("1\u00A0штука, 107\u00A0ккал, Б\u00A01 Ж\u00A00 У\u00A027", rows[0].subtitle)
        assertEquals(1000, rows[1].amount)
        assertEquals("2\u00A0штуки, 155\u00A0ккал, Б\u00A013 Ж\u00A011 У\u00A01", rows[1].subtitle)
        // Defaults use the usual amount (the first unit).
        assertEquals(2500, rows[2].amount)
        assertEquals(1800, rows[3].amount)
        assertEquals(1800, rows[4].amount)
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
        val pastOffer = repeatOffer(yesterday, today, pastEmpty, previous.copy(day = LocalDate(2026, 12, 22)), "Завтрак", "ru")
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
    fun portionSheetStepsConvertsUnitsAndShowsNutrients() {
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

        val sheet = newPortionSheet(
            day = today,
            meal = "Завтрак",
            ref = "egg-boiled",
            name = "Яйцо",
            state = "варёное",
            nutrients = Nutrients(1550, 126, 106, 11),
            units = units,
            amount = 1000,
            language = "ru",
        )
        assertEquals(FoodUnitKind.PIECE, sheet.unitKind)
        assertEquals("2", sheet.countText)
        assertEquals(1000, sheet.amount())
        val view = portionView(sheet, hasNorm = true, language = "ru")
        assertEquals("Яйцо варёное", view.title)
        assertEquals(listOf("шт.", "г"), view.chips.map { it.label })
        assertTrue(view.chips.first().selected)
        assertEquals("шт., это 100\u00A0г", view.hint)
        assertEquals(
            listOf("155", "12,6", "10,6", "1,1"),
            view.nutrients.map { it.value },
        )
        assertEquals(listOf("ккал", "белки", "жиры", "углеводы"), view.nutrients.map { it.label })
        assertEquals("Добавить", view.confirmText)
        assertTrue(view.canConfirm)

        val noNorm = portionView(sheet, hasNorm = false, language = "ru")
        assertEquals(1, noNorm.nutrients.size)
        assertEquals("155", noNorm.nutrients.first().value)
        assertEquals("ккал", noNorm.nutrients.first().label)

        val grams = sheet.copy(unitKind = FoodUnitKind.GRAM, countText = "100")
        val gramsView = portionView(grams, hasNorm = true, language = "ru")
        assertEquals("100\u00A0г", gramsView.hint)

        val recorded = entryPortionSheet(
            entry = entry("e1", today, "Завтрак", "Яйцо", "варёное", amount = 1500, foodRef = "egg-boiled"),
            day = today,
            meal = "Завтрак",
            units = units,
            language = "ru",
        )
        assertEquals("e1", recorded.entryId)
        assertEquals("3", recorded.countText)
        val recordedView = portionView(recorded, hasNorm = true, language = "ru")
        assertEquals("Сохранить", recordedView.confirmText)
        assertTrue(recordedView.removable)

        // A recorded 1000 g entry opens with "1000", not "1 000" or "1,000".
        val heavyEntry = entry("e2", today, "Завтрак", "Крупа", amount = 10000, foodRef = null)
        val heavyRu = entryPortionSheet(
            entry = heavyEntry,
            day = today,
            meal = "Завтрак",
            units = listOf(FoodUnit.GRAM),
            language = "ru",
        )
        assertEquals("1000", heavyRu.countText)
        assertEquals(10000, heavyRu.amount())
        val heavyEn = entryPortionSheet(
            entry = heavyEntry,
            day = today,
            meal = "Завтрак",
            units = listOf(FoodUnit.GRAM),
            language = "en",
        )
        assertEquals("1000", heavyEn.countText)
        assertEquals(10000, heavyEn.amount())
        assertEquals("1010", stepFoodCount(FoodUnit.GRAM, heavyRu.countText, 1, "ru"))
        assertEquals("1\u00A0000\u00A0г", portionView(heavyRu, hasNorm = false, language = "ru").hint)

        val totals = PortionSheet(
            entryId = "n1",
            day = today,
            meal = "Обед",
            name = "",
            totals = FoodTotals(2900, 200, 100, 300),
        )
        val totalsView = portionView(totals, hasNorm = true, language = "ru")
        assertTrue(totalsView.isTotals)
        assertEquals("Без названия", totalsView.title)
        assertTrue(totalsView.removable)
        assertFalse(totalsView.canConfirm)
        assertEquals(listOf("290", "20", "10", "30"), totalsView.nutrients.map { it.value })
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
        assertEquals("1\u00A0штука, 78\u00A0ккал", rows.first { it.ref == "egg-boiled" }.subtitle)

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
}
