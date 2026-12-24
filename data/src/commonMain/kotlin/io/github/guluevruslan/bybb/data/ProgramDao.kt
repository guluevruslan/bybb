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

    @Query("DELETE FROM program WHERE id = :id")
    suspend fun deleteById(id: String)

    @Transaction
    suspend fun create(program: ProgramEntity, days: List<ProgramDayEntity>, items: List<ProgramItemEntity>) {
        val position = (maxPosition() ?: -1) + 1
        insert(program.copy(position = position))
        if (days.isNotEmpty()) {
            insertDays(days)
        }
        if (items.isNotEmpty()) {
            insertItems(items)
        }
    }

    @Transaction
    suspend fun rename(id: String, name: String, color: Int) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        update(existing.copy(name = name, color = color))
    }

    @Transaction
    suspend fun setSchedule(
        id: String,
        repeatKind: RepeatKind?,
        everyDays: Int?,
        timeMinutes: Int?,
        reminderKind: ReminderKind?,
        reminderMinutes: Int?,
        reminderDayBefore: Boolean,
        days: List<ProgramDayEntity>,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        update(
            existing.copy(
                repeatKind = repeatKind,
                everyDays = everyDays,
                timeMinutes = timeMinutes,
                reminderKind = reminderKind,
                reminderMinutes = reminderMinutes,
                reminderDayBefore = reminderDayBefore,
            ),
        )
        deleteDays(id)
        if (days.isNotEmpty()) {
            insertDays(days)
        }
    }

    @Transaction
    suspend fun copy(id: String, newId: String, name: String, newItemId: () -> String): String {
        val source = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        val position = (maxPosition() ?: -1) + 1
        insert(source.copy(id = newId, name = name, position = position))
        val items = itemsNow(id)
        if (items.isNotEmpty()) {
            insertItems(
                items.mapIndexed { index, item ->
                    item.copy(id = newItemId(), programId = newId, position = index)
                },
            )
        }
        val days = daysNow(id)
        if (days.isNotEmpty()) {
            insertDays(days.map { it.copy(programId = newId) })
        }
        return newId
    }

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun byId(id: String): ProgramEntity?

    @Query("SELECT * FROM program ORDER BY position")
    fun all(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM program_day WHERE program_id = :programId ORDER BY day")
    fun days(programId: String): Flow<List<ProgramDayEntity>>

    @Query("SELECT * FROM program_day ORDER BY program_id, day")
    fun allDays(): Flow<List<ProgramDayEntity>>

    @Query("SELECT * FROM program_day WHERE program_id = :programId ORDER BY day")
    suspend fun daysNow(programId: String): List<ProgramDayEntity>

    @Query("SELECT MAX(position) FROM program")
    suspend fun maxPosition(): Int?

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

    @Query("SELECT * FROM program_item ORDER BY program_id, position")
    fun allItems(): Flow<List<ProgramItemEntity>>

    @Query("SELECT * FROM program_item WHERE program_id = :programId ORDER BY position")
    suspend fun itemsNow(programId: String): List<ProgramItemEntity>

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
