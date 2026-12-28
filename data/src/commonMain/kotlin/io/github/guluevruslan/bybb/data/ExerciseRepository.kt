package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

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
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Instant = { Clock.System.now() },
    private val newId: () -> String = { Uuid.random().toString() },
) {
    private val exerciseDao = database.exerciseDao()

    val own: Flow<List<CatalogExercise>> = exerciseDao.all()
        .map { rows -> rows.map { it.toCatalogExercise() } }
        .distinctUntilChanged()
        .flowOn(dispatcher)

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
                sectionText = new.section.name,
                muscleGroupText = group?.name,
                kindText = (if (activity) SetKind.TIME else new.kind).name,
                figure = new.move,
                color = new.color?.rgb,
                updatedAt = now().toEpochMilliseconds(),
            ),
        )
        return id
    }
}

private fun ExerciseEntity.toCatalogExercise(): CatalogExercise {
    val activity = section == CatalogSection.ACTIVITY
    val group = muscleGroup ?: if (enumOrNull<CatalogSection>(sectionText) == null) {
        MUSCLE_GROUP_FALLBACK
    } else {
        null
    }
    return CatalogExercise(
        id = id,
        section = section,
        group = group,
        kind = if (activity) SetKind.TIME else kind ?: SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = figure ?: NO_FIGURE_MOVE,
        nameEn = name,
        nameRu = name,
        synonyms = emptyList(),
        own = true,
        color = color?.let(::ProgramColor),
    )
}

private const val NO_FIGURE_MOVE = "none"
