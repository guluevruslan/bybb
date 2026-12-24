package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.data.ProgramItem

fun ItemDraft.toProgramItem(): ProgramItem = ProgramItem(
    id = "",
    exerciseId = exerciseId,
    restSeconds = if (kind == ItemKind.ACTIVITY) null else restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = if (kind == ItemKind.TIMED) prepSeconds else null,
    plannedMinutes = if (kind == ItemKind.ACTIVITY) minutes else null,
)

fun ProgramItem.toDraft(library: ExerciseLibrary, decimalSeparator: Char): ItemDraft? {
    val entry = library.byId(exerciseId) ?: return null
    val kind = itemKind(entry.section, entry.kind)
    val step = weightStepGrams ?: 2500
    val knownStep = step in ItemDraft.STEPS
    return ItemDraft(
        exerciseId = exerciseId,
        kind = kind,
        restSeconds = restSeconds ?: 90,
        stepGrams = if (knownStep) step else 2500,
        ownStep = if (knownStep) null else Format.weight(step, decimalSeparator),
        prepSeconds = prepSeconds ?: 5,
        minutes = plannedMinutes ?: 30,
    )
}

fun List<ProgramItem>.withDraft(draft: ItemDraft): List<ProgramItem> {
    val index = indexOfFirst { it.exerciseId == draft.exerciseId }
    val item = draft.toProgramItem()
    return if (index >= 0) {
        toMutableList().also { it[index] = item.copy(id = this[index].id) }
    } else {
        this + item
    }
}

fun List<ProgramItem>.withDrafts(drafts: List<ItemDraft>, library: ExerciseLibrary): List<ProgramItem> {
    val ids = mutableMapOf<String, String>()
    forEach { item ->
        if (item.exerciseId !in ids) ids[item.exerciseId] = item.id
    }
    val known = drafts.map { draft ->
        draft.toProgramItem().copy(id = ids[draft.exerciseId] ?: "")
    }
    val draftIds = drafts.map { it.exerciseId }.toSet()
    val unknown = filter { it.exerciseId !in draftIds && library.byId(it.exerciseId) == null }
    return known + unknown
}

fun List<ProgramItem>.without(exerciseId: String): List<ProgramItem> =
    filterNot { it.exerciseId == exerciseId }
