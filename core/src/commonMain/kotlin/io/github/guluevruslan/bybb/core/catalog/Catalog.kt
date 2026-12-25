package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind

enum class Equipment {
    BARBELL,
    DUMBBELL,
    MACHINE,
    BODYWEIGHT,
    CABLE,
    KETTLEBELL,
    PULLUP_BAR,
    AB_WHEEL,
    NONE,
}

enum class ActivityGroup {
    GYM_CARDIO,
    OUTDOORS,
    WATER,
    CALM,
    GROUPS_AND_GAMES,
}

data class CatalogExercise(
    val id: String,
    val section: CatalogSection,
    val group: MuscleGroup?,
    val kind: SetKind,
    val equipment: Equipment,
    val move: String,
    val nameEn: String,
    val nameRu: String,
    val synonyms: List<String>,
    val own: Boolean = false,
    val color: ProgramColor? = null,
    val activityGroup: ActivityGroup? = null,
) {
    fun name(language: String): String = if (language == "ru") nameRu else nameEn

    val hasWeightStep: Boolean get() = kind == SetKind.WEIGHT_REPS
}

internal data class CatalogEntry(
    val exercise: CatalogExercise,
    val guide: ExerciseGuide? = null,
)

internal fun exercise(
    id: String,
    group: MuscleGroup,
    kind: SetKind,
    equipment: Equipment,
    move: String,
    nameEn: String,
    nameRu: String,
    musclesEn: String,
    musclesRu: String,
    synonyms: List<String>,
    stepsEn: List<String>,
    stepsRu: List<String>,
): CatalogEntry = CatalogEntry(
    exercise = CatalogExercise(
        id = id,
        section = CatalogSection.EXERCISE,
        group = group,
        kind = kind,
        equipment = equipment,
        move = move,
        nameEn = nameEn,
        nameRu = nameRu,
        synonyms = synonyms,
    ),
    guide = ExerciseGuide(
        musclesEn = musclesEn,
        musclesRu = musclesRu,
        stepsEn = stepsEn,
        stepsRu = stepsRu,
    ),
)

internal fun activity(
    id: String,
    activityGroup: ActivityGroup,
    move: String,
    nameEn: String,
    nameRu: String,
    synonyms: List<String>,
): CatalogEntry = CatalogEntry(
    exercise = CatalogExercise(
        id = id,
        section = CatalogSection.ACTIVITY,
        group = null,
        kind = SetKind.TIME,
        equipment = Equipment.NONE,
        move = move,
        nameEn = nameEn,
        nameRu = nameRu,
        synonyms = synonyms,
        activityGroup = activityGroup,
    ),
)

object Catalog {
    internal val entries: List<CatalogEntry> =
        CatalogBack.entries +
            CatalogLegs.entries +
            CatalogGlutes.entries +
            CatalogChest.entries +
            CatalogShoulders.entries +
            CatalogArms.entries +
            CatalogAbs.entries +
            CatalogActivities.entries

    val all: List<CatalogExercise> = entries.map { it.exercise }

    private val entriesById: Map<String, CatalogExercise> = all.associateBy { it.id }

    fun byId(id: String): CatalogExercise? = entriesById[id]
}
