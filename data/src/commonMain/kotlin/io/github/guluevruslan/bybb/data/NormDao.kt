package io.github.guluevruslan.bybb.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import io.github.guluevruslan.bybb.core.food.defaultMealKind
import io.github.guluevruslan.bybb.core.food.resolveDay
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class NormSnapshot(
    val norms: List<FoodNormEntity>,
    val dates: List<FoodNormDateEntity>,
)

data class MealListSnapshot(
    val lists: List<MealListEntity>,
    val items: List<MealListItemEntity>,
)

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

    @Transaction
    suspend fun normsSnapshot(): NormSnapshot = NormSnapshot(
        norms = allNormsNow(),
        dates = allDatesNow(),
    )

    @Query("SELECT COALESCE(MAX(position), -1) FROM food_norm")
    suspend fun maxNormPosition(): Int

    @Query("SELECT COALESCE(MAX(priority), 0) + 1 FROM food_norm")
    suspend fun nextPriority(): Long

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
     * a new priority value only when [daysGiven] is true; the position of a stored norm stays.
     * The past days are frozen first, in the same transaction, with the norms before the change.
     */
    @Transaction
    suspend fun saveNorm(
        norm: FoodNormEntity,
        daysGiven: Boolean,
        dates: List<FoodNormDateEntity>,
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
    ): String {
        require(mealListById(norm.mealListId) != null) {
            "Meal list ${norm.mealListId} does not exist"
        }
        freezePastDays(todayEpoch, isTraining)
        val existing = normById(norm.id)
        if (existing == null) {
            insertNorm(
                norm.copy(
                    position = maxNormPosition() + 1,
                    priority = nextPriority(),
                ),
            )
        } else {
            val priority = if (daysGiven) nextPriority() else existing.priority
            updateNorm(norm.copy(position = existing.position, priority = priority))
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
        freezePastDays(todayEpoch, isTraining)
        deleteNormRow(id)
        clearNormChoice(id, todayEpoch)
    }

    @Query(
        "UPDATE food_day SET choice = NULL, norm_id = NULL " +
            "WHERE choice = 'NORM' AND norm_id = :normId AND day >= :todayEpoch",
    )
    suspend fun clearNormChoice(normId: String, todayEpoch: Int)

    @Query("SELECT * FROM meal_list WHERE id != 'plain' ORDER BY position, id")
    fun allMealLists(): Flow<List<MealListEntity>>

    @Query("SELECT * FROM meal_list WHERE id != 'plain' ORDER BY position, id")
    suspend fun allMealListsNow(): List<MealListEntity>

    @Query("SELECT * FROM meal_list_item ORDER BY meal_list_id, position")
    fun allMealItems(): Flow<List<MealListItemEntity>>

    @Query("SELECT * FROM meal_list_item ORDER BY meal_list_id, position")
    suspend fun allMealItemsNow(): List<MealListItemEntity>

    @Transaction
    suspend fun mealListSnapshot(): MealListSnapshot = MealListSnapshot(
        lists = allMealListsNow(),
        items = allMealItemsNow(),
    )

    @Query("SELECT * FROM meal_list_item WHERE meal_list_id = :listId ORDER BY position")
    fun mealItemsFlow(listId: String): Flow<List<MealListItemEntity>>

    @Query("SELECT * FROM meal_list WHERE id = :id")
    suspend fun mealListById(id: String): MealListEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM meal_list WHERE id != 'plain'")
    suspend fun maxMealListPosition(): Int

    @Insert
    suspend fun insertMealList(list: MealListEntity)

    @Update
    suspend fun updateMealList(list: MealListEntity)

    @Query("DELETE FROM meal_list WHERE id = :id")
    suspend fun deleteMealListRow(id: String)

    @Query("DELETE FROM meal_list_item WHERE meal_list_id = :listId")
    suspend fun deleteMealListItems(listId: String)

    @Insert
    suspend fun insertMealListItems(items: List<MealListItemEntity>)

    @Query("SELECT name FROM food_norm WHERE meal_list_id = :id ORDER BY position, id")
    suspend fun normsUsingMealList(id: String): List<String>

    @Transaction
    suspend fun saveMealList(list: MealListEntity, items: List<MealListItemEntity>): String {
        val existing = mealListById(list.id)
        if (existing == null) {
            insertMealList(list.copy(position = maxMealListPosition() + 1))
        } else {
            updateMealList(list.copy(position = existing.position))
        }
        deleteMealListItems(list.id)
        if (items.isNotEmpty()) insertMealListItems(items)
        return list.id
    }

    /** Stores the meals of the plain mode in the hidden meal list with id 'plain'. */
    @Transaction
    suspend fun savePlainMeals(meals: List<String>) {
        if (mealListById(PLAIN_MEAL_LIST_ID) == null) {
            insertMealList(
                MealListEntity(
                    id = PLAIN_MEAL_LIST_ID,
                    name = PLAIN_MEAL_LIST_NAME,
                    position = -1,
                ),
            )
        }
        deleteMealListItems(PLAIN_MEAL_LIST_ID)
        if (meals.isNotEmpty()) {
            insertMealListItems(
                meals.mapIndexed { index, name ->
                    MealListItemEntity(
                        mealListId = PLAIN_MEAL_LIST_ID,
                        position = index,
                        name = name,
                        kind = defaultMealKind(name)?.name,
                    )
                },
            )
        }
    }

    /** Deletes the meal list when no norm uses it; returns the names of the norms that do. */
    @Transaction
    suspend fun deleteMealListIfUnused(id: String): List<String> {
        require(id != PLAIN_MEAL_LIST_ID) { "The plain meal list cannot be deleted" }
        val names = normsUsingMealList(id)
        if (names.isNotEmpty()) return names
        deleteMealListRow(id)
        return emptyList()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: SettingEntity)

    @Query("DELETE FROM setting WHERE `key` = :key")
    suspend fun deleteSetting(key: String)

    /** Stores the first setup mark after freezing the past days with the norms before the change. */
    @Transaction
    suspend fun setMode(todayEpoch: Int, isTraining: (LocalDate) -> Boolean, mode: String?) {
        freezePastDays(todayEpoch, isTraining)
        if (mode == null) {
            deleteSetting(FoodSettingKeys.MODE)
        } else {
            putSetting(SettingEntity(FoodSettingKeys.MODE, mode))
        }
    }

    @Query("SELECT DISTINCT day FROM food_entry WHERE day < :todayEpoch")
    suspend fun entryDaysBefore(todayEpoch: Int): List<Int>

    @Query("SELECT * FROM food_day WHERE day = :day")
    suspend fun dayRow(day: Int): FoodDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDayRow(row: FoodDayEntity)

    @Update
    suspend fun updateDayRow(row: FoodDayEntity)

    /**
     * Saves the norm that was valid on every past day that has entries and no snapshot yet.
     * Days without a norm are saved as "no norm". Days already saved stay untouched.
     */
    @Transaction
    suspend fun freezePastDays(
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
    ) {
        val dateMap = allDatesNow().groupBy({ it.normId }, { it.toLocalDate() })
        val norms = allNormsNow().mapNotNull { entity ->
            entity.toNorm(dateMap[entity.id].orEmpty())
        }
        val today = LocalDate.fromEpochDays(todayEpoch)
        for (epochDay in entryDaysBefore(todayEpoch)) {
            val existing = dayRow(epochDay)
            if (existing?.saved == true) continue
            val row = existing ?: FoodDayEntity(day = epochDay)
            val day = LocalDate.fromEpochDays(epochDay)
            val target = resolveDay(
                day = day,
                today = today,
                choice = choiceFromRow(row.choice, row.normId),
                saved = null,
                norms = norms,
                isTraining = isTraining,
            )
            val updated = row.copy(
                saved = true,
                savedName = target?.name,
                savedColor = target?.color,
                savedProteinG = target?.macros?.protein,
                savedFatG = target?.macros?.fat,
                savedCarbsG = target?.macros?.carbs,
            )
            if (existing == null) putDayRow(updated) else updateDayRow(updated)
        }
    }
}
