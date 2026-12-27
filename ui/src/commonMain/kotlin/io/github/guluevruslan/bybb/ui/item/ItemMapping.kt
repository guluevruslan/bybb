package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.format.stepIn
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.ProgramItem

/** The stored preset and own step for [grams] in [unit]. */
fun stepFields(
    grams: Int,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): Pair<Int, String?> {
    val step = stepIn(grams, unit)
    return if (step in unit.presetStepsGrams) {
        step to null
    } else {
        unit.defaultStepGrams to Format.weight(step, decimalSeparator, unit)
    }
}

/** A draft of a new exercise prefilled from the application [settings]. */
fun newItemDraft(
    exerciseId: String,
    kind: ItemKind,
    settings: AppSettings,
    decimalSeparator: Char,
    unit: WeightUnit = settings.weightUnit,
): ItemDraft {
    val step = stepIn(settings.weightStepGrams, unit)
    val knownStep = step in unit.presetStepsGrams
    return ItemDraft(
        exerciseId = exerciseId,
        kind = kind,
        restSeconds = settings.restSeconds,
        stepGrams = if (knownStep) step else unit.defaultStepGrams,
        ownStep = if (knownStep) null else Format.weight(step, decimalSeparator, unit),
        prepSeconds = settings.prepSeconds,
        unit = unit,
    )
}

fun ItemDraft.toProgramItem(): ProgramItem = ProgramItem(
    id = "",
    exerciseId = exerciseId,
    restSeconds = if (kind == ItemKind.ACTIVITY) null else restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = if (kind == ItemKind.TIMED) prepSeconds else null,
    plannedMinutes = if (kind == ItemKind.ACTIVITY) minutes else null,
)

fun ProgramItem.toDraft(
    library: ExerciseLibrary,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): ItemDraft? {
    val entry = library.byId(exerciseId) ?: return null
    val kind = itemKind(entry.section, entry.kind)
    val step = weightStepGrams ?: AppSettings.DEFAULT_WEIGHT_STEP_GRAMS
    val (stepGrams, ownStep) = stepFields(step, decimalSeparator, unit)
    return ItemDraft(
        exerciseId = exerciseId,
        kind = kind,
        restSeconds = restSeconds ?: AppSettings.DEFAULT_REST_SECONDS,
        stepGrams = stepGrams,
        ownStep = ownStep,
        prepSeconds = prepSeconds ?: AppSettings.DEFAULT_PREP_SECONDS,
        minutes = plannedMinutes ?: 30,
        unit = unit,
        storedStepGrams = if (kind == ItemKind.WEIGHT) weightStepGrams else null,
    )
}

/** The draft of a stored item; an id unknown to the library keeps its stored item untouched on save. */
fun ProgramItem.toDraftOrUnknown(
    library: ExerciseLibrary,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): ItemDraft = toDraft(library, decimalSeparator, unit) ?: ItemDraft(
    exerciseId = exerciseId,
    kind = ItemKind.WEIGHT,
    restSeconds = restSeconds ?: AppSettings.DEFAULT_REST_SECONDS,
    stepGrams = AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
    prepSeconds = prepSeconds ?: AppSettings.DEFAULT_PREP_SECONDS,
    minutes = plannedMinutes ?: 30,
    unit = unit,
    storedStepGrams = weightStepGrams,
    preserveStored = true,
)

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
    val storedById = mutableMapOf<String, ProgramItem>()
    forEach { item ->
        if (item.exerciseId !in ids) ids[item.exerciseId] = item.id
        if (item.exerciseId !in storedById) storedById[item.exerciseId] = item
    }
    val known = drafts.map { draft ->
        val stored = storedById[draft.exerciseId]
        if (draft.preserveStored && stored != null) {
            stored.copy(id = ids[draft.exerciseId] ?: stored.id)
        } else {
            draft.toProgramItem().copy(id = ids[draft.exerciseId] ?: "")
        }
    }
    val draftIds = drafts.map { it.exerciseId }.toSet()
    val unknown = filter { it.exerciseId !in draftIds && library.byId(it.exerciseId) == null }
    return known + unknown
}

fun List<ProgramItem>.without(exerciseId: String): List<ProgramItem> =
    filterNot { it.exerciseId == exerciseId }
