package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DayTarget
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.OwnProduct
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodDiaryMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private fun grams(value: Int): Int = value * 10

    private fun entry(
        id: String,
        day: LocalDate,
        meal: String,
        name: String,
        amount: Int?,
        kcalTenths: Int,
        proteinTenths: Int? = null,
        fatTenths: Int? = null,
        carbsTenths: Int? = null,
        position: Int = 0,
        foodRef: String? = null,
        state: String? = null,
        totals: FoodTotals? = null,
        unit: FoodUnitKind? = null,
    ): FoodLogEntry {
        val nutrients = if (totals == null) {
            Nutrients(kcalTenths, proteinTenths, fatTenths, carbsTenths)
        } else {
            null
        }
        return FoodLogEntry(
            id = id,
            day = day,
            meal = meal,
            position = position,
            foodRef = foodRef,
            name = name,
            state = state,
            amount = if (totals == null) amount else null,
            nutrients = nutrients,
            totals = totals,
            createdAt = 0L,
            unit = unit,
        )
    }

    private fun target(protein: Int = 140, fat: Int = 70, carbs: Int = 230): DayTarget =
        DayTarget(
            normId = "n1",
            name = "Обычная",
            color = 0x1F3FD6,
            macros = Macros(protein, fat, carbs),
        )

    private fun day(
        date: LocalDate,
        entries: List<FoodLogEntry> = emptyList(),
        meals: List<String>? = null,
        skipped: List<String> = emptyList(),
    ): FoodDay = FoodDay(
        day = date,
        entries = entries,
        choice = null,
        meals = meals,
        skippedMeals = skipped,
        saved = null,
    )

    @Test
    fun gramsTextAlwaysUsesGramsInBothLanguages() {
        assertEquals("160\u00A0г", gramsText(1600, "ru"))
        assertEquals("137,5\u00A0г", gramsText(1375, "ru"))
        assertEquals("0,5\u00A0г", gramsText(5, "ru"))
        assertEquals("1,5\u00A0г", gramsText(15, "ru"))
        assertEquals("160\u00A0g", gramsText(1600, "en"))
        assertEquals("0.5\u00A0g", gramsText(5, "en"))
        assertEquals("1.5\u00A0g", gramsText(15, "en"))
    }

    @Test
    fun foodAmountTextShowsUnitCountAndWeightWithPlurals() {
        val egg = FoodBase.find("egg")!!.units
        assertEquals("110\u00A0г", foodAmountText(1100, null, egg, "ru"))
        assertEquals("110\u00A0g", foodAmountText(1100, FoodUnitKind.GRAM, egg, "en"))
        assertEquals("1\u00A0шт, 55\u00A0г", foodAmountText(550, FoodUnitKind.PIECE, egg, "ru"))
        assertEquals("2\u00A0шт, 110\u00A0г", foodAmountText(1100, FoodUnitKind.PIECE, egg, "ru"))
        assertEquals("2,5\u00A0шт, 137,5\u00A0г", foodAmountText(1375, FoodUnitKind.PIECE, egg, "ru"))
        assertEquals("1\u00A0pc, 55\u00A0g", foodAmountText(550, FoodUnitKind.PIECE, egg, "en"))
        assertEquals("2\u00A0pcs, 110\u00A0g", foodAmountText(1100, FoodUnitKind.PIECE, egg, "en"))
        assertEquals("2.5\u00A0pcs, 137.5\u00A0g", foodAmountText(1375, FoodUnitKind.PIECE, egg, "en"))

        val milk = FoodBase.find("milk-25")!!.units
        assertEquals("1\u00A0стакан, 200\u00A0г", foodAmountText(2000, FoodUnitKind.GLASS, milk, "ru"))
        assertEquals("2\u00A0стакана, 400\u00A0г", foodAmountText(4000, FoodUnitKind.GLASS, milk, "ru"))
        assertEquals("5\u00A0стаканов, 1\u00A0000\u00A0г", foodAmountText(10000, FoodUnitKind.GLASS, milk, "ru"))
        assertEquals("1\u00A0glass, 200\u00A0g", foodAmountText(2000, FoodUnitKind.GLASS, milk, "en"))
        assertEquals("2\u00A0glasses, 400\u00A0g", foodAmountText(4000, FoodUnitKind.GLASS, milk, "en"))

        val cheese = FoodBase.find("cheese-gouda")!!.units
        assertEquals("1\u00A0ломтик, 20\u00A0г", foodAmountText(200, FoodUnitKind.SLICE, cheese, "ru"))
        assertEquals("2\u00A0ломтика, 40\u00A0г", foodAmountText(400, FoodUnitKind.SLICE, cheese, "ru"))
        assertEquals("5\u00A0ломтиков, 100\u00A0г", foodAmountText(1000, FoodUnitKind.SLICE, cheese, "ru"))
        assertEquals("2\u00A0slices, 40\u00A0g", foodAmountText(400, FoodUnitKind.SLICE, cheese, "en"))

        val oil = FoodBase.find("oil-sunflower")!!.units
        assertEquals("1\u00A0ч. л., 5\u00A0г", foodAmountText(50, FoodUnitKind.TEASPOON, oil, "ru"))
        assertEquals("2\u00A0ст. л., 28\u00A0г", foodAmountText(280, FoodUnitKind.TABLESPOON, oil, "ru"))

        // A unit the product no longer has falls back to grams with the same weight.
        assertEquals("110\u00A0г", foodAmountText(1100, FoodUnitKind.SLICE, egg, "ru"))
    }

    @Test
    fun dayTitleShowsTodayYesterdayAndDates() {
        assertEquals("Сегодня", dayTitle(today, today, "ru"))
        assertEquals("Today", dayTitle(today, today, "en"))
        assertEquals("Вчера", dayTitle(yesterday, today, "ru"))
        assertEquals("Yesterday", dayTitle(yesterday, today, "en"))
        val date = LocalDate(2026, 1, 21)
        val later = LocalDate(2026, 1, 25)
        assertEquals("Ср, 21 янв", dayTitle(date, later, "ru"))
        assertEquals("Wed, 21 Jan", dayTitle(date, later, "en"))
    }

    @Test
    fun numberTextGroupsDigits() {
        assertEquals("1\u00A0123", numberText(1123, "ru"))
        assertEquals("1,123", numberText(1123, "en"))
        assertEquals("987", numberText(987, "ru"))
        assertEquals("-200", numberText(-200, "ru"))
    }

    @Test
    fun plainDayShowsEatenBarsSharesAndIncompleteProducts() {
        val entries = listOf(
            entry("a", today, "Завтрак", "Каша", grams(200), 1000, 100, 50, 100),
            entry("b", today, "Завтрак", "Яблоко", grams(100), 500, position = 1),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Обед"),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals("Сегодня", view.header.title)
        assertEquals("Без нормы", view.header.normName)
        assertNull(view.header.normColor)
        assertTrue(view.header.canPrevious)
        assertFalse(view.header.canNext)
        val card = view.card
        assertFalse(card.hasNorm)
        assertEquals("Съедено", card.headline)
        assertEquals("250", card.bigNumber)
        assertEquals("ккал", card.unitText)
        assertNull(card.eatenText)
        assertNull(card.normText)
        assertEquals(listOf("Белки", "Жиры", "Углеводы"), card.bars.map { it.label })
        assertEquals("20\u00A0г", card.bars[0].valueText)
        assertEquals(" 32%", card.bars[0].detailText)
        assertEquals(0.32f, card.bars[0].fraction, 0.001f)
        assertEquals("10\u00A0г", card.bars[1].valueText)
        assertEquals(" 36%", card.bars[1].detailText)
        assertEquals("20\u00A0г", card.bars[2].valueText)
        assertEquals(" 32%", card.bars[2].detailText)
        assertEquals("Полоски показывают, откуда калории", card.note)
        assertEquals("Без БЖУ: 1 продукт", card.extraNote)

        val breakfast = view.meals.first { it.name == "Завтрак" }
        assertEquals(DiaryMealState.FILLED, breakfast.state)
        assertEquals("250\u00A0ккал, Б\u00A020 Ж\u00A010 У\u00A020", breakfast.summaryText)
        assertEquals(listOf("Каша", "Яблоко"), breakfast.entries.map { it.name })
        assertEquals("200\u00A0г", breakfast.entries[0].amountText)
        assertEquals("200", breakfast.entries[0].kcalText)
        val dinner = view.meals.first { it.name == "Обед" }
        assertEquals(DiaryMealState.EMPTY, dinner.state)
        assertEquals("0\u00A0ккал", dinner.summaryText)
        assertNull(dinner.copyText)
        assertEquals(listOf("Завтрак", "Обед"), view.plannedMeals)

        val englishEntries = listOf(
            entry("a", today, "Breakfast", "Porridge", grams(200), 1000, 100, 50, 100),
            entry("b", today, "Breakfast", "Apple", grams(100), 500, position = 1),
        )
        val english = diaryView(
            day = today,
            today = today,
            data = day(today, englishEntries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Breakfast", "Lunch"),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "en",
        )
        assertEquals("Eaten", english.card.headline)
        assertEquals("kcal", english.card.unitText)
        assertEquals("Without macros: 1 product", english.card.extraNote)
        assertEquals(listOf("Protein", "Fat", "Carbs"), english.card.bars.map { it.label })
        assertEquals("20\u00A0g", english.card.bars[0].valueText)
        assertEquals("250\u00A0kcal, P\u00A020 F\u00A010 C\u00A020", english.meals.first().summaryText)
    }

    @Test
    fun mealWithCaloriesOnlyShowsNoMacros() {
        val entries = listOf(
            entry("a", today, "Завтрак", "Печенье", grams(100), 4000),
            entry("b", today, "Завтрак", "Яблоко", grams(100), 500, position = 1),
        )
        for (norm in listOf(null, target())) {
            val view = diaryView(
                day = today,
                today = today,
                data = day(today, entries),
                norm = norm,
                mealLists = emptyList(),
                plainMeals = listOf("Завтрак"),
                previous = null,
                products = emptyList(),
                dishes = emptyList(),
                language = "ru",
            )
            assertEquals("450\u00A0ккал", view.meals.first { it.name == "Завтрак" }.summaryText)
        }
    }

    @Test
    fun normDayShowsLeftBarsAndProteinLeft() {
        val entries = listOf(
            entry("a", today, "Завтрак", "Каша", grams(100), 1000, 300, 200, 200),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = target(),
            mealLists = listOf(MealList("ml1", "Main", listOf("Завтрак", "Обед", "Ужин", "Перекус"))),
            plainMeals = emptyList(),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals("Обычная", view.header.normName)
        assertEquals(0x1F3FD6, view.header.normColor)
        val card = view.card
        assertTrue(card.hasNorm)
        assertEquals("Осталось", card.headline)
        assertEquals("2\u00A0010", card.bigNumber)
        assertEquals("съедено 100", card.eatenText)
        assertEquals("из\u00A02\u00A0110\u00A0ккал", card.normText)
        assertEquals("30", card.bars[0].valueText)
        assertEquals(" из\u00A0140\u00A0г", card.bars[0].detailText)
        assertEquals(30f / 140f, card.bars[0].fraction, 0.001f)
        assertEquals("20", card.bars[1].valueText)
        assertEquals(" из\u00A070\u00A0г", card.bars[1].detailText)
        assertEquals("20", card.bars[2].valueText)
        assertEquals(" из\u00A0230\u00A0г", card.bars[2].detailText)
        assertEquals("На обед, ужин и перекус осталось 110\u00A0г белка", card.note)
        assertNull(card.extraNote)
        val breakfast = view.meals.first()
        assertEquals("100\u00A0ккал, Б\u00A030 Ж\u00A020 У\u00A020", breakfast.summaryText)

        val englishEntries = listOf(
            entry("a", today, "Breakfast", "Porridge", grams(100), 1000, 300, 200, 200),
        )
        val english = diaryView(
            day = today,
            today = today,
            data = day(today, englishEntries),
            norm = target(),
            mealLists = listOf(MealList("ml1", "Main", listOf("Breakfast", "Lunch"))),
            plainMeals = emptyList(),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "en",
            norms = listOf(
                io.github.guluevruslan.bybb.core.food.Norm(
                    id = "n1",
                    name = "Norm",
                    color = 0x1F3FD6,
                    macros = Macros(140, 70, 230),
                    mealListId = "ml1",
                    days = io.github.guluevruslan.bybb.core.food.NormDays.EveryDay,
                    taken = 1L,
                ),
            ),
        )
        assertEquals("Left", english.card.headline)
        assertEquals("eaten 100", english.card.eatenText)
        assertEquals("of\u00A02,110\u00A0kcal", english.card.normText)
        assertEquals("100\u00A0kcal, P\u00A030 F\u00A020 C\u00A020", english.meals.first().summaryText)
        assertEquals("110\u00A0g of protein left for lunch", english.card.note)
    }

    @Test
    fun overTheNormIsCalmAndNotRed() {
        val entries = listOf(
            entry("a", today, "Завтрак", "Торт", grams(200), 1000, 100, 100, 100),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = target(10, 10, 10),
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак"),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals("Сверх нормы", view.card.headline)
        assertEquals("30", view.card.bigNumber)
        assertEquals("Один день мало что меняет, важнее среднее за неделю", view.card.note)
    }

    @Test
    fun pastDayShowsBelowNormNotRecordedAndCopyAsDayBefore() {
        val entries = listOf(
            entry("a", yesterday, "Завтрак", "Каша", grams(100), 1000, 300, 200, 200),
        )
        val previousDay = LocalDate(2026, 12, 22)
        val previous = FoodDay(
            day = previousDay,
            entries = listOf(
                entry("p1", previousDay, "Второй обед", "Суп", grams(300), 500, position = 0),
                entry("p2", previousDay, "Второй обед", "Хлеб", grams(60), 2500, position = 1),
                entry("p3", previousDay, "Второй обед", "Салат", grams(150), 500, position = 2),
                entry("p4", previousDay, "Второй обед", "Компот", grams(200), 200, position = 3),
            ),
            choice = null,
            meals = null,
            skippedMeals = emptyList(),
            saved = null,
        )
        val view = diaryView(
            day = yesterday,
            today = today,
            data = day(
                yesterday,
                entries,
                meals = listOf("Завтрак", "Второй обед", "Перекус", "Полдник"),
                skipped = listOf("Полдник"),
            ),
            norm = target(),
            mealLists = listOf(MealList("ml1", "Main", listOf("Завтрак", "Обед"))),
            plainMeals = emptyList(),
            previous = previous,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertTrue(view.isPast)
        assertEquals("Вчера", view.header.title)
        assertEquals("Меньше нормы", view.card.headline)
        assertEquals("2\u00A0010", view.card.bigNumber)
        assertEquals("Не записано: второй обед, перекус", view.card.note)
        assertEquals(
            listOf("Завтрак", "Второй обед", "Перекус", "Полдник"),
            view.plannedMeals,
        )
        val secondLunch = view.meals.first { it.name == "Второй обед" }
        assertEquals(DiaryMealState.EMPTY, secondLunch.state)
        assertEquals("Как накануне: суп, хлеб, салат", secondLunch.copyText)
        val skipped = view.meals.first { it.name == "Полдник" }
        assertEquals(DiaryMealState.SKIPPED, skipped.state)
        assertNull(skipped.copyText)
        assertTrue(view.header.canNext)
    }

    @Test
    fun copyLabelIsLikeYesterdayOnToday() {
        val previous = day(
            yesterday,
            listOf(entry("p1", yesterday, "Ужин", "Рыба", grams(150), 2000)),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Ужин"),
            previous = previous,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        val dinner = view.meals.first { it.name == "Ужин" }
        assertEquals("Как вчера: рыба", dinner.copyText)
        assertEquals("0\u00A0ккал", dinner.summaryText)

        val englishPrevious = day(
            yesterday,
            listOf(entry("p1", yesterday, "Dinner", "Fish", grams(150), 2000)),
        )
        val english = diaryView(
            day = today,
            today = today,
            data = day(today),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Breakfast", "Dinner"),
            previous = englishPrevious,
            products = emptyList(),
            dishes = emptyList(),
            language = "en",
        )
        assertEquals("Like yesterday: fish", english.meals.first { it.name == "Dinner" }.copyText)
    }

    @Test
    fun copyLabelIsLikeLastTimeWhenPreviousIsOlder() {
        val older = LocalDate(2026, 12, 20)
        val oldDay = day(
            older,
            listOf(entry("p1", older, "Ужин", "Рыба", grams(150), 2000)),
        )
        val todayView = diaryView(
            day = today,
            today = today,
            data = day(today),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Ужин"),
            previous = oldDay,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals(
            "Как в прошлый раз: рыба",
            todayView.meals.first { it.name == "Ужин" }.copyText,
        )

        val pastView = diaryView(
            day = yesterday,
            today = today,
            data = day(yesterday),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Ужин"),
            previous = oldDay,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals(
            "Как в прошлый раз: рыба",
            pastView.meals.first { it.name == "Ужин" }.copyText,
        )

        val englishOld = day(
            older,
            listOf(entry("p1", older, "Dinner", "Fish", grams(150), 2000)),
        )
        val english = diaryView(
            day = today,
            today = today,
            data = day(today),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Breakfast", "Dinner"),
            previous = englishOld,
            products = emptyList(),
            dishes = emptyList(),
            language = "en",
        )
        assertEquals(
            "Like last time: fish",
            english.meals.first { it.name == "Dinner" }.copyText,
        )
    }

    @Test
    fun diaryEntryInPiecesShowsCountAndWeight() {
        val entries = listOf(
            entry(
                "a", today, "Завтрак", "Яйцо", grams(110), 1430, 126, 95, 7,
                foodRef = "egg", unit = FoodUnitKind.PIECE,
            ),
            entry(
                "b", today, "Завтрак", "Каша", grams(100), 1000, 100, 50, 100,
                position = 1,
            ),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак"),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        val lines = view.meals.single().entries
        assertEquals("2\u00A0шт, 110\u00A0г", lines[0].amountText)
        assertEquals("100\u00A0г", lines[1].amountText)
    }

    @Test
    fun entriesUseGramsAndShowTotals() {
        val entries = listOf(
            entry("a", today, "Завтрак", "Яйцо", grams(110), 1430, 126, 95, 7, foodRef = "egg"),
            entry("b", today, "Завтрак", "Свой хлеб", grams(40), 2500, 80, 30, 500, foodRef = "own:x"),
            entry("c", today, "Завтрак", "Омлет", null, 0, totals = FoodTotals(2750, 200, 180, 10)),
        )
        val own = listOf(
            io.github.guluevruslan.bybb.data.OwnProduct(
                id = "own:x",
                name = "Свой хлеб",
                nutrients = Nutrients(2500, 80, 30, 500),
            ),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак"),
            previous = null,
            products = own,
            dishes = emptyList(),
            language = "ru",
        )
        val lines = view.meals.first().entries
        assertEquals("110\u00A0г", lines[0].amountText)
        assertEquals("157", lines[0].kcalText)
        assertEquals("40\u00A0г", lines[1].amountText)
        assertEquals("100", lines[1].kcalText)
        assertEquals("", lines[2].amountText)
        assertEquals("275", lines[2].kcalText)
        assertNull(view.card.extraNote)
    }

    @Test
    fun normOpensItsOwnMealListById() {
        val norms = listOf(
            io.github.guluevruslan.bybb.core.food.Norm(
                id = "n1",
                name = "Обычная",
                color = 0x1F3FD6,
                macros = Macros(140, 70, 230),
                mealListId = "ml1",
                days = io.github.guluevruslan.bybb.core.food.NormDays.EveryDay,
                taken = 1L,
            ),
        )
        val lists = listOf(MealList("ml1", "Main", listOf("Завтрак", "Второй завтрак", "Ужин")))
        val view = diaryView(
            day = today,
            today = today,
            data = day(today),
            norm = target(),
            mealLists = lists,
            plainMeals = emptyList(),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
            norms = norms,
        )
        assertEquals(listOf("Завтрак", "Второй завтрак", "Ужин"), view.meals.map { it.name })
        assertEquals(listOf("Завтрак", "Второй завтрак", "Ужин"), view.plannedMeals)
        assertTrue(view.meals.none { it.name == "Обед" })
    }

    @Test
    fun mealSuggestionsSkipExistingMealsAndAddUsualOnes() {
        assertEquals(
            listOf("Второй завтрак", "Полдник", "Второй перекус", "Поздний ужин"),
            mealSuggestions("ru", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        )
        assertEquals(
            listOf("Second breakfast", "Lunch", "Afternoon snack", "Dinner", "Snack", "Second snack", "Late dinner"),
            mealSuggestions("en", listOf("Breakfast")),
        )
        assertTrue(
            mealSuggestions("ru", listOf("Завтрак", "второй завтрак"))
                .none { it.equals("Второй завтрак", true) },
        )
    }

    @Test
    fun unplannedMealWithEntriesIsShownAfterPlannedOnes() {
        val entries = listOf(
            entry("a", today, "Поздний ужин", "Творог", grams(200), 1590, 165, 90, 20),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Обед"),
            previous = null,
            products = emptyList(),
            dishes = emptyList(),
            language = "ru",
        )
        assertEquals(listOf("Завтрак", "Обед", "Поздний ужин"), view.meals.map { it.name })
        assertEquals(listOf("Завтрак", "Обед"), view.plannedMeals)
        assertEquals(listOf("Завтрак", "Обед", "Поздний ужин"), view.usedMeals)
        assertEquals(DiaryMealState.FILLED, view.meals.last().state)
    }

    @Test
    fun diaryLinesTakeTheBrandOnlyFromOwnProducts() {
        val entries = listOf(
            entry("a", today, "Обед", "Кетчуп", grams(100), 1010, 10, 1, 274, 0, "own:1", "Heinz"),
            entry("b", today, "Обед", "Яйцо", grams(100), 1550, 126, 106, 11, 1, "egg-boiled", "варёное"),
            entry("c", today, "Обед", "Салат", grams(100), 1000, 100, 50, 100, 2, "dish:1", "Heinz"),
            entry("d", today, "Обед", "Кетчуп", grams(100), 1010, 10, 1, 274, 3, "own:99", "Heinz"),
            entry("e", today, "Обед", "Кетчуп Heinz", grams(100), 1010, 10, 1, 274, 4, null, "Heinz"),
        )
        val view = diaryView(
            day = today,
            today = today,
            data = day(today, entries),
            norm = null,
            mealLists = emptyList(),
            plainMeals = listOf("Завтрак", "Обед"),
            previous = null,
            products = listOf(
                OwnProduct(
                    id = "own:1",
                    name = "Кетчуп",
                    nutrients = Nutrients(1010, 10, 1, 274),
                    brand = "Heinz",
                ),
            ),
            dishes = emptyList(),
            language = "ru",
        )
        val lines = view.meals.single { it.name == "Обед" }.entries.associateBy { it.id }
        assertEquals("Кетчуп Heinz", lines.getValue("a").name)
        assertEquals("Heinz", lines.getValue("a").brand)
        assertEquals("Яйцо варёное", lines.getValue("b").name)
        assertNull(lines.getValue("b").brand)
        assertEquals("Салат Heinz", lines.getValue("c").name)
        assertNull(lines.getValue("c").brand)
        assertEquals("Кетчуп Heinz", lines.getValue("d").name)
        assertEquals("Heinz", lines.getValue("d").brand)
        assertEquals("Кетчуп Heinz", lines.getValue("e").name)
        assertNull(lines.getValue("e").brand)
    }
}
