package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {
    @Insert
    suspend fun insert(program: ProgramEntity)

    @Update
    suspend fun update(program: ProgramEntity)

    @Delete
    suspend fun delete(program: ProgramEntity)

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun byId(id: String): ProgramEntity?

    @Query("SELECT * FROM program ORDER BY position")
    fun all(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM program_day WHERE program_id = :programId ORDER BY day")
    fun days(programId: String): Flow<List<ProgramDayEntity>>

    @Insert
    suspend fun insertDays(days: List<ProgramDayEntity>)

    @Query("DELETE FROM program_day WHERE program_id = :programId")
    suspend fun deleteDays(programId: String)

    @Transaction
    suspend fun replaceSchedule(program: ProgramEntity, days: List<ProgramDayEntity>) {
        update(program)
        deleteDays(program.id)
        insertDays(days)
    }

    @Insert
    suspend fun insertItem(item: ProgramItemEntity)

    @Insert
    suspend fun insertItems(items: List<ProgramItemEntity>)

    @Update
    suspend fun updateItem(item: ProgramItemEntity)

    @Delete
    suspend fun deleteItem(item: ProgramItemEntity)

    @Query("SELECT * FROM program_item WHERE id = :id")
    suspend fun item(id: String): ProgramItemEntity?

    @Query("SELECT * FROM program_item WHERE program_id = :programId ORDER BY position")
    fun items(programId: String): Flow<List<ProgramItemEntity>>

    @Query("UPDATE program_item SET position = :position WHERE id = :id")
    suspend fun setItemPosition(id: String, position: Int)

    @Query("SELECT id FROM program_item WHERE program_id = :programId ORDER BY position")
    suspend fun itemIds(programId: String): List<String>

    @Transaction
    suspend fun reorderItems(programId: String, ids: List<String>) {
        val stored = itemIds(programId)
        if (ids.size != ids.toSet().size || ids.toSet() != stored.toSet()) {
            throw IllegalArgumentException("Order must list exactly the stored items of program $programId")
        }
        ids.forEachIndexed { index, id -> setItemPosition(id, index) }
    }
}
