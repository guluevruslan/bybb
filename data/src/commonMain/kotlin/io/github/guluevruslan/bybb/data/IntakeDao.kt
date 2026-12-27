package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

data class IntakeSnapshot(
    val items: List<IntakeItemEntity>,
    val plans: List<IntakePlanEntity>,
    val times: List<IntakeTimeEntity>,
    val pauses: List<IntakePauseEntity>,
)

@Dao
interface IntakeDao {
    @Query("SELECT * FROM intake_item ORDER BY position, id")
    fun items(): Flow<List<IntakeItemEntity>>

    @Query("SELECT * FROM intake_item ORDER BY position, id")
    suspend fun itemsNow(): List<IntakeItemEntity>

    @Query("SELECT * FROM intake_plan ORDER BY item_id, from_day")
    fun plans(): Flow<List<IntakePlanEntity>>

    @Query("SELECT * FROM intake_plan ORDER BY item_id, from_day")
    suspend fun plansNow(): List<IntakePlanEntity>

    @Query("SELECT * FROM intake_time ORDER BY item_id, from_day, time_minutes")
    fun times(): Flow<List<IntakeTimeEntity>>

    @Query("SELECT * FROM intake_time ORDER BY item_id, from_day, time_minutes")
    suspend fun timesNow(): List<IntakeTimeEntity>

    @Query("SELECT * FROM intake_pause ORDER BY item_id, from_day")
    fun pauses(): Flow<List<IntakePauseEntity>>

    @Query("SELECT * FROM intake_pause ORDER BY item_id, from_day")
    suspend fun pausesNow(): List<IntakePauseEntity>

    /** Reads items, plans, times and pauses in one transaction, so no half of an item is seen. */
    @Transaction
    suspend fun snapshot(): IntakeSnapshot = IntakeSnapshot(
        items = itemsNow(),
        plans = plansNow(),
        times = timesNow(),
        pauses = pausesNow(),
    )

    @Query(
        "SELECT * FROM intake_record WHERE day >= :fromDay AND day <= :toDay " +
            "ORDER BY day, time_minutes, item_id",
    )
    fun recordsBetween(fromDay: Int, toDay: Int): Flow<List<IntakeRecordEntity>>

    @Query(
        "SELECT * FROM intake_record " +
            "WHERE item_id = :itemId AND day = :day AND time_minutes = :timeMinutes",
    )
    suspend fun record(itemId: String, day: Int, timeMinutes: Int): IntakeRecordEntity?

    @Query("SELECT * FROM intake_item WHERE id = :id")
    suspend fun itemById(id: String): IntakeItemEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM intake_item")
    suspend fun maxPosition(): Int

    @Insert
    suspend fun insertItem(item: IntakeItemEntity)

    @Update
    suspend fun updateItem(item: IntakeItemEntity)

    @Query("DELETE FROM intake_item WHERE id = :id")
    suspend fun deleteItemRow(id: String)

    @Query("DELETE FROM intake_time WHERE item_id = :itemId")
    suspend fun deleteTimes(itemId: String)

    @Query("DELETE FROM intake_plan WHERE item_id = :itemId")
    suspend fun deletePlans(itemId: String)

    @Query("DELETE FROM intake_pause WHERE item_id = :itemId")
    suspend fun deletePauses(itemId: String)

    @Insert
    suspend fun insertPlans(plans: List<IntakePlanEntity>)

    @Insert
    suspend fun insertTimes(times: List<IntakeTimeEntity>)

    @Insert
    suspend fun insertPauses(pauses: List<IntakePauseEntity>)

    /**
     * Inserts a new item or updates a stored one without replacing its row, so the cascade
     * cannot delete its records. A new item gets the last position; a stored one keeps its
     * position. Its plans, times and pauses are replaced in the same transaction.
     */
    @Transaction
    suspend fun saveItem(
        item: IntakeItemEntity,
        plans: List<IntakePlanEntity>,
        times: List<IntakeTimeEntity>,
        pauses: List<IntakePauseEntity>,
    ) {
        val existing = itemById(item.id)
        if (existing == null) {
            insertItem(item.copy(position = maxPosition() + 1))
        } else {
            updateItem(item.copy(position = existing.position))
        }
        deleteTimes(item.id)
        deletePlans(item.id)
        deletePauses(item.id)
        if (plans.isNotEmpty()) insertPlans(plans)
        if (times.isNotEmpty()) insertTimes(times)
        if (pauses.isNotEmpty()) insertPauses(pauses)
    }

    @Query("SELECT COUNT(*) FROM intake_item WHERE id = :id")
    suspend fun itemCount(id: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putRecord(record: IntakeRecordEntity)

    /** Upserts the record; a record of an item that is not stored is ignored. */
    @Transaction
    suspend fun mark(record: IntakeRecordEntity) {
        if (itemCount(record.itemId) == 0) return
        putRecord(record)
    }

    /** Upserts all records in one transaction; records of unknown items are ignored. */
    @Transaction
    suspend fun markAll(records: List<IntakeRecordEntity>) {
        for (record in records) {
            if (itemCount(record.itemId) == 0) continue
            putRecord(record)
        }
    }

    @Query(
        "DELETE FROM intake_record " +
            "WHERE item_id = :itemId AND day = :day AND time_minutes = :timeMinutes",
    )
    suspend fun deleteRecord(itemId: String, day: Int, timeMinutes: Int)
}
