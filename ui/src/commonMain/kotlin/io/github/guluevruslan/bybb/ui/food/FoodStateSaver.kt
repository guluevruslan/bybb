package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.common.SavedValues
import io.github.guluevruslan.bybb.ui.common.savedMap
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/**
 * Saves the food state as named maps instead of a positional list, so a new
 * field cannot shift the values of another object.
 */
internal object FoodStateSaver : Saver<FoodState, Any> {
    override fun SaverScope.save(value: FoodState): Any? = saveFoodState(value)

    override fun restore(value: Any): FoodState? = restoreFoodState(value as? Map<*, *>)
}

internal fun saveFoodState(state: FoodState): HashMap<String, Any> = savedMap(
    "screen" to state.screen?.name,
    "mealsOrigin" to state.mealsOrigin.name,
    "meals" to state.meals.map { savedMap("name" to it.name, "marked" to it.marked) },
    "mealSheetOpen" to state.mealSheetOpen,
    "mealDraft" to state.mealDraft,
    "mealError" to state.mealError?.name,
    "followToday" to state.followToday,
    "selectedDay" to state.selectedDay?.toString(),
    "expandedMeals" to state.expandedMeals.sorted(),
    "addMealSheetOpen" to state.addMealSheetOpen,
    "addMealDraft" to state.addMealDraft,
    "addMealError" to state.addMealError?.name,
    "addTarget" to state.addTarget?.let(::saveAddTarget),
    "undoIds" to state.undoIds,
    "addQuery" to state.addQuery,
    "amount" to state.amount?.let(::saveAmount),
    "numbers" to state.numbers?.let(::saveNumbers),
    "own" to state.own.editor?.let(::saveOwn),
    "normUi" to saveNormUi(state),
    "calc" to state.calc.ui?.let(::saveCalcUi),
    "daySheet" to state.daySheet?.let(::saveDaySheet),
    "stats" to state.stats?.let(::saveStats),
    "diaryBackToTotals" to state.diaryBackToTotals,
    "diaryFromCalendar" to state.diaryFromCalendar,
    "calendar" to saveCalendar(state.foodCalendar),
    "ownDish" to state.own.waitingDish?.let(::saveOwn),
    "mine" to savedMap(
        "query" to state.mineQuery,
        "productsOpen" to state.mineProductsOpen,
        "dishesOpen" to state.mineDishesOpen,
    ),
)

internal fun restoreFoodState(values: Map<*, *>?): FoodState {
    if (values == null || values.isEmpty()) return FoodState()
    val root = SavedValues(values)
    val mine = root.child("mine")
    val normUi = root.childOrNull("normUi")
    return FoodState(
        screen = root.enumOf<FoodScreen>("screen"),
        mealsOrigin = root.enumOf<FoodScreen>("mealsOrigin") ?: FoodScreen.FIRST,
        meals = restoreMeals(root.list("meals")),
        mealSheetOpen = root.boolean("mealSheetOpen") ?: false,
        mealDraft = root.string("mealDraft") ?: "",
        mealError = root.enumOf<MealError>("mealError"),
        followToday = root.boolean("followToday") ?: true,
        selectedDay = root.date("selectedDay"),
        expandedMeals = root.list("expandedMeals")
            ?.mapNotNull { it as? String }
            ?.toSet()
            .orEmpty(),
        addMealSheetOpen = root.boolean("addMealSheetOpen") ?: false,
        addMealDraft = root.string("addMealDraft") ?: "",
        addMealError = root.enumOf<MealError>("addMealError"),
        addTarget = root.childOrNull("addTarget")?.let(::restoreAddTarget),
        undoIds = root.list("undoIds")
            ?.mapNotNull { it as? String }
            .orEmpty(),
        addQuery = root.string("addQuery") ?: "",
        amount = root.childOrNull("amount")?.let(::restoreAmount),
        numbers = root.childOrNull("numbers")?.let(::restoreNumbers),
        own = OwnFoodState(
            editor = root.childOrNull("own")?.let(::restoreOwn),
            waitingDish = root.childOrNull("ownDish")?.let(::restoreOwn),
        ),
        norm = NormEditing(editor = normUi?.childOrNull("editor")?.let(::restoreNormEditor)),
        mealList = MealListEditing(editor = normUi?.childOrNull("mealEditor")?.let(::restoreMealEditor)),
        setupFromSettings = normUi?.boolean("setupFromSettings") ?: false,
        calc = CalcEditing(ui = root.childOrNull("calc")?.let(::restoreCalcUi)),
        daySheet = root.childOrNull("daySheet")?.let(::restoreDaySheet),
        stats = root.childOrNull("stats")?.let(::restoreStats),
        diaryBackToTotals = root.boolean("diaryBackToTotals") ?: false,
        diaryFromCalendar = root.boolean("diaryFromCalendar") ?: false,
        foodCalendar = restoreCalendar(root.child("calendar")),
        mineQuery = mine.string("query") ?: "",
        mineProductsOpen = mine.boolean("productsOpen") ?: false,
        mineDishesOpen = mine.boolean("dishesOpen") ?: false,
    )
}

private fun restoreMeals(raw: List<*>?): List<MealChoice> = raw?.mapNotNull { item ->
    val values = SavedValues(item as? Map<*, *>)
    val name = values.string("name") ?: return@mapNotNull null
    MealChoice(name, values.boolean("marked") ?: false)
}.orEmpty()

private fun saveAddTarget(target: FoodAddTarget): HashMap<String, Any> = savedMap(
    "day" to target.day.toString(),
    "meal" to target.meal,
)

private fun restoreAddTarget(values: SavedValues): FoodAddTarget? {
    val day = values.date("day") ?: return null
    val meal = values.string("meal") ?: return null
    if (meal.isEmpty()) return null
    return FoodAddTarget(day, meal)
}

private fun saveAmount(sheet: AmountSheet): HashMap<String, Any> = savedMap(
    "entryId" to sheet.entryId?.ifEmpty { null },
    "day" to sheet.day.toString(),
    "meal" to sheet.meal,
    "ref" to sheet.ref?.ifEmpty { null },
    "name" to sheet.name,
    "state" to sheet.state?.ifEmpty { null },
    "nutrients" to sheet.nutrients?.let(::saveNutrients),
    "totals" to sheet.totals?.let(::saveTotals),
    "units" to sheet.units.map(::saveFoodUnit),
    "unitKind" to sheet.unitKind.name,
    "countText" to sheet.countText,
    "dishServings" to sheet.dishServings,
    "dishCookedWeight" to sheet.dishCookedWeight,
    "stalePart" to sheet.stalePart,
    "stalePartWeighted" to sheet.stalePartWeighted,
)

private fun restoreAmount(values: SavedValues): AmountSheet? {
    val day = values.date("day") ?: return null
    val meal = values.string("meal") ?: return null
    if (meal.isEmpty()) return null
    val nutrients = values.childOrNull("nutrients")?.let(::restoreNutrients)
    val totals = values.childOrNull("totals")?.let(::restoreTotals)
    val units = restoreUnits(values.list("units")).ifEmpty { listOf(FoodUnit.GRAM) }
    val entryId = values.string("entryId")?.takeIf { it.isNotEmpty() }
    if (entryId == null && nutrients == null && totals == null) return null
    val selected = values.enumOf<FoodUnitKind>("unitKind")
    val unitKind = selected?.takeIf { kind -> units.any { it.kind == kind } }
        ?: FoodUnitKind.GRAM
    return AmountSheet(
        entryId = entryId,
        day = day,
        meal = meal,
        ref = values.string("ref")?.takeIf { it.isNotEmpty() },
        name = values.string("name") ?: "",
        state = values.string("state")?.takeIf { it.isNotEmpty() },
        nutrients = nutrients,
        totals = totals,
        units = units,
        unitKind = unitKind,
        countText = values.string("countText") ?: "",
        dishServings = values.int("dishServings")?.takeIf { it >= 0 },
        dishCookedWeight = values.int("dishCookedWeight")?.takeIf { it >= 0 },
        stalePart = values.boolean("stalePart") ?: false,
        stalePartWeighted = values.boolean("stalePartWeighted") ?: true,
    )
}

private fun saveNutrients(nutrients: Nutrients): HashMap<String, Any> = savedMap(
    "kcal" to nutrients.kcal,
    "protein" to nutrients.protein,
    "fat" to nutrients.fat,
    "carbs" to nutrients.carbs,
)

private fun restoreNutrients(values: SavedValues): Nutrients? {
    val kcal = values.int("kcal")?.takeIf { it >= 0 } ?: return null
    return runCatching {
        Nutrients(
            kcal = kcal,
            protein = values.int("protein")?.takeIf { it >= 0 },
            fat = values.int("fat")?.takeIf { it >= 0 },
            carbs = values.int("carbs")?.takeIf { it >= 0 },
        )
    }.getOrNull()
}

private fun saveTotals(totals: FoodTotals): HashMap<String, Any> = savedMap(
    "kcal" to totals.kcal,
    "protein" to totals.protein,
    "fat" to totals.fat,
    "carbs" to totals.carbs,
)

private fun restoreTotals(values: SavedValues): FoodTotals? {
    val kcal = values.int("kcal")?.takeIf { it >= 0 } ?: return null
    return runCatching {
        FoodTotals(
            kcal = kcal,
            protein = values.int("protein")?.takeIf { it >= 0 },
            fat = values.int("fat")?.takeIf { it >= 0 },
            carbs = values.int("carbs")?.takeIf { it >= 0 },
        )
    }.getOrNull()
}

private fun saveFoodUnit(unit: FoodUnit): HashMap<String, Any> = savedMap(
    "kind" to unit.kind.name,
    "amount" to unit.amount,
)

private fun restoreUnits(raw: List<*>?): List<FoodUnit> = raw?.mapNotNull { item ->
    val values = SavedValues(item as? Map<*, *>)
    val kind = values.enumOf<FoodUnitKind>("kind") ?: return@mapNotNull null
    val amount = values.int("amount") ?: return@mapNotNull null
    runCatching { FoodUnit(kind, amount) }.getOrNull()
}.orEmpty()

private fun saveNumbers(sheet: NumbersSheet): HashMap<String, Any> = savedMap(
    "day" to sheet.day.toString(),
    "meal" to sheet.meal,
    "name" to sheet.name,
    "protein" to sheet.protein,
    "fat" to sheet.fat,
    "carbs" to sheet.carbs,
)

private fun restoreNumbers(values: SavedValues): NumbersSheet? {
    val day = values.date("day") ?: return null
    val meal = values.string("meal") ?: return null
    if (meal.isEmpty()) return null
    return NumbersSheet(
        day = day,
        meal = meal,
        name = values.string("name") ?: "",
        protein = values.string("protein") ?: "",
        fat = values.string("fat") ?: "",
        carbs = values.string("carbs") ?: "",
    )
}

private fun saveOwn(editor: OwnEditor): HashMap<String, Any> = savedMap(
    "kind" to editor.kind.name,
    "editId" to editor.editId?.ifEmpty { null },
    "target" to editor.target?.let(::saveAddTarget),
    "plain" to editor.plain,
    "name" to editor.name,
    "brand" to editor.brand,
    "kcalText" to editor.kcalText,
    "proteinText" to editor.proteinText,
    "fatText" to editor.fatText,
    "carbsText" to editor.carbsText,
    "weightText" to editor.weightText,
    "servingsText" to editor.servingsText,
    "searchOpen" to editor.searchOpen,
    "searchQuery" to editor.searchQuery,
    "deleteAsk" to editor.deleteAsk,
    "unsavedAsk" to editor.unsavedAsk,
    "parts" to editor.parts.map(::saveOwnPart),
    "recalc" to editor.recalc?.let(::saveRecalc),
    "original" to editor.original?.let(::saveOriginal),
)

private fun restoreOwn(values: SavedValues): OwnEditor? {
    val kind = values.enumOf<OwnKind>("kind") ?: return null
    val recalcValues = values.childOrNull("recalc")
    val recalc = if (recalcValues == null) null else restoreRecalc(recalcValues) ?: return null
    val originalValues = values.childOrNull("original")
    val original = if (originalValues == null) {
        null
    } else {
        restoreOriginal(originalValues) ?: return null
    }
    return OwnEditor(
        kind = kind,
        editId = values.string("editId")?.takeIf { it.isNotEmpty() },
        target = values.childOrNull("target")?.let(::restoreAddTarget),
        plain = values.boolean("plain") ?: false,
        name = values.string("name") ?: "",
        brand = values.string("brand") ?: "",
        kcalText = values.string("kcalText") ?: "",
        proteinText = values.string("proteinText") ?: "",
        fatText = values.string("fatText") ?: "",
        carbsText = values.string("carbsText") ?: "",
        parts = restoreOwnParts(values.list("parts")),
        weightText = values.string("weightText") ?: "",
        servingsText = values.string("servingsText") ?: "",
        searchOpen = values.boolean("searchOpen") ?: false,
        searchQuery = values.string("searchQuery") ?: "",
        deleteAsk = values.boolean("deleteAsk") ?: false,
        recalc = recalc,
        unsavedAsk = values.boolean("unsavedAsk") ?: false,
        original = original,
    )
}

private fun saveOwnPart(part: OwnPart): HashMap<String, Any> = savedMap(
    "ref" to part.ref,
    "title" to part.title,
    "kcal" to part.nutrients.kcal,
    "protein" to part.nutrients.protein,
    "fat" to part.nutrients.fat,
    "carbs" to part.nutrients.carbs,
    "amountText" to part.amountText,
    "unit" to part.unit?.takeIf { it != FoodUnitKind.GRAM }?.name,
    "units" to part.units.map(::saveFoodUnit),
)

private fun restoreOwnParts(raw: List<*>?): List<OwnPart> {
    if (raw == null) return emptyList()
    val parts = mutableListOf<OwnPart>()
    for (item in raw) {
        val part = restoreOwnPart(item) ?: return emptyList()
        parts += part
    }
    return parts
}

private fun restoreOwnPart(item: Any?): OwnPart? {
    val values = SavedValues(item as? Map<*, *>)
    val ref = values.string("ref") ?: return null
    val title = values.string("title") ?: return null
    val amountText = values.string("amountText") ?: return null
    val nutrients = ownNutrients(
        kcal = values.int("kcal") ?: -1,
        protein = values.int("protein") ?: -1,
        fat = values.int("fat") ?: -1,
        carbs = values.int("carbs") ?: -1,
    ) ?: return null
    val (unit, units) = restorePartUnits(values.string("unit"), values.list("units"))
    return OwnPart(
        ref = ref,
        title = title,
        nutrients = nutrients,
        amountText = amountText,
        unit = unit,
        units = units,
    )
}

private fun restorePartUnits(
    unitName: String?,
    rawUnits: List<*>?,
): Pair<FoodUnitKind?, List<FoodUnit>> {
    val selected = unitKindFromName(unitName)
    val units = restoreUnits(rawUnits).distinctBy { it.kind }
    val safeUnits = if (units.isEmpty()) listOf(FoodUnit.GRAM) else units
    val unit = selected?.takeIf { kind -> safeUnits.any { it.kind == kind } }
    return unit to safeUnits
}

private fun saveRecalc(recalc: RecalcSheet): HashMap<String, Any> = savedMap(
    "counts" to savedMap(
        "sevenDays" to recalc.counts.sevenDays,
        "thirtyDays" to recalc.counts.thirtyDays,
        "allTime" to recalc.counts.allTime,
    ),
    "choice" to recalc.choice.name,
)

private fun restoreRecalc(values: SavedValues): RecalcSheet? {
    val choice = values.enumOf<Recalculate>("choice") ?: return null
    val counts = values.child("counts")
    val entries = EntryCounts(
        sevenDays = counts.int("sevenDays") ?: 0,
        thirtyDays = counts.int("thirtyDays") ?: 0,
        allTime = counts.int("allTime") ?: 0,
    )
    if (entries.allTime <= 0) return null
    return RecalcSheet(counts = entries, choice = choice)
}

private fun saveOriginal(original: OwnOriginal): HashMap<String, Any> = savedMap(
    "name" to original.name,
    "kcal" to original.kcal,
    "protein" to original.protein,
    "fat" to original.fat,
    "carbs" to original.carbs,
    "totalWeight" to original.totalWeight,
    "nutrients" to saveNutrients(original.nutrients),
    "parts" to original.parts.map(::saveSnapshotPart),
    "servings" to original.servings,
    "brand" to original.brand?.ifEmpty { null },
)

private fun restoreOriginal(values: SavedValues): OwnOriginal? {
    val name = values.string("name") ?: return null
    val kcal = values.int("kcal") ?: return null
    val nutrientsValues = values.childOrNull("nutrients") ?: return null
    val nutrientsKcal = nutrientsValues.int("kcal") ?: return null
    val nutrients = ownNutrients(
        kcal = nutrientsKcal,
        protein = nutrientsValues.int("protein") ?: -1,
        fat = nutrientsValues.int("fat") ?: -1,
        carbs = nutrientsValues.int("carbs") ?: -1,
    ) ?: return null
    val parts = restoreSnapshotParts(values.list("parts")) ?: return null
    return OwnOriginal(
        name = name,
        kcal = kcal,
        protein = values.int("protein")?.takeIf { it >= 0 },
        fat = values.int("fat")?.takeIf { it >= 0 },
        carbs = values.int("carbs")?.takeIf { it >= 0 },
        totalWeight = values.int("totalWeight")?.takeIf { it >= 0 },
        parts = parts,
        nutrients = nutrients,
        servings = values.int("servings")?.takeIf { it >= 0 },
        brand = values.string("brand")?.takeIf { it.isNotEmpty() },
    )
}

private fun saveSnapshotPart(part: OwnSnapshotPart): HashMap<String, Any> = savedMap(
    "ref" to part.ref,
    "title" to part.title,
    "kcal" to part.nutrients.kcal,
    "protein" to part.nutrients.protein,
    "fat" to part.nutrients.fat,
    "carbs" to part.nutrients.carbs,
    "amount" to part.amount,
    "unit" to part.unit?.takeIf { it != FoodUnitKind.GRAM }?.name,
)

private fun restoreSnapshotParts(raw: List<*>?): List<OwnSnapshotPart>? {
    if (raw == null) return emptyList()
    val parts = mutableListOf<OwnSnapshotPart>()
    for (item in raw) {
        val part = restoreSnapshotPart(item) ?: return null
        parts += part
    }
    return parts
}

private fun restoreSnapshotPart(item: Any?): OwnSnapshotPart? {
    val values = SavedValues(item as? Map<*, *>)
    val ref = values.string("ref") ?: return null
    val title = values.string("title") ?: return null
    val nutrients = ownNutrients(
        kcal = values.int("kcal") ?: -1,
        protein = values.int("protein") ?: -1,
        fat = values.int("fat") ?: -1,
        carbs = values.int("carbs") ?: -1,
    ) ?: return null
    val amount = values.int("amount") ?: return null
    if (amount !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return null
    return OwnSnapshotPart(
        ref = ref,
        title = title,
        nutrients = nutrients,
        amount = amount,
        unit = unitKindFromName(values.string("unit")),
    )
}

private fun unitKindFromName(name: String?): FoodUnitKind? =
    FoodUnitKind.entries.firstOrNull { it.name == name }?.takeIf { it != FoodUnitKind.GRAM }

private fun ownNutrients(kcal: Int, protein: Int, fat: Int, carbs: Int): Nutrients? {
    if (kcal !in 0..Nutrients.MAX_KCAL) return null
    return runCatching {
        if (protein < 0 && fat < 0 && carbs < 0) {
            Nutrients(kcal)
        } else {
            Nutrients(kcal, protein, fat, carbs)
        }
    }.getOrNull()
}

private fun saveNormUi(state: FoodState): HashMap<String, Any> = savedMap(
    "setupFromSettings" to state.setupFromSettings,
    "editor" to state.norm.editor?.let(::saveNormEditor),
    "mealEditor" to state.mealList.editor?.let(::saveMealEditor),
)

private fun saveBaseline(baseline: NormBaseline): HashMap<String, Any> = savedMap(
    "name" to baseline.name,
    "color" to baseline.color,
    "protein" to baseline.macros.protein,
    "fat" to baseline.macros.fat,
    "carbs" to baseline.macros.carbs,
    "mealListId" to baseline.mealListId?.ifEmpty { null },
    "days" to saveNormDays(baseline.days),
)

private fun restoreBaseline(values: SavedValues): NormBaseline? {
    val name = values.string("name") ?: return null
    val color = values.int("color") ?: return null
    val protein = values.int("protein") ?: return null
    val fat = values.int("fat") ?: return null
    val carbs = values.int("carbs") ?: return null
    val macros = runCatching { Macros(protein, fat, carbs) }.getOrNull() ?: return null
    val days = restoreNormDays(values.map("days")) ?: return null
    return NormBaseline(
        name = name,
        color = color,
        macros = macros,
        mealListId = values.string("mealListId")?.takeIf { it.isNotEmpty() },
        days = days,
    )
}

private fun saveScheduleDraft(draft: ScheduleDraft): HashMap<String, Any> = savedMap(
    "kind" to draft.kind.name,
    "weekdays" to draft.weekdays.map { it.isoDayNumber }.sorted(),
    "training" to draft.training,
    "rest" to draft.rest,
    "dates" to draft.dates.map { it.toString() }.sorted(),
)

private fun restoreScheduleDraft(values: SavedValues): ScheduleDraft? {
    val kind = values.enumOf<ScheduleOptionKind>("kind") ?: return null
    val weekdays = values.list("weekdays")
        ?.mapNotNull { number ->
            (number as? Int)?.let { index ->
                DayOfWeek.entries.firstOrNull { it.isoDayNumber == index }
            }
        }
        ?.toSet()
        .orEmpty()
    val dates = values.list("dates")
        ?.mapNotNull { rawDate ->
            (rawDate as? String)?.let { text ->
                runCatching { LocalDate.parse(text) }.getOrNull()
            }
        }
        ?.toSet()
        .orEmpty()
    return ScheduleDraft(
        kind = kind,
        weekdays = weekdays,
        training = values.boolean("training") ?: false,
        rest = values.boolean("rest") ?: false,
        dates = dates,
    )
}

private fun saveNormEditor(editor: NormEditorState): HashMap<String, Any> = savedMap(
    "editId" to editor.editId?.ifEmpty { null },
    "origin" to editor.origin.name,
    "name" to editor.name,
    "color" to editor.color,
    "proteinText" to editor.proteinText,
    "fatText" to editor.fatText,
    "carbsText" to editor.carbsText,
    "mealListId" to editor.mealListId?.ifEmpty { null },
    "days" to saveNormDays(editor.days),
    "baseline" to saveBaseline(editor.baseline),
    "scheduleSheet" to editor.scheduleSheet,
    "deleteAsk" to editor.deleteAsk,
    "unsavedAsk" to editor.unsavedAsk,
    "scheduleDraft" to editor.scheduleDraft?.let(::saveScheduleDraft),
    "scheduleMonth" to editor.scheduleMonth,
    "clashAsk" to editor.clashAsk,
)

private fun restoreNormEditor(values: SavedValues): NormEditorState? {
    val origin = values.enumOf<NormOrigin>("origin") ?: return null
    val color = values.int("color") ?: return null
    val days = restoreNormDays(values.map("days")) ?: return null
    val baseline = values.childOrNull("baseline")?.let(::restoreBaseline) ?: return null
    val scheduleSheet = values.boolean("scheduleSheet") ?: false
    val scheduleDraft = values.childOrNull("scheduleDraft")?.let(::restoreScheduleDraft)
        ?: if (scheduleSheet) scheduleDraftOf(days) else null
    return NormEditorState(
        editId = values.string("editId")?.takeIf { it.isNotEmpty() },
        origin = origin,
        name = values.string("name") ?: "",
        color = color,
        proteinText = values.string("proteinText") ?: "",
        fatText = values.string("fatText") ?: "",
        carbsText = values.string("carbsText") ?: "",
        mealListId = values.string("mealListId")?.takeIf { it.isNotEmpty() },
        days = days,
        baseline = baseline,
        scheduleSheet = scheduleSheet,
        deleteAsk = values.boolean("deleteAsk") ?: false,
        unsavedAsk = values.boolean("unsavedAsk") ?: false,
        scheduleDraft = scheduleDraft,
        scheduleMonth = values.string("scheduleMonth") ?: "",
        clashAsk = values.boolean("clashAsk") ?: false,
    )
}

private fun saveMealEditor(editor: MealListEditorState): HashMap<String, Any> = savedMap(
    "editId" to editor.editId?.ifEmpty { null },
    "origin" to editor.origin.name,
    "name" to editor.name,
    "rows" to editor.rows.map { savedMap("id" to it.id, "text" to it.text) },
    "nextRowId" to editor.nextRowId,
    "baseline" to savedMap(
        "name" to editor.baseline.name,
        "meals" to editor.baseline.meals,
    ),
    "deleteAsk" to editor.deleteAsk,
    "unsavedAsk" to editor.unsavedAsk,
)

private fun restoreMealEditor(values: SavedValues): MealListEditorState? {
    val origin = values.enumOf<MealListOrigin>("origin") ?: return null
    val rows = restoreMealRows(values.list("rows")) ?: return null
    if (rows.size !in MealList.MIN_MEALS..MealList.MAX_MEALS) return null
    val baseline = values.child("baseline")
    return MealListEditorState(
        editId = values.string("editId")?.takeIf { it.isNotEmpty() },
        origin = origin,
        name = values.string("name") ?: "",
        rows = rows,
        nextRowId = (values.int("nextRowId") ?: rows.size).coerceAtLeast(rows.size),
        baseline = MealListBaseline(
            name = baseline.string("name") ?: "",
            meals = baseline.list("meals")?.mapNotNull { it as? String }.orEmpty(),
        ),
        deleteAsk = values.boolean("deleteAsk") ?: false,
        unsavedAsk = values.boolean("unsavedAsk") ?: false,
    )
}

private fun restoreMealRows(raw: List<*>?): List<MealDraftRow>? {
    if (raw == null) return emptyList()
    val rows = mutableListOf<MealDraftRow>()
    for (item in raw) {
        val values = SavedValues(item as? Map<*, *>)
        val id = values.string("id") ?: return null
        val text = values.string("text") ?: return null
        rows += MealDraftRow(id, text)
    }
    return rows
}

private fun saveCalcUi(ui: CalcUi): HashMap<String, Any> = savedMap(
    "origin" to ui.origin.name,
    "source" to ui.source.name,
    "sex" to ui.sex?.name,
    "ageText" to ui.ageText,
    "heightText" to ui.heightText,
    "weightText" to ui.weightText,
    "bodyFatText" to ui.bodyFatText,
    "goalWeightText" to ui.goalWeightText,
    "updateParams" to ui.updateParams,
    "activity" to ui.activity.name,
    "tempo" to ui.tempo.name,
    "formula" to ui.formula.name,
)

private fun restoreCalcUi(values: SavedValues): CalcUi? {
    val origin = values.enumOf<CalcOrigin>("origin") ?: return null
    val source = values.enumOf<CalcSource>("source") ?: CalcSource.PARAMS
    val activity = values.enumOf<Activity>("activity") ?: Activity.LIGHT
    val tempo = values.enumOf<CalcTempo>("tempo") ?: CalcTempo.NORMAL
    val formula = values.enumOf<Formula>("formula") ?: Formula.MIFFLIN
    val bodyFatText = values.string("bodyFatText") ?: ""
    return CalcUi(
        origin = origin,
        source = source,
        sex = values.enumOf<Sex>("sex"),
        ageText = values.string("ageText") ?: "",
        heightText = values.string("heightText") ?: "",
        weightText = values.string("weightText") ?: "",
        bodyFatText = bodyFatText,
        goalWeightText = values.string("goalWeightText") ?: "",
        updateParams = values.boolean("updateParams") ?: true,
        activity = activity,
        tempo = tempo,
        formula = if (
            source == CalcSource.HAND &&
            formula == Formula.KATCH &&
            parseCalcBodyFatTenths(bodyFatText) == null
        ) {
            Formula.MIFFLIN
        } else {
            formula
        },
    )
}

private fun saveDaySheet(sheet: DaySheetState): HashMap<String, Any> = savedMap(
    "day" to sheet.day.toString(),
    "originalChoice" to sheet.originalChoice?.let(::saveDayChoice),
    "choice" to sheet.choice?.let(::saveDayChoice),
    "originalMeals" to sheet.originalMeals?.takeIf { it.isNotEmpty() },
    "meals" to sheet.meals?.takeIf { it.isNotEmpty() },
    "listId" to sheet.listId?.ifEmpty { null },
    "choiceTouched" to sheet.choiceTouched,
)

private fun restoreDaySheet(values: SavedValues): DaySheetState? {
    val day = values.date("day") ?: return null
    return DaySheetState(
        day = day,
        originalChoice = values.childOrNull("originalChoice")?.let(::restoreDayChoice),
        originalMeals = daySheetMeals(values.list("originalMeals")),
        choice = values.childOrNull("choice")?.let(::restoreDayChoice),
        meals = daySheetMeals(values.list("meals")),
        listId = values.string("listId")?.takeIf { it.isNotEmpty() },
        choiceTouched = values.boolean("choiceTouched") ?: false,
    )
}

private fun saveDayChoice(choice: DayChoice): HashMap<String, Any> = when (choice) {
    DayChoice.WithoutNorm -> savedMap("type" to "NONE")
    is DayChoice.Norm -> savedMap("type" to "NORM", "id" to choice.id)
}

private fun restoreDayChoice(values: SavedValues): DayChoice? = when (values.string("type")) {
    "NONE" -> DayChoice.WithoutNorm
    "NORM" -> values.string("id")?.let { DayChoice.Norm(it) }
    else -> null
}

private fun daySheetMeals(raw: List<*>?): List<String>? {
    if (raw == null || raw.isEmpty()) return null
    return raw.mapNotNull { it as? String }
}

private fun saveStats(stats: StatsUi): HashMap<String, Any> = savedMap(
    "kind" to stats.kind.name,
    "anchor" to stats.anchor.toString(),
    "selectedDay" to stats.selectedDay?.toString(),
    "fromCalendar" to stats.fromCalendar,
)

private fun restoreStats(values: SavedValues): StatsUi? {
    val kind = values.enumOf<PeriodKind>("kind") ?: return null
    val anchor = values.date("anchor") ?: return null
    return StatsUi(
        kind = kind,
        anchor = anchor,
        selectedDay = values.date("selectedDay"),
        fromCalendar = values.boolean("fromCalendar") ?: false,
    )
}

private fun saveCalendar(calendar: FoodCalendarUi): HashMap<String, Any> = savedMap(
    "month" to calendar.month?.let { "${it.year}-${it.month}" },
    "selectedDay" to calendar.selectedDay?.toString(),
)

private fun restoreCalendar(values: SavedValues): FoodCalendarUi = FoodCalendarUi(
    month = values.yearMonth("month"),
    selectedDay = values.date("selectedDay"),
)
