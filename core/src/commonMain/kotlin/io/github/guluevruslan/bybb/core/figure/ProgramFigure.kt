package io.github.guluevruslan.bybb.core.figure

import io.github.guluevruslan.bybb.core.catalog.ActivityGroup
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup

/**
 * The figure of a program: a known chosen key wins, an unknown or missing key
 * falls back to the first exercise that has a figure. With no exercises at all
 * the automatic figure is [whenEmpty]; an empty list of moves means no exercises.
 */
fun programFigure(
    choice: String?,
    moves: List<FigureMove?>,
    whenEmpty: FigureMove = FigureMove.NONE,
): FigureMove {
    if (choice != null) {
        val chosen = FigureMove.byKey(choice)
        if (chosen != FigureMove.NONE) return chosen
    }
    if (moves.isEmpty()) return whenEmpty
    return firstFigureMove(moves)
}

fun firstFigureMove(moves: List<FigureMove?>): FigureMove =
    moves.firstOrNull { it != null && it != FigureMove.NONE } ?: FigureMove.NONE

/** The group a figure of the picture chooser belongs to, in the order of the exercise picker. */
sealed interface FigureGroupKey {
    data class Muscle(val group: MuscleGroup) : FigureGroupKey

    data class Activity(val group: ActivityGroup) : FigureGroupKey
}

data class FigureOption(
    val move: FigureMove,
    val exercise: CatalogExercise,
)

data class FigureGroup(
    val key: FigureGroupKey,
    val options: List<FigureOption>,
)

private val MUSCLE_ORDER: List<MuscleGroup> = listOf(
    MuscleGroup.BACK,
    MuscleGroup.CHEST,
    MuscleGroup.LEGS,
    MuscleGroup.GLUTES,
    MuscleGroup.SHOULDERS,
    MuscleGroup.ARMS,
    MuscleGroup.ABS,
    MuscleGroup.CARDIO,
)

private val ACTIVITY_ORDER: List<ActivityGroup> = listOf(
    ActivityGroup.GYM_CARDIO,
    ActivityGroup.OUTDOORS,
    ActivityGroup.WATER,
    ActivityGroup.CALM,
    ActivityGroup.GROUPS_AND_GAMES,
)

/**
 * Every figure of the built-in catalogue once, in the group of its first
 * exercise, with headings in the order of the exercise picker.
 */
fun programFigureGroups(): List<FigureGroup> {
    val seen = mutableSetOf<String>()
    val byKey = LinkedHashMap<FigureGroupKey, MutableList<FigureOption>>()
    for (entry in Catalog.all) {
        val move = FigureMove.byKey(entry.move)
        if (move == FigureMove.NONE) continue
        if (!seen.add(move.key)) continue
        val key = if (entry.section == CatalogSection.ACTIVITY) {
            val group = entry.activityGroup ?: continue
            FigureGroupKey.Activity(group)
        } else {
            val group = entry.group ?: continue
            FigureGroupKey.Muscle(group)
        }
        byKey.getOrPut(key) { mutableListOf() } += FigureOption(move = move, exercise = entry)
    }
    val ordered = mutableListOf<FigureGroup>()
    for (group in MUSCLE_ORDER) {
        val key = FigureGroupKey.Muscle(group)
        byKey[key]?.let { ordered += FigureGroup(key, it) }
    }
    for (group in ACTIVITY_ORDER) {
        val key = FigureGroupKey.Activity(group)
        byKey[key]?.let { ordered += FigureGroup(key, it) }
    }
    return ordered
}
