package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceSettingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: DeviceSettingEntity)

    @Query("SELECT * FROM device_setting WHERE `key` = :key")
    suspend fun get(key: String): DeviceSettingEntity?

    @Query("SELECT value FROM device_setting WHERE `key` = :key")
    suspend fun value(key: String): String?

    @Query("DELETE FROM device_setting WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("SELECT * FROM device_setting")
    fun all(): Flow<List<DeviceSettingEntity>>
}
