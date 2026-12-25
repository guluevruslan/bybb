package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import io.github.guluevruslan.bybb.core.food.resolveDay
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface NormDao {
    @Query("SELECT * FROM food_norm ORDER BY position, id")
    fun allNorms(): Flow<List<FoodNormEntity>>

    @Query("SELECT * FROM food_norm ORDER BY position, id")
    suspend fun allNormsNow(): List<FoodNormEntity>

    @Query("SELECT * FROM food_norm_date ORDER BY norm_id, day")
    fun allDates(): Flow<List<FoodNormDateEntity>>

    @Query("SELECT * FROM food_norm_date ORDER BY norm_id, day")
    suspend fun allDatesNow(): List<FoodNormDateEntity>

    @Query("SELECT * FROM food_norm WHERE id = :id")
    suspend fun normById(id: String): FoodNormEntity?

    @Query("SELECT * FROM food_norm_date WHERE norm_id = :normId ORDER BY day")
    suspend fun datesNow(normId: String): List<FoodNormDateEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM food_norm")
    suspend fun maxNormPosition(): Int

    @Query("SELECT COALESCE(MAX(taken), 0) + 1 FROM food_norm")
    suspend fun nextTaken(): Long

    @Insert
    suspend fun insertNorm(norm: FoodNormEntity)

    @Update
    suspend fun updateNorm(norm: FoodNormEntity)

    @Query("DELETE FROM food_norm WHERE id = :id")
    suspend fun deleteNormRow(id: String)

    @Query("DELETE FROM food_norm_date WHERE norm_id = :normId")
    suspend fun deleteNormDates(normId: String)

    @Insert
    suspend fun insertNormDates(dates: List<FoodNormDateEntity>)

    /**
     * Inserts a new norm or updates a stored one. A new days rule gives the norm
     * a new taken value only when [daysGiven] is true; the position of a stored norm stays.
     * The past days are frozen first, in the same transaction, with the mode before the change.
     */
    @Transaction
    suspend fun saveNorm(
        norm: FoodNormEntity,
        daysGiven: Boolean,
        dates: List<FoodNormDateEntity>,
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
    ): String {
        freezePastDaysForMode(todayEpoch, isTraining)
        val existing = normById(norm.id)
        if (existing == null) {
            insertNorm(
                norm.copy(
                    position = maxNormPosition() + 1,
                    taken = nextTaken(),
                ),
            )
        } else {
            val taken = if (daysGiven) nextTaken() else existing.taken
            updateNorm(norm.copy(position = existing.position, taken = taken))
            deleteNormDates(norm.id)
        }
        if (dates.isNotEmpty()) insertNormDates(dates)
        return norm.id
    }

    /**
     * Deletes the norm and clears its choice on [todayEpoch] and later days only.
     * The past days are frozen first, in the same transaction.
     */
    @Transaction
    suspend fun deleteNorm(id: String, todayEpoch: Int, isTraining: (LocalDate) -> Boolean) {
        freezePastDaysForMode(todayEpoch, isTraining)
        deleteNormRow(id)
        clearNormChoice(id, todayEpoch)
    }

    @Query("UPDATE food_day SET choice = NULL WHERE choice = :normId AND day >= :todayEpoch")
    suspend fun clearNormChoice(normId: String, todayEpoch: Int)

    @Query("SELECT * FROM meal_list ORDER BY position, id")
    fun allMealLists(): Flow<List<MealListEntity>>

    @Query("SELECT * FROM meal_list WHERE id = :id")
    suspend fun mealListById(id: String): MealListEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM meal_list")
    suspend fun maxMealListPosition(): Int

    @Insert
    suspend fun insertMealList(list: MealListEntity)

    @Update
    suspend fun updateMealList(list: MealListEntity)

    @Query("DELETE FROM meal_list WHERE id = :id")
    suspend fun deleteMealListRow(id: String)

    @Query("SELECT name FROM food_norm WHERE meal_list_id = :id ORDER BY position, id")
    suspend fun normsUsingMealList(id: String): List<String>

    @Transaction
    suspend fun saveMealList(list: MealListEntity): String {
        val existing = mealListById(list.id)
        if (existing == null) {
            insertMealList(list.copy(position = maxMealListPosition() + 1))
        } else {
            updateMealList(list.copy(position = existing.position))
        }
        return list.id
    }

    /** Deletes the meal list when no norm uses it; returns the names of the norms that do. */
    @Transaction
    suspend fun deleteMealListIfUnused(id: String): List<String> {
        val names = normsUsingMealList(id)
        if (names.isNotEmpty()) return names
        deleteMealListRow(id)
        return emptyList()
    }

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun settingValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: SettingEntity)

    @Query("DELETE FROM setting WHERE `key` = :key")
    suspend fun deleteSetting(key: String)

    /** Stores or removes the mode after freezing the past days with the mode before the change. */
    @Transaction
    suspend fun setMode(todayEpoch: Int, isTraining: (LocalDate) -> Boolean, mode: String?) {
        freezePastDaysForMode(todayEpoch, isTraining)
        if (mode == null) {
            deleteSetting(FoodSettingKeys.MODE)
        } else {
            putSetting(SettingEntity(FoodSettingKeys.MODE, mode))
        }
    }

    /** Freezes the past days with the mode stored now. */
    @Transaction
    suspend fun freezePastDaysForMode(todayEpoch: Int, isTraining: (LocalDate) -> Boolean) {
        val counting = settingValue(FoodSettingKeys.MODE) != FoodMode.PLAIN.name
        freezePastDays(todayEpoch, isTraining, counting)
    }

    @Query("SELECT DISTINCT day FROM food_entry WHERE day < :todayEpoch")
    suspend fun entryDaysBefore(todayEpoch: Int): List<Int>

    @Query("SELECT * FROM food_day WHERE day = :day")
    suspend fun dayRow(day: Int): FoodDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDayRow(row: FoodDayEntity)

    /**
     * Saves the norm that was valid on every past day that has entries and no snapshot yet.
     * Days without a norm are saved as "no norm". Days already saved stay untouched.
     */
    @Transaction
    suspend fun freezePastDays(
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
        counting: Boolean,
    ) {
        val dateMap = allDatesNow().groupBy({ it.normId }, { it.toLocalDate() })
        val norms = allNormsNow().mapNotNull { entity -> entity.toNorm(dateMap[entity.id].orEmpty()) }
        val today = LocalDate.fromEpochDays(todayEpoch)
        for (epochDay in entryDaysBefore(todayEpoch)) {
            val row = dayRow(epochDay)
            if (row?.saved == true) continue
            val day = LocalDate.fromEpochDays(epochDay)
            val target = resolveDay(
                day = day,
                today = today,
                choice = choiceFromStored(row?.choice),
                saved = null,
                norms = norms,
                isTraining = isTraining,
                counting = counting,
            )
            val updated = (row ?: FoodDayEntity(day = epochDay)).copy(
                saved = true,
                savedName = target?.name,
                savedColor = target?.color,
                savedProtein = target?.macros?.protein,
                savedFat = target?.macros?.fat,
                savedCarbs = target?.macros?.carbs,
            )
            putDayRow(updated)
        }
    }
}
