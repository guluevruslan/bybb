package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * One logged food entry, as far as the frequent food list needs it. [mealKind] is the meal name;
 * [kind] is the kind stored with the meal when it was written, null when it was not stored.
 * [unit] is the unit the entry was logged in, null for grams. [unitAmount] is the weight
 * of one unit at that moment for a dish part or the whole dish, null otherwise.
 */
data class UsedFood(
    val ref: String,
    val mealKind: String,
    val day: LocalDate,
    val amount: Int,
    val unit: FoodUnitKind? = null,
    val unitAmount: Int? = null,
    val kind: MealKind? = null,
)

/** A food that is eaten often, with the last amount and unit used in this kind of meal. */
data class FrequentFood(
    val ref: String,
    val amount: Int,
    val unit: FoodUnitKind? = null,
    val unitAmount: Int? = null,
)

/**
 * The refs eaten most often in meals of [kind] over the last 60 days before and including [today].
 * Meal names are matched by [mealKind], so "Завтрак" and "Второй завтрак" share the same kind.
 * Ties go to the latest day. Each ref comes with the amount of its latest entry in this kind of meal.
 * Returns at most [limit] items.
 */
fun frequentFood(
    history: List<UsedFood>,
    kind: MealKind,
    today: LocalDate,
    limit: Int,
): List<FrequentFood> {
    if (limit <= 0) return emptyList()
    val from = today.minus(DatePeriod(days = 60))

    class Stat(val ref: String) {
        var count = 0
        var latestDay: LocalDate? = null
        var amount = 0
        var unit: FoodUnitKind? = null
        var unitAmount: Int? = null
    }

    val stats = LinkedHashMap<String, Stat>()
    for (item in history) {
        if (mealKind(item.mealKind, item.kind) != kind) continue
        if (item.day < from || item.day > today) continue
        val stat = stats.getOrPut(item.ref) { Stat(item.ref) }
        stat.count++
        val latest = stat.latestDay
        if (latest == null || item.day >= latest) {
            stat.latestDay = item.day
            stat.amount = item.amount
            stat.unit = item.unit
            stat.unitAmount = item.unitAmount
        }
    }

    return stats.values
        .sortedWith(
            compareByDescending<Stat> { it.count }
                .thenByDescending { it.latestDay },
        )
        .take(limit)
        .map { FrequentFood(it.ref, it.amount, it.unit, it.unitAmount) }
}
