package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.core.workout.bestSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

data class WorkoutSet(
    val id: String,
    val values: SetValues,
    val warmUp: Boolean,
)

/** Sets of this exercise from the latest finished workout that has a working set of it. */
data class LastResult(
    val date: LocalDate,
    val sets: List<WorkoutSet>,
)

data class WorkoutItem(
    val id: String,
    val exerciseId: String,
    val restSeconds: Int?,
    val weightStepGrams: Int?,
    val prepSeconds: Int?,
    val plannedMinutes: Int?,
    val done: Boolean,
    val sets: List<WorkoutSet>,
    val last: LastResult?,
    val timer: SetTimer? = null,
    val activity: ActivityTimer = ActivityTimer(),
)

data class Workout(
    val id: String,
    val programId: String?,
    val name: String,
    val color: ProgramColor,
    val startedAt: Instant,
    val note: String,
    val rest: RestTimer,
    val items: List<WorkoutItem>,
    val lastLoggedItemId: String? = null,
    val notifyDuring: Boolean? = null,
    val offset: UtcOffset = UtcOffset.ZERO,
)

class WorkoutRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Instant = { Clock.System.now() },
    private val offset: (Instant) -> UtcOffset = { instant ->
        TimeZone.currentSystemDefault().offsetAt(instant)
    },
    private val newId: () -> String = { Uuid.random().toString() },
) {
    private val workoutDao = database.workoutDao()
    private val exerciseDao = database.exerciseDao()

    /**
     * The workout, its items and its sets are loaded by one joined SQL query,
     * which SQLite runs as one consistent snapshot, and Room re-runs it after
     * any change of the three tables. The last results are read by one query
     * inside the same mapping, so an emitted workout always has them for its
     * items. Combining separate flows could emit a short state where an item
     * or its sets are still missing.
     */
    val running: Flow<Workout?> = workoutDao.runningRows()
        .map { rows ->
            val last = if (rows.isEmpty()) emptyMap() else lastResultMap(workoutDao.lastResultRows())
            toWorkout(rows, last)
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    val exerciseNotes: Flow<Map<String, String>> = exerciseDao.allNotes()
        .map { rows -> rows.associate { it.exerciseId to it.note } }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * A finished workout with its items and sets, or null when it does not
     * exist or is still running. Follows every change of the three tables.
     */
    fun finishedWorkout(id: String): Flow<FinishedWorkout?> = workoutDao.finishedRows(id)
        .map { rows -> toFinishedWorkout(rows) }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * All finished workouts, newest first, from a light query over the workout
     * table only. Follows finishing, deleting and changing the start.
     */
    val history: Flow<List<HistoryWorkout>> = workoutDao.history()
        .map { rows ->
            rows.map { row ->
                HistoryWorkout(
                    id = row.workoutId,
                    programId = row.programId,
                    name = row.name,
                    color = ProgramColor(row.color),
                    startedAt = Instant.fromEpochMilliseconds(row.startedAt),
                    finishedAt = Instant.fromEpochMilliseconds(row.finishedAt),
                    offset = UtcOffset(seconds = row.offsetSeconds),
                    notifyDuring = row.notifyDuring,
                )
            }
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * The best working value of each exercise of the workout in the finished
     * workouts that started before it: the weight in grams, the reps or the
     * seconds, depending on the kind of the exercise from the catalogue.
     * An exercise without an earlier working set has no entry.
     */
    fun bestBefore(id: String): Flow<Map<String, Int>> = combine(
        workoutDao.maxBefore(id),
        workoutDao.workoutExerciseIds(id),
        exerciseDao.all(),
    ) { maxima, exerciseIds, own ->
        val ownById = own.associateBy { it.id }
        val ids = exerciseIds.toSet()
        val best = mutableMapOf<String, Int>()
        for (row in maxima) {
            if (row.exerciseId !in ids) continue
            val catalogEntry = Catalog.byId(row.exerciseId)
            val ownEntry = ownById[row.exerciseId]
            val section = catalogEntry?.section ?: ownEntry?.section ?: CatalogSection.EXERCISE
            if (section == CatalogSection.ACTIVITY) continue
            val kind = catalogEntry?.kind ?: ownEntry?.kind ?: SetKind.WEIGHT_REPS
            val value = when (kind) {
                SetKind.WEIGHT_REPS -> row.maxWeightGrams
                SetKind.REPS -> row.maxReps
                SetKind.TIME -> row.maxSeconds
                SetKind.DISTANCE_TIME -> null
            }
            if (value != null) best[row.exerciseId] = value
        }
        best.toMap()
    }.distinctUntilChanged().flowOn(dispatcher)

    /**
     * The best working set of the exercise in every finished workout, oldest
     * first by the start. One workout gives one entry even when the exercise is
     * in it more than once. Distance exercises and activities have no entries.
     * The kind comes from the catalogue or the own exercise.
     */
    fun bestSets(exerciseId: String): Flow<List<BestSet>> = combine(
        workoutDao.bestSetRows(exerciseId),
        exerciseDao.all(),
    ) { rows, own ->
        val catalogEntry = Catalog.byId(exerciseId)
        val ownEntry = own.firstOrNull { it.id == exerciseId }
        val section = catalogEntry?.section ?: ownEntry?.section ?: CatalogSection.EXERCISE
        if (section == CatalogSection.ACTIVITY) return@combine emptyList()
        val kind = catalogEntry?.kind ?: ownEntry?.kind ?: SetKind.WEIGHT_REPS
        if (kind == SetKind.DISTANCE_TIME) return@combine emptyList()
        val result = mutableListOf<BestSet>()
        for ((workoutId, group) in rows.groupBy { it.workoutId }) {
            val head = group.first()
            val sets = group.map { row ->
                LoggedSet(
                    values = SetValues(
                        weightGrams = row.weightGrams,
                        reps = row.reps,
                        seconds = row.seconds,
                        meters = row.meters,
                    ),
                    warmUp = false,
                )
            }
            val best = bestSet(kind, sets) ?: continue
            val instant = Instant.fromEpochMilliseconds(head.startedAt)
            val offset = UtcOffset(seconds = head.offsetSeconds)
            val date = instant.toLocalDateTime(offset.asTimeZone()).date
            result += BestSet(workoutId = workoutId, date = date, values = best)
        }
        result
    }.distinctUntilChanged().flowOn(dispatcher)

    suspend fun start(programId: String): String {
        val at = now()
        return workoutDao.startWorkout(
            programId = programId,
            newId = newId,
            nowMillis = at.toEpochMilliseconds(),
            offsetSeconds = offset(at).totalSeconds,
        )
    }

    suspend fun logSet(itemId: String, kind: SetKind, values: SetValues, warmUp: Boolean): String =
        workoutDao.logWorkoutSet(itemId, kind, values, warmUp, newId, now().toEpochMilliseconds())

    suspend fun correctSet(setId: String, kind: SetKind, values: SetValues, warmUp: Boolean) {
        workoutDao.correctWorkoutSet(setId, kind, values, warmUp)
    }

    suspend fun correctSetAndDone(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        itemId: String,
    ) {
        workoutDao.correctWorkoutSetAndDone(setId, kind, values, warmUp, itemId)
    }

    suspend fun deleteSet(setId: String) {
        workoutDao.deleteWorkoutSet(setId)
    }

    suspend fun setDone(itemId: String, done: Boolean) {
        workoutDao.markItemDone(itemId, done)
    }

    suspend fun extendRest(workoutId: String) {
        workoutDao.extendWorkoutRest(workoutId, now().toEpochMilliseconds())
    }

    suspend fun skipRest(workoutId: String) {
        workoutDao.skipWorkoutRest(workoutId)
    }

    suspend fun changeItems(
        workoutId: String,
        change: (List<WorkoutItem>) -> List<WorkoutItem>,
    ) {
        workoutDao.changeWorkoutItems(workoutId, newId, change)
    }

    suspend fun setNote(workoutId: String, note: String) {
        workoutDao.setWorkoutNote(workoutId, note.trim(), now().toEpochMilliseconds())
    }

    suspend fun setStart(workoutId: String, at: Instant) {
        val current = now()
        if (at > current) throw IllegalArgumentException("The start cannot be in the future")
        workoutDao.setWorkoutStart(
            id = workoutId,
            startedAt = at.toEpochMilliseconds(),
            offsetSeconds = offset(at).totalSeconds,
            nowMillis = current.toEpochMilliseconds(),
        )
    }

    suspend fun addItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
    ): String = workoutDao.addWorkoutItem(
        workoutId = workoutId,
        exerciseId = exerciseId,
        restSeconds = restSeconds,
        weightStepGrams = weightStepGrams,
        prepSeconds = prepSeconds,
        plannedMinutes = plannedMinutes,
        newId = newId,
    )

    suspend fun removeItem(itemId: String) {
        workoutDao.removeWorkoutItem(itemId)
    }

    suspend fun moveItem(itemId: String, toIndex: Int) {
        workoutDao.moveWorkoutItem(itemId, toIndex)
    }

    suspend fun finish(workoutId: String) {
        workoutDao.finishWorkout(workoutId, newId, now().toEpochMilliseconds())
    }

    suspend fun startTimer(itemId: String, goalSeconds: Int, meters: Int?, warmUp: Boolean) {
        workoutDao.startItemTimer(itemId, goalSeconds, meters, warmUp, now().toEpochMilliseconds())
    }

    suspend fun skipTimerPrep(itemId: String) {
        workoutDao.skipItemTimerPrep(itemId, now().toEpochMilliseconds())
    }

    suspend fun cancelTimer(itemId: String) {
        workoutDao.cancelItemTimer(itemId)
    }

    suspend fun stopTimer(itemId: String): WorkoutSet? =
        workoutDao.stopItemTimer(itemId, newId, now().toEpochMilliseconds())

    suspend fun setPrep(itemId: String, seconds: Int) {
        workoutDao.setItemPrep(itemId, seconds, now().toEpochMilliseconds())
    }

    suspend fun startActivity(itemId: String) {
        workoutDao.startActivity(itemId, now().toEpochMilliseconds())
    }

    suspend fun pauseActivity(itemId: String) {
        workoutDao.pauseActivity(itemId, now().toEpochMilliseconds())
    }

    suspend fun addActivityMinutes(itemId: String, minutes: Int) {
        workoutDao.addActivityMinutes(itemId, minutes, now().toEpochMilliseconds())
    }

    suspend fun logActivity(itemId: String): WorkoutSet? =
        workoutDao.logActivity(itemId, newId, now().toEpochMilliseconds())

    suspend fun cancel(workoutId: String) {
        workoutDao.cancelWorkout(workoutId)
    }

    suspend fun deleteFinished(workoutId: String) {
        workoutDao.deleteFinishedWorkout(workoutId)
    }

    suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
        workoutDao.setFinishedWorkoutMinutes(workoutId, minutes, now().toEpochMilliseconds())
    }

    suspend fun addFinishedSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String = workoutDao.addFinishedWorkoutSet(itemId, kind, values, warmUp, newId, now().toEpochMilliseconds())

    suspend fun correctFinishedSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) {
        workoutDao.correctFinishedWorkoutSet(setId, kind, values, warmUp, now().toEpochMilliseconds())
    }

    suspend fun setFinishedActivity(itemId: String, seconds: Int) {
        workoutDao.setFinishedActivity(itemId, seconds, newId, now().toEpochMilliseconds())
    }

    suspend fun deleteFinishedSet(setId: String): Boolean =
        workoutDao.deleteFinishedWorkoutSet(setId, now().toEpochMilliseconds())

    suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
        workoutDao.addFinishedWorkoutItem(workoutId, exerciseId, newId, now().toEpochMilliseconds())

    suspend fun setExerciseNote(exerciseId: String, note: String) {
        if (note.isBlank()) {
            exerciseDao.deleteNote(exerciseId)
        } else {
            exerciseDao.putNote(ExerciseNoteEntity(exerciseId, note))
        }
    }

    private fun toWorkout(
        rows: List<RunningWorkoutRow>,
        lastResults: Map<String, LastResult>,
    ): Workout? {
        val first = rows.firstOrNull() ?: return null
        val items = rows
            .filter { it.itemId != null }
            .groupBy { it.itemId!! }
            .values
            .map { itemRows ->
                val head = itemRows.first()
                val itemId = head.itemId!!
                val exerciseId = head.exerciseId!!
                val sets = itemRows
                    .filter { it.setId != null }
                    .map { row ->
                        WorkoutSet(
                            id = row.setId!!,
                            values = SetValues(
                                weightGrams = row.weightGrams,
                                reps = row.reps,
                                seconds = row.seconds,
                                meters = row.meters,
                            ),
                            warmUp = row.warmUp ?: false,
                        )
                    }
                val last = lastResults[exerciseId]
                WorkoutItem(
                    id = itemId,
                    exerciseId = exerciseId,
                    restSeconds = head.restSeconds,
                    weightStepGrams = head.weightStepGrams,
                    prepSeconds = head.prepSeconds,
                    plannedMinutes = head.plannedMinutes,
                    done = head.done ?: false,
                    sets = sets,
                    last = last,
                    timer = head.toSetTimer(),
                    activity = head.toActivityTimer(),
                )
            }
        val lastLoggedItemId = rows
            .filter {
                it.itemId != null &&
                    it.setId != null &&
                    it.loggedAt != null &&
                    it.plannedMinutes == null
            }
            .maxWithOrNull(
                compareBy<RunningWorkoutRow> { it.loggedAt!! }
                    .thenBy { it.itemPosition ?: -1 },
            )
            ?.itemId
        return Workout(
            id = first.workoutId,
            programId = first.programId,
            name = first.name,
            color = ProgramColor(first.color),
            startedAt = Instant.fromEpochMilliseconds(first.startedAt),
            note = first.note,
            rest = RestTimer(first.restEndsAt?.let(Instant::fromEpochMilliseconds)),
            items = items,
            lastLoggedItemId = lastLoggedItemId,
            notifyDuring = first.notifyDuring,
            offset = UtcOffset(seconds = first.offsetSeconds),
        )
    }

    private fun toFinishedWorkout(rows: List<FinishedWorkoutRow>): FinishedWorkout? {
        val first = rows.firstOrNull() ?: return null
        val items = rows
            .filter { it.itemId != null }
            .groupBy { it.itemId!! }
            .values
            .map { itemRows ->
                val head = itemRows.first()
                WorkoutItem(
                    id = head.itemId!!,
                    exerciseId = head.exerciseId!!,
                    restSeconds = head.restSeconds,
                    weightStepGrams = head.weightStepGrams,
                    prepSeconds = head.prepSeconds,
                    plannedMinutes = head.plannedMinutes,
                    done = true,
                    sets = itemRows
                        .filter { it.setId != null }
                        .map { row ->
                            WorkoutSet(
                                id = row.setId!!,
                                values = SetValues(
                                    weightGrams = row.weightGrams,
                                    reps = row.reps,
                                    seconds = row.seconds,
                                    meters = row.meters,
                                ),
                                warmUp = row.warmUp ?: false,
                            )
                        },
                    last = null,
                    timer = null,
                    activity = ActivityTimer(),
                )
            }
        return FinishedWorkout(
            id = first.workoutId,
            programId = first.programId,
            name = first.name,
            color = ProgramColor(first.color),
            startedAt = Instant.fromEpochMilliseconds(first.startedAt),
            finishedAt = Instant.fromEpochMilliseconds(first.finishedAt),
            offset = UtcOffset(seconds = first.offsetSeconds),
            note = first.note,
            items = items,
            notifyDuring = first.notifyDuring,
        )
    }
}

private fun lastResultMap(rows: List<LastResultRow>): Map<String, LastResult> =
    rows.groupBy { it.exerciseId }.mapValues { (_, group) ->
        val head = group.first()
        LastResult(
            date = localDateOf(head.startedAt, head.offsetSeconds),
            sets = group.map { row ->
                WorkoutSet(
                    id = row.setId,
                    values = SetValues(
                        weightGrams = row.weightGrams,
                        reps = row.reps,
                        seconds = row.seconds,
                        meters = row.meters,
                    ),
                    warmUp = row.warmUp,
                )
            },
        )
    }

private fun localDateOf(startedAt: Long, offsetSeconds: Int): LocalDate {
    val instant = Instant.fromEpochMilliseconds(startedAt)
    val offset = UtcOffset(seconds = offsetSeconds)
    return instant.toLocalDateTime(offset.asTimeZone()).date
}
