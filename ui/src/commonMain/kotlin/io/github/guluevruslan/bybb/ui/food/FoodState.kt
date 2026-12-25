package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.ui.components.moved
import kotlinx.datetime.LocalDate

/** The destination of the add-food screen that is not ready until T94. */
data class FoodAddTarget(
    val day: LocalDate,
    val meal: String,
)

/** The screen shown inside the Food tab. */
enum class FoodScreen {
    FIRST,
    MEALS,
    DIARY,
    SETTINGS,
}

/**
 * The state of the Food tab: which board is open, the meal checklist being edited and
 * the own meal sheet. The saved profile keeps unsaved input across rotation and process
 * death; the write guard is transient.
 */
@Stable
class FoodState(
    screen: FoodScreen? = null,
    mealsOrigin: FoodScreen = FoodScreen.FIRST,
    meals: List<MealChoice> = emptyList(),
    mealSheetOpen: Boolean = false,
    mealDraft: String = "",
    mealError: MealError? = null,
    followToday: Boolean = true,
    selectedDay: LocalDate? = null,
    expandedMeals: Set<String> = emptySet(),
    addMealSheetOpen: Boolean = false,
    addMealDraft: String = "",
    addMealError: MealError? = null,
    addTarget: FoodAddTarget? = null,
    undoIds: List<String> = emptyList(),
    addQuery: String = "",
    portion: PortionSheet? = null,
    numbers: NumbersSheet? = null,
) {
    /** The board chosen by the user; null shows the first entry or the diary by the mode. */
    var screen: FoodScreen? by mutableStateOf(screen)
        private set

    /** Where the checklist returns: the first entry or the settings. */
    var mealsOrigin: FoodScreen by mutableStateOf(mealsOrigin)
        private set

    var meals: List<MealChoice> by mutableStateOf(meals)
        private set

    var mealSheetOpen: Boolean by mutableStateOf(mealSheetOpen)
        private set

    var mealDraft: String by mutableStateOf(mealDraft)
        private set

    var mealError: MealError? by mutableStateOf(mealError)
        private set

    /** True while the diary follows today; false when a past day is opened. */
    var followToday: Boolean by mutableStateOf(followToday)
        private set

    /** The open day when it does not follow today. */
    var selectedDay: LocalDate? by mutableStateOf(selectedDay)
        private set

    /** The meals whose food is shown open, by a lowercase meal name. */
    var expandedMeals: Set<String> by mutableStateOf(expandedMeals)
        private set

    var addMealSheetOpen: Boolean by mutableStateOf(addMealSheetOpen)
        private set

    var addMealDraft: String by mutableStateOf(addMealDraft)
        private set

    var addMealError: MealError? by mutableStateOf(addMealError)
        private set

    /** The day and meal passed to the add-food screen that opens in T94. */
    var addTarget: FoodAddTarget? by mutableStateOf(addTarget)
        private set

    /** The entries of the last copied meal that the undo action removes. */
    var undoIds: List<String> by mutableStateOf(undoIds)
        private set

    /** The text of the search field on the add-food screen. */
    var addQuery: String by mutableStateOf(addQuery)
        private set

    /** The open portion sheet, or null when it is closed. */
    var portion: PortionSheet? by mutableStateOf(portion)
        private set

    /** The open "only numbers" sheet, or null when it is closed. */
    var numbers: NumbersSheet? by mutableStateOf(numbers)
        private set

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

    /** The day the diary shows: today while it follows today, otherwise the opened day. */
    fun currentDay(today: LocalDate): LocalDate {
        val day = selectedDay
        return if (followToday || day == null || day > today) today else day
    }

    fun canPrevious(today: LocalDate): Boolean = currentDay(today) > FIRST_FOOD_DAY

    fun canNext(today: LocalDate): Boolean = currentDay(today) < today

    /** Opens the previous day; never goes before [FIRST_FOOD_DAY]. */
    fun goPrevious(today: LocalDate) {
        val current = currentDay(today)
        if (current <= FIRST_FOOD_DAY) return
        collapseMeals()
        followToday = false
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day; never goes after today, and coming back to today follows it again. */
    fun goNext(today: LocalDate) {
        val current = currentDay(today)
        if (current >= today) return
        val next = LocalDate.fromEpochDays(current.toEpochDays() + 1)
        collapseMeals()
        if (next >= today) {
            followToday = true
            selectedDay = null
        } else {
            followToday = false
            selectedDay = next
        }
    }

    private fun mealKey(name: String): String = name.trim().lowercase()

    fun isMealOpen(name: String): Boolean = mealKey(name) in expandedMeals

    fun toggleMealOpen(name: String) {
        val key = mealKey(name)
        if (key.isEmpty()) return
        expandedMeals = if (key in expandedMeals) expandedMeals - key else expandedMeals + key
    }

    fun collapseMeals() {
        expandedMeals = emptySet()
    }

    fun openAddMealSheet() {
        addMealSheetOpen = true
        addMealDraft = ""
        addMealError = null
    }

    fun changeAddMealDraft(text: String) {
        if (!addMealSheetOpen) return
        addMealDraft = text.take(MealList.MAX_MEAL_NAME)
        addMealError = null
    }

    fun closeAddMealSheet() {
        if (!addMealSheetOpen) return
        addMealSheetOpen = false
        addMealDraft = ""
        addMealError = null
    }

    /** The trimmed name when [addMealDraft] can be added to a day with [existing] meals. */
    fun validateAddMeal(existing: List<String>): String? {
        val error = ownMealError(addMealDraft, existing)
        if (error != null) {
            addMealError = error
            return null
        }
        return addMealDraft.trim()
    }

    fun addMealDone() {
        addMealSheetOpen = false
        addMealDraft = ""
        addMealError = null
    }

    /** Opens the add-food screen for a meal of a day. */
    fun openAdd(day: LocalDate, meal: String) {
        addTarget = FoodAddTarget(day, meal)
        addQuery = ""
        portion = null
        numbers = null
    }

    fun closeAdd() {
        addTarget = null
        addQuery = ""
        portion = null
        numbers = null
    }

    fun changeAddQuery(text: String) {
        if (addTarget == null) return
        addQuery = text.take(SEARCH_MAX_LENGTH)
    }

    fun showPortion(sheet: PortionSheet) {
        if (addTarget == null) return
        portion = sheet
    }

    fun changePortionText(text: String) {
        val sheet = portion ?: return
        portion = sheet.copy(countText = cleanDecimalInput(text))
    }

    fun selectPortionUnit(kind: FoodUnitKind, language: String) {
        val sheet = portion ?: return
        if (sheet.isTotals) return
        val nextKind = if (sheet.units.any { it.kind == kind }) kind else FoodUnitKind.GRAM
        val nextText = changeFoodUnit(
            units = sheet.units,
            from = sheet.unit().kind,
            countText = sheet.countText,
            to = nextKind,
            language = language,
        )
        portion = sheet.copy(unitKind = nextKind, countText = nextText)
    }

    fun stepPortion(direction: Int, language: String) {
        val sheet = portion ?: return
        if (sheet.isTotals) return
        val nextText = stepFoodCount(sheet.unit(), sheet.countText, direction, language)
        portion = sheet.copy(countText = nextText)
    }

    fun closePortion() {
        portion = null
    }

    fun openNumbers(day: LocalDate, meal: String) {
        if (addTarget == null) return
        numbers = NumbersSheet(day = day, meal = meal)
    }

    fun changeNumbersName(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(name = text.take(NAME_MAX_LENGTH))
    }

    fun changeNumbersProtein(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(protein = cleanDecimalInput(text, 8))
    }

    fun changeNumbersFat(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(fat = cleanDecimalInput(text, 8))
    }

    fun changeNumbersCarbs(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(carbs = cleanDecimalInput(text, 8))
    }

    fun stepNumbersProtein(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(protein = stepMacroText(sheet.protein, direction, language))
    }

    fun stepNumbersFat(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(fat = stepMacroText(sheet.fat, direction, language))
    }

    fun stepNumbersCarbs(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(carbs = stepMacroText(sheet.carbs, direction, language))
    }

    fun closeNumbers() {
        numbers = null
    }

    fun showUndo(ids: List<String>) {
        undoIds = ids
    }

    fun clearUndo() {
        if (undoIds.isNotEmpty()) undoIds = emptyList()
    }

    /** Opens the checklist with [saved] meals (or the default choice) in [language]. */
    fun openMeals(saved: List<String>, language: String, origin: FoodScreen) {
        if (screen == FoodScreen.MEALS) return
        meals = checklistItems(saved, language)
        mealsOrigin = origin
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
        screen = FoodScreen.MEALS
    }

    fun toggleMeal(name: String) {
        if (screen != FoodScreen.MEALS) return
        meals = meals.map { meal ->
            if (meal.name == name) meal.copy(marked = !meal.marked) else meal
        }
    }

    fun moveMeal(from: Int, to: Int) {
        if (screen != FoodScreen.MEALS) return
        if (from !in meals.indices || to !in meals.indices) return
        meals = meals.moved(from, to)
    }

    fun moveMealById(name: String, delta: Int) {
        if (screen != FoodScreen.MEALS) return
        val index = meals.indexOfFirst { it.name == name }
        if (index < 0) return
        val to = (index + delta).coerceIn(0, meals.lastIndex)
        if (to == index) return
        meals = meals.moved(index, to)
    }

    fun markedMeals(): List<String> = meals.filter { it.marked }.map { it.name }

    fun canDone(): Boolean = meals.any { it.marked }

    fun openMealSheet() {
        if (screen != FoodScreen.MEALS) return
        mealSheetOpen = true
        mealDraft = ""
        mealError = null
    }

    fun changeMealDraft(text: String) {
        if (!mealSheetOpen) return
        mealDraft = text
        mealError = null
    }

    fun closeMealSheet() {
        if (!mealSheetOpen) return
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
    }

    /** Adds the typed own meal when it is valid; otherwise keeps the sheet with an error. */
    fun addOwnMeal(): Boolean {
        if (!mealSheetOpen) return false
        val error = ownMealError(mealDraft, meals.map { it.name })
        if (error != null) {
            mealError = error
            return false
        }
        val name = mealDraft.trim()
        meals = meals + MealChoice(name = name, marked = true)
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
        return true
    }

    /** Opens the nutrition settings from the diary. */
    fun showSettings() {
        if (screen == FoodScreen.MEALS || screen == FoodScreen.FIRST) return
        screen = FoodScreen.SETTINGS
    }

    /** Closes the checklist or the settings after a successful save or without one. */
    fun mealsDone() {
        if (screen != FoodScreen.MEALS) return
        screen = if (mealsOrigin == FoodScreen.SETTINGS) FoodScreen.SETTINGS else FoodScreen.DIARY
        meals = emptyList()
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
    }

    /** Closes the open sheet first, then the add target, then the checklist or the settings. */
    fun back(): Boolean {
        if (addMealSheetOpen) {
            closeAddMealSheet()
            return true
        }
        if (portion != null) {
            closePortion()
            return true
        }
        if (numbers != null) {
            closeNumbers()
            return true
        }
        if (addTarget != null) {
            closeAdd()
            return true
        }
        if (mealSheetOpen) {
            closeMealSheet()
            return true
        }
        return when (screen) {
            FoodScreen.MEALS -> {
                screen = if (mealsOrigin == FoodScreen.SETTINGS) {
                    FoodScreen.SETTINGS
                } else {
                    FoodScreen.FIRST
                }
                meals = emptyList()
                mealsOrigin = FoodScreen.FIRST
                return true
            }
            FoodScreen.SETTINGS -> {
                screen = FoodScreen.DIARY
                return true
            }
            else -> false
        }
    }

    fun beginWrite(): Boolean {
        if (saving) return false
        saving = true
        return true
    }

    fun endWrite() {
        saving = false
    }

    /** The state as one saveable list. */
    fun saveValues(): List<Any> = listOf(
        screen?.name ?: "",
        mealsOrigin.name,
        ArrayList(meals.map { it.name }),
        ArrayList(meals.map { it.marked }),
        mealSheetOpen,
        mealDraft,
        mealError?.name ?: "",
        followToday,
        selectedDay?.toString() ?: "",
        ArrayList(expandedMeals.sorted()),
        addMealSheetOpen,
        addMealDraft,
        addMealError?.name ?: "",
        addTarget?.day?.toString() ?: "",
        addTarget?.meal ?: "",
        ArrayList(undoIds),
        addQuery,
        savePortion(portion),
        saveNumbers(numbers),
    )

    companion object {
        val Saver: Saver<FoodState, Any> = listSaver(
            save = { it.saveValues() },
            restore = { values -> restore(values) },
        )

        private fun restoreDay(value: Any?): LocalDate? =
            (value as? String)
                ?.takeIf { it.isNotEmpty() }
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }

        fun restore(values: List<*>): FoodState {
            val screenName = values.getOrNull(0) as? String ?: ""
            val screen = FoodScreen.entries.firstOrNull { it.name == screenName }
            val originName = values.getOrNull(1) as? String ?: ""
            val origin = FoodScreen.entries.firstOrNull { it.name == originName }
                ?: FoodScreen.FIRST
            val names = (values.getOrNull(2) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val marked = (values.getOrNull(3) as? List<*>)
                ?.map { it as? Boolean ?: false }
                .orEmpty()
            val meals = names.indices.map { index ->
                MealChoice(names[index], marked.getOrNull(index) ?: false)
            }
            val errorName = values.getOrNull(6) as? String ?: ""
            val selectedDay = restoreDay(values.getOrNull(8))
            val expanded = (values.getOrNull(9) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
                .toSet()
            val addErrorName = values.getOrNull(12) as? String ?: ""
            val targetDay = restoreDay(values.getOrNull(13))
            val targetMeal = values.getOrNull(14) as? String ?: ""
            val target = if (targetDay == null || targetMeal.isEmpty()) {
                null
            } else {
                FoodAddTarget(targetDay, targetMeal)
            }
            val undo = (values.getOrNull(15) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            return FoodState(
                screen = screen,
                mealsOrigin = origin,
                meals = meals,
                mealSheetOpen = values.getOrNull(4) as? Boolean ?: false,
                mealDraft = values.getOrNull(5) as? String ?: "",
                mealError = MealError.entries.firstOrNull { it.name == errorName },
                followToday = values.getOrNull(7) as? Boolean ?: true,
                selectedDay = selectedDay,
                expandedMeals = expanded,
                addMealSheetOpen = values.getOrNull(10) as? Boolean ?: false,
                addMealDraft = values.getOrNull(11) as? String ?: "",
                addMealError = MealError.entries.firstOrNull { it.name == addErrorName },
                addTarget = target,
                undoIds = undo,
                addQuery = values.getOrNull(16) as? String ?: "",
                portion = restorePortion(values.getOrNull(17) as? List<*>),
                numbers = restoreNumbers(values.getOrNull(18) as? List<*>),
            )
        }
    }
}

private const val SEARCH_MAX_LENGTH = 60
private const val NAME_MAX_LENGTH = 60

private fun savePortion(sheet: PortionSheet?): ArrayList<Any> {
    if (sheet == null) return ArrayList()
    return arrayListOf(
        sheet.entryId ?: "",
        sheet.day.toString(),
        sheet.meal,
        sheet.ref ?: "",
        sheet.name,
        sheet.state ?: "",
        sheet.nutrients?.kcal ?: -1,
        sheet.nutrients?.protein ?: -1,
        sheet.nutrients?.fat ?: -1,
        sheet.nutrients?.carbs ?: -1,
        sheet.totals?.kcal ?: -1,
        sheet.totals?.protein ?: -1,
        sheet.totals?.fat ?: -1,
        sheet.totals?.carbs ?: -1,
        ArrayList(sheet.units.map { "${it.kind.name}:${it.amount}" }),
        sheet.unitKind.name,
        sheet.countText,
    )
}

private fun intOrNull(value: Any?): Int? = (value as? Int)?.takeIf { it >= 0 }

private fun restorePortion(saved: List<*>?): PortionSheet? {
    if (saved == null || saved.size < 17) return null
    val dayText = saved[1] as? String ?: return null
    val day = runCatching { LocalDate.parse(dayText) }.getOrNull() ?: return null
    val meal = saved[2] as? String ?: return null
    if (meal.isEmpty()) return null
    val nutrientsKcal = intOrNull(saved[6])
    val nutrientsProtein = intOrNull(saved[7])
    val nutrientsFat = intOrNull(saved[8])
    val nutrientsCarbs = intOrNull(saved[9])
    val nutrients = if (nutrientsKcal != null) {
        runCatching {
            Nutrients(
                kcal = nutrientsKcal,
                protein = nutrientsProtein,
                fat = nutrientsFat,
                carbs = nutrientsCarbs,
            )
        }.getOrNull()
    } else {
        null
    }
    val totalsKcal = intOrNull(saved[10])
    val totals = if (totalsKcal != null) {
        runCatching {
            FoodTotals(
                kcal = totalsKcal,
                protein = intOrNull(saved[11]),
                fat = intOrNull(saved[12]),
                carbs = intOrNull(saved[13]),
            )
        }.getOrNull()
    } else {
        null
    }
    val units = (saved[14] as? List<*>)
        ?.mapNotNull { item ->
            val text = item as? String ?: return@mapNotNull null
            val parts = text.split(':')
            if (parts.size != 2) return@mapNotNull null
            val kind = FoodUnitKind.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
            val amount = parts[1].toIntOrNull() ?: return@mapNotNull null
            runCatching { FoodUnit(kind, amount) }.getOrNull()
        }
        .orEmpty()
        .ifEmpty { listOf(FoodUnit.GRAM) }
    val unitKindName = saved[15] as? String ?: FoodUnitKind.GRAM.name
    val unitKind = FoodUnitKind.entries.firstOrNull { it.name == unitKindName } ?: FoodUnitKind.GRAM
    val entryId = (saved[0] as? String)?.takeIf { it.isNotEmpty() }
    if (entryId == null && nutrients == null && totals == null) return null
    return PortionSheet(
        entryId = entryId,
        day = day,
        meal = meal,
        ref = (saved[3] as? String)?.takeIf { it.isNotEmpty() },
        name = saved[4] as? String ?: "",
        state = (saved[5] as? String)?.takeIf { it.isNotEmpty() },
        nutrients = nutrients,
        totals = totals,
        units = units,
        unitKind = unitKind,
        countText = saved[16] as? String ?: "",
    )
}

private fun saveNumbers(sheet: NumbersSheet?): ArrayList<Any> {
    if (sheet == null) return ArrayList()
    return arrayListOf(sheet.day.toString(), sheet.meal, sheet.name, sheet.protein, sheet.fat, sheet.carbs)
}

private fun restoreNumbers(saved: List<*>?): NumbersSheet? {
    if (saved == null || saved.size < 6) return null
    val dayText = saved[0] as? String ?: return null
    val day = runCatching { LocalDate.parse(dayText) }.getOrNull() ?: return null
    val meal = saved[1] as? String ?: return null
    if (meal.isEmpty()) return null
    return NumbersSheet(
        day = day,
        meal = meal,
        name = saved[2] as? String ?: "",
        protein = saved[3] as? String ?: "",
        fat = saved[4] as? String ?: "",
        carbs = saved[5] as? String ?: "",
    )
}
