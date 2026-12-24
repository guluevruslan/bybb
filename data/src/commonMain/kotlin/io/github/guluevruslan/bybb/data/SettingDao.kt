package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: SettingEntity)

    @Query("SELECT * FROM setting WHERE `key` = :key")
    suspend fun get(key: String): SettingEntity?

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun value(key: String): String?

    @Query("DELETE FROM setting WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("SELECT * FROM setting")
    fun all(): Flow<List<SettingEntity>>
}
