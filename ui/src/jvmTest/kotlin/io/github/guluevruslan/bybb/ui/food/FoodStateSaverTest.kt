package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.Recalculate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class FoodStateSaverTest {
    private val day = LocalDate(2026, 12, 24)

    private fun save(state: FoodState): Any? =
        with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }

    private fun restore(value: Any): FoodState =
        assertNotNull(FoodState.Saver.restore(value))

    private val ownPart = OwnPart(
        ref = "egg-boiled",
        title = "Яйцо варёное",
        nutrients = Nutrients(1550, 126, 106, 11),
        amountText = "2",
        unit = FoodUnitKind.PIECE,
        units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
    )

    private val snapshotPart = OwnSnapshotPart(
        ref = "egg-boiled",
        title = "Яйцо варёное",
        nutrients = Nutrients(1550, 126, 106, 11),
        amount = 1000,
        unit = FoodUnitKind.PIECE,
    )

    private fun original(): OwnOriginal = OwnOriginal(
        name = "Плов",
        kcal = 1234,
        protein = 140,
        fat = 90,
        carbs = 30,
        totalWeight = 1500,
        parts = listOf(snapshotPart),
        nutrients = Nutrients(1234, 140, 90, 30),
        servings = 4,
        brand = "Домашний",
    )

    private fun productEditor(): OwnEditor = OwnEditor(
        kind = OwnKind.PRODUCT,
        editId = "own:1",
        target = FoodAddTarget(day, "Завтрак"),
        plain = true,
        name = "Творог",
        brand = "Бренд",
        kcalText = "149",
        proteinText = "14",
        fatText = "9",
        carbsText = "3",
        weightText = "200",
        servingsText = "2",
        searchOpen = true,
        searchQuery = "твор",
        deleteAsk = true,
        recalc = RecalcSheet(EntryCounts(1, 2, 3), Recalculate.DAYS30),
        unsavedAsk = true,
        original = original(),
    )

    private fun dishEditor(): OwnEditor = OwnEditor(
        kind = OwnKind.DISH,
        editId = "dish:1",
        name = "Плов",
        parts = listOf(
            ownPart,
            OwnPart(
                ref = "rice",
                title = "Рис",
                nutrients = Nutrients(1300),
                amountText = "300",
                unit = null,
                units = listOf(FoodUnit.GRAM),
            ),
        ),
        searchOpen = true,
        searchQuery = "рис",
        original = original().copy(name = "Плов домашний"),
    )

    private fun normEditor(days: NormDays, draft: ScheduleDraft?): NormEditorState = NormEditorState(
        editId = "n1",
        origin = NormOrigin.DAY,
        name = "Обычная",
        color = 0xFFC61A,
        proteinText = "140",
        fatText = "70",
        carbsText = "230",
        mealListId = "ml1",
        days = days,
        baseline = NormBaseline("Обычная", 0xFFC61A, Macros(140, 70, 230), "ml1", NormDays.EveryDay),
        scheduleSheet = draft != null,
        deleteAsk = true,
        unsavedAsk = true,
        scheduleDraft = draft,
        scheduleMonth = "2027-01",
        clashAsk = true,
    )

    private fun mealEditor(): MealListEditorState = MealListEditorState(
        editId = "ml1",
        origin = MealListOrigin.NORM,
        name = "Два обеда",
        rows = listOf(
            MealDraftRow("m0", "Завтрак"),
            MealDraftRow("m1", "Второй обед"),
            MealDraftRow("m2", "Ужин"),
        ),
        nextRowId = 7,
        baseline = MealListBaseline("Обычный", listOf("Завтрак", "Обед")),
        deleteAsk = true,
        unsavedAsk = true,
    )

    private fun amountWithNutrients(): AmountSheet = AmountSheet(
        entryId = "entry-1",
        day = day,
        meal = "Завтрак",
        ref = "egg-boiled",
        name = "Яйцо",
        state = "варёное",
        nutrients = Nutrients(1550, 126, 106, 11),
        units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
        unitKind = FoodUnitKind.PIECE,
        countText = "2",
        dishServings = 4,
        dishCookedWeight = 500,
        stalePart = true,
        stalePartWeighted = false,
    )

    private fun amountWithTotalsOnly(): AmountSheet = AmountSheet(
        entryId = "entry-2",
        day = day,
        meal = "Обед",
        name = "Суп",
        totals = FoodTotals(500, 30, 20, 50),
        units = listOf(FoodUnit.GRAM),
        unitKind = FoodUnitKind.GRAM,
        countText = "100",
    )

    private fun fullState(): FoodState = FoodState(
        screen = FoodScreen.NORM,
        mealsOrigin = FoodScreen.SETTINGS,
        meals = listOf(MealChoice("Завтрак", true), MealChoice("Обед", false)),
        mealSheetOpen = true,
        mealDraft = "Поздний ужин",
        mealError = MealError.DUPLICATE,
        followToday = false,
        selectedDay = LocalDate(2026, 12, 20),
        expandedMeals = setOf("завтрак", "обед"),
        addMealSheetOpen = true,
        addMealDraft = "Перекус",
        addMealError = MealError.TOO_LONG,
        addTarget = FoodAddTarget(LocalDate(2026, 12, 21), "Обед"),
        undoIds = listOf("e1", "e2"),
        addQuery = "яйцо",
        amount = amountWithNutrients(),
        numbers = NumbersSheet(day, "Обед", "Омлет", "20", "10,5", "30"),
        own = OwnFoodState(editor = productEditor(), waitingDish = dishEditor()),
        setupFromSettings = true,
        norm = NormEditing(
            editor = normEditor(
                NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
                ScheduleDraft(
                    kind = ScheduleOptionKind.DATES,
                    dates = setOf(LocalDate(2027, 1, 7)),
                ),
            ),
        ),
        mealList = MealListEditing(editor = mealEditor()),
        calc = CalcEditing(
            ui = CalcUi(
                origin = CalcOrigin.NORM,
                source = CalcSource.HAND,
                sex = Sex.FEMALE,
                ageText = "31",
                heightText = "169,5",
                weightText = "69,2",
                goalWeightText = "63",
                updateParams = false,
                activity = Activity.HIGH,
                tempo = CalcTempo.FAST,
                formula = Formula.HARRIS,
            ),
        ),
        daySheet = DaySheetState(
            day = day,
            originalChoice = DayChoice.Norm("n1"),
            originalMeals = listOf("Завтрак", "Обед"),
            choice = DayChoice.WithoutNorm,
            meals = listOf("Обед"),
            listId = "ml2",
            choiceTouched = true,
        ),
        stats = StatsUi(
            kind = PeriodKind.MONTH,
            anchor = LocalDate(2026, 12, 1),
            selectedDay = LocalDate(2026, 12, 21),
            fromCalendar = true,
        ),
        diaryBackToTotals = true,
        diaryFromCalendar = true,
        foodCalendar = FoodCalendarUi(YearMonth(2026, 11), LocalDate(2026, 11, 9)),
        mineQuery = "кот",
        mineProductsOpen = true,
        mineDishesOpen = true,
    )

    private fun assertSameFoodFields(expected: FoodState, actual: FoodState) {
        assertEquals(expected.screen, actual.screen)
        assertEquals(expected.mealsOrigin, actual.mealsOrigin)
        assertEquals(expected.meals, actual.meals)
        assertEquals(expected.mealSheetOpen, actual.mealSheetOpen)
        assertEquals(expected.mealDraft, actual.mealDraft)
        assertEquals(expected.mealError, actual.mealError)
        assertEquals(expected.followToday, actual.followToday)
        assertEquals(expected.selectedDay, actual.selectedDay)
        assertEquals(expected.expandedMeals, actual.expandedMeals)
        assertEquals(expected.addMealSheetOpen, actual.addMealSheetOpen)
        assertEquals(expected.addMealDraft, actual.addMealDraft)
        assertEquals(expected.addMealError, actual.addMealError)
        assertEquals(expected.addTarget, actual.addTarget)
        assertEquals(expected.undoIds, actual.undoIds)
        assertEquals(expected.addQuery, actual.addQuery)
        assertEquals(expected.amount, actual.amount)
        assertEquals(expected.numbers, actual.numbers)
        assertEquals(expected.own.editor, actual.own.editor)
        assertEquals(expected.own.waitingDish, actual.own.waitingDish)
        assertEquals(expected.norm.editor, actual.norm.editor)
        assertEquals(expected.mealList.editor, actual.mealList.editor)
        assertEquals(expected.setupFromSettings, actual.setupFromSettings)
        assertEquals(expected.calc.ui, actual.calc.ui)
        assertEquals(expected.daySheet, actual.daySheet)
        assertEquals(expected.stats, actual.stats)
        assertEquals(expected.diaryBackToTotals, actual.diaryBackToTotals)
        assertEquals(expected.diaryFromCalendar, actual.diaryFromCalendar)
        assertEquals(expected.foodCalendar, actual.foodCalendar)
        assertEquals(expected.mineQuery, actual.mineQuery)
        assertEquals(expected.mineProductsOpen, actual.mineProductsOpen)
        assertEquals(expected.mineDishesOpen, actual.mineDishesOpen)
        assertFalse(actual.saving)
    }

    private fun roundTrip(state: FoodState) {
        val saved = assertNotNull(save(state))
        val restored = restore(saved)
        assertSameFoodFields(state, restored)
        assertEquals(saved, save(restored))
    }

    @Test
    fun everySavedFieldRoundTrips() {
        roundTrip(fullState())
        roundTrip(
            FoodState(
                screen = FoodScreen.DIARY,
                meals = listOf(MealChoice("Завтрак", true)),
                amount = amountWithTotalsOnly(),
                numbers = NumbersSheet(day, "Обед", "Омлет", "20", "10,5", "30"),
                own = OwnFoodState(editor = productEditor()),
                stats = StatsUi(PeriodKind.WEEK, day),
                foodCalendar = FoodCalendarUi(YearMonth(2026, 12), day),
            ),
        )
        roundTrip(
            FoodState(
                screen = FoodScreen.NORM,
                norm = NormEditing(
                    editor = normEditor(
                        NormDays.Dates(setOf(LocalDate(2027, 1, 7))),
                        ScheduleDraft(
                            kind = ScheduleOptionKind.DATES,
                            dates = setOf(LocalDate(2027, 1, 7)),
                        ),
                    ),
                ),
                own = OwnFoodState(waitingDish = dishEditor()),
            ),
        )
        roundTrip(
            FoodState(
                screen = FoodScreen.MEAL_LIST,
                mealList = MealListEditing(editor = mealEditor()),
                calc = CalcEditing(ui = CalcUi(origin = CalcOrigin.SETUP)),
                mineQuery = "сыр",
                mineProductsOpen = true,
                diaryBackToTotals = true,
            ),
        )
        roundTrip(
            FoodState(
                screen = FoodScreen.TOTALS,
                daySheet = DaySheetState(
                    day = day,
                    originalChoice = DayChoice.WithoutNorm,
                    originalMeals = listOf("Завтрак"),
                    choice = DayChoice.Norm("n1"),
                    meals = listOf("Обед", "Ужин"),
                    listId = "ml2",
                    choiceTouched = true,
                ),
                diaryFromCalendar = true,
            ),
        )
    }

    @Test
    fun normEditorRoundTripsForEachKindOfDays() {
        val rules = listOf(
            NormDays.EveryDay,
            NormDays.None,
            NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            NormDays.ByTraining(training = true, rest = false),
            NormDays.Dates(setOf(LocalDate(2027, 1, 7), LocalDate(2026, 12, 24))),
        )
        for (rule in rules) {
            val state = FoodState(
                screen = FoodScreen.NORM,
                norm = NormEditing(editor = normEditor(rule, scheduleDraftOf(rule))),
            )
            roundTrip(state)
        }
    }

    @Test
    fun missingScheduleDraftWithOpenSheetFallsBackToTheDays() {
        val days = NormDays.Weekdays(setOf(DayOfWeek.FRIDAY))
        val state = FoodState(
            screen = FoodScreen.NORM,
            norm = NormEditing(
                editor = normEditor(
                    days,
                    ScheduleDraft(ScheduleOptionKind.WEEKDAYS, weekdays = setOf(DayOfWeek.FRIDAY)),
                ),
            ),
        )
        val saved = state.saveValues()
        val normUi = HashMap(saved["normUi"] as Map<*, *>)
        val editor = HashMap(normUi["editor"] as Map<*, *>).also { it.remove("scheduleDraft") }
        normUi["editor"] = editor
        val values = HashMap(saved).also { it["normUi"] = normUi }
        val restored = FoodState.restore(values)
        val restoredEditor = assertNotNull(restored.norm.editor)
        assertTrue(restoredEditor.scheduleSheet)
        assertEquals(scheduleDraftOf(days), restoredEditor.scheduleDraft)
    }

    @Test
    fun restoreRulesKeepDefaultsAndRanges() {
        val saved = fullState().saveValues()

        val amount = HashMap(saved["amount"] as Map<*, *>).also { it.remove("stalePartWeighted") }
        val withoutWeighted = HashMap(saved).also { it["amount"] = amount }
        assertTrue(assertNotNull(FoodState.restore(withoutWeighted).amount).stalePartWeighted)

        val wrongUnit = HashMap(saved["amount"] as Map<*, *>).also {
            it["unitKind"] = FoodUnitKind.CUP.name
        }
        val withWrongUnit = HashMap(saved).also { it["amount"] = wrongUnit }
        assertEquals(FoodUnitKind.GRAM, assertNotNull(FoodState.restore(withWrongUnit).amount).unitKind)

        val ownDish = HashMap(saved["ownDish"] as Map<*, *>)
        val dishParts = ownDish["parts"] as List<*>
        val badParts = listOf(
            HashMap(dishParts.first() as Map<*, *>).also { it["kcal"] = -1 },
            HashMap(dishParts.last() as Map<*, *>),
        )
        ownDish["parts"] = badParts
        val withBadPart = HashMap(saved).also { it["ownDish"] = ownDish }
        assertTrue(assertNotNull(FoodState.restore(withBadPart).own.waitingDish).parts.isEmpty())

        val ownBroken = HashMap(saved["own"] as Map<*, *>)
        val original = HashMap(ownBroken["original"] as Map<*, *>).also { it.remove("name") }
        ownBroken["original"] = original
        val withBadOriginal = HashMap(saved).also { it["own"] = ownBroken }
        assertNull(FoodState.restore(withBadOriginal).own.editor)

        val normUi = HashMap(saved["normUi"] as Map<*, *>)
        val mealEditor = HashMap(normUi["mealEditor"] as Map<*, *>).also { it["nextRowId"] = 1 }
        normUi["mealEditor"] = mealEditor
        val withSmallRowId = HashMap(saved).also { it["normUi"] = normUi }
        val meal = assertNotNull(FoodState.restore(withSmallRowId).mealList.editor)
        assertEquals(meal.rows.size, meal.nextRowId)

        val emptyAmount = mapOf("day" to day.toString(), "meal" to "Завтрак")
        val withEmptyAmount = HashMap(saved).also { it["amount"] = emptyAmount }
        assertNull(FoodState.restore(withEmptyAmount).amount)
    }

    @Test
    fun missingOrWrongTypedTopLevelKeyDoesNotThrowAndKeepsOtherFields() {
        val saved = assertNotNull(save(fullState())) as HashMap<String, Any>
        for (key in saved.keys.toList()) {
            val missing = HashMap(saved).also { it.remove(key) }
            assertOtherKeysKept(saved, restore(missing), key)

            val wrong = HashMap(saved).also { it[key] = wrongTypeFor(saved.getValue(key)) }
            assertOtherKeysKept(saved, restore(wrong), key)
        }
    }

    private fun assertOtherKeysKept(
        original: Map<String, Any>,
        restored: FoodState,
        brokenKey: String,
    ) {
        val resaved = assertNotNull(save(restored)) as Map<*, *>
        for ((key, value) in original) {
            if (key == brokenKey) continue
            assertEquals(value, resaved[key], "key $key changed after breaking $brokenKey")
        }
    }

    @Test
    fun missingOrWrongTypedKeyOfNestedMapsDoesNotThrow() {
        val saved = assertNotNull(save(fullState())) as HashMap<String, Any>
        val paths = listOf(
            listOf("own"),
            listOf("amount"),
            listOf("normUi", "editor"),
        )
        for (path in paths) {
            val nested = nestedMap(saved, path)
            for (key in nested.keys.toList()) {
                assertNotNull(FoodState.restore(mutateNested(saved, path, key, null, remove = true)))
                val wrong = mutateNested(
                    saved,
                    path,
                    key,
                    wrongTypeFor(nested.getValue(key)),
                    remove = false,
                )
                assertNotNull(FoodState.restore(wrong))
            }
        }
    }

    private fun wrongTypeFor(value: Any): Any = when (value) {
        is String -> 42
        is Int -> "wrong"
        is Boolean -> 42
        is Map<*, *> -> "wrong"
        is List<*> -> "wrong"
        else -> 42
    }

    private fun deepCopy(value: Any?): Any? = when (value) {
        is Map<*, *> -> HashMap<String, Any>().also { copy ->
            for ((key, item) in value) {
                if (key is String && item != null) copy[key] = deepCopy(item)!!
            }
        }
        is List<*> -> ArrayList<Any>().also { copy ->
            for (item in value) if (item != null) copy.add(deepCopy(item)!!)
        }
        else -> value
    }

    @Suppress("UNCHECKED_CAST")
    private fun nestedMap(root: Map<String, Any>, path: List<String>): MutableMap<String, Any> {
        var current = root as MutableMap<String, Any>
        for (key in path) current = current[key] as MutableMap<String, Any>
        return current
    }

    private fun mutateNested(
        root: Map<String, Any>,
        path: List<String>,
        key: String,
        replacement: Any?,
        remove: Boolean,
    ): Map<String, Any> {
        val copy = deepCopy(root) as MutableMap<String, Any>
        val nested = nestedMap(copy, path)
        if (remove) nested.remove(key) else nested[key] = replacement ?: "wrong"
        return copy
    }

    @Test
    fun savedValueContainsOnlyPlainAndroidTypes() {
        val saved = requireNotNull(save(fullState()))
        assertPlain(saved)
    }

    private fun assertPlain(value: Any?) {
        when (value) {
            is String, is Int, is Boolean -> Unit
            is Map<*, *> -> {
                assertTrue(value is HashMap<*, *>, "map is ${value::class}")
                for ((key, item) in value) {
                    assertTrue(key is String, "key is $key")
                    assertPlain(item)
                }
            }
            is List<*> -> {
                assertTrue(value is ArrayList<*>, "list is ${value::class}")
                for (item in value) assertPlain(item)
            }
            else -> fail("unexpected saved value: $value")
        }
    }

    @Test
    fun savedTopLevelNamesAreTheFullNamedSet() {
        val saved = assertNotNull(save(fullState())) as Map<*, *>
        assertEquals(
            setOf(
                "screen", "mealsOrigin", "meals", "mealSheetOpen", "mealDraft",
                "mealError", "followToday", "selectedDay", "expandedMeals",
                "addMealSheetOpen", "addMealDraft", "addMealError", "addTarget",
                "undoIds", "addQuery", "amount", "numbers", "own", "normUi",
                "calc", "daySheet", "stats", "diaryBackToTotals",
                "diaryFromCalendar", "calendar", "ownDish", "mine",
            ),
            saved.keys,
        )
    }

    @Test
    fun defaultFoodStateRoundTripsToTheSameDefaults() {
        val state = FoodState()
        val restored = restore(assertNotNull(save(state)))
        assertSameFoodFields(state, restored)
        assertEquals(save(state), save(restored))
    }

    @Test
    fun missingOrWrongShapeGivesNewState() {
        val oldList = listOf("DIARY", "FIRST")
        assertSameFoodFields(FoodState(), restore(oldList))
        assertSameFoodFields(FoodState(), FoodState.restore(null))
        assertSameFoodFields(FoodState(), FoodState.restore(emptyMap<String, Any>()))
    }
}
