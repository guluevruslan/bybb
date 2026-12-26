package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.ownerOf
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class UsedFoodRow(
    val ref: String,
    @ColumnInfo(name = "meal_kind") val mealKind: String,
    val day: Int,
    val amount: Int,
    val unit: String? = null,
    @ColumnInfo(name = "unit_amount") val unitAmount: Int? = null,
)

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_product WHERE archived = 0 ORDER BY name COLLATE NOCASE, id")
    fun products(): Flow<List<FoodProductEntity>>

    @Query("SELECT * FROM food_product WHERE id = :id")
    suspend fun productById(id: String): FoodProductEntity?

    @Insert
    suspend fun insertProduct(product: FoodProductEntity)

    @Update
    suspend fun updateProductRow(product: FoodProductEntity)

    @Query("UPDATE food_product SET archived = 1 WHERE id = :id")
    suspend fun archiveProduct(id: String)

    @Query("SELECT * FROM food_dish WHERE archived = 0 ORDER BY name COLLATE NOCASE, id")
    fun dishes(): Flow<List<FoodDishEntity>>

    @Query("SELECT * FROM food_dish_part ORDER BY dish_id, position")
    fun allParts(): Flow<List<FoodDishPartEntity>>

    @Query("SELECT * FROM food_dish WHERE id = :id")
    suspend fun dishById(id: String): FoodDishEntity?

    @Query("SELECT * FROM food_dish_part WHERE dish_id = :dishId ORDER BY position")
    suspend fun partsOfDishNow(dishId: String): List<FoodDishPartEntity>

    @Insert
    suspend fun insertDish(dish: FoodDishEntity)

    @Update
    suspend fun updateDish(dish: FoodDishEntity)

    @Query("DELETE FROM food_dish_part WHERE dish_id = :dishId")
    suspend fun deleteParts(dishId: String)

    @Insert
    suspend fun insertParts(parts: List<FoodDishPartEntity>)

    @Query("UPDATE food_dish SET archived = 1 WHERE id = :id")
    suspend fun archiveDish(id: String)

    @Query("SELECT DISTINCT dish_id FROM food_dish_part WHERE food_ref = :foodRef ORDER BY dish_id")
    suspend fun dishIdsContaining(foodRef: String): List<String>

    /** The product itself plus the dishes that contain it, read in one transaction. */
    @Transaction
    suspend fun affectedRefs(ref: String): List<String> {
        val dishes = dishIdsContaining(ref).filter { it != ref }
        return listOf(ref) + dishes
    }

    @Query(
        "UPDATE food_dish_part SET kcal = :kcal, protein = :protein, fat = :fat, carbs = :carbs " +
            "WHERE food_ref = :foodRef",
    )
    suspend fun updatePartsNutrients(
        foodRef: String,
        kcal: Int,
        protein: Int?,
        fat: Int?,
        carbs: Int?,
    )

    @Query(
        "UPDATE food_entry SET kcal = :kcal, protein = :protein, fat = :fat, carbs = :carbs " +
            "WHERE food_ref = :ref AND day >= :from AND day <= :to",
    )
    suspend fun updateEntriesNutrientsBetween(
        ref: String,
        kcal: Int,
        protein: Int?,
        fat: Int?,
        carbs: Int?,
        from: Int,
        to: Int,
    )

    @Query(
        "UPDATE food_entry SET kcal = :kcal, protein = :protein, fat = :fat, carbs = :carbs " +
            "WHERE food_ref = :ref",
    )
    suspend fun updateEntriesNutrientsAll(
        ref: String,
        kcal: Int,
        protein: Int?,
        fat: Int?,
        carbs: Int?,
    )

    @Transaction
    suspend fun saveProductAndRecalculate(
        product: FoodProductEntity,
        existing: Boolean,
        recalculate: Boolean,
        periodFrom: Int?,
        todayEpoch: Int,
    ) {
        if (existing) updateProductRow(product) else insertProduct(product)
        propagateNutrients(
            dao = this,
            rootRef = product.id,
            rootNutrients = nutrientsOrNull(product.kcal, product.protein, product.fat, product.carbs),
            recalculate = recalculate,
            periodFrom = periodFrom,
            todayEpoch = todayEpoch,
            refs = affectedRefs(product.id),
        )
    }

    @Transaction
    suspend fun saveDishAndRecalculate(
        dish: FoodDishEntity,
        parts: List<FoodDishPartEntity>,
        existing: Boolean,
        recalculate: Boolean,
        periodFrom: Int?,
        todayEpoch: Int,
    ) {
        if (existing) updateDish(dish) else insertDish(dish)
        deleteParts(dish.id)
        if (parts.isNotEmpty()) insertParts(parts)
        propagateNutrients(
            dao = this,
            rootRef = dish.id,
            rootNutrients = null,
            recalculate = recalculate,
            periodFrom = periodFrom,
            todayEpoch = todayEpoch,
            refs = affectedRefs(dish.id),
        )
    }

    @Query("SELECT * FROM food_entry WHERE day = :day ORDER BY meal, position, id")
    fun entriesOnDay(day: Int): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entry WHERE id = :id")
    suspend fun entryById(id: String): FoodEntryEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM food_entry WHERE day = :day AND meal = :meal")
    suspend fun maxEntryPosition(day: Int, meal: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<FoodEntryEntity>)

    @Query("DELETE FROM food_entry WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("SELECT * FROM food_entry WHERE day = :day AND meal = :meal ORDER BY position, id")
    suspend fun entriesInMeal(day: Int, meal: String): List<FoodEntryEntity>

    @Query("SELECT MAX(day) FROM food_entry WHERE day < :day")
    suspend fun previousEntryDay(day: Int): Int?

    @Query(
        "SELECT food_ref AS ref, meal AS meal_kind, day, amount, unit, unit_amount FROM food_entry " +
            "WHERE food_ref IS NOT NULL AND amount IS NOT NULL AND day >= :since " +
            "ORDER BY day DESC, position",
    )
    fun historyRows(since: Int): Flow<List<UsedFoodRow>>

    @Query("SELECT * FROM food_entry WHERE day BETWEEN :from AND :to ORDER BY day, meal, position, id")
    fun entriesBetween(from: Int, to: Int): Flow<List<FoodEntryEntity>>

    @Query("SELECT COUNT(*) FROM food_entry WHERE food_ref IN (:refs) AND day >= :from AND day <= :to")
    suspend fun countEntriesBetween(refs: List<String>, from: Int, to: Int): Int

    @Query("SELECT COUNT(*) FROM food_entry WHERE food_ref IN (:refs)")
    suspend fun countEntriesAll(refs: List<String>): Int

    /** Appends [items] to the end of [meal] on [day] and assigns their positions. */
    @Transaction
    suspend fun addEntries(day: Int, meal: String, items: List<FoodEntryEntity>): List<FoodEntryEntity> {
        val start = maxEntryPosition(day, meal) + 1
        val placed = items.mapIndexed { index, item ->
            item.copy(day = day, meal = meal, position = start + index)
        }
        insertEntries(placed)
        return placed
    }

    @Transaction
    suspend fun removeEntry(id: String): FoodEntryEntity? {
        val entry = entryById(id) ?: return null
        deleteEntry(id)
        return entry
    }

    @Query("SELECT * FROM food_day WHERE day = :day")
    fun dayRowFlow(day: Int): Flow<FoodDayEntity?>

    @Query("SELECT * FROM food_day WHERE day = :day")
    suspend fun dayRowNow(day: Int): FoodDayEntity?

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun settingValue(key: String): String?

    @Query("SELECT * FROM food_day WHERE day BETWEEN :from AND :to AND saved = 1 ORDER BY day")
    fun savedDaysBetween(from: Int, to: Int): Flow<List<FoodDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDayRow(row: FoodDayEntity)

    @Transaction
    suspend fun setDayMeals(day: Int, meals: String?) {
        val row = dayRowNow(day) ?: FoodDayEntity(day = day)
        putDayRow(row.copy(meals = meals))
    }

    @Transaction
    suspend fun setSkippedMeals(day: Int, skipped: String) {
        val row = dayRowNow(day) ?: FoodDayEntity(day = day)
        putDayRow(row.copy(skippedMeals = skipped))
    }

    @Query("SELECT * FROM food_norm")
    suspend fun choiceNorms(): List<FoodNormEntity>

    @Query("SELECT * FROM food_norm_date")
    suspend fun choiceDates(): List<FoodNormDateEntity>

    @Query("SELECT * FROM food_norm WHERE id = :id")
    suspend fun choiceNormById(id: String): FoodNormEntity?

    /**
     * Stores the choice of the day. For a day before [todayEpoch] the saved snapshot is
     * rewritten in the same transaction: the chosen norm as it is now, "no norm", or
     * for no choice the owner of the day.
     */
    @Transaction
    suspend fun setChoiceWithSnapshot(
        dayEpoch: Int,
        choice: String?,
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
    ) {
        val row = dayRowNow(dayEpoch) ?: FoodDayEntity(day = dayEpoch)
        val updated = if (dayEpoch < todayEpoch) {
            val counting = settingValue(FoodSettingKeys.MODE) != FoodMode.PLAIN.name
            val snapshot: SavedNorm? = when (val parsed = choiceFromStored(choice)) {
                is DayChoice.Norm -> choiceNormById(parsed.id)?.toSavedNormOrNull()
                DayChoice.WithoutNorm -> null
                null -> {
                    if (!counting) {
                        null
                    } else {
                        val dates = choiceDates().groupBy({ it.normId }, { it.toLocalDate() })
                        val norms = choiceNorms().mapNotNull { entity -> entity.toNorm(dates[entity.id].orEmpty()) }
                        val day = LocalDate.fromEpochDays(dayEpoch)
                        ownerOf(norms, day, isTraining)?.let { SavedNorm(it.name, it.color, it.macros) }
                    }
                }
            }
            row.copy(
                choice = choice,
                saved = true,
                savedName = snapshot?.name,
                savedColor = snapshot?.color,
                savedProtein = snapshot?.macros?.protein,
                savedFat = snapshot?.macros?.fat,
                savedCarbs = snapshot?.macros?.carbs,
            )
        } else {
            row.copy(choice = choice)
        }
        putDayRow(updated)
    }
}

private suspend fun propagateNutrients(
    dao: FoodDao,
    rootRef: String,
    rootNutrients: Nutrients?,
    recalculate: Boolean,
    periodFrom: Int?,
    todayEpoch: Int,
    refs: List<String>,
) {
    for (ref in refs) {
        val nutrients = if (ref == rootRef && rootNutrients != null) {
            rootNutrients
        } else {
            dishNutrientsOrNull(dao, ref) ?: continue
        }
        dao.updatePartsNutrients(
            foodRef = ref,
            kcal = nutrients.kcal,
            protein = nutrients.protein,
            fat = nutrients.fat,
            carbs = nutrients.carbs,
        )
        if (!recalculate) continue
        if (periodFrom == null) {
            dao.updateEntriesNutrientsAll(
                ref = ref,
                kcal = nutrients.kcal,
                protein = nutrients.protein,
                fat = nutrients.fat,
                carbs = nutrients.carbs,
            )
        } else {
            dao.updateEntriesNutrientsBetween(
                ref = ref,
                kcal = nutrients.kcal,
                protein = nutrients.protein,
                fat = nutrients.fat,
                carbs = nutrients.carbs,
                from = periodFrom,
                to = todayEpoch,
            )
        }
    }
}

private suspend fun dishNutrientsOrNull(dao: FoodDao, dishId: String): Nutrients? {
    val dish = dao.dishById(dishId) ?: return null
    val rows = dao.partsOfDishNow(dishId)
    if (rows.isEmpty()) return null
    val parts = mutableListOf<CoreDishPart>()
    for (part in rows) {
        val nutrients = nutrientsOrNull(part.kcal, part.protein, part.fat, part.carbs) ?: return null
        if (part.amount !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return null
        parts.add(CoreDishPart(nutrients, part.amount))
    }
    return runCatching { dishNutrients(parts, dish.totalWeight) }.getOrNull()
}
