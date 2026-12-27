package io.github.guluevruslan.bybb.core.food

/** The kind of a meal, used to group meals with different names for frequent food. */
enum class MealKind {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
}

/**
 * The kind of the meal with [name] by the words of its Russian or English name.
 *
 * "Второй завтрак" and "Завтрак" are breakfast, "Второй обед" lunch, "Полдник" and
 * "Перекус 2" snack. An unknown name is snack.
 * When [stored] is given, it wins and the name is not guessed.
 */
fun mealKind(name: String, stored: MealKind? = null): MealKind {
    if (stored != null) return stored
    for (word in foodWords(name)) {
        for ((kind, roots) in MEAL_ROOTS) {
            if (roots.any { word.startsWith(it) }) return kind
        }
    }
    return MealKind.SNACK
}

private val MEAL_ROOTS: List<Pair<MealKind, List<String>>> = listOf(
    MealKind.BREAKFAST to listOf("завтрак", "breakfast"),
    MealKind.LUNCH to listOf("обед", "lunch"),
    MealKind.DINNER to listOf("ужин", "dinner"),
    MealKind.SNACK to listOf("полдник", "перекус", "snack"),
)

/** The usual meals the app itself offers for both languages with their kinds, Russian then English. */
private val DEFAULT_MEALS: List<Pair<String, MealKind>> = listOf(
    "Завтрак" to MealKind.BREAKFAST,
    "Второй завтрак" to MealKind.BREAKFAST,
    "Обед" to MealKind.LUNCH,
    "Полдник" to MealKind.SNACK,
    "Ужин" to MealKind.DINNER,
    "Перекус" to MealKind.SNACK,
    "Breakfast" to MealKind.BREAKFAST,
    "Second breakfast" to MealKind.BREAKFAST,
    "Lunch" to MealKind.LUNCH,
    "Afternoon snack" to MealKind.SNACK,
    "Dinner" to MealKind.DINNER,
    "Snack" to MealKind.SNACK,
)

private val RU_MEALS = DEFAULT_MEALS.take(6).map { it.first }

private val EN_MEALS = DEFAULT_MEALS.drop(6).map { it.first }

/** The kind of a default meal name the app creates itself, null for a name typed by the person. */
fun defaultMealKind(name: String): MealKind? =
    DEFAULT_MEALS.firstOrNull { it.first == name.trim() }?.second

/** The checklist of 6 usual meals in [language] ("ru" or "en"). */
fun mealChecklist(language: String): List<String> =
    if (language == "ru") RU_MEALS else EN_MEALS

/**
 * The default meal names of [language] for a diary: 4 meals (breakfast, lunch, dinner,
 * snack), or the presets of 3, 4 or 6 meals from the full checklist of 6.
 */
fun defaultMeals(language: String, count: Int = DEFAULT_MEAL_COUNT): List<String> {
    require(count == 3 || count == 4 || count == 6) { "meal count must be 3, 4 or 6: $count" }
    val checklist = mealChecklist(language)
    return when (count) {
        3 -> listOf(checklist[0], checklist[2], checklist[4])
        4 -> listOf(checklist[0], checklist[2], checklist[4], checklist[5])
        else -> checklist
    }
}

/** The number of meals of the default diary. */
const val DEFAULT_MEAL_COUNT = 4
