package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

data class LastWorkoutRow(
    @ColumnInfo(name = "program_id") val programId: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
)

data class RunningWorkoutRow(
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "program_id") val programId: String?,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: Int,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long?,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "notify_during") val notifyDuring: Boolean? = null,
    @ColumnInfo(name = "item_id") val itemId: String?,
    @ColumnInfo(name = "exercise_id") val exerciseId: String?,
    @ColumnInfo(name = "item_position") val itemPosition: Int?,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int?,
    @ColumnInfo(name = "weight_step_grams") val weightStepGrams: Int?,
    @ColumnInfo(name = "prep_seconds") val prepSeconds: Int?,
    @ColumnInfo(name = "planned_minutes") val plannedMinutes: Int?,
    @ColumnInfo(name = "activity_seconds") val activitySeconds: Int,
    @ColumnInfo(name = "activity_running_since") val activityRunningSince: Long?,
    @ColumnInfo(name = "set_timer_started_at") val setTimerStartedAt: Long?,
    @ColumnInfo(name = "set_timer_goal_seconds") val setTimerGoalSeconds: Int?,
    @ColumnInfo(name = "set_timer_meters") val setTimerMeters: Int?,
    @ColumnInfo(name = "set_timer_warm_up") val setTimerWarmUp: Boolean?,
    @ColumnInfo(name = "done") val done: Boolean?,
    @ColumnInfo(name = "set_id") val setId: String?,
    @ColumnInfo(name = "set_position") val setPosition: Int?,
    @ColumnInfo(name = "warm_up") val warmUp: Boolean?,
    @ColumnInfo(name = "weight_grams") val weightGrams: Int?,
    @ColumnInfo(name = "reps") val reps: Int?,
    @ColumnInfo(name = "seconds") val seconds: Int?,
    @ColumnInfo(name = "meters") val meters: Int?,
    @ColumnInfo(name = "logged_at") val loggedAt: Long?,
)

data class FinishedWorkoutRow(
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "program_id") val programId: String?,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: Int,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "finished_at") val finishedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "notify_during") val notifyDuring: Boolean? = null,
    @ColumnInfo(name = "item_id") val itemId: String?,
    @ColumnInfo(name = "exercise_id") val exerciseId: String?,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int?,
    @ColumnInfo(name = "weight_step_grams") val weightStepGrams: Int?,
    @ColumnInfo(name = "prep_seconds") val prepSeconds: Int?,
    @ColumnInfo(name = "planned_minutes") val plannedMinutes: Int?,
    @ColumnInfo(name = "set_id") val setId: String?,
    @ColumnInfo(name = "warm_up") val warmUp: Boolean?,
    @ColumnInfo(name = "weight_grams") val weightGrams: Int?,
    @ColumnInfo(name = "reps") val reps: Int?,
    @ColumnInfo(name = "seconds") val seconds: Int?,
    @ColumnInfo(name = "meters") val meters: Int?,
)

data class HistoryWorkoutRow(
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "program_id") val programId: String?,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color") val color: Int,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "finished_at") val finishedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "notify_during") val notifyDuring: Boolean? = null,
)

data class ExerciseMaximaRow(
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "max_weight_grams") val maxWeightGrams: Int?,
    @ColumnInfo(name = "max_reps") val maxReps: Int?,
    @ColumnInfo(name = "max_seconds") val maxSeconds: Int?,
)

data class BestSetRow(
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "weight_grams") val weightGrams: Int?,
    @ColumnInfo(name = "reps") val reps: Int?,
    @ColumnInfo(name = "seconds") val seconds: Int?,
    @ColumnInfo(name = "meters") val meters: Int?,
)

data class LastResultRow(
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "set_id") val setId: String,
    @ColumnInfo(name = "warm_up") val warmUp: Boolean,
    @ColumnInfo(name = "weight_grams") val weightGrams: Int?,
    @ColumnInfo(name = "reps") val reps: Int?,
    @ColumnInfo(name = "seconds") val seconds: Int?,
    @ColumnInfo(name = "meters") val meters: Int?,
)

@Dao
interface WorkoutDao {
    @Insert
    suspend fun insert(workout: WorkoutEntity)

    @Update
    suspend fun update(workout: WorkoutEntity)

    @Delete
    suspend fun delete(workout: WorkoutEntity)

    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun byId(id: String): WorkoutEntity?

    @Query("SELECT * FROM workout WHERE finished_at IS NULL LIMIT 1")
    fun active(): Flow<WorkoutEntity?>

    @Query(
        "SELECT w.id AS workout_id, w.program_id AS program_id, w.name AS name, w.color AS color, " +
            "w.started_at AS started_at, w.offset_seconds AS offset_seconds, " +
            "w.rest_ends_at AS rest_ends_at, w.note AS note, " +
            "w.notify_during AS notify_during, " +
            "wi.id AS item_id, wi.exercise_id AS exercise_id, wi.position AS item_position, " +
            "wi.rest_seconds AS rest_seconds, wi.weight_step_grams AS weight_step_grams, " +
            "wi.prep_seconds AS prep_seconds, wi.planned_minutes AS planned_minutes, " +
            "wi.activity_seconds AS activity_seconds, " +
            "wi.activity_running_since AS activity_running_since, " +
            "wi.set_timer_started_at AS set_timer_started_at, " +
            "wi.set_timer_goal_seconds AS set_timer_goal_seconds, " +
            "wi.set_timer_meters AS set_timer_meters, wi.set_timer_warm_up AS set_timer_warm_up, " +
            "wi.done AS done, " +
            "ws.id AS set_id, ws.position AS set_position, ws.warm_up AS warm_up, " +
            "ws.weight_grams AS weight_grams, ws.reps AS reps, ws.seconds AS seconds, " +
            "ws.meters AS meters, ws.logged_at AS logged_at " +
            "FROM workout w " +
            "LEFT JOIN workout_item wi ON wi.workout_id = w.id " +
            "LEFT JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE w.finished_at IS NULL " +
            "ORDER BY wi.position, ws.position",
    )
    fun runningRows(): Flow<List<RunningWorkoutRow>>

    @Query("SELECT COUNT(*) FROM workout WHERE finished_at IS NULL")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM workout WHERE finished_at IS NOT NULL ORDER BY started_at DESC, finished_at DESC")
    fun finished(): Flow<List<WorkoutEntity>>

    @Query(
        "SELECT id AS workout_id, program_id AS program_id, name AS name, color AS color, " +
            "started_at AS started_at, finished_at AS finished_at, " +
            "offset_seconds AS offset_seconds, notify_during AS notify_during " +
            "FROM workout WHERE finished_at IS NOT NULL " +
            "ORDER BY started_at DESC, finished_at DESC",
    )
    fun history(): Flow<List<HistoryWorkoutRow>>

    @Query(
        "SELECT w.id AS workout_id, w.program_id AS program_id, w.name AS name, w.color AS color, " +
            "w.started_at AS started_at, w.finished_at AS finished_at, " +
            "w.offset_seconds AS offset_seconds, w.note AS note, " +
            "w.notify_during AS notify_during, " +
            "wi.id AS item_id, wi.exercise_id AS exercise_id, " +
            "wi.rest_seconds AS rest_seconds, wi.weight_step_grams AS weight_step_grams, " +
            "wi.prep_seconds AS prep_seconds, wi.planned_minutes AS planned_minutes, " +
            "ws.id AS set_id, ws.warm_up AS warm_up, ws.weight_grams AS weight_grams, " +
            "ws.reps AS reps, ws.seconds AS seconds, ws.meters AS meters " +
            "FROM workout w " +
            "LEFT JOIN workout_item wi ON wi.workout_id = w.id " +
            "LEFT JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE w.id = :workoutId AND w.finished_at IS NOT NULL " +
            "ORDER BY wi.position, ws.position",
    )
    fun finishedRows(workoutId: String): Flow<List<FinishedWorkoutRow>>

    @Query("SELECT DISTINCT exercise_id FROM workout_item WHERE workout_id = :workoutId")
    fun workoutExerciseIds(workoutId: String): Flow<List<String>>

    @Query(
        "SELECT w.id AS workout_id, w.started_at AS started_at, " +
            "w.offset_seconds AS offset_seconds, ws.weight_grams AS weight_grams, " +
            "ws.reps AS reps, ws.seconds AS seconds, ws.meters AS meters " +
            "FROM workout w " +
            "INNER JOIN workout_item wi ON wi.workout_id = w.id " +
            "INNER JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE wi.exercise_id = :exerciseId AND w.finished_at IS NOT NULL " +
            "AND ws.warm_up = 0 " +
            "ORDER BY w.started_at ASC, w.finished_at ASC, w.id ASC, ws.position ASC",
    )
    fun bestSetRows(exerciseId: String): Flow<List<BestSetRow>>

    @Query(
        "SELECT wi.exercise_id AS exercise_id, " +
            "MAX(CASE WHEN ws.warm_up = 0 THEN ws.weight_grams END) AS max_weight_grams, " +
            "MAX(CASE WHEN ws.warm_up = 0 THEN ws.reps END) AS max_reps, " +
            "MAX(CASE WHEN ws.warm_up = 0 THEN ws.seconds END) AS max_seconds " +
            "FROM workout_set ws " +
            "INNER JOIN workout_item wi ON wi.id = ws.workout_item_id " +
            "INNER JOIN workout w ON w.id = wi.workout_id " +
            "WHERE w.finished_at IS NOT NULL " +
            "AND w.started_at < (SELECT started_at FROM workout WHERE id = :beforeWorkoutId) " +
            "GROUP BY wi.exercise_id",
    )
    fun maxBefore(beforeWorkoutId: String): Flow<List<ExerciseMaximaRow>>

    @Query(
        "SELECT * FROM workout WHERE program_id = :programId AND finished_at IS NOT NULL " +
            "ORDER BY finished_at DESC, started_at DESC LIMIT 1",
    )
    suspend fun lastFinished(programId: String): WorkoutEntity?

    @Query(
        "SELECT program_id, MAX(started_at) AS started_at, offset_seconds FROM workout " +
            "WHERE finished_at IS NOT NULL AND program_id IS NOT NULL " +
            "GROUP BY program_id",
    )
    fun lastFinishedByProgram(): Flow<List<LastWorkoutRow>>

    @Insert
    suspend fun insertItems(items: List<WorkoutItemEntity>)

    @Insert
    suspend fun insertItem(item: WorkoutItemEntity)

    @Update
    suspend fun updateItem(item: WorkoutItemEntity)

    @Delete
    suspend fun deleteItem(item: WorkoutItemEntity)

    @Query("SELECT * FROM workout_item WHERE id = :id")
    suspend fun item(id: String): WorkoutItemEntity?

    @Query("SELECT section FROM exercise WHERE id = :id")
    suspend fun exerciseSection(id: String): String?

    @Query("SELECT * FROM workout_item WHERE workout_id = :workoutId ORDER BY position")
    fun items(workoutId: String): Flow<List<WorkoutItemEntity>>

    @Query("SELECT * FROM workout_item WHERE workout_id = :workoutId ORDER BY position")
    suspend fun itemsNow(workoutId: String): List<WorkoutItemEntity>

    @Query("UPDATE workout_item SET position = :position WHERE id = :id")
    suspend fun setItemPosition(id: String, position: Int)

    @Query("SELECT id FROM workout_item WHERE workout_id = :workoutId ORDER BY position")
    suspend fun itemIds(workoutId: String): List<String>

    @Transaction
    suspend fun reorderItems(workoutId: String, ids: List<String>) {
        val stored = itemIds(workoutId)
        if (ids.size != ids.toSet().size || ids.toSet() != stored.toSet()) {
            throw IllegalArgumentException("Order must list exactly the stored items of workout $workoutId")
        }
        ids.forEachIndexed { index, id -> setItemPosition(id, index) }
    }

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity)

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Delete
    suspend fun deleteSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_set WHERE id = :id")
    suspend fun set(id: String): WorkoutSetEntity?

    @Query("SELECT * FROM workout_set WHERE workout_item_id = :workoutItemId ORDER BY position")
    fun sets(workoutItemId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_set WHERE workout_item_id = :workoutItemId ORDER BY position")
    suspend fun setsNow(workoutItemId: String): List<WorkoutSetEntity>

    @Query("SELECT MAX(position) FROM workout_set WHERE workout_item_id = :workoutItemId")
    suspend fun maxSetPosition(workoutItemId: String): Int?

    @Query("SELECT COUNT(*) FROM workout_set WHERE workout_item_id = :workoutItemId")
    suspend fun setCount(workoutItemId: String): Int

    @Query("SELECT COUNT(*) FROM workout_set WHERE workout_item_id = :workoutItemId AND warm_up = 0")
    suspend fun workingSetCount(workoutItemId: String): Int

    @Query(
        "SELECT COUNT(*) FROM workout_set ws " +
            "INNER JOIN workout_item wi ON wi.id = ws.workout_item_id " +
            "WHERE wi.workout_id = :workoutId",
    )
    suspend fun workoutSetCount(workoutId: String): Int

    @Query(
        "SELECT MAX(ws.logged_at) FROM workout_set ws " +
            "INNER JOIN workout_item wi ON wi.id = ws.workout_item_id " +
            "WHERE wi.workout_id = :workoutId AND ws.id != :excludeSetId",
    )
    suspend fun maxLoggedAtExcludingSet(workoutId: String, excludeSetId: String): Long?

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun programRow(id: String): ProgramEntity?

    @Query("SELECT * FROM program_item WHERE program_id = :programId ORDER BY position")
    suspend fun programItemsNow(programId: String): List<ProgramItemEntity>

    @Query("SELECT * FROM workout WHERE id = :id AND finished_at IS NULL")
    suspend fun runningWorkout(id: String): WorkoutEntity?

    @Query("SELECT * FROM workout WHERE id = :id AND finished_at IS NOT NULL")
    suspend fun finishedWorkout(id: String): WorkoutEntity?

    @Query("UPDATE workout SET rest_ends_at = :restEndsAt WHERE id = :id")
    suspend fun setRestEndsAt(id: String, restEndsAt: Long?)

    @Query("UPDATE workout SET started_at = :startedAt, offset_seconds = :offsetSeconds WHERE id = :id")
    suspend fun updateWorkoutStart(id: String, startedAt: Long, offsetSeconds: Int)

    @Transaction
    suspend fun setWorkoutStart(id: String, startedAt: Long, offsetSeconds: Int, nowMillis: Long) {
        runningWorkout(id)
            ?: throw IllegalArgumentException("Running workout $id does not exist")
        if (startedAt > nowMillis) {
            throw IllegalArgumentException("The start cannot be in the future")
        }
        updateWorkoutStart(id, startedAt, offsetSeconds)
    }

    @Query("UPDATE workout SET note = :note WHERE id = :id")
    suspend fun setNoteColumn(id: String, note: String)

    /** Remembers when a workout was changed; a running one is never shared, so it gets no time. */
    @Query("UPDATE workout SET updated_at = :nowMillis WHERE id = :id AND finished_at IS NOT NULL")
    suspend fun touchFinished(id: String, nowMillis: Long)

    @Query("UPDATE program SET updated_at = :nowMillis WHERE id = :id")
    suspend fun touchProgram(id: String, nowMillis: Long)

    @Query("UPDATE workout SET finished_at = :finishedAt, rest_ends_at = NULL WHERE id = :id")
    suspend fun markFinished(id: String, finishedAt: Long)

    @Query("UPDATE workout SET finished_at = :finishedAt WHERE id = :id")
    suspend fun setFinishedAt(id: String, finishedAt: Long)

    @Query("UPDATE workout_item SET done = :done WHERE id = :id")
    suspend fun setItemDone(id: String, done: Boolean)

    @Query(
        "UPDATE workout_item SET set_timer_goal_seconds = :goalSeconds, " +
            "set_timer_meters = :meters, set_timer_warm_up = :warmUp, " +
            "set_timer_started_at = :runningSince WHERE id = :id",
    )
    suspend fun setItemTimerColumns(
        id: String,
        goalSeconds: Int,
        meters: Int?,
        warmUp: Boolean,
        runningSince: Long,
    )

    @Query("UPDATE workout_item SET set_timer_started_at = :runningSince WHERE id = :id")
    suspend fun setItemTimerRunningSince(id: String, runningSince: Long)

    @Query(
        "UPDATE workout_item SET activity_seconds = :seconds, " +
            "activity_running_since = :runningSince WHERE id = :id",
    )
    suspend fun setItemActivityTimer(id: String, seconds: Int, runningSince: Long?)

    @Query(
        "UPDATE workout_item SET set_timer_goal_seconds = NULL, set_timer_meters = NULL, " +
            "set_timer_warm_up = 0, set_timer_started_at = NULL WHERE id = :id",
    )
    suspend fun clearItemTimerColumns(id: String)

    @Query("UPDATE workout_item SET prep_seconds = :seconds WHERE id = :id")
    suspend fun setItemPrepSeconds(id: String, seconds: Int)

    @Query(
        "UPDATE program_item SET prep_seconds = :seconds " +
            "WHERE program_id = :programId AND exercise_id = :exerciseId",
    )
    suspend fun setProgramItemsPrepSeconds(programId: String, exerciseId: String, seconds: Int)

    @Transaction
    suspend fun start(workout: WorkoutEntity, items: List<WorkoutItemEntity> = emptyList()) {
        if (activeCount() > 0) {
            throw IllegalStateException("Another workout is active")
        }
        insert(workout)
        if (items.isNotEmpty()) {
            insertItems(items)
        }
    }

    @Transaction
    suspend fun startWorkout(
        programId: String,
        newId: () -> String,
        nowMillis: Long,
        offsetSeconds: Int,
    ): String {
        val program = programRow(programId)
            ?: throw IllegalArgumentException("Program $programId does not exist")
        val programItems = programItemsNow(programId)
        if (programItems.isEmpty()) {
            throw IllegalArgumentException("Program $programId has no items")
        }
        if (activeCount() > 0) {
            throw IllegalStateException("Another workout is active")
        }
        val workoutId = newId()
        insert(
            WorkoutEntity(
                id = workoutId,
                programId = programId,
                name = program.name,
                color = program.color,
                startedAt = nowMillis,
                offsetSeconds = offsetSeconds,
                note = "",
                notifyDuring = program.notifyDuring,
            ),
        )
        insertItems(
            programItems.mapIndexed { index, item ->
                WorkoutItemEntity(
                    id = newId(),
                    workoutId = workoutId,
                    exerciseId = item.exerciseId,
                    position = index,
                    restSeconds = item.restSeconds,
                    weightStepGrams = item.weightStepGrams,
                    prepSeconds = item.prepSeconds,
                    plannedMinutes = item.plannedMinutes,
                )
            },
        )
        return workoutId
    }

    @Transaction
    suspend fun logWorkoutSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        newId: () -> String,
        nowMillis: Long,
    ): String {
        require(values.isValid(kind)) { "Values $values are not valid for $kind" }
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        return insertLoggedSet(item, workout, kind, values, warmUp, newId, nowMillis)
    }

    @Transaction
    suspend fun startItemTimer(
        itemId: String,
        goalSeconds: Int,
        meters: Int?,
        warmUp: Boolean,
        nowMillis: Long,
    ) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.toSetTimer() != null) return
        val timer = SetTimer.start(
            now = Instant.fromEpochMilliseconds(nowMillis),
            prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
            goalSeconds = goalSeconds,
            meters = meters,
            warmUp = warmUp,
        )
        setItemTimerColumns(
            id = itemId,
            goalSeconds = timer.goalSeconds,
            meters = timer.meters,
            warmUp = timer.warmUp,
            runningSince = timer.countsFrom.toEpochMilliseconds(),
        )
        setRestEndsAt(workout.id, null)
    }

    @Transaction
    suspend fun skipItemTimerPrep(itemId: String, nowMillis: Long) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        val timer = item.toSetTimer() ?: return
        val skipped = timer.skipPrep(Instant.fromEpochMilliseconds(nowMillis))
        if (skipped != timer) {
            setItemTimerRunningSince(itemId, skipped.countsFrom.toEpochMilliseconds())
        }
    }

    @Transaction
    suspend fun cancelItemTimer(itemId: String) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.toSetTimer() == null) return
        clearItemTimerColumns(itemId)
    }

    @Transaction
    suspend fun stopItemTimer(
        itemId: String,
        newId: () -> String,
        nowMillis: Long,
    ): WorkoutSet? {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        val timer = item.toSetTimer() ?: return null
        val values = timer.values(Instant.fromEpochMilliseconds(nowMillis)) ?: return null
        val setId = insertLoggedSet(item, workout, timer.kind, values, timer.warmUp, newId, nowMillis)
        clearItemTimerColumns(itemId)
        val stored = set(setId)
            ?: throw IllegalStateException("Logged set $setId was not stored")
        return stored.toWorkoutSet()
    }

    @Transaction
    suspend fun startActivity(itemId: String, nowMillis: Long) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.setTimerGoalSeconds != null) {
            throw IllegalArgumentException("Workout item $itemId has a set timer")
        }
        val timer = item.toActivityTimer()
        if (timer.isRunning) return
        val started = timer.start(Instant.fromEpochMilliseconds(nowMillis))
        setItemActivityTimer(
            id = itemId,
            seconds = started.accumulatedSeconds,
            runningSince = started.runningSince?.toEpochMilliseconds(),
        )
        setItemDone(itemId, false)
        setRestEndsAt(workout.id, null)
    }

    @Transaction
    suspend fun pauseActivity(itemId: String, nowMillis: Long) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.setTimerGoalSeconds != null) {
            throw IllegalArgumentException("Workout item $itemId has a set timer")
        }
        val paused = item.toActivityTimer().pause(Instant.fromEpochMilliseconds(nowMillis))
        setItemActivityTimer(
            id = itemId,
            seconds = paused.accumulatedSeconds.coerceAtMost(SetValues.MAX_SECONDS),
            runningSince = null,
        )
    }

    @Transaction
    suspend fun addActivityMinutes(itemId: String, minutes: Int, nowMillis: Long) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.setTimerGoalSeconds != null) {
            throw IllegalArgumentException("Workout item $itemId has a set timer")
        }
        val added = item.toActivityTimer().addMinutes(minutes, Instant.fromEpochMilliseconds(nowMillis))
        val clamped = added.copy(
            accumulatedSeconds = added.accumulatedSeconds.coerceAtMost(SetValues.MAX_SECONDS),
        )
        setItemActivityTimer(
            id = itemId,
            seconds = clamped.accumulatedSeconds,
            runningSince = clamped.runningSince?.toEpochMilliseconds(),
        )
        if (clamped.accumulatedSeconds == 0) {
            setsNow(itemId).forEach { deleteSet(it) }
        }
        setItemDone(itemId, false)
    }

    @Transaction
    suspend fun logActivity(itemId: String, newId: () -> String, nowMillis: Long): WorkoutSet? {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (item.setTimerGoalSeconds != null) {
            throw IllegalArgumentException("Workout item $itemId has a set timer")
        }
        val now = Instant.fromEpochMilliseconds(nowMillis)
        val paused = item.toActivityTimer().pause(now)
        val seconds = paused.accumulatedSeconds.coerceIn(0, SetValues.MAX_SECONDS)
        if (seconds < 1) return null
        setItemActivityTimer(id = itemId, seconds = seconds, runningSince = null)
        val stored = storeActivitySet(itemId, seconds, newId, nowMillis)
        setItemDone(itemId, true)
        return stored.toWorkoutSet()
    }

    @Transaction
    suspend fun setItemPrep(itemId: String, seconds: Int, nowMillis: Long) {
        require(seconds in 0..SetTimer.MAX_PREP_SECONDS) {
            "Prep seconds must be in 0..${SetTimer.MAX_PREP_SECONDS}, was $seconds"
        }
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        setItemPrepSeconds(itemId, seconds)
        val programId = workout.programId
        if (programId != null) {
            setProgramItemsPrepSeconds(programId, item.exerciseId, seconds)
            touchProgram(programId, nowMillis)
        }
    }

    @Transaction
    suspend fun correctWorkoutSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) {
        require(values.isValid(kind)) { "Values $values are not valid for $kind" }
        val existing = set(setId)
            ?: throw IllegalArgumentException("Workout set $setId does not exist")
        val item = item(existing.workoutItemId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        updateSet(existing.withValues(kind, values, warmUp))
        if (workingSetCount(item.id) == 0) {
            setItemDone(item.id, false)
        }
    }

    @Transaction
    suspend fun correctWorkoutSetAndDone(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        itemId: String,
    ) {
        require(values.isValid(kind)) { "Values $values are not valid for $kind" }
        val existing = set(setId)
            ?: throw IllegalArgumentException("Workout set $setId does not exist")
        val setItem = item(existing.workoutItemId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        val workout = runningWorkout(setItem.workoutId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        if (item.workoutId != workout.id) {
            throw IllegalArgumentException("Workout item $itemId does not belong to the same workout")
        }
        updateSet(existing.withValues(kind, values, warmUp))
        if (workingSetCount(itemId) == 0) {
            throw IllegalArgumentException("Workout item $itemId has no working sets")
        }
        setItemDone(itemId, true)
    }

    @Transaction
    suspend fun deleteWorkoutSet(setId: String) {
        val existing = set(setId)
            ?: throw IllegalArgumentException("Workout set $setId does not exist")
        val item = item(existing.workoutItemId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a running workout")
        deleteSet(existing)
        if (workingSetCount(existing.workoutItemId) == 0) {
            setItemDone(existing.workoutItemId, false)
        }
        // The rest belongs to the last logged set: deleting an earlier one leaves it running.
        val latestOther = maxLoggedAtExcludingSet(workout.id, setId)
        if (latestOther == null || existing.loggedAt >= latestOther) {
            setRestEndsAt(workout.id, null)
        }
    }

    @Transaction
    suspend fun markItemDone(itemId: String, done: Boolean) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (done && workingSetCount(itemId) == 0) {
            throw IllegalArgumentException("Workout item $itemId has no working sets")
        }
        setItemDone(itemId, done)
    }

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun settingValue(key: String): String?

    @Transaction
    suspend fun extendWorkoutRest(workoutId: String, nowMillis: Long) {
        val workout = runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        val endsAt = workout.restEndsAt ?: return
        val timer = RestTimer(Instant.fromEpochMilliseconds(endsAt))
        val now = Instant.fromEpochMilliseconds(nowMillis)
        if (!timer.isRunning(now)) return
        // Read inside this transaction, so the app and the notification add the same time.
        val seconds = AppSettings.extendSecondsOr(settingValue(SettingKeys.EXTEND_SECONDS))
        setRestEndsAt(workoutId, timer.extend(seconds).endsAt?.toEpochMilliseconds())
    }

    @Transaction
    suspend fun skipWorkoutRest(workoutId: String) {
        runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        setRestEndsAt(workoutId, null)
    }

    @Transaction
    suspend fun changeWorkoutItems(
        workoutId: String,
        newId: () -> String,
        change: (List<WorkoutItem>) -> List<WorkoutItem>,
    ) {
        runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        val stored = itemsNow(workoutId)
        val storedById = stored.associateBy { it.id }
        val current = stored.map { entity ->
            WorkoutItem(
                id = entity.id,
                exerciseId = entity.exerciseId,
                restSeconds = entity.restSeconds,
                weightStepGrams = entity.weightStepGrams,
                prepSeconds = entity.prepSeconds,
                plannedMinutes = entity.plannedMinutes,
                done = entity.done,
                sets = setsNow(entity.id).map { it.toWorkoutSet() },
                last = null,
                timer = entity.toSetTimer(),
                activity = entity.toActivityTimer(),
            )
        }
        val updated = change(current)
        val seen = mutableSetOf<String>()
        for (item in updated) {
            if (!seen.add(item.id)) {
                throw IllegalArgumentException("Repeated item id ${item.id}")
            }
        }
        val keptIds = updated.map { it.id }.toSet()
        stored.filter { it.id !in keptIds }.forEach { deleteItem(it) }
        updated.forEachIndexed { index, item ->
            val existing = storedById[item.id]
            if (existing != null) {
                val keepsTimer = item.exerciseId == existing.exerciseId
                updateItem(
                    existing.copy(
                        exerciseId = item.exerciseId,
                        position = index,
                        restSeconds = item.restSeconds,
                        weightStepGrams = item.weightStepGrams,
                        prepSeconds = item.prepSeconds,
                        plannedMinutes = item.plannedMinutes,
                        activitySeconds = if (keepsTimer) existing.activitySeconds else 0,
                        activityRunningSince = if (keepsTimer) existing.activityRunningSince else null,
                        setTimerStartedAt = if (keepsTimer) existing.setTimerStartedAt else null,
                        setTimerGoalSeconds = if (keepsTimer) existing.setTimerGoalSeconds else null,
                        setTimerMeters = if (keepsTimer) existing.setTimerMeters else null,
                        setTimerWarmUp = if (keepsTimer) existing.setTimerWarmUp else false,
                    ),
                )
            } else {
                insertItem(
                    WorkoutItemEntity(
                        id = newId(),
                        workoutId = workoutId,
                        exerciseId = item.exerciseId,
                        position = index,
                        restSeconds = item.restSeconds,
                        weightStepGrams = item.weightStepGrams,
                        prepSeconds = item.prepSeconds,
                        plannedMinutes = item.plannedMinutes,
                    ),
                )
            }
        }
    }

    @Transaction
    suspend fun setWorkoutNote(workoutId: String, note: String, nowMillis: Long) {
        byId(workoutId)
            ?: throw IllegalArgumentException("Workout $workoutId does not exist")
        setNoteColumn(workoutId, note.trim())
        touchFinished(workoutId, nowMillis)
    }

    @Transaction
    suspend fun addWorkoutItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
        newId: () -> String,
    ): String {
        runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        return insertWorkoutItemIfMissing(
            workoutId = workoutId,
            exerciseId = exerciseId,
            restSeconds = restSeconds,
            weightStepGrams = weightStepGrams,
            prepSeconds = prepSeconds,
            plannedMinutes = plannedMinutes,
            newId = newId,
        )
    }

    @Transaction
    suspend fun removeWorkoutItem(itemId: String) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        if (setCount(itemId) > 0) {
            throw IllegalStateException("Workout item $itemId has sets")
        }
        deleteItemAndRenumber(item)
    }

    @Transaction
    suspend fun moveWorkoutItem(itemId: String, toIndex: Int) {
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = runningWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a running workout")
        val ids = itemIds(workout.id)
        if (itemId !in ids) {
            throw IllegalArgumentException("Workout item $itemId does not belong to workout ${workout.id}")
        }
        val reordered = ids.filterNot { it == itemId }.toMutableList()
        reordered.add(toIndex.coerceIn(0, reordered.size), itemId)
        reordered.forEachIndexed { index, id -> setItemPosition(id, index) }
    }

    @Transaction
    suspend fun finishWorkout(workoutId: String, newId: () -> String, nowMillis: Long) {
        val workout = runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        val now = Instant.fromEpochMilliseconds(nowMillis)
        for (item in itemsNow(workoutId)) {
            val timer = item.toSetTimer()
            if (timer != null) {
                val values = timer.values(now)
                if (values != null) {
                    insertLoggedSet(item, workout, timer.kind, values, timer.warmUp, newId, nowMillis)
                }
                clearItemTimerColumns(item.id)
                continue
            }
            val activityTimer = item.toActivityTimer()
            val elapsed = activityTimer.elapsed(now).inWholeSeconds
                .coerceIn(0L, SetValues.MAX_SECONDS.toLong())
                .toInt()
            if (elapsed >= 1) {
                val existing = setsNow(item.id).firstOrNull()
                if (existing == null || existing.seconds != elapsed || !item.done) {
                    storeActivitySet(item.id, elapsed, newId, nowMillis)
                    setItemDone(item.id, true)
                }
            } else {
                if (isActivity(item.exerciseId)) {
                    setsNow(item.id).forEach { deleteSet(it) }
                    setItemDone(item.id, false)
                }
            }
            if (elapsed != activityTimer.accumulatedSeconds || activityTimer.isRunning) {
                setItemActivityTimer(id = item.id, seconds = elapsed, runningSince = null)
            }
        }
        if (workoutSetCount(workoutId) == 0) {
            throw IllegalArgumentException("Workout $workoutId has no sets")
        }
        markFinished(workoutId, maxOf(nowMillis, workout.startedAt))
        touchFinished(workoutId, nowMillis)
    }

    @Transaction
    suspend fun cancelWorkout(workoutId: String) {
        val workout = runningWorkout(workoutId)
            ?: throw IllegalArgumentException("Running workout $workoutId does not exist")
        delete(workout)
    }

    @Transaction
    suspend fun deleteFinishedWorkout(workoutId: String) {
        val workout = finishedWorkout(workoutId)
            ?: throw IllegalArgumentException("Finished workout $workoutId does not exist")
        delete(workout)
    }

    @Transaction
    suspend fun setFinishedWorkoutMinutes(workoutId: String, minutes: Int, nowMillis: Long) {
        require(minutes in 1..1000) { "Minutes must be in 1..1000, was $minutes" }
        val workout = finishedWorkout(workoutId)
            ?: throw IllegalArgumentException("Finished workout $workoutId does not exist")
        val finishedAt = workout.finishedAt ?: return
        val end = workout.startedAt + minutes * 60_000L
        if (minutesBetween(workout.startedAt, finishedAt) == minutes) return
        setFinishedAt(workout.id, end)
        touchFinished(workout.id, nowMillis)
    }

    @Transaction
    suspend fun addFinishedWorkoutSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        newId: () -> String,
        nowMillis: Long,
    ): String {
        require(values.isValid(kind)) { "Values $values are not valid for $kind" }
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = finishedWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a finished workout")
        val finishedAt = workout.finishedAt
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a finished workout")
        touchFinished(workout.id, nowMillis)
        return insertLoggedSetRow(item, kind, values, warmUp, newId, finishedAt)
    }

    @Transaction
    suspend fun correctFinishedWorkoutSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        nowMillis: Long,
    ) {
        require(values.isValid(kind)) { "Values $values are not valid for $kind" }
        val existing = set(setId)
            ?: throw IllegalArgumentException("Workout set $setId does not exist")
        val item = item(existing.workoutItemId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a finished workout")
        finishedWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a finished workout")
        updateSet(existing.withValues(kind, values, warmUp))
        touchFinished(item.workoutId, nowMillis)
    }

    @Transaction
    suspend fun setFinishedActivity(itemId: String, seconds: Int, newId: () -> String, nowMillis: Long) {
        require(seconds in 1..SetValues.MAX_SECONDS) {
            "Activity seconds must be in 1..${SetValues.MAX_SECONDS}, was $seconds"
        }
        val item = item(itemId)
            ?: throw IllegalArgumentException("Workout item $itemId does not exist")
        val workout = finishedWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a finished workout")
        val finishedAt = workout.finishedAt
            ?: throw IllegalArgumentException("Workout item $itemId does not belong to a finished workout")
        storeActivitySet(itemId, seconds, newId, finishedAt)
        touchFinished(workout.id, nowMillis)
    }

    @Transaction
    suspend fun deleteFinishedWorkoutSet(setId: String, nowMillis: Long): Boolean {
        val existing = set(setId)
            ?: throw IllegalArgumentException("Workout set $setId does not exist")
        val item = item(existing.workoutItemId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a finished workout")
        val workout = finishedWorkout(item.workoutId)
            ?: throw IllegalArgumentException("Workout set $setId does not belong to a finished workout")
        if (workoutSetCount(workout.id) <= 1) return false
        deleteSet(existing)
        if (setCount(item.id) == 0) {
            deleteItemAndRenumber(item)
        }
        touchFinished(workout.id, nowMillis)
        return true
    }

    @Transaction
    suspend fun addFinishedWorkoutItem(
        workoutId: String,
        exerciseId: String,
        newId: () -> String,
        nowMillis: Long,
    ): String {
        finishedWorkout(workoutId)
            ?: throw IllegalArgumentException("Finished workout $workoutId does not exist")
        touchFinished(workoutId, nowMillis)
        return insertWorkoutItemIfMissing(
            workoutId = workoutId,
            exerciseId = exerciseId,
            restSeconds = null,
            weightStepGrams = null,
            prepSeconds = null,
            plannedMinutes = null,
            newId = newId,
        )
    }

    @Query(
        "SELECT workout_set.* FROM workout_set " +
            "INNER JOIN workout_item ON workout_item.id = workout_set.workout_item_id " +
            "WHERE workout_item.exercise_id = :exerciseId " +
            "AND workout_item.workout_id = (" +
            "SELECT w.id FROM workout w " +
            "INNER JOIN workout_item wi ON wi.workout_id = w.id " +
            "INNER JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE wi.exercise_id = :exerciseId " +
            "AND ws.warm_up = 0 " +
            "AND w.finished_at IS NOT NULL " +
            "AND w.started_at < (SELECT started_at FROM workout WHERE id = :beforeWorkoutId) " +
            "ORDER BY w.started_at DESC LIMIT 1" +
            ") " +
            "ORDER BY workout_item.position, workout_set.position",
    )
    suspend fun previousSets(exerciseId: String, beforeWorkoutId: String): List<WorkoutSetEntity>

    @Query(
        "SELECT w.* FROM workout w " +
            "WHERE w.finished_at IS NOT NULL " +
            "AND w.started_at < (SELECT started_at FROM workout WHERE id = :beforeWorkoutId) " +
            "AND EXISTS (" +
            "SELECT 1 FROM workout_item wi " +
            "INNER JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE wi.workout_id = w.id " +
            "AND wi.exercise_id = :exerciseId " +
            "AND ws.warm_up = 0" +
            ") " +
            "ORDER BY w.started_at DESC LIMIT 1",
    )
    suspend fun previousWorkout(exerciseId: String, beforeWorkoutId: String): WorkoutEntity?

    /**
     * The sets of the last result of every exercise of the running workout:
     * the latest finished workout before it that has a working set of the
     * exercise, with all sets of the exercise in that workout. One query for
     * the whole workout; the last workout is found once per exercise.
     */
    @Query(
        "WITH last AS (" +
            "SELECT DISTINCT ri.exercise_id AS exercise_id, (" +
            "SELECT w2.id FROM workout w2 " +
            "INNER JOIN workout_item wi2 ON wi2.workout_id = w2.id " +
            "INNER JOIN workout_set ws2 ON ws2.workout_item_id = wi2.id " +
            "WHERE w2.finished_at IS NOT NULL " +
            "AND w2.started_at < r.started_at " +
            "AND wi2.exercise_id = ri.exercise_id " +
            "AND ws2.warm_up = 0 " +
            "ORDER BY w2.started_at DESC LIMIT 1" +
            ") AS workout_id " +
            "FROM workout r " +
            "INNER JOIN workout_item ri ON ri.workout_id = r.id " +
            "WHERE r.finished_at IS NULL" +
            ") " +
            "SELECT wi.exercise_id AS exercise_id, w.started_at AS started_at, " +
            "w.offset_seconds AS offset_seconds, ws.id AS set_id, ws.warm_up AS warm_up, " +
            "ws.weight_grams AS weight_grams, ws.reps AS reps, ws.seconds AS seconds, " +
            "ws.meters AS meters " +
            "FROM last " +
            "INNER JOIN workout w ON w.id = last.workout_id " +
            "INNER JOIN workout_item wi ON wi.workout_id = w.id AND wi.exercise_id = last.exercise_id " +
            "INNER JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "ORDER BY wi.position, ws.position",
    )
    suspend fun lastResultRows(): List<LastResultRow>
}

private fun SetValues.weightGramsOf(kind: SetKind): Int? =
    if (kind == SetKind.WEIGHT_REPS) weightGrams else null

private fun SetValues.repsOf(kind: SetKind): Int? = when (kind) {
    SetKind.WEIGHT_REPS,
    SetKind.REPS,
    -> reps
    else -> null
}

private fun SetValues.secondsOf(kind: SetKind): Int? = when (kind) {
    SetKind.TIME,
    SetKind.DISTANCE_TIME,
    -> seconds
    else -> null
}

private fun SetValues.metersOf(kind: SetKind): Int? =
    if (kind == SetKind.DISTANCE_TIME) meters else null

private fun WorkoutSetEntity.withValues(
    kind: SetKind,
    values: SetValues,
    warmUp: Boolean,
): WorkoutSetEntity = copy(
    warmUp = warmUp,
    weightGrams = values.weightGramsOf(kind),
    reps = values.repsOf(kind),
    seconds = values.secondsOf(kind),
    meters = values.metersOf(kind),
)

private suspend fun WorkoutDao.insertWorkoutItemIfMissing(
    workoutId: String,
    exerciseId: String,
    restSeconds: Int?,
    weightStepGrams: Int?,
    prepSeconds: Int?,
    plannedMinutes: Int?,
    newId: () -> String,
): String {
    val stored = itemsNow(workoutId)
    stored.firstOrNull { it.exerciseId == exerciseId }?.let { return it.id }
    val itemId = newId()
    insertItem(
        WorkoutItemEntity(
            id = itemId,
            workoutId = workoutId,
            exerciseId = exerciseId,
            position = (stored.maxOfOrNull { it.position } ?: -1) + 1,
            restSeconds = restSeconds,
            weightStepGrams = weightStepGrams,
            prepSeconds = prepSeconds,
            plannedMinutes = plannedMinutes,
        ),
    )
    return itemId
}

private suspend fun WorkoutDao.deleteItemAndRenumber(item: WorkoutItemEntity) {
    deleteItem(item)
    itemIds(item.workoutId).forEachIndexed { index, id -> setItemPosition(id, index) }
}

internal fun WorkoutItemEntity.toSetTimer(): SetTimer? {
    val goal = setTimerGoalSeconds ?: return null
    val since = setTimerStartedAt ?: return null
    return SetTimer(
        goalSeconds = goal,
        meters = setTimerMeters,
        warmUp = setTimerWarmUp,
        countsFrom = Instant.fromEpochMilliseconds(since),
    )
}

private suspend fun WorkoutDao.isActivity(exerciseId: String): Boolean {
    if (Catalog.byId(exerciseId)?.section == CatalogSection.ACTIVITY) return true
    return exerciseSection(exerciseId) == CatalogSection.ACTIVITY.name
}

private suspend fun WorkoutDao.storeActivitySet(
    itemId: String,
    seconds: Int,
    newId: () -> String,
    nowMillis: Long,
): WorkoutSetEntity {
    val existing = setsNow(itemId).firstOrNull()
    if (existing != null) {
        val updated = existing.copy(
            warmUp = false,
            weightGrams = null,
            reps = null,
            seconds = seconds,
            meters = null,
            loggedAt = nowMillis,
        )
        updateSet(updated)
        return updated
    }
    val id = newId()
    val created = WorkoutSetEntity(
        id = id,
        workoutItemId = itemId,
        position = 0,
        warmUp = false,
        seconds = seconds,
        loggedAt = nowMillis,
    )
    insertSet(created)
    return created
}

internal fun WorkoutItemEntity.toActivityTimer(): ActivityTimer =
    if (setTimerGoalSeconds != null) {
        ActivityTimer()
    } else {
        ActivityTimer(
            accumulatedSeconds = activitySeconds,
            runningSince = activityRunningSince?.let(Instant::fromEpochMilliseconds),
        )
    }

internal fun RunningWorkoutRow.toActivityTimer(): ActivityTimer =
    if (setTimerGoalSeconds != null) {
        ActivityTimer()
    } else {
        ActivityTimer(
            accumulatedSeconds = activitySeconds,
            runningSince = activityRunningSince?.let(Instant::fromEpochMilliseconds),
        )
    }

internal fun RunningWorkoutRow.toSetTimer(): SetTimer? {
    val goal = setTimerGoalSeconds ?: return null
    val since = setTimerStartedAt ?: return null
    return SetTimer(
        goalSeconds = goal,
        meters = setTimerMeters,
        warmUp = setTimerWarmUp ?: false,
        countsFrom = Instant.fromEpochMilliseconds(since),
    )
}

private suspend fun WorkoutDao.insertLoggedSet(
    item: WorkoutItemEntity,
    workout: WorkoutEntity,
    kind: SetKind,
    values: SetValues,
    warmUp: Boolean,
    newId: () -> String,
    nowMillis: Long,
): String {
    val setId = insertLoggedSetRow(item, kind, values, warmUp, newId, nowMillis)
    setItemDone(item.id, false)
    val rest = RestTimer().start(Instant.fromEpochMilliseconds(nowMillis), item.restSeconds ?: 0)
    setRestEndsAt(workout.id, rest.endsAt?.toEpochMilliseconds())
    return setId
}

private suspend fun WorkoutDao.insertLoggedSetRow(
    item: WorkoutItemEntity,
    kind: SetKind,
    values: SetValues,
    warmUp: Boolean,
    newId: () -> String,
    loggedAt: Long,
): String {
    require(values.isValid(kind)) { "Values $values are not valid for $kind" }
    val setId = newId()
    insertSet(
        WorkoutSetEntity(
            id = setId,
            workoutItemId = item.id,
            position = (maxSetPosition(item.id) ?: -1) + 1,
            warmUp = warmUp,
            weightGrams = values.weightGramsOf(kind),
            reps = values.repsOf(kind),
            seconds = values.secondsOf(kind),
            meters = values.metersOf(kind),
            loggedAt = loggedAt,
        ),
    )
    return setId
}

internal fun WorkoutSetEntity.toWorkoutSet(): WorkoutSet = WorkoutSet(
    id = id,
    values = SetValues(
        weightGrams = weightGrams,
        reps = reps,
        seconds = seconds,
        meters = meters,
    ),
    warmUp = warmUp,
)
