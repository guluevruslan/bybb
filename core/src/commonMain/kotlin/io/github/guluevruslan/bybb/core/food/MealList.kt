package io.github.guluevruslan.bybb.core.food

/**
 * A named list of meals, 1..12, shared by several norms.
 *
 * Meal names are unique after trimming and ignoring case, and are 1..40 characters
 * after trimming. Helpers return a new list and keep this one unchanged.
 */
data class MealList(
    val id: String,
    val name: String,
    val meals: List<String>,
) {
    init {
        require(meals.size in MIN_MEALS..MAX_MEALS) { "meal count out of range: ${meals.size}" }
        val seen = mutableSetOf<String>()
        for (meal in meals) {
            val trimmed = meal.trim()
            require(trimmed.length in 1..MAX_MEAL_NAME) { "meal name length out of range: '$meal'" }
            require(seen.add(trimmed.lowercase())) { "duplicate meal name: '$meal'" }
        }
    }

    fun rename(index: Int, name: String): MealList {
        require(index in meals.indices) { "meal index out of range: $index" }
        val updated = meals.toMutableList()
        updated[index] = name.trim()
        return copy(meals = updated.toList())
    }

    fun add(name: String, index: Int = meals.size): MealList {
        require(meals.size < MAX_MEALS) { "no more than $MAX_MEALS meals" }
        require(index in 0..meals.size) { "meal index out of range: $index" }
        val updated = meals.toMutableList()
        updated.add(index, name.trim())
        return copy(meals = updated.toList())
    }

    fun remove(index: Int): MealList {
        require(index in meals.indices) { "meal index out of range: $index" }
        require(meals.size > MIN_MEALS) { "at least one meal must remain" }
        val updated = meals.toMutableList()
        updated.removeAt(index)
        return copy(meals = updated.toList())
    }

    fun move(from: Int, to: Int): MealList {
        require(from in meals.indices) { "meal index out of range: $from" }
        require(to in meals.indices) { "meal index out of range: $to" }
        if (from == to) return this
        val updated = meals.toMutableList()
        val meal = updated.removeAt(from)
        updated.add(to, meal)
        return copy(meals = updated.toList())
    }

    companion object {
        const val MIN_MEALS = 1
        const val MAX_MEALS = 12
        const val MAX_MEAL_NAME = 40
    }
}
