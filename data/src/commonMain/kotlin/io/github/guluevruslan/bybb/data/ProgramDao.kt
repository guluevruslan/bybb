package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

data class ProgramSnapshot(
    val programs: List<ProgramEntity>,
    val weekdays: List<ProgramWeekdayEntity>,
    val monthDays: List<ProgramMonthDayEntity>,
    val skips: List<ProgramSkipEntity>,
    val items: List<ProgramItemEntity>,
    val lastWorkouts: List<LastWorkoutRow>,
)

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
    suspend fun create(
        program: ProgramEntity,
        weekdays: List<ProgramWeekdayEntity>,
        monthDays: List<ProgramMonthDayEntity>,
        items: List<ProgramItemEntity>,
    ) {
        if (byId(program.id) != null) return
        val position = (minPosition() ?: 1) - 1
        insert(program.copy(position = position))
        if (weekdays.isNotEmpty()) {
            insertWeekdays(weekdays)
        }
        if (monthDays.isNotEmpty()) {
            insertMonthDays(monthDays)
        }
        if (items.isNotEmpty()) {
            insertItems(items)
        }
    }

    @Transaction
    suspend fun edit(
        id: String,
        name: String,
        color: Int,
        items: List<ProgramItemEntity>,
        nowMillis: Long,
        newItemId: () -> String,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        val stored = itemsNow(id).associateBy { it.id }
        val seenStored = mutableSetOf<String>()
        val toUpdate = mutableListOf<ProgramItemEntity>()
        val toInsert = mutableListOf<ProgramItemEntity>()
        items.forEachIndexed { index, item ->
            val isStored = item.id in stored
            if (isStored && !seenStored.add(item.id)) {
                throw IllegalArgumentException("Repeated item id ${item.id}")
            }
            val entity = ProgramItemEntity(
                id = if (isStored) item.id else newItemId(),
                programId = id,
                exerciseId = item.exerciseId,
                position = index,
                restSeconds = item.restSeconds,
                weightStepGrams = item.weightStepGrams,
                prepSeconds = item.prepSeconds,
                plannedMinutes = item.plannedMinutes,
            )
            if (isStored) toUpdate.add(entity) else toInsert.add(entity)
        }
        val keptIds = items.map { it.id }.toSet()
        stored.values.filter { it.id !in keptIds }.forEach { deleteItem(it) }
        update(existing.copy(name = name, color = color, updatedAt = nowMillis))
        if (toUpdate.isNotEmpty()) {
            updateItems(toUpdate)
        }
        if (toInsert.isNotEmpty()) {
            insertItems(toInsert)
        }
    }

    @Transaction
    suspend fun save(
        id: String,
        name: String,
        color: Int,
        figure: String?,
        notifyDuring: Boolean?,
        nowMillis: Long,
        newItemId: () -> String,
        change: (List<ProgramItemEntity>) -> List<ProgramItemEntity>,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        val current = itemsNow(id)
        val items = change(current)
        val stored = current.associateBy { it.id }
        val seenStored = mutableSetOf<String>()
        val toUpdate = mutableListOf<ProgramItemEntity>()
        val toInsert = mutableListOf<ProgramItemEntity>()
        items.forEachIndexed { index, item ->
            val isStored = item.id in stored
            if (isStored && !seenStored.add(item.id)) {
                throw IllegalArgumentException("Repeated item id ${item.id}")
            }
            val entity = ProgramItemEntity(
                id = if (isStored) item.id else newItemId(),
                programId = id,
                exerciseId = item.exerciseId,
                position = index,
                restSeconds = item.restSeconds,
                weightStepGrams = item.weightStepGrams,
                prepSeconds = item.prepSeconds,
                plannedMinutes = item.plannedMinutes,
            )
            if (isStored) toUpdate.add(entity) else toInsert.add(entity)
        }
        val keptIds = items.map { it.id }.toSet()
        stored.values.filter { it.id !in keptIds }.forEach { deleteItem(it) }
        update(
            existing.copy(
                name = name,
                color = color,
                figure = figure,
                notifyDuring = notifyDuring,
                updatedAt = nowMillis,
            ),
        )
        if (toUpdate.isNotEmpty()) {
            updateItems(toUpdate)
        }
        if (toInsert.isNotEmpty()) {
            insertItems(toInsert)
        }
    }

    @Transaction
    suspend fun change(
        id: String,
        name: String,
        color: Int,
        nowMillis: Long,
        newItemId: () -> String,
        change: (List<ProgramItemEntity>) -> List<ProgramItemEntity>,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        edit(id, name, color, change(itemsNow(id)), nowMillis, newItemId)
    }

    @Transaction
    suspend fun changeItems(
        id: String,
        nowMillis: Long,
        newItemId: () -> String,
        change: (List<ProgramItemEntity>) -> List<ProgramItemEntity>,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        change(id, existing.name, existing.color, nowMillis, newItemId, change)
    }

    @Transaction
    suspend fun rename(id: String, name: String, color: Int, nowMillis: Long) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        update(existing.copy(name = name, color = color, updatedAt = nowMillis))
    }

    @Transaction
    suspend fun setSchedule(
        id: String,
        repeatKind: RepeatKind?,
        everyDays: Int?,
        startMinutes: Int?,
        reminderKind: ReminderKind?,
        reminderBeforeMinutes: Int?,
        reminderAtMinutes: Int?,
        weekdays: List<ProgramWeekdayEntity>,
        monthDays: List<ProgramMonthDayEntity>,
        nowMillis: Long,
    ) {
        val existing = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        val oldWeekdays = weekdaysNow(id).map { it.weekday }.toSet()
        val newWeekdays = weekdays.map { it.weekday }.toSet()
        val oldMonthDays = monthDaysNow(id).map { it.monthDay }.toSet()
        val newMonthDays = monthDays.map { it.monthDay }.toSet()
        val samePlannedDays = existing.repeatKindText == repeatKind?.name &&
            existing.everyDays == everyDays &&
            oldWeekdays == newWeekdays &&
            oldMonthDays == newMonthDays
        update(
            existing.copy(
                repeatKindText = repeatKind?.name,
                everyDays = everyDays,
                startMinutes = startMinutes,
                reminderKindText = reminderKind?.name,
                reminderBeforeMinutes = reminderBeforeMinutes,
                reminderAtMinutes = reminderAtMinutes,
                updatedAt = nowMillis,
            ),
        )
        if (!samePlannedDays) {
            deleteSkips(id)
        }
        deleteWeekdays(id)
        deleteMonthDays(id)
        if (weekdays.isNotEmpty()) {
            insertWeekdays(weekdays)
        }
        if (monthDays.isNotEmpty()) {
            insertMonthDays(monthDays)
        }
    }

    @Transaction
    suspend fun copy(
        id: String,
        newId: String,
        name: String,
        nowMillis: Long,
        newItemId: () -> String,
    ): String {
        val source = byId(id) ?: throw IllegalArgumentException("Program $id does not exist")
        val position = (maxPosition() ?: -1) + 1
        insert(source.copy(id = newId, name = name, position = position, updatedAt = nowMillis))
        val items = itemsNow(id)
        if (items.isNotEmpty()) {
            insertItems(
                items.mapIndexed { index, item ->
                    item.copy(id = newItemId(), programId = newId, position = index)
                },
            )
        }
        val weekdays = weekdaysNow(id)
        if (weekdays.isNotEmpty()) {
            insertWeekdays(weekdays.map { it.copy(programId = newId) })
        }
        val monthDays = monthDaysNow(id)
        if (monthDays.isNotEmpty()) {
            insertMonthDays(monthDays.map { it.copy(programId = newId) })
        }
        return newId
    }

    @Query("UPDATE program SET notify_during = :notifyDuring WHERE id = :id")
    suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?)

    @Query("UPDATE program SET figure = :figure, updated_at = :nowMillis WHERE id = :id")
    suspend fun setFigure(id: String, figure: String?, nowMillis: Long)

    @Query("UPDATE program SET updated_at = :nowMillis WHERE id = :id")
    suspend fun touch(id: String, nowMillis: Long)

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun byId(id: String): ProgramEntity?

    @Query("SELECT * FROM program ORDER BY position")
    fun all(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM program ORDER BY position")
    suspend fun allNow(): List<ProgramEntity>

    @Query("SELECT * FROM program_weekday WHERE program_id = :programId ORDER BY weekday")
    fun weekdays(programId: String): Flow<List<ProgramWeekdayEntity>>

    @Query("SELECT * FROM program_weekday ORDER BY program_id, weekday")
    fun allWeekdays(): Flow<List<ProgramWeekdayEntity>>

    @Query("SELECT * FROM program_weekday ORDER BY program_id, weekday")
    suspend fun allWeekdaysNow(): List<ProgramWeekdayEntity>

    @Query("SELECT * FROM program_weekday WHERE program_id = :programId ORDER BY weekday")
    suspend fun weekdaysNow(programId: String): List<ProgramWeekdayEntity>

    @Insert
    suspend fun insertWeekdays(weekdays: List<ProgramWeekdayEntity>)

    @Query("DELETE FROM program_weekday WHERE program_id = :programId")
    suspend fun deleteWeekdays(programId: String)

    @Query("SELECT * FROM program_month_day WHERE program_id = :programId ORDER BY month_day")
    fun monthDays(programId: String): Flow<List<ProgramMonthDayEntity>>

    @Query("SELECT * FROM program_month_day ORDER BY program_id, month_day")
    fun allMonthDays(): Flow<List<ProgramMonthDayEntity>>

    @Query("SELECT * FROM program_month_day ORDER BY program_id, month_day")
    suspend fun allMonthDaysNow(): List<ProgramMonthDayEntity>

    @Query("SELECT * FROM program_month_day WHERE program_id = :programId ORDER BY month_day")
    suspend fun monthDaysNow(programId: String): List<ProgramMonthDayEntity>

    @Insert
    suspend fun insertMonthDays(monthDays: List<ProgramMonthDayEntity>)

    @Query("DELETE FROM program_month_day WHERE program_id = :programId")
    suspend fun deleteMonthDays(programId: String)

    @Query("SELECT MAX(position) FROM program")
    suspend fun maxPosition(): Int?

    @Query("SELECT MIN(position) FROM program")
    suspend fun minPosition(): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSkip(skip: ProgramSkipEntity)

    @Query("DELETE FROM program_skip WHERE program_id = :programId AND day = :day")
    suspend fun deleteSkip(programId: String, day: Int)

    @Query("DELETE FROM program_skip WHERE program_id = :programId")
    suspend fun deleteSkips(programId: String)

    @Query("SELECT * FROM program_skip ORDER BY program_id, day")
    suspend fun allSkipsNow(): List<ProgramSkipEntity>

    @Transaction
    suspend fun addSkip(programId: String, day: Int) {
        byId(programId) ?: throw IllegalArgumentException("Program $programId does not exist")
        insertSkip(ProgramSkipEntity(programId = programId, day = day))
    }

    @Transaction
    suspend fun replaceSchedule(
        program: ProgramEntity,
        weekdays: List<ProgramWeekdayEntity>,
        monthDays: List<ProgramMonthDayEntity>,
    ) {
        update(program)
        deleteWeekdays(program.id)
        deleteMonthDays(program.id)
        if (weekdays.isNotEmpty()) {
            insertWeekdays(weekdays)
        }
        if (monthDays.isNotEmpty()) {
            insertMonthDays(monthDays)
        }
    }

    @Insert
    suspend fun insertItem(item: ProgramItemEntity)

    @Insert
    suspend fun insertItems(items: List<ProgramItemEntity>)

    @Update
    suspend fun updateItem(item: ProgramItemEntity)

    @Update
    suspend fun updateItems(items: List<ProgramItemEntity>)

    @Delete
    suspend fun deleteItem(item: ProgramItemEntity)

    @Query("SELECT * FROM program_item WHERE id = :id")
    suspend fun item(id: String): ProgramItemEntity?

    @Query("SELECT * FROM program_item WHERE program_id = :programId ORDER BY position")
    fun items(programId: String): Flow<List<ProgramItemEntity>>

    @Query("SELECT * FROM program_item ORDER BY program_id, position")
    fun allItems(): Flow<List<ProgramItemEntity>>

    @Query("SELECT * FROM program_item ORDER BY program_id, position")
    suspend fun allItemsNow(): List<ProgramItemEntity>

    @Query(
        "SELECT program_id, MAX(started_at) AS started_at, offset_seconds FROM workout " +
            "WHERE finished_at IS NOT NULL AND program_id IS NOT NULL " +
            "GROUP BY program_id",
    )
    suspend fun lastFinishedByProgramNow(): List<LastWorkoutRow>

    @Transaction
    suspend fun snapshot(): ProgramSnapshot = ProgramSnapshot(
        programs = allNow(),
        weekdays = allWeekdaysNow(),
        monthDays = allMonthDaysNow(),
        skips = allSkipsNow(),
        items = allItemsNow(),
        lastWorkouts = lastFinishedByProgramNow(),
    )

    @Query("SELECT * FROM program_item WHERE program_id = :programId ORDER BY position")
    suspend fun itemsNow(programId: String): List<ProgramItemEntity>

    @Query("UPDATE program_item SET position = :position WHERE id = :id")
    suspend fun setItemPosition(id: String, position: Int)

    @Query("SELECT id FROM program_item WHERE program_id = :programId ORDER BY position")
    suspend fun itemIds(programId: String): List<String>

    @Transaction
    suspend fun reorderItems(programId: String, ids: List<String>, nowMillis: Long) {
        val stored = itemIds(programId)
        if (ids.size != ids.toSet().size || ids.toSet() != stored.toSet()) {
            throw IllegalArgumentException("Order must list exactly the stored items of program $programId")
        }
        ids.forEachIndexed { index, id -> setItemPosition(id, index) }
        touch(programId, nowMillis)
    }
}
