package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

data class LastWorkoutRow(
    @ColumnInfo(name = "program_id") val programId: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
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

    @Query("SELECT COUNT(*) FROM workout WHERE finished_at IS NULL")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM workout WHERE finished_at IS NOT NULL ORDER BY started_at DESC, finished_at DESC")
    fun finished(): Flow<List<WorkoutEntity>>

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

    @Query("SELECT * FROM workout_item WHERE workout_id = :workoutId ORDER BY position")
    fun items(workoutId: String): Flow<List<WorkoutItemEntity>>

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

    @Query(
        "SELECT workout_set.* FROM workout_set " +
            "INNER JOIN workout_item ON workout_item.id = workout_set.workout_item_id " +
            "WHERE workout_item.exercise_id = :exerciseId " +
            "AND workout_item.workout_id = (" +
            "SELECT w.id FROM workout w " +
            "INNER JOIN workout_item wi ON wi.workout_id = w.id " +
            "INNER JOIN workout_set ws ON ws.workout_item_id = wi.id " +
            "WHERE wi.exercise_id = :exerciseId " +
            "AND w.finished_at IS NOT NULL " +
            "AND w.started_at < (SELECT started_at FROM workout WHERE id = :beforeWorkoutId) " +
            "ORDER BY w.started_at DESC LIMIT 1" +
            ") " +
            "ORDER BY workout_item.position, workout_set.position",
    )
    suspend fun previousSets(exerciseId: String, beforeWorkoutId: String): List<WorkoutSetEntity>
}
