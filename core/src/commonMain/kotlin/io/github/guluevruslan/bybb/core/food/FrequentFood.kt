package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** One logged food entry, as far as the frequent food list needs it. */
data class UsedFood(
    val ref: String,
    val mealKind: String,
    val day: LocalDate,
    val amount: Int,
)

/** A food that is eaten often, with the last amount used in this kind of meal. */
data class FrequentFood(
    val ref: String,
    val amount: Int,
)

/**
 * The refs eaten most often in [mealKind] over the last 60 days before and including [today].
 * Ties go to the latest day. Each ref comes with the amount of its latest entry in this kind of meal.
 * Returns at most [limit] items.
 */
fun frequentFood(
    history: List<UsedFood>,
    mealKind: String,
    today: LocalDate,
    limit: Int,
): List<FrequentFood> {
    if (limit <= 0) return emptyList()
    val from = today.minus(DatePeriod(days = 60))

    class Stat(val ref: String) {
        var count = 0
        var latestDay: LocalDate? = null
        var amount = 0
    }

    val stats = LinkedHashMap<String, Stat>()
    for (item in history) {
        if (item.mealKind != mealKind) continue
        if (item.day < from || item.day > today) continue
        val stat = stats.getOrPut(item.ref) { Stat(item.ref) }
        stat.count++
        val latest = stat.latestDay
        if (latest == null || item.day >= latest) {
            stat.latestDay = item.day
            stat.amount = item.amount
        }
    }

    return stats.values
        .sortedWith(
            compareByDescending<Stat> { it.count }
                .thenByDescending { it.latestDay },
        )
        .take(limit)
        .map { FrequentFood(it.ref, it.amount) }
}
