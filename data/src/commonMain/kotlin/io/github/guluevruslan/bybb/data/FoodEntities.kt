package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.Nutrients

/** An own product. Macros are tenths, nutrients are per 100 g. */
@Entity(tableName = "food_product")
data class FoodProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "kcal_tenths") val kcalTenths: Int,
    @ColumnInfo(name = "protein_dg") val proteinDg: Int? = null,
    @ColumnInfo(name = "fat_dg") val fatDg: Int? = null,
    @ColumnInfo(name = "carbs_dg") val carbsDg: Int? = null,
    val archived: Boolean = false,
    val brand: String? = null,
)

/**
 * A dish. [totalWeightDg] is the weight of the cooked dish in tenths of a gram, null = sum of parts.
 * [servings] is the number of parts (1..99), null = not given.
 */
@Entity(tableName = "food_dish")
data class FoodDishEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "total_weight_dg") val totalWeightDg: Int? = null,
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
    indices = [Index(value = ["food_ref"])],
)
data class FoodDishPartEntity(
    @ColumnInfo(name = "dish_id") val dishId: String,
    val position: Int,
    @ColumnInfo(name = "food_ref") val foodRef: String,
    val name: String,
    @ColumnInfo(name = "amount_dg") val amountDg: Int,
    @ColumnInfo(name = "kcal_tenths") val kcalTenths: Int,
    @ColumnInfo(name = "protein_dg") val proteinDg: Int? = null,
    @ColumnInfo(name = "fat_dg") val fatDg: Int? = null,
    @ColumnInfo(name = "carbs_dg") val carbsDg: Int? = null,
    val unit: String? = null,
)

/**
 * A logged food entry. Exactly one group of nutrient columns is set:
 * the per 100 g group ([kcalTenths], [proteinDg], [fatDg], [carbsDg]) with [amountDg],
 * or the totals group ([totalKcalTenths], [totalProteinDg], [totalFatDg], [totalCarbsDg])
 * of an entry typed as numbers. [kcalTenths] decides between the groups.
 * [mealKind] is the stored kind of the meal the entry was written to, null when not stored.
 * [unit] is the name of the unit the entry was entered in, null for grams.
 */
@Entity(
    tableName = "food_entry",
    indices = [Index(value = ["day"]), Index(value = ["food_ref", "day"])],
)
data class FoodEntryEntity(
    @PrimaryKey val id: String,
    val day: Int,
    val meal: String,
    val position: Int,
    @ColumnInfo(name = "food_ref") val foodRef: String? = null,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val state: String? = null,
    @ColumnInfo(name = "amount_dg") val amountDg: Int? = null,
    @ColumnInfo(name = "kcal_tenths") val kcalTenths: Int? = null,
    @ColumnInfo(name = "protein_dg") val proteinDg: Int? = null,
    @ColumnInfo(name = "fat_dg") val fatDg: Int? = null,
    @ColumnInfo(name = "carbs_dg") val carbsDg: Int? = null,
    @ColumnInfo(name = "total_kcal_tenths") val totalKcalTenths: Int? = null,
    @ColumnInfo(name = "total_protein_dg") val totalProteinDg: Int? = null,
    @ColumnInfo(name = "total_fat_dg") val totalFatDg: Int? = null,
    @ColumnInfo(name = "total_carbs_dg") val totalCarbsDg: Int? = null,
    @ColumnInfo(name = "meal_kind") val mealKind: String? = null,
    val unit: String? = null,
    @ColumnInfo(name = "unit_amount_dg") val unitAmountDg: Int? = null,
    @ColumnInfo(name = "unit_weighted") val unitWeighted: Boolean = true,
)

/**
 * What is special about one day of the diary.
 *
 * [choice] is null for no choice, "NONE" for without a norm, "NORM" for a norm whose id is in [normId].
 * [ownMeals] is true when the day has its own meal list, stored in food_day_meal.
 * Skipped meals are stored in food_day_skipped_meal.
 * The saved snapshot columns are set when [saved] is true; all of them null means "no norm".
 */
@Entity(tableName = "food_day")
data class FoodDayEntity(
    @PrimaryKey val day: Int,
    val choice: String? = null,
    @ColumnInfo(name = "norm_id") val normId: String? = null,
    @ColumnInfo(name = "own_meals") val ownMeals: Boolean = false,
    @ColumnInfo(name = "saved_name") val savedName: String? = null,
    @ColumnInfo(name = "saved_color") val savedColor: Int? = null,
    @ColumnInfo(name = "saved_protein_g") val savedProteinG: Int? = null,
    @ColumnInfo(name = "saved_fat_g") val savedFatG: Int? = null,
    @ColumnInfo(name = "saved_carbs_g") val savedCarbsG: Int? = null,
    val saved: Boolean = false,
)

/** A meal of a named meal list; [kind] is a MealKind name for the default meals, null for typed names. */
@Entity(
    tableName = "meal_list_item",
    primaryKeys = ["meal_list_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = MealListEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_list_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MealListItemEntity(
    @ColumnInfo(name = "meal_list_id") val mealListId: String,
    val position: Int,
    val name: String,
    val kind: String? = null,
)

/** An own meal of one day; [kind] is a MealKind name for the default meals, null for typed names. */
@Entity(
    tableName = "food_day_meal",
    primaryKeys = ["day", "position"],
    foreignKeys = [
        ForeignKey(
            entity = FoodDayEntity::class,
            parentColumns = ["day"],
            childColumns = ["day"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class FoodDayMealEntity(
    val day: Int,
    val position: Int,
    val name: String,
    val kind: String? = null,
)

/** A skipped meal of one day. */
@Entity(
    tableName = "food_day_skipped_meal",
    primaryKeys = ["day", "name"],
    foreignKeys = [
        ForeignKey(
            entity = FoodDayEntity::class,
            parentColumns = ["day"],
            childColumns = ["day"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class FoodDaySkippedMealEntity(
    val day: Int,
    val name: String,
)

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

/** The names of the usual meals the app itself offers, with their kinds. */
private val DEFAULT_MEAL_KINDS: Map<String, MealKind> = mapOf(
    "Завтрак" to MealKind.BREAKFAST,
    "Второй завтрак" to MealKind.BREAKFAST,
    "Обед" to MealKind.LUNCH,
    "Полдник" to MealKind.SNACK,
    "Ужин" to MealKind.DINNER,
    "Перекус" to MealKind.SNACK,
    "Breakfast" to MealKind.BREAKFAST,
    "Second breakfast" to MealKind.BREAKFAST,
    "Lunch" to MealKind.LUNCH,
    "Afternoon snack" to MealKind.SNACK,
    "Dinner" to MealKind.DINNER,
    "Snack" to MealKind.SNACK,
)

/** The kind of a default meal name the app creates itself, null for a name typed by the person. */
internal fun defaultMealKind(name: String): MealKind? = DEFAULT_MEAL_KINDS[name.trim()]

internal fun storedMealKind(raw: String?): MealKind? =
    raw?.let { text -> MealKind.entries.firstOrNull { it.name == text } }

/**
 * A nutrients snapshot read from storage. A partial set of macros is read as
 * no macros, and an out-of-range row is null, so broken rows never throw.
 */
internal fun nutrientsOrNull(
    kcalTenths: Int,
    proteinDg: Int?,
    fatDg: Int?,
    carbsDg: Int?,
): Nutrients? {
    val all = proteinDg != null && fatDg != null && carbsDg != null
    val none = proteinDg == null && fatDg == null && carbsDg == null
    if (!all && !none) {
        return runCatching { Nutrients(kcalTenths) }.getOrNull()
    }
    return runCatching { Nutrients(kcalTenths, proteinDg, fatDg, carbsDg) }.getOrNull()
}

/**
 * A totals snapshot read from storage. A partial set of macros is read as no macros,
 * and an out-of-range row is null, so broken rows never throw.
 */
internal fun totalsOrNull(
    kcalTenths: Int,
    proteinDg: Int?,
    fatDg: Int?,
    carbsDg: Int?,
): FoodTotals? {
    val all = proteinDg != null && fatDg != null && carbsDg != null
    val none = proteinDg == null && fatDg == null && carbsDg == null
    if (!all && !none) {
        return runCatching { FoodTotals(kcalTenths) }.getOrNull()
    }
    return runCatching { FoodTotals(kcalTenths, proteinDg, fatDg, carbsDg) }.getOrNull()
}

internal fun requireFoodAmount(amount: Int) {
    require(amount in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) {
        "amount out of range: $amount"
    }
}
