package io.github.guluevruslan.bybb.core.format

/**
 * The unit of weight shown to the user. Stored weights are always grams;
 * conversions between grams and hundredths of a unit use integer arithmetic only.
 */
enum class WeightUnit {
    KG {
        override fun hundredthsToGrams(hundredths: Long): Long = hundredths * 10L

        override fun gramsToHundredths(grams: Long): Long = roundDiv(grams, 10L)

        override fun gramsToWholeUnits(grams: Long): Long = roundDiv(grams, 1000L)

        override fun stepGrams(grams: Long): Long = convertIfUnknown(grams, kgPresets, kgFromLb)
    },
    LB {
        override fun hundredthsToGrams(hundredths: Long): Long =
            roundDiv(hundredths * LB_HUNDREDTH_NUMERATOR, LB_HUNDREDTH_DENOMINATOR)

        override fun gramsToHundredths(grams: Long): Long =
            roundDiv(grams * LB_HUNDREDTH_DENOMINATOR, LB_HUNDREDTH_NUMERATOR)

        override fun gramsToWholeUnits(grams: Long): Long =
            roundDiv(grams * 100_000L, LB_HUNDREDTH_NUMERATOR)

        override fun stepGrams(grams: Long): Long = convertIfUnknown(grams, lbPresets, kgToLb)
    }, ;

    /** Converts hundredths of this unit to grams, rounding half up. */
    abstract fun hundredthsToGrams(hundredths: Long): Long

    /** Converts grams to hundredths of this unit, rounding half up. */
    abstract fun gramsToHundredths(grams: Long): Long

    /** Converts grams to whole units of this unit, rounded once half up. */
    abstract fun gramsToWholeUnits(grams: Long): Long

    /**
     * The stored step in grams as used and shown in this unit: a preset of
     * either unit maps to its partner, any other step is converted to
     * hundredths and back.
     */
    abstract fun stepGrams(grams: Long): Long

    /** Preset steps of this unit, in grams. */
    val presetStepsGrams: List<Int>
        get() = presetsHundredths.map { hundredthsToGrams(it).toInt() }

    /** The smallest own step of this unit, in hundredths. */
    val minOwnStepHundredths: Long
        get() = when (this) {
            KG -> 10L
            LB -> 25L
        }

    /** The largest own step of this unit, in hundredths. */
    val maxOwnStepHundredths: Long
        get() = when (this) {
            KG -> 5_000L
            LB -> 11_000L
        }

    val minOwnStepGrams: Int
        get() = hundredthsToGrams(minOwnStepHundredths).toInt()

    val maxOwnStepGrams: Int
        get() = hundredthsToGrams(maxOwnStepHundredths).toInt()

    /** The default step of a new exercise, 2.5 kg, in this unit. */
    val defaultStepGrams: Int
        get() = stepGrams(DEFAULT_STEP_GRAMS.toLong()).toInt()

    private val presetsHundredths: List<Long>
        get() = when (this) {
            KG -> listOf(50L, 100L, 125L, 250L, 500L)
            LB -> listOf(100L, 250L, 500L, 1_000L, 2_500L)
        }

    internal fun convertIfUnknown(
        grams: Long,
        ownPresets: Map<Long, Long>,
        otherPresets: Map<Long, Long>,
    ): Long {
        ownPresets[grams]?.let { return it }
        otherPresets[grams]?.let { return it }
        return hundredthsToGrams(gramsToHundredths(grams))
    }

    companion object {
        const val DEFAULT_STEP_GRAMS = 2500

        /** 1 lb = 453.59237 g = 45_359_237 / 100_000 g; a hundredth is 1/100 of that. */
        private const val LB_HUNDREDTH_NUMERATOR = 45_359_237L
        private const val LB_HUNDREDTH_DENOMINATOR = 10_000_000L

        internal val kgPresetValues = listOf(500L, 1_000L, 1_250L, 2_500L, 5_000L)
        internal val lbPresetValues = listOf(454L, 1_134L, 2_268L, 4_536L, 11_340L)

        internal val kgPresets: Map<Long, Long> = kgPresetValues.associateWith { it }

        internal val lbPresets: Map<Long, Long> = lbPresetValues.associateWith { it }

        /** 0.5 kg - 1 lb, 1 kg - 2.5 lb, 1.25 kg - 2.5 lb, 2.5 kg - 5 lb, 5 kg - 10 lb. */
        internal val kgToLb: Map<Long, Long> = kgPresetValues
            .zip(listOf(454L, 1_134L, 1_134L, 2_268L, 4_536L))
            .toMap()

        /** 1 lb - 0.5 kg, 2.5 lb - 1.25 kg, 5 lb - 2.5 kg, 10 lb - 5 kg, 25 lb - 10 kg. */
        internal val kgFromLb: Map<Long, Long> = lbPresetValues
            .zip(listOf(500L, 1_250L, 2_500L, 5_000L, 10_000L))
            .toMap()

        private fun roundDiv(numerator: Long, denominator: Long): Long {
            val half = denominator / 2L
            return if (numerator >= 0L) {
                (numerator + half) / denominator
            } else {
                -((-numerator + half) / denominator)
            }
        }
    }
}

/**
 * The stored step in grams as shown and used in [unit]. Presets of either unit
 * map to their partners; any other step is converted and rounded to hundredths.
 */
fun stepIn(grams: Int, unit: WeightUnit): Int = unit.stepGrams(grams.toLong()).toInt()
