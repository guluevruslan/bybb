package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.core.food.mealChecklist

/** One row of the meal checklist: the name and whether it is marked. */
data class MealChoice(
    val name: String,
    val marked: Boolean,
)

/** Why a typed own meal name cannot be added. */
enum class MealError {
    EMPTY,
    TOO_LONG,
    DUPLICATE,
}

/**
 * The rows of the meal checklist for [language] and the saved [saved] meal names.
 *
 * Without a saved list all usual meals are shown in their standard order with the default
 * diary meals marked. With a saved list its meals come first, marked and in their saved
 * order, followed by the usual meals that are not in the list, unmarked.
 */
fun checklistItems(saved: List<String>, language: String): List<MealChoice> {
    val checklist = mealChecklist(language)
    val cleaned = saved
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
    if (cleaned.isEmpty()) {
        val defaults = defaultMeals(language).map { it.lowercase() }.toSet()
        return checklist.map { name -> MealChoice(name, name.lowercase() in defaults) }
    }
    val savedKeys = cleaned.map { it.lowercase() }.toSet()
    val rest = checklist.filter { it.lowercase() !in savedKeys }
    return cleaned.map { MealChoice(it, true) } + rest.map { MealChoice(it, false) }
}

/** The subtitle of the saved meal list: the saved names or the default diary meals. */
fun mealsSummary(meals: List<String>, language: String): String {
    val cleaned = meals.map { it.trim() }.filter { it.isNotEmpty() }
    val shown = if (cleaned.isEmpty()) defaultMeals(language) else cleaned
    return shown.joinToString(", ")
}

/** The reason [name] cannot be added to a checklist with [existing] names, or null when it can. */
fun ownMealError(name: String, existing: List<String>): MealError? {
    val cleaned = name.trim()
    return when {
        cleaned.isEmpty() -> MealError.EMPTY
        cleaned.length > MealList.MAX_MEAL_NAME -> MealError.TOO_LONG
        existing.any { it.trim().equals(cleaned, ignoreCase = true) } -> MealError.DUPLICATE
        else -> null
    }
}
