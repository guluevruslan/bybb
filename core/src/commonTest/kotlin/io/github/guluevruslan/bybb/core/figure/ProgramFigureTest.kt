package io.github.guluevruslan.bybb.core.figure

import io.github.guluevruslan.bybb.core.catalog.ActivityGroup
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgramFigureTest {
    @Test
    fun chosenKeyWinsOverExercises() {
        assertEquals(
            FigureMove.CURL,
            programFigure("curl", listOf(FigureMove.ROW, FigureMove.SQUAT)),
        )
        assertEquals(FigureMove.CURL, programFigure("curl", emptyList()))
    }

    @Test
    fun automaticUsesTheFirstExerciseWithAFigure() {
        assertEquals(
            FigureMove.ROW,
            programFigure(null, listOf(null, FigureMove.NONE, FigureMove.ROW, FigureMove.CURL)),
        )
        assertEquals(FigureMove.NONE, programFigure(null, listOf(null, FigureMove.NONE)))
    }

    @Test
    fun unknownAndNoneKeysReadAsAutomatic() {
        assertEquals(
            FigureMove.SQUAT,
            programFigure("unknown", listOf(FigureMove.SQUAT)),
        )
        assertEquals(
            FigureMove.SQUAT,
            programFigure("", listOf(FigureMove.SQUAT)),
        )
        assertEquals(
            FigureMove.SQUAT,
            programFigure("none", listOf(FigureMove.SQUAT)),
        )
        assertEquals(FigureMove.NONE, programFigure("unknown", emptyList()))
    }

    @Test
    fun emptyProgramHasNoFigure() {
        assertEquals(FigureMove.NONE, programFigure(null, emptyList()))
        assertEquals(FigureMove.NONE, programFigure(null, listOf(FigureMove.NONE)))
    }

    @Test
    fun formEmptyFigureIsUsedOnlyWithNoExercisesAtAll() {
        assertEquals(
            FigureMove.PRESS,
            programFigure(null, emptyList(), whenEmpty = FigureMove.PRESS),
        )
        assertEquals(
            FigureMove.CURL,
            programFigure("curl", emptyList(), whenEmpty = FigureMove.PRESS),
        )
        assertEquals(
            FigureMove.PRESS,
            programFigure("unknown", emptyList(), whenEmpty = FigureMove.PRESS),
        )
        assertEquals(
            FigureMove.NONE,
            programFigure(null, listOf(FigureMove.NONE), whenEmpty = FigureMove.PRESS),
        )
        assertEquals(
            FigureMove.NONE,
            programFigure(null, listOf(null), whenEmpty = FigureMove.PRESS),
        )
        assertEquals(FigureMove.NONE, programFigure(null, emptyList()))
    }

    @Test
    fun groupsListEveryCatalogueFigureOnceInPickerOrder() {
        val groups = programFigureGroups()
        val keys = groups.map { it.key }
        val muscleOrder = listOf(
            MuscleGroup.BACK,
            MuscleGroup.CHEST,
            MuscleGroup.LEGS,
            MuscleGroup.GLUTES,
            MuscleGroup.SHOULDERS,
            MuscleGroup.ARMS,
            MuscleGroup.ABS,
            MuscleGroup.CARDIO,
        )
        val activityOrder = listOf(
            ActivityGroup.GYM_CARDIO,
            ActivityGroup.OUTDOORS,
            ActivityGroup.WATER,
            ActivityGroup.CALM,
            ActivityGroup.GROUPS_AND_GAMES,
        )
        val expectedOrder = muscleOrder.map { FigureGroupKey.Muscle(it) } +
            activityOrder.map { FigureGroupKey.Activity(it) }
        val present = keys.toSet()
        val expectedPresent = expectedOrder.filter { it in present }
        assertEquals(expectedPresent, keys, "Group headings are not in picker order")

        val moves = groups.flatMap { group -> group.options.map { it.move } }
        assertEquals(moves.size, moves.toSet().size, "A figure appears in more than one group")

        val catalogueMoves = Catalog.all.map { FigureMove.byKey(it.move) }
            .filter { it != FigureMove.NONE }
            .distinct()
        assertEquals(catalogueMoves.toSet(), moves.toSet(), "The grid must hold every figure of the catalogue")

        val firstExercise = mutableMapOf<FigureMove, String>()
        for (entry in Catalog.all) {
            val move = FigureMove.byKey(entry.move)
            if (move != FigureMove.NONE && firstExercise[move] == null) firstExercise[move] = entry.id
        }
        for (group in groups) {
            for (option in group.options) {
                assertEquals(firstExercise.getValue(option.move), option.exercise.id, "${option.move}")
                val key = group.key
                when (key) {
                    is FigureGroupKey.Muscle -> {
                        assertEquals(CatalogSection.EXERCISE, option.exercise.section)
                        assertEquals(key.group, option.exercise.group)
                    }
                    is FigureGroupKey.Activity -> {
                        assertEquals(CatalogSection.ACTIVITY, option.exercise.section)
                        assertEquals(key.group, option.exercise.activityGroup)
                    }
                }
            }
        }
    }

    @Test
    fun muscleGroupsComeBeforeActivities() {
        val keys = programFigureGroups().map { it.key }
        val firstActivity = keys.indexOfFirst { it is FigureGroupKey.Activity }
        assertTrue(firstActivity > 0, "Expected muscle groups before activities")
        assertTrue(keys.take(firstActivity).all { it is FigureGroupKey.Muscle })
        assertTrue(keys.drop(firstActivity).all { it is FigureGroupKey.Activity })
    }
}
