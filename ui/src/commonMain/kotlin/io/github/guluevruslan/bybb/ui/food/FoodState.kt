package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.food.MealList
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
        followToday = false
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day; never goes after today, and coming back to today follows it again. */
    fun goNext(today: LocalDate) {
        val current = currentDay(today)
        if (current >= today) return
        val next = LocalDate.fromEpochDays(current.toEpochDays() + 1)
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

    /** Sets the destination of the add-food screen; the screen itself is not ready until T94. */
    fun openAdd(day: LocalDate, meal: String) {
        addTarget = FoodAddTarget(day, meal)
    }

    fun closeAdd() {
        addTarget = null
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

    /** Closes the diary sheet or the add target first, then the checklist or the settings. */
    fun back(): Boolean {
        if (addMealSheetOpen) {
            closeAddMealSheet()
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
        selectedDay?.toEpochDays() ?: NO_DAY,
        ArrayList(expandedMeals.sorted()),
        addMealSheetOpen,
        addMealDraft,
        addMealError?.name ?: "",
        addTarget?.day?.toEpochDays() ?: NO_DAY,
        addTarget?.meal ?: "",
        ArrayList(undoIds),
    )

    companion object {
        private const val NO_DAY = Int.MIN_VALUE

        val Saver: Saver<FoodState, Any> = listSaver(
            save = { it.saveValues() },
            restore = { values -> restore(values) },
        )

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
            val selectedEpoch = values.getOrNull(8) as? Int ?: NO_DAY
            val selectedDay = if (selectedEpoch == NO_DAY) {
                null
            } else {
                LocalDate.fromEpochDays(selectedEpoch)
            }
            val expanded = (values.getOrNull(9) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
                .toSet()
            val addErrorName = values.getOrNull(12) as? String ?: ""
            val targetEpoch = values.getOrNull(13) as? Int ?: NO_DAY
            val targetMeal = values.getOrNull(14) as? String ?: ""
            val target = if (targetEpoch == NO_DAY || targetMeal.isEmpty()) {
                null
            } else {
                FoodAddTarget(LocalDate.fromEpochDays(targetEpoch), targetMeal)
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
            )
        }
    }
}
