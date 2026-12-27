package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind

/**
 * An exercise as the screens show it. An id that the library does not know reads as
 * an exercise with weight and reps and without a picture, so its rows are never dropped.
 */
data class ExerciseDisplay(
    val name: String,
    val section: CatalogSection,
    val kind: SetKind,
    val move: String?,
    val known: Boolean,
)

fun ExerciseLibrary.display(exerciseId: String, language: String, unknownName: String): ExerciseDisplay =
    byId(exerciseId)?.let { entry ->
        ExerciseDisplay(
            name = entry.name(language),
            section = entry.section,
            kind = entry.kind,
            move = entry.move,
            known = true,
        )
    } ?: ExerciseDisplay(
        name = unknownName,
        section = CatalogSection.EXERCISE,
        kind = SetKind.WEIGHT_REPS,
        move = null,
        known = false,
    )
