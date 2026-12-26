package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.Nutrients

/** An own product. Macros are tenths, nutrients are per 100 g. */
@Entity(tableName = "food_product")
data class FoodProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kcal: Int,
    val protein: Int? = null,
    val fat: Int? = null,
    val carbs: Int? = null,
    val archived: Boolean = false,
    val brand: String? = null,
)

/**
 * A dish. [totalWeight] is the weight of the cooked dish in tenths of a gram, null = sum of parts.
 * [servings] is the number of parts (1..99), null = not given.
 */
@Entity(tableName = "food_dish")
data class FoodDishEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "total_weight") val totalWeight: Int? = null,
    val servings: Int? = null,
    val archived: Boolean = false,
)

/**
 * A part of a dish with a snapshot of the product name and nutrients.
 * [unit] is the name of the unit the part was entered in, null for grams.
 */
@Entity(
    tableName = "food_dish_part",
    primaryKeys = ["dish_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = FoodDishEntity::class,
            parentColumns = ["id"],
            childColumns = ["dish_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["dish_id"]), Index(value = ["food_ref"])],
)
data class FoodDishPartEntity(
    @ColumnInfo(name = "dish_id") val dishId: String,
    val position: Int,
    @ColumnInfo(name = "food_ref") val foodRef: String,
    val name: String,
    val amount: Int,
    val kcal: Int,
    val protein: Int? = null,
    val fat: Int? = null,
    val carbs: Int? = null,
    val unit: String? = null,
)

/**
 * A logged food entry. [kcal], [protein], [fat] and [carbs] are nutrients per 100 g,
 * or the totals of the entry in tenths when [total] is true (only numbers, [amount] is null).
 * [unit] is the name of the unit the entry was entered in, null for grams.
 */
@Entity(
    tableName = "food_entry",
    indices = [Index(value = ["day"]), Index(value = ["food_ref"])],
)
data class FoodEntryEntity(
    @PrimaryKey val id: String,
    val day: Int,
    val meal: String,
    val position: Int,
    @ColumnInfo(name = "food_ref") val foodRef: String? = null,
    val name: String,
    val state: String? = null,
    val amount: Int? = null,
    val kcal: Int,
    val protein: Int? = null,
    val fat: Int? = null,
    val carbs: Int? = null,
    val total: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val unit: String? = null,
    @ColumnInfo(name = "unit_amount") val unitAmount: Int? = null,
    @ColumnInfo(name = "unit_weighted") val unitWeighted: Boolean = true,
)

/**
 * What is special about one day of the diary.
 *
 * [choice] is null for no choice, "NONE" for without a norm, otherwise a norm id.
 * [meals] is the own meal list of the day, one name per line, null = the list of the norm or mode.
 * [skippedMeals] is one name per line.
 * The saved snapshot columns are set when [saved] is true; all of them null means "no norm".
 */
@Entity(tableName = "food_day")
data class FoodDayEntity(
    @PrimaryKey val day: Int,
    val choice: String? = null,
    val meals: String? = null,
    @ColumnInfo(name = "skipped_meals") val skippedMeals: String = "",
    @ColumnInfo(name = "saved_name") val savedName: String? = null,
    @ColumnInfo(name = "saved_color") val savedColor: Int? = null,
    @ColumnInfo(name = "saved_protein") val savedProtein: Int? = null,
    @ColumnInfo(name = "saved_fat") val savedFat: Int? = null,
    @ColumnInfo(name = "saved_carbs") val savedCarbs: Int? = null,
    val saved: Boolean = false,
)

internal fun linesToList(text: String?): List<String>? =
    text?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }

internal fun listToLines(list: List<String>): String =
    list.joinToString("\n")

internal fun cleanLines(list: Collection<String>): List<String> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<String>()
    for (raw in list) {
        val name = raw.trim()
        if (name.isEmpty()) continue
        if (!seen.add(name.lowercase())) continue
        result.add(name)
    }
    return result
}

/**
 * A nutrients snapshot read from storage. A partial set of macros is read as
 * no macros, and an out-of-range row is null, so broken rows never throw.
 */
internal fun nutrientsOrNull(
    kcal: Int,
    protein: Int?,
    fat: Int?,
    carbs: Int?,
): Nutrients? {
    val all = protein != null && fat != null && carbs != null
    val none = protein == null && fat == null && carbs == null
    if (!all && !none) {
        return runCatching { Nutrients(kcal) }.getOrNull()
    }
    return runCatching { Nutrients(kcal, protein, fat, carbs) }.getOrNull()
}

/**
 * A totals snapshot read from storage. A partial set of macros is read as no macros,
 * and an out-of-range row is null, so broken rows never throw.
 */
internal fun totalsOrNull(
    kcal: Int,
    protein: Int?,
    fat: Int?,
    carbs: Int?,
): FoodTotals? {
    val all = protein != null && fat != null && carbs != null
    val none = protein == null && fat == null && carbs == null
    if (!all && !none) {
        return runCatching { FoodTotals(kcal) }.getOrNull()
    }
    return runCatching { FoodTotals(kcal, protein, fat, carbs) }.getOrNull()
}

internal fun requireFoodAmount(amount: Int) {
    require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) {
        "amount out of range: $amount"
    }
}
