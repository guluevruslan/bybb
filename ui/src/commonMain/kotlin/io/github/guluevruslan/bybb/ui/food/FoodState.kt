package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.ui.components.moved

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

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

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

    /** Closes the sheet first, then the checklist or the settings. Returns true when handled. */
    fun back(): Boolean {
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
    )

    companion object {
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
            return FoodState(
                screen = screen,
                mealsOrigin = origin,
                meals = meals,
                mealSheetOpen = values.getOrNull(4) as? Boolean ?: false,
                mealDraft = values.getOrNull(5) as? String ?: "",
                mealError = MealError.entries.firstOrNull { it.name == errorName },
            )
        }
    }
}
