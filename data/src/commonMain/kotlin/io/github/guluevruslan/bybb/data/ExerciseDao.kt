package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Insert
    suspend fun insert(exercise: ExerciseEntity)

    @Insert
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Delete
    suspend fun delete(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun byId(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercise ORDER BY name")
    fun all(): Flow<List<ExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putNote(note: ExerciseNoteEntity)

    @Query("SELECT * FROM exercise_note WHERE exercise_id = :exerciseId")
    suspend fun note(exerciseId: String): ExerciseNoteEntity?

    @Query("SELECT * FROM exercise_note ORDER BY exercise_id")
    fun allNotes(): Flow<List<ExerciseNoteEntity>>

    @Query("DELETE FROM exercise_note WHERE exercise_id = :exerciseId")
    suspend fun deleteNote(exerciseId: String)
}
