package io.github.guluevruslan.bybb.core.body

enum class BodyPart { BASIC, COMPOSITION, GIRTH }

enum class BodyUnit { KILOGRAM, PERCENT, CENTIMETRE }

/**
 * Body measurements. Values are Int in the smallest unit:
 * grams for kilograms, tenths of a percent, millimetres for centimetres.
 * The declaration order is the order on the screens.
 */
enum class BodyMetric(
    val part: BodyPart,
    val unit: BodyUnit,
    val min: Int,
    val max: Int,
    val step: Int,
) {
    WEIGHT(BodyPart.BASIC, BodyUnit.KILOGRAM, 20_000, 400_000, 100),
    FAT(BodyPart.COMPOSITION, BodyUnit.PERCENT, 20, 750, 1),
    WATER(BodyPart.COMPOSITION, BodyUnit.PERCENT, 200, 800, 1),
    MUSCLE(BodyPart.COMPOSITION, BodyUnit.KILOGRAM, 5_000, 150_000, 100),
    NECK(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 200, 800, 5),
    SHOULDERS(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 500, 2_200, 5),
    CHEST(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 400, 2_200, 5),
    WAIST(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 350, 2_500, 5),
    HIPS(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 400, 2_500, 5),
    BICEPS_RIGHT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 100, 900, 5),
    BICEPS_LEFT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 100, 900, 5),
    THIGH_RIGHT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 200, 1_300, 5),
    THIGH_LEFT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 200, 1_300, 5),
    CALF_RIGHT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 150, 900, 5),
    CALF_LEFT(BodyPart.GIRTH, BodyUnit.CENTIMETRE, 150, 900, 5),
}

enum class BodyPair(val right: BodyMetric, val left: BodyMetric) {
    BICEPS(BodyMetric.BICEPS_RIGHT, BodyMetric.BICEPS_LEFT),
    THIGH(BodyMetric.THIGH_RIGHT, BodyMetric.THIGH_LEFT),
    CALF(BodyMetric.CALF_RIGHT, BodyMetric.CALF_LEFT),
}

/** The pair that contains [metric], or null for a single measurement. */
fun pairOf(metric: BodyMetric): BodyPair? =
    BodyPair.entries.firstOrNull { it.right == metric || it.left == metric }
