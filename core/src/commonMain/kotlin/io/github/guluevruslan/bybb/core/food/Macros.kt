package io.github.guluevruslan.bybb.core.food

/** Daily grams of protein, fat and carbohydrates. Each is 0..999. */
data class Macros(
    val protein: Int,
    val fat: Int,
    val carbs: Int,
) {
    init {
        require(protein in MIN..MAX) { "protein out of range: $protein" }
        require(fat in MIN..MAX) { "fat out of range: $fat" }
        require(carbs in MIN..MAX) { "carbs out of range: $carbs" }
    }

    /** Kilocalories: 4 per gram of protein, 9 per gram of fat, 4 per gram of carbohydrates. */
    val kcal: Int get() = 4 * protein + 9 * fat + 4 * carbs

    companion object {
        const val MIN = 0
        const val MAX = 999
        val ZERO = Macros(0, 0, 0)
    }
}
