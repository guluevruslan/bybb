package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.data.ProgramItem

fun ItemDraft.toProgramItem(): ProgramItem = ProgramItem(
    id = "",
    exerciseId = exerciseId,
    restSeconds = if (kind == ItemKind.ACTIVITY) null else restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = if (kind == ItemKind.TIMED) prepSeconds else null,
    plannedMinutes = if (kind == ItemKind.ACTIVITY) minutes else null,
)
