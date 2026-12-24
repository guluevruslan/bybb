package io.github.guluevruslan.bybb.ui.own

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.NewExercise

data class OwnDraft(
    val activity: Boolean = false,
    val name: String = "",
    val move: String? = null,
    val group: MuscleGroup? = null,
    val kind: SetKind = SetKind.WEIGHT_REPS,
    val color: ProgramColor = ProgramColor.MAIN.first(),
) {
    val canCreate: Boolean
        get() = name.isNotBlank() && (activity || group != null)

    fun toNewExercise(): NewExercise = NewExercise(
        name = name.trim(),
        section = if (activity) CatalogSection.ACTIVITY else CatalogSection.EXERCISE,
        group = if (activity) null else group,
        kind = if (activity) SetKind.TIME else kind,
        move = move,
        color = color,
    )
}
