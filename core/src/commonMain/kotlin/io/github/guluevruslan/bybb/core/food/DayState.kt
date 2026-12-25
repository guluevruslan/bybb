package io.github.guluevruslan.bybb.core.food

/** Where a day stands against its norm by calories. */
enum class DayStatus {
    BELOW,
    WITHIN,
    ABOVE,

    /** No norm on this day. */
    NONE,
}

/** The state of a day against its norm. Remaining values may be negative. */
data class DayState(
    val status: DayStatus,
    val remainingKcal: Int,
    val remainingProtein: Int,
    val remainingFat: Int,
    val remainingCarbs: Int,
)

/** The share of the norm that stays WITHIN: 5 % to either side, inclusive. */
const val DAY_STATE_PERCENT = 5

/**
 * The state of a day with exact [eaten] nutrients against [target].
 *
 * The eaten values are rounded half up to whole kilocalories and grams inside.
 * WITHIN is 5 % to either side of the norm calories, inclusive. Without a norm the
 * status is NONE and the remaining values are zero.
 */
fun dayState(target: DayTarget?, eaten: Eaten): DayState {
    if (target == null) {
        return DayState(DayStatus.NONE, 0, 0, 0, 0)
    }
    val eatenKcal = eaten.kcalRounded()
    val eatenProtein = eaten.proteinGrams()
    val eatenFat = eaten.fatGrams()
    val eatenCarbs = eaten.carbsGrams()
    val norm = target.macros
    val normKcal = norm.kcal
    val status = when {
        eatenKcal.toLong() * 100L < normKcal.toLong() * (100 - DAY_STATE_PERCENT) -> DayStatus.BELOW
        eatenKcal.toLong() * 100L > normKcal.toLong() * (100 + DAY_STATE_PERCENT) -> DayStatus.ABOVE
        else -> DayStatus.WITHIN
    }
    return DayState(
        status = status,
        remainingKcal = normKcal - eatenKcal,
        remainingProtein = norm.protein - eatenProtein,
        remainingFat = norm.fat - eatenFat,
        remainingCarbs = norm.carbs - eatenCarbs,
    )
}
