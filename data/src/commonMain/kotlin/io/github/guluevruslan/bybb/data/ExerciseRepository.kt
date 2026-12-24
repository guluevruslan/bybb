package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class NewExercise(
    val name: String,
    val section: CatalogSection,
    val group: MuscleGroup?,
    val kind: SetKind,
    val move: String?,
    val color: ProgramColor?,
)

class ExerciseRepository(
    database: BybbDatabase,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    private val exerciseDao = database.exerciseDao()

    val own: Flow<List<CatalogExercise>> = exerciseDao.all()
        .map { rows -> rows.map { it.toCatalogExercise() } }
        .distinctUntilChanged()

    suspend fun create(new: NewExercise): String {
        val name = cleanName(new.name)
        val activity = new.section == CatalogSection.ACTIVITY
        val group = if (activity) {
            null
        } else {
            requireNotNull(new.group) { "An exercise needs a muscle group" }
        }
        val id = "own:" + newId()
        exerciseDao.insert(
            ExerciseEntity(
                id = id,
                name = name,
                section = new.section,
                muscleGroup = group,
                kind = if (activity) SetKind.TIME else new.kind,
                figure = new.move,
                color = new.color?.rgb,
            ),
        )
        return id
    }
}

private fun ExerciseEntity.toCatalogExercise(): CatalogExercise {
    val activity = section == CatalogSection.ACTIVITY
    return CatalogExercise(
        id = id,
        section = section,
        group = muscleGroup,
        kind = if (activity) SetKind.TIME else kind ?: SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = figure ?: defaultMove(section, muscleGroup),
        nameEn = name,
        nameRu = name,
        synonyms = emptyList(),
        own = true,
        color = color?.let(::ProgramColor),
    )
}

private fun defaultMove(section: CatalogSection, group: MuscleGroup?): String {
    if (section == CatalogSection.ACTIVITY) return "yoga"
    return when (group) {
        MuscleGroup.BACK -> "row"
        MuscleGroup.CHEST -> "bench"
        MuscleGroup.LEGS -> "squat"
        MuscleGroup.SHOULDERS -> "press"
        MuscleGroup.ARMS -> "curl"
        MuscleGroup.ABS -> "plank"
        MuscleGroup.CARDIO -> "squat"
        null -> "press"
    }
}
