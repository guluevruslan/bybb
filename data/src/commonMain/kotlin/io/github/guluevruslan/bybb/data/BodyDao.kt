package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyDao {
    @Query("SELECT * FROM body_record ORDER BY day DESC, metric")
    fun all(): Flow<List<BodyRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(records: List<BodyRecordEntity>)

    @Transaction
    suspend fun save(records: List<BodyRecordEntity>) {
        insert(records)
    }

    @Query("DELETE FROM body_record WHERE metric = :metric AND day = :day")
    suspend fun delete(metric: String, day: Int)
}
