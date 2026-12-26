package io.github.guluevruslan.bybb.core.food

/**
 * Nutrients of a food per 100 g, in tenths: [kcal] is tenths of a kilocalorie,
 * [protein], [fat] and [carbs] are tenths of a gram.
 *
 * Either all three macros are known or none of them. A product with calories only
 * has [complete] = false and is counted as incomplete in [Eaten].
 */
data class Nutrients(
    val kcal: Int,
    val protein: Int? = null,
    val fat: Int? = null,
    val carbs: Int? = null,
) {
    init {
        require(kcal in 0..MAX_KCAL) { "kcal out of range: $kcal" }
        val macros = listOf(protein, fat, carbs)
        val set = macros.count { it != null }
        require(set == 0 || set == 3) { "all three macros must be set or none of them" }
        for (value in macros) {
            if (value != null) require(value in 0..MAX_MACRO) { "macro out of range: $value" }
        }
    }

    /** True when protein, fat and carbohydrates are known. */
    val complete: Boolean get() = protein != null

    companion object {
        const val MAX_KCAL = 9000
        const val MAX_MACRO = 1000
    }
}

/**
 * Nutrients entered as numbers in tenths of a kilocalorie and of a gram.
 *
 * Either all three macros are known or none of them. The totals of a meal can be much
 * larger than the nutrients for 100 g, so the limits are wider than in [Nutrients].
 */
data class FoodTotals(
    val kcal: Int,
    val protein: Int? = null,
    val fat: Int? = null,
    val carbs: Int? = null,
) {
    init {
        require(kcal in 0..MAX_KCAL) { "kcal out of range: $kcal" }
        val macros = listOf(protein, fat, carbs)
        val set = macros.count { it != null }
        require(set == 0 || set == 3) { "all three macros must be set or none of them" }
        for (value in macros) {
            if (value != null) require(value in 0..MAX_MACRO) { "macro out of range: $value" }
        }
    }

    /** True when protein, fat and carbohydrates are known. */
    val complete: Boolean get() = protein != null

    /** The exact eaten values: one tenth is 1000 units of [Eaten]. */
    fun toEaten(): Eaten {
        val protein = protein
        return if (protein == null) {
            Eaten(kcal.toLong() * UNITS_PER_TENTH, 0, 0, 0, 1)
        } else {
            Eaten(
                kcal = kcal.toLong() * UNITS_PER_TENTH,
                protein = protein.toLong() * UNITS_PER_TENTH,
                fat = fat!!.toLong() * UNITS_PER_TENTH,
                carbs = carbs!!.toLong() * UNITS_PER_TENTH,
                incomplete = 0,
            )
        }
    }

    companion object {
        const val MAX_KCAL = 99_999
        const val MAX_MACRO = 9_999
        private const val UNITS_PER_TENTH = 1_000L
    }
}

/**
 * Nutrients eaten, summed exactly without rounding.
 *
 * Every field is in units of 1/10000 of a kilocalorie or of a gram. That unit is exact:
 * a nutrient per 100 g is in tenths and an amount is in tenths of a gram, so their product
 * (tenths per 100 g × tenths of a gram) is already the eaten value times 10000.
 * For example, 126 tenths of a gram (12.6 g) per 100 g times 1 tenth of a gram (0.1 g)
 * gives 126 units, that is 0.0126 g.
 *
 * [incomplete] is the number of products without macros included in the sum.
 */
data class Eaten(
    val kcal: Long,
    val protein: Long,
    val fat: Long,
    val carbs: Long,
    val incomplete: Int,
) {
    operator fun plus(other: Eaten): Eaten = Eaten(
        kcal = kcal + other.kcal,
        protein = protein + other.protein,
        fat = fat + other.fat,
        carbs = carbs + other.carbs,
        incomplete = incomplete + other.incomplete,
    )

    /** Whole kilocalories, rounded half up. */
    fun kcalRounded(): Int = ((kcal + HALF_KCAL) / SCALE_KCAL).toInt()

    /** Protein in tenths of a gram, rounded half up. */
    fun proteinTenths(): Int = ((protein + HALF_TENTH) / SCALE_TENTH).toInt()

    /** Protein in whole grams, rounded half up. */
    fun proteinGrams(): Int = ((protein + HALF_GRAM) / SCALE_GRAM).toInt()

    /** Fat in tenths of a gram, rounded half up. */
    fun fatTenths(): Int = ((fat + HALF_TENTH) / SCALE_TENTH).toInt()

    /** Fat in whole grams, rounded half up. */
    fun fatGrams(): Int = ((fat + HALF_GRAM) / SCALE_GRAM).toInt()

    /** Carbohydrates in tenths of a gram, rounded half up. */
    fun carbsTenths(): Int = ((carbs + HALF_TENTH) / SCALE_TENTH).toInt()

    /** Carbohydrates in whole grams, rounded half up. */
    fun carbsGrams(): Int = ((carbs + HALF_GRAM) / SCALE_GRAM).toInt()

    companion object {
        private const val SCALE_KCAL = 10_000L
        private const val SCALE_TENTH = 1_000L
        private const val SCALE_GRAM = 10_000L
        private const val HALF_KCAL = SCALE_KCAL / 2
        private const val HALF_TENTH = SCALE_TENTH / 2
        private const val HALF_GRAM = SCALE_GRAM / 2

        val ZERO = Eaten(0, 0, 0, 0, 0)

        /** The exact sum of [items]. */
        fun sum(items: List<Eaten>): Eaten {
            var kcal = 0L
            var protein = 0L
            var fat = 0L
            var carbs = 0L
            var incomplete = 0
            for (item in items) {
                kcal += item.kcal
                protein += item.protein
                fat += item.fat
                carbs += item.carbs
                incomplete += item.incomplete
            }
            return Eaten(kcal, protein, fat, carbs, incomplete)
        }
    }
}

/** The nutrients of [nutrients] for [amount] tenths of a gram. */
fun eaten(nutrients: Nutrients, amount: Int): Eaten {
    require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) { "amount out of range: $amount" }
    val kcal = nutrients.kcal.toLong() * amount
    val protein = nutrients.protein
    return if (protein == null) {
        Eaten(kcal, 0, 0, 0, 1)
    } else {
        Eaten(
            kcal = kcal,
            protein = protein.toLong() * amount,
            fat = nutrients.fat!!.toLong() * amount,
            carbs = nutrients.carbs!!.toLong() * amount,
            incomplete = 0,
        )
    }
}

/** A part of a dish: [nutrients] per 100 g and [amount] in tenths of a gram. */
data class DishPart(
    val nutrients: Nutrients,
    val amount: Int,
) {
    init {
        require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) {
            "amount out of range: $amount"
        }
    }
}

/**
 * Nutrients of a dish for 100 g from its [parts] and the [totalWeight] of the cooked dish
 * in tenths of a gram (null = the sum of the parts). Values are rounded half up and
 * limited to the limits of [Nutrients], so a small cooked weight never throws.
 * If any part has no macros, the dish has no macros either.
 */
fun dishNutrients(parts: List<DishPart>, totalWeight: Int? = null): Nutrients {
    require(parts.isNotEmpty()) { "A dish needs at least one part" }
    require(totalWeight == null || totalWeight in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) {
        "total weight out of range: $totalWeight"
    }
    val weight = totalWeight?.toLong() ?: parts.sumOf { it.amount.toLong() }
    require(weight > 0) { "The weight of a dish must be positive" }
    fun per100(sum: Long): Long = (2L * sum + weight) / (2L * weight)
    fun limited(value: Long, max: Int): Int = value.coerceAtMost(max.toLong()).toInt()
    val kcal = limited(per100(parts.sumOf { it.nutrients.kcal.toLong() * it.amount }), Nutrients.MAX_KCAL)
    if (!parts.all { it.nutrients.complete }) return Nutrients(kcal)
    fun macro(select: (Nutrients) -> Int): Int = limited(
        per100(parts.sumOf { select(it.nutrients).toLong() * it.amount }),
        Nutrients.MAX_MACRO,
    )
    return Nutrients(
        kcal = kcal,
        protein = macro { it.protein!! },
        fat = macro { it.fat!! },
        carbs = macro { it.carbs!! },
    )
}

/**
 * True when [dishNutrients] with [parts] and [totalWeight] did not have to limit any value.
 * A dish is saved only when its nutrients fit the limits for 100 g.
 */
fun dishWeightFits(parts: List<DishPart>, totalWeight: Int? = null): Boolean {
    if (parts.isEmpty()) return false
    if (totalWeight != null && totalWeight !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return false
    val weight = totalWeight?.toLong() ?: parts.sumOf { it.amount.toLong() }
    if (weight <= 0L) return false
    fun per100(sum: Long): Long = (2L * sum + weight) / (2L * weight)
    if (per100(parts.sumOf { it.nutrients.kcal.toLong() * it.amount }) > Nutrients.MAX_KCAL) return false
    if (!parts.all { it.nutrients.complete }) return true
    return per100(parts.sumOf { it.nutrients.protein!!.toLong() * it.amount }) <= Nutrients.MAX_MACRO &&
        per100(parts.sumOf { it.nutrients.fat!!.toLong() * it.amount }) <= Nutrients.MAX_MACRO &&
        per100(parts.sumOf { it.nutrients.carbs!!.toLong() * it.amount }) <= Nutrients.MAX_MACRO
}

/** Limits of an amount of food in tenths of a gram. */
object FoodLimits {
    const val MIN_AMOUNT = 1
    const val MAX_AMOUNT = 99999
    const val DEFAULT_AMOUNT = 1000
    const val MIN_SERVINGS = 1
    const val MAX_SERVINGS = 99
}
