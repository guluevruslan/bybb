package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.search.ExerciseSearch
import io.github.guluevruslan.bybb.core.search.SearchEntry

enum class Equipment {
    BARBELL,
    DUMBBELL,
    MACHINE,
    BODYWEIGHT,
    NONE,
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
) {
    fun name(language: String): String = if (language == "ru") nameRu else nameEn

    val hasWeightStep: Boolean get() = kind == SetKind.WEIGHT_REPS
}

object Catalog {
    private fun exercise(
        id: String,
        group: MuscleGroup,
        kind: SetKind,
        equipment: Equipment,
        nameEn: String,
        nameRu: String,
        synonyms: List<String>,
    ) = CatalogExercise(
        id = id,
        section = CatalogSection.EXERCISE,
        group = group,
        kind = kind,
        equipment = equipment,
        move = id,
        nameEn = nameEn,
        nameRu = nameRu,
        synonyms = synonyms,
    )

    private fun activity(
        id: String,
        nameEn: String,
        nameRu: String,
        synonyms: List<String>,
    ) = CatalogExercise(
        id = id,
        section = CatalogSection.ACTIVITY,
        group = null,
        kind = SetKind.TIME,
        equipment = Equipment.NONE,
        move = id,
        nameEn = nameEn,
        nameRu = nameRu,
        synonyms = synonyms,
    )

    val all: List<CatalogExercise> = listOf(
        exercise("row", MuscleGroup.BACK, SetKind.WEIGHT_REPS, Equipment.BARBELL, "Bent-over barbell row", "Тяга штанги в наклоне", listOf("back", "спина")),
        exercise("squat", MuscleGroup.LEGS, SetKind.WEIGHT_REPS, Equipment.BARBELL, "Barbell squat", "Приседание со штангой", listOf("legs", "присед", "ноги")),
        exercise("bench", MuscleGroup.CHEST, SetKind.WEIGHT_REPS, Equipment.BARBELL, "Barbell bench press", "Жим лёжа", listOf("chest", "грудь", "штанга")),
        exercise("pullup", MuscleGroup.BACK, SetKind.REPS, Equipment.BODYWEIGHT, "Pull-up", "Подтягивания", listOf("back", "pullup", "chin-up", "турник", "спина")),
        exercise("deadlift", MuscleGroup.BACK, SetKind.WEIGHT_REPS, Equipment.BARBELL, "Barbell deadlift", "Становая тяга", listOf("back", "штанга", "спина")),
        exercise("press", MuscleGroup.SHOULDERS, SetKind.WEIGHT_REPS, Equipment.BARBELL, "Overhead press", "Жим стоя", listOf("shoulders", "military", "армейский", "плечи")),
        exercise("curl", MuscleGroup.ARMS, SetKind.WEIGHT_REPS, Equipment.DUMBBELL, "Dumbbell biceps curl", "Сгибание рук с гантелями", listOf("arms", "бицепс", "руки")),
        exercise("pulldown", MuscleGroup.BACK, SetKind.WEIGHT_REPS, Equipment.MACHINE, "Lat pulldown", "Тяга верхнего блока", listOf("back", "cable", "спина")),
        exercise("cablerow", MuscleGroup.BACK, SetKind.WEIGHT_REPS, Equipment.MACHINE, "Seated cable row", "Тяга нижнего блока", listOf("back", "спина")),
        exercise("plank", MuscleGroup.ABS, SetKind.TIME, Equipment.BODYWEIGHT, "Plank", "Планка", listOf("abs", "core", "пресс", "кор")),
        activity("yoga", "Yoga", "Йога", emptyList()),
        activity("meditation", "Meditation", "Медитация", listOf("дыхание", "breathing")),
        activity("stretch", "Stretching", "Растяжка", listOf("stretch")),
        activity("run", "Running", "Бег", listOf("run", "jogging", "пробежка")),
        activity("walk", "Walking", "Ходьба", listOf("walk", "прогулка")),
        activity("bike", "Cycling", "Велосипед", listOf("bike", "вело")),
        activity("swim", "Swimming", "Плавание", listOf("swim", "бассейн", "pool")),
    )

    private val entriesById: Map<String, CatalogExercise> = all.associateBy { it.id }

    fun byId(id: String): CatalogExercise? = entriesById[id]

    fun search(): ExerciseSearch = ExerciseSearch(
        all.map { item ->
            SearchEntry(
                id = item.id,
                names = listOf(item.nameRu, item.nameEn),
                synonyms = item.synonyms,
                group = item.group,
                section = item.section,
            )
        },
    )
}
