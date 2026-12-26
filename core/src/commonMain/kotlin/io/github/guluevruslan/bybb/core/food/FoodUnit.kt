package io.github.guluevruslan.bybb.core.food

enum class FoodUnitKind {
    PIECE,
    SLICE,
    TABLESPOON,
    TEASPOON,
    GLASS,
    CUP,
    GRAM,
}

/**
 * A unit of a product: how many tenths of a gram one unit weighs.
 * A gram is always [GRAM_AMOUNT] tenths.
 */
data class FoodUnit(
    val kind: FoodUnitKind,
    val amount: Int,
) {
    init {
        require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) { "unit amount out of range: $amount" }
        if (kind == FoodUnitKind.GRAM) {
            require(amount == GRAM_AMOUNT) { "a gram must be $GRAM_AMOUNT tenths, got $amount" }
        }
    }

    companion object {
        const val GRAM_AMOUNT = 10
        val GRAM = FoodUnit(FoodUnitKind.GRAM, GRAM_AMOUNT)
    }
}

/**
 * The amount in tenths of a gram for [count] hundredths of a unit
 * ('2,5' pieces is count = 250). Rounded half up, at least 1 and at most the maximum amount.
 */
fun amountOf(unit: FoodUnit, count: Int): Int {
    require(count >= 0) { "count must not be negative: $count" }
    val amount = (unit.amount.toLong() * count + 50L) / 100L
    return amount.coerceIn(FoodLimits.MIN_AMOUNT.toLong(), FoodLimits.MAX_AMOUNT.toLong()).toInt()
}

/** The number of units of [unit] in [amount] tenths of a gram, in hundredths, rounded half up. */
fun countOf(unit: FoodUnit, amount: Int): Int {
    require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) { "amount out of range: $amount" }
    val denominator = 2L * unit.amount
    return ((amount.toLong() * 200L + unit.amount) / denominator).toInt()
}

/**
 * The amount a food starts with: the weight of the first natural unit, ten of it when one unit
 * weighs less than 2 g (nuts, seeds), or [FoodLimits.DEFAULT_AMOUNT] when the food has only grams.
 */
fun startAmount(units: List<FoodUnit>): Int {
    val unit = units.firstOrNull { it.kind != FoodUnitKind.GRAM } ?: return FoodLimits.DEFAULT_AMOUNT
    val amount = if (unit.amount < SMALL_UNIT_AMOUNT) unit.amount * SMALL_UNIT_COUNT else unit.amount
    return amount.coerceAtMost(FoodLimits.MAX_AMOUNT)
}

/** One unit lighter than 2 g is too small to start with, so ten of it are taken. */
private const val SMALL_UNIT_AMOUNT = 20
private const val SMALL_UNIT_COUNT = 10
