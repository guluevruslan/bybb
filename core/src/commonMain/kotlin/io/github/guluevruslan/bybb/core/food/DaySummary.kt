package io.github.guluevruslan.bybb.core.food

/** One entry of the diary of a day: its meal and the exact nutrients eaten. */
data class MealEntry(
    val meal: String,
    val eaten: Eaten,
)

/** Eaten grams of a macro, its target in grams and the share of the target clamped to 0..1. */
data class MacroProgress(
    val eaten: Int,
    val target: Int,
    val fraction: Double,
)

/** Whole percentages of calories from protein, fat and carbohydrates; they add up to 100. */
data class MacroShares(
    val protein: Int,
    val fat: Int,
    val carbs: Int,
)

/** One meal of the day in the day's meal order. */
data class MealSummary(
    val name: String,
    val eaten: Eaten,
    val entryCount: Int,
    val planned: Boolean,
    val skipped: Boolean,
)

/** The summary of a diary day. */
data class DaySummary(
    val norm: SavedNorm?,

    /** All entries of the day summed exactly. */
    val eaten: Eaten,

    /** The state of the day against its norm; [DayState.status] is NONE without a norm. */
    val state: DayState,

    val protein: MacroProgress,
    val fat: MacroProgress,
    val carbs: MacroProgress,

    /**
     * The shares of calories from protein, fat and carbohydrates (4/9/4 per gram) for a
     * day without a norm. Null when the day has a norm or when no macro calories were eaten.
     */
    val shares: MacroShares?,

    /** The number of entries without macros. */
    val incompleteEntries: Int,

    /** Planned meals first, then the meals that have entries but are not planned. */
    val meals: List<MealSummary>,

    /** Planned meals without entries that are not skipped, in order. */
    val openMeals: List<String>,

    /** Skipped meals of the day; a skipped meal with entries is not skipped. */
    val skippedMeals: List<String>,

    /**
     * The protein of the norm left over when it is positive and an open meal exists,
     * otherwise 0. Without a norm it is 0.
     */
    val proteinLeft: Int,
) {
    /** Kilocalories left against the norm; negative means over the norm. */
    val remainingKcal: Int get() = state.remainingKcal

    /** True when the day has logged food. */
    val hasEntries: Boolean get() = eaten != Eaten.ZERO || meals.any { it.entryCount > 0 }
}

/**
 * The planned meals of a day: the own list of the day when set, otherwise the list of
 * the norm, otherwise the plain list.
 */
fun plannedMeals(
    dayMeals: List<String>?,
    normMeals: List<String>?,
    plainMeals: List<String>,
): List<String> = dayMeals ?: normMeals ?: plainMeals

/**
 * Builds the [DaySummary] of a day.
 *
 * [plannedMeals] are the meals planned for the day (see [plannedMeals]), [skippedMeals]
 * are the meals skipped for this day, [norm] is the norm snapshot of the day or null
 * without a norm.
 */
fun daySummary(
    entries: List<MealEntry>,
    plannedMeals: List<String>,
    skippedMeals: List<String>,
    norm: SavedNorm?,
): DaySummary {
    val eaten = Eaten.sum(entries.map { it.eaten })
    val target = norm?.let { DayTarget(normId = null, name = it.name, color = it.color, macros = it.macros) }
    val state = dayState(target, eaten)

    val grouped = LinkedHashMap<String, MutableList<MealEntry>>()
    for (entry in entries) {
        grouped.getOrPut(mealKey(entry.meal)) { mutableListOf() }.add(entry)
    }

    val plannedKeys = plannedMeals.map { mealKey(it) }.toSet()
    val skipped = mutableListOf<String>()
    val skippedKeys = mutableSetOf<String>()
    for (raw in skippedMeals) {
        val key = mealKey(raw)
        // A skipped meal with entries is not skipped.
        if (key in grouped) continue
        if (skippedKeys.add(key)) skipped.add(raw.trim())
    }

    val meals = mutableListOf<MealSummary>()
    val seen = mutableSetOf<String>()
    for (raw in plannedMeals) {
        val key = mealKey(raw)
        if (!seen.add(key)) continue
        val mealEntries = grouped[key].orEmpty()
        meals.add(
            MealSummary(
                name = raw.trim(),
                eaten = Eaten.sum(mealEntries.map { it.eaten }),
                entryCount = mealEntries.size,
                planned = true,
                skipped = key in skippedKeys,
            ),
        )
    }
    for ((key, mealEntries) in grouped) {
        if (key in plannedKeys || !seen.add(key)) continue
        meals.add(
            MealSummary(
                name = mealEntries.first().meal.trim(),
                eaten = Eaten.sum(mealEntries.map { it.eaten }),
                entryCount = mealEntries.size,
                planned = false,
                skipped = false,
            ),
        )
    }

    val openMeals = meals
        .filter { it.planned && it.entryCount == 0 && !it.skipped }
        .map { it.name }

    val proteinEaten = eaten.proteinGrams()
    val fatEaten = eaten.fatGrams()
    val carbsEaten = eaten.carbsGrams()
    val macros = norm?.macros
    val proteinTarget = macros?.protein ?: 0
    val fatTarget = macros?.fat ?: 0
    val carbsTarget = macros?.carbs ?: 0

    val proteinLeft = if (norm != null && openMeals.isNotEmpty()) {
        (proteinTarget - proteinEaten).coerceAtLeast(0)
    } else {
        0
    }

    return DaySummary(
        norm = norm,
        eaten = eaten,
        state = state,
        protein = progress(proteinEaten, proteinTarget),
        fat = progress(fatEaten, fatTarget),
        carbs = progress(carbsEaten, carbsTarget),
        shares = if (norm == null) macroShares(eaten) else null,
        incompleteEntries = eaten.incomplete,
        meals = meals,
        openMeals = openMeals,
        skippedMeals = skipped,
        proteinLeft = proteinLeft,
    )
}

private fun mealKey(name: String): String = name.trim().lowercase()

private fun progress(eaten: Int, target: Int): MacroProgress = MacroProgress(
    eaten = eaten,
    target = target,
    fraction = if (target > 0) (eaten.toDouble() / target).coerceIn(0.0, 1.0) else 0.0,
)

/**
 * Whole percents of calories from protein, fat and carbohydrates with 4/9/4 kcal per gram,
 * rounded by the largest remainder so that they add up to 100. Null when the macro
 * calories are zero.
 */
internal fun macroShares(eaten: Eaten): MacroShares? {
    val parts = longArrayOf(4L * eaten.protein, 9L * eaten.fat, 4L * eaten.carbs)
    val total = parts.sum()
    if (total <= 0L) return null
    val whole = IntArray(parts.size) { ((parts[it] * 100L) / total).toInt() }
    val remainder = LongArray(parts.size) { (parts[it] * 100L) % total }
    var left = 100 - whole.sum()
    val order = parts.indices.sortedWith(
        compareByDescending<Int> { remainder[it] }.thenBy { it },
    )
    for (index in order) {
        if (left <= 0) break
        whole[index] += 1
        left -= 1
    }
    return MacroShares(protein = whole[0], fat = whole[1], carbs = whole[2])
}
