package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues

/**
 * The best working set of one exercise by its kind: for WEIGHT_REPS the greatest
 * weight and then the most reps with that weight, for REPS the most reps, for
 * TIME the longest. Warm-ups, distance sets and activities have no best set.
 */
fun bestSet(kind: SetKind, sets: List<LoggedSet>): SetValues? {
    var best: SetValues? = null
    for (set in sets) {
        if (set.warmUp) continue
        val values = set.values
        if (bestSetValue(kind, values) == null) continue
        if (best == null || better(kind, values, best)) best = values
    }
    return best
}

/** The value compared across sets of [kind]: the weight in grams, the reps or the seconds. */
fun bestSetValue(kind: SetKind, values: SetValues): Int? = when (kind) {
    SetKind.WEIGHT_REPS -> if (values.weightGrams != null && values.reps != null) values.weightGrams else null
    SetKind.REPS -> values.reps
    SetKind.TIME -> values.seconds
    SetKind.DISTANCE_TIME -> null
}

private fun better(kind: SetKind, candidate: SetValues, current: SetValues): Boolean = when (kind) {
    SetKind.WEIGHT_REPS -> {
        val weightCandidate = candidate.weightGrams ?: 0
        val weightCurrent = current.weightGrams ?: 0
        weightCandidate > weightCurrent ||
            (weightCandidate == weightCurrent && (candidate.reps ?: 0) > (current.reps ?: 0))
    }
    SetKind.REPS -> (candidate.reps ?: 0) > (current.reps ?: 0)
    SetKind.TIME -> (candidate.seconds ?: 0) > (current.seconds ?: 0)
    SetKind.DISTANCE_TIME -> false
}

/** A point of the best-set chart: [x] and [y] are fractions from 0 to 1, [y] from the bottom. */
data class ChartPoint(val x: Float, val y: Float)

/**
 * Positions of the chart points in the order of [values]: points are at equal
 * distances, the least value sits at the bottom (0), the greatest at the top (1),
 * and equal values all get the middle (0.5).
 */
fun chartPoints(values: List<Int>): List<ChartPoint> {
    if (values.isEmpty()) return emptyList()
    val min = values.min()
    val max = values.max()
    val lastIndex = (values.size - 1).coerceAtLeast(1)
    return values.mapIndexed { index, value ->
        val x = if (values.size == 1) 0.5f else index.toFloat() / lastIndex.toFloat()
        val y = if (min == max) 0.5f else (value - min).toFloat() / (max - min).toFloat()
        ChartPoint(x = x, y = y)
    }
}
