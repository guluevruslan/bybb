package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.defaultMealKind
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.ownerOf
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart

data class UsedFoodRow(
    val ref: String,
    @ColumnInfo(name = "meal_name") val mealName: String,
    @ColumnInfo(name = "meal_kind") val mealKind: String? = null,
    val day: Int,
    @ColumnInfo(name = "amount_dg") val amountDg: Int,
    val unit: String? = null,
    @ColumnInfo(name = "unit_amount_dg") val unitAmountDg: Int? = null,
)

data class FoodDaySnapshot(
    val entries: List<FoodEntryEntity>,
    val day: FoodDayEntity?,
    val meals: List<FoodDayMealEntity>,
    val skipped: List<FoodDaySkippedMealEntity>,
)

data class DishesSnapshot(
    val dishes: List<FoodDishEntity>,
    val parts: List<FoodDishPartEntity>,
)

data class FoodRangeSnapshot(
    val entries: List<FoodEntryEntity>,
    val days: List<FoodDayEntity>,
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

    @Query("UPDATE food_product SET archived = 1, updated_at = :nowMillis WHERE id = :id")
    suspend fun archiveProduct(id: String, nowMillis: Long)

    @Query("SELECT * FROM food_dish WHERE archived = 0 ORDER BY name COLLATE NOCASE, id")
    suspend fun dishesNow(): List<FoodDishEntity>

    @Query("SELECT * FROM food_dish_part ORDER BY dish_id, position")
    suspend fun allPartsNow(): List<FoodDishPartEntity>

    /** Reads dishes and their parts in one transaction, so a dish is never seen with old parts. */
    @Transaction
    suspend fun dishesSnapshot(): DishesSnapshot = DishesSnapshot(
        dishes = dishesNow(),
        parts = allPartsNow(),
    )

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

    @Query("UPDATE food_dish SET archived = 1, updated_at = :nowMillis WHERE id = :id")
    suspend fun archiveDish(id: String, nowMillis: Long)

    @Query("SELECT DISTINCT dish_id FROM food_dish_part WHERE food_ref = :foodRef ORDER BY dish_id")
    suspend fun dishIdsContaining(foodRef: String): List<String>

    /** The product itself plus the dishes that contain it, read in one transaction. */
    @Transaction
    suspend fun affectedRefs(ref: String): List<String> {
        val dishes = dishIdsContaining(ref).filter { it != ref }
        return listOf(ref) + dishes
    }

    /** Marks the dishes whose parts of [foodRef] are about to get other nutrients. */
    @Query(
        "UPDATE food_dish SET updated_at = :updatedAt WHERE id IN (" +
            "SELECT dish_id FROM food_dish_part WHERE food_ref = :foodRef AND (" +
            "kcal_tenths IS NOT :kcalTenths OR protein_dg IS NOT :proteinDg OR " +
            "fat_dg IS NOT :fatDg OR carbs_dg IS NOT :carbsDg))",
    )
    suspend fun touchDishesWithOtherNutrients(
        foodRef: String,
        kcalTenths: Int,
        proteinDg: Int?,
        fatDg: Int?,
        carbsDg: Int?,
        updatedAt: Long?,
    )

    @Query(
        "UPDATE food_dish_part SET kcal_tenths = :kcalTenths, protein_dg = :proteinDg, " +
            "fat_dg = :fatDg, carbs_dg = :carbsDg WHERE food_ref = :foodRef",
    )
    suspend fun updatePartsNutrients(
        foodRef: String,
        kcalTenths: Int,
        proteinDg: Int?,
        fatDg: Int?,
        carbsDg: Int?,
    )

    @Query(
        "UPDATE food_entry SET kcal_tenths = :kcalTenths, protein_dg = :proteinDg, " +
            "fat_dg = :fatDg, carbs_dg = :carbsDg " +
            "WHERE food_ref = :ref AND kcal_tenths IS NOT NULL AND day >= :from AND day <= :to",
    )
    suspend fun updateEntriesNutrientsBetween(
        ref: String,
        kcalTenths: Int,
        proteinDg: Int?,
        fatDg: Int?,
        carbsDg: Int?,
        from: Int,
        to: Int,
    )

    @Query(
        "UPDATE food_entry SET kcal_tenths = :kcalTenths, protein_dg = :proteinDg, " +
            "fat_dg = :fatDg, carbs_dg = :carbsDg " +
            "WHERE food_ref = :ref AND kcal_tenths IS NOT NULL",
    )
    suspend fun updateEntriesNutrientsAll(
        ref: String,
        kcalTenths: Int,
        proteinDg: Int?,
        fatDg: Int?,
        carbsDg: Int?,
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
        touchDishesWithOtherNutrients(
            foodRef = product.id,
            kcalTenths = product.kcalTenths,
            proteinDg = product.proteinDg,
            fatDg = product.fatDg,
            carbsDg = product.carbsDg,
            updatedAt = product.updatedAt,
        )
        propagateNutrients(
            dao = this,
            rootRef = product.id,
            rootNutrients = nutrientsOrNull(
                product.kcalTenths,
                product.proteinDg,
                product.fatDg,
                product.carbsDg,
            ),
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
    suspend fun entriesOnDayNow(day: Int): List<FoodEntryEntity>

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
        "SELECT food_ref AS ref, meal AS meal_name, meal_kind, day, amount_dg, unit, " +
            "unit_amount_dg FROM food_entry " +
            "WHERE food_ref IS NOT NULL AND amount_dg IS NOT NULL AND day >= :since " +
            "ORDER BY day DESC, position",
    )
    fun historyRows(since: Int): Flow<List<UsedFoodRow>>

    @Query("SELECT * FROM food_entry WHERE day BETWEEN :from AND :to ORDER BY day, meal, position, id")
    suspend fun entriesBetweenNow(from: Int, to: Int): List<FoodEntryEntity>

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
    suspend fun dayRowNow(day: Int): FoodDayEntity?

    @Query("SELECT * FROM food_day WHERE day BETWEEN :from AND :to AND saved = 1 ORDER BY day")
    suspend fun savedDaysBetweenNow(from: Int, to: Int): List<FoodDayEntity>

    /** Reads the entries and saved days of a range in one transaction. */
    @Transaction
    suspend fun rangeSnapshot(from: Int, to: Int): FoodRangeSnapshot = FoodRangeSnapshot(
        entries = entriesBetweenNow(from, to),
        days = savedDaysBetweenNow(from, to),
    )

    @Query("SELECT * FROM food_day_meal WHERE day = :day ORDER BY position")
    suspend fun dayMealsNow(day: Int): List<FoodDayMealEntity>

    @Query("DELETE FROM food_day_meal WHERE day = :day")
    suspend fun deleteDayMeals(day: Int)

    @Insert
    suspend fun insertDayMeals(meals: List<FoodDayMealEntity>)

    @Query("SELECT * FROM food_day_skipped_meal WHERE day = :day ORDER BY rowid")
    suspend fun skippedMealsNow(day: Int): List<FoodDaySkippedMealEntity>

    @Transaction
    suspend fun daySnapshot(day: Int): FoodDaySnapshot = FoodDaySnapshot(
        entries = entriesOnDayNow(day),
        day = dayRowNow(day),
        meals = dayMealsNow(day),
        skipped = skippedMealsNow(day),
    )

    @Query("DELETE FROM food_day_skipped_meal WHERE day = :day")
    suspend fun deleteSkippedMeals(day: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkippedMeals(meals: List<FoodDaySkippedMealEntity>)

    @Query("SELECT * FROM meal_list_item")
    suspend fun allMealItemsNow(): List<MealListItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDayRow(row: FoodDayEntity)

    @Update
    suspend fun updateDayRow(row: FoodDayEntity)

    @Transaction
    suspend fun setDayMeals(day: Int, meals: List<String>?) {
        val existing = dayRowNow(day)
        val updated = (existing ?: FoodDayEntity(day = day)).copy(
            ownMeals = !meals.isNullOrEmpty(),
        )
        if (existing == null) putDayRow(updated) else updateDayRow(updated)
        deleteDayMeals(day)
        if (!meals.isNullOrEmpty()) {
            insertDayMeals(
                meals.mapIndexed { index, name ->
                    FoodDayMealEntity(
                        day = day,
                        position = index,
                        name = name,
                        kind = defaultMealKind(name)?.name,
                    )
                },
            )
        }
    }

    @Transaction
    suspend fun setSkippedMeals(day: Int, skipped: List<String>) {
        if (dayRowNow(day) == null) putDayRow(FoodDayEntity(day = day))
        deleteSkippedMeals(day)
        if (skipped.isNotEmpty()) {
            insertSkippedMeals(skipped.map { name -> FoodDaySkippedMealEntity(day = day, name = name) })
        }
    }

    @Query("SELECT * FROM food_norm")
    suspend fun choiceNorms(): List<FoodNormEntity>

    @Query("SELECT * FROM food_norm_date")
    suspend fun choiceDates(): List<FoodNormDateEntity>

    @Query("SELECT * FROM food_norm WHERE id = :id")
    suspend fun choiceNormById(id: String): FoodNormEntity?

    @Query("SELECT value FROM device_setting WHERE `key` = :key")
    suspend fun deviceValue(key: String): String?

    /**
     * Stores the choice of the day. For a day before [todayEpoch] the saved snapshot is
     * rewritten in the same transaction: the chosen norm as it is now, "no norm", or
     * for no choice the owner of the day.
     */
    @Transaction
    suspend fun setChoiceWithSnapshot(
        dayEpoch: Int,
        choice: DayChoice?,
        todayEpoch: Int,
        isTraining: (LocalDate) -> Boolean,
    ) {
        val existing = dayRowNow(dayEpoch)
        val row = existing ?: FoodDayEntity(day = dayEpoch)
        val (choiceFlag, normId) = choiceColumns(choice)
        val updated = if (dayEpoch < todayEpoch) {
            val snapshot: SavedNorm? = when (choice) {
                is DayChoice.Norm -> choiceNormById(choice.id)?.toSavedNormOrNull()
                DayChoice.WithoutNorm -> null
                null -> {
                    val dates = choiceDates().groupBy({ it.normId }, { it.toLocalDate() })
                    val norms = choiceNorms().mapNotNull { entity ->
                        entity.toNorm(dates[entity.id].orEmpty())
                    }
                    val day = LocalDate.fromEpochDays(dayEpoch)
                    val remembered = parseRememberedTrainingDay(
                        deviceValue(SettingKeys.FOOD_TRAINING_DAY),
                    )
                    ownerOf(norms, day, trainingWithRemembered(remembered, isTraining))
                        ?.let { SavedNorm(it.name, it.color, it.macros) }
                }
            }
            row.copy(
                choice = choiceFlag,
                normId = normId,
                saved = true,
                savedName = snapshot?.name,
                savedColor = snapshot?.color,
                savedProteinG = snapshot?.macros?.protein,
                savedFatG = snapshot?.macros?.fat,
                savedCarbsG = snapshot?.macros?.carbs,
            )
        } else {
            row.copy(choice = choiceFlag, normId = normId)
        }
        if (existing == null) putDayRow(updated) else updateDayRow(updated)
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
            kcalTenths = nutrients.kcal,
            proteinDg = nutrients.protein,
            fatDg = nutrients.fat,
            carbsDg = nutrients.carbs,
        )
        if (!recalculate) continue
        if (periodFrom == null) {
            dao.updateEntriesNutrientsAll(
                ref = ref,
                kcalTenths = nutrients.kcal,
                proteinDg = nutrients.protein,
                fatDg = nutrients.fat,
                carbsDg = nutrients.carbs,
            )
        } else {
            dao.updateEntriesNutrientsBetween(
                ref = ref,
                kcalTenths = nutrients.kcal,
                proteinDg = nutrients.protein,
                fatDg = nutrients.fat,
                carbsDg = nutrients.carbs,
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
        val nutrients = nutrientsOrNull(part.kcalTenths, part.proteinDg, part.fatDg, part.carbsDg)
            ?: return null
        if (part.amountDg !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return null
        parts.add(CoreDishPart(nutrients, part.amountDg))
    }
    return runCatching { dishNutrients(parts, dish.totalWeightDg) }.getOrNull()
}
