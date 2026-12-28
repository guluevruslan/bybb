package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.SavedNorm
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** How the diary is kept: with norms or without them. */
enum class FoodMode {
    NORM,
    PLAIN,
}

internal enum class NormRule {
    EVERY_DAY,
    WEEKDAYS,
    BY_TRAINING,
    DATES,
    NONE,
}

/** The id of the meal list that holds the plain mode meals; it is hidden from the list of meal lists. */
internal const val PLAIN_MEAL_LIST_ID = "plain"

internal const val PLAIN_MEAL_LIST_NAME = "Plain meals"

@Entity(
    tableName = "food_norm",
    foreignKeys = [
        ForeignKey(
            entity = MealListEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_list_id"],
            onDelete = ForeignKey.NO_ACTION,
            deferred = true,
        ),
    ],
    indices = [Index(value = ["meal_list_id"])],
)
data class FoodNormEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    @ColumnInfo(name = "protein_g") val proteinG: Int,
    @ColumnInfo(name = "fat_g") val fatG: Int,
    @ColumnInfo(name = "carbs_g") val carbsG: Int,
    @ColumnInfo(name = "meal_list_id") val mealListId: String,
    val rule: String,
    val weekdays: Int = 0,
    val training: Boolean = false,
    val rest: Boolean = false,
    val priority: Long,
    val position: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long? = null,
)

@Entity(
    tableName = "food_norm_date",
    primaryKeys = ["norm_id", "day"],
    foreignKeys = [
        ForeignKey(
            entity = FoodNormEntity::class,
            parentColumns = ["id"],
            childColumns = ["norm_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class FoodNormDateEntity(
    @ColumnInfo(name = "norm_id") val normId: String,
    val day: Int,
)

@Entity(tableName = "meal_list")
data class MealListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val position: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long? = null,
)

internal fun weekdayMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { mask, day -> mask or (1 shl (day.isoDayNumber - 1)) }

internal fun daysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.values().filter { day -> mask and (1 shl (day.isoDayNumber - 1)) != 0 }.toSet()

internal fun NormDays.ruleName(): String = when (this) {
    NormDays.EveryDay -> NormRule.EVERY_DAY.name
    is NormDays.Weekdays -> NormRule.WEEKDAYS.name
    is NormDays.ByTraining -> NormRule.BY_TRAINING.name
    is NormDays.Dates -> NormRule.DATES.name
    NormDays.None -> NormRule.NONE.name
}

internal fun NormDays.weekdayMaskValue(): Int = when (this) {
    is NormDays.Weekdays -> weekdayMask(days)
    else -> 0
}

internal fun NormDays.isTrainingFlag(): Boolean = this is NormDays.ByTraining && training

internal fun NormDays.isRestFlag(): Boolean = this is NormDays.ByTraining && rest

/** The stored rule with [dates]; null when the row is broken. */
internal fun FoodNormEntity.toDays(dates: List<LocalDate>): NormDays? = when (rule) {
    NormRule.EVERY_DAY.name -> NormDays.EveryDay
    NormRule.NONE.name -> NormDays.None
    NormRule.WEEKDAYS.name -> {
        val days = daysFromMask(weekdays)
        if (days.isEmpty()) null else NormDays.Weekdays(days)
    }
    NormRule.BY_TRAINING.name -> {
        if (!training && !rest) null else NormDays.ByTraining(training = training, rest = rest)
    }
    NormRule.DATES.name -> {
        val set = dates.toSet()
        if (set.isEmpty()) null else NormDays.Dates(set)
    }
    else -> null
}

/** The stored norm, or null when the row is broken. */
internal fun FoodNormEntity.toNorm(dates: List<LocalDate>): Norm? {
    val days = toDays(dates) ?: return null
    val macros = runCatching { Macros(proteinG, fatG, carbsG) }.getOrNull() ?: return null
    return Norm(
        id = id,
        name = name,
        color = color,
        macros = macros,
        mealListId = mealListId,
        days = days,
        taken = priority,
    )
}

internal fun FoodNormDateEntity.toLocalDate(): LocalDate = LocalDate.fromEpochDays(day)

internal fun FoodNormEntity.toSavedNormOrNull(): SavedNorm? {
    val macros = runCatching { Macros(proteinG, fatG, carbsG) }.getOrNull() ?: return null
    return SavedNorm(name = name, color = color, macros = macros)
}

internal const val CHOICE_NONE = "NONE"
internal const val CHOICE_NORM = "NORM"

/** The stored choice of a day: the flag column decides, the norm id is in its own column. */
internal fun choiceFromRow(choice: String?, normId: String?): DayChoice? = when (choice) {
    null -> null
    CHOICE_NONE -> DayChoice.WithoutNorm
    CHOICE_NORM -> normId?.let { DayChoice.Norm(it) }
    else -> null
}

/** The values of the choice columns for [choice]. */
internal fun choiceColumns(choice: DayChoice?): Pair<String?, String?> = when (choice) {
    null -> null to null
    DayChoice.WithoutNorm -> CHOICE_NONE to null
    is DayChoice.Norm -> CHOICE_NORM to choice.id
}

internal fun MealListEntity.toMealList(items: List<MealListItemEntity>): MealList? {
    if (items.isEmpty()) return null
    val names = items.map { it.name }
    return runCatching { MealList(id = id, name = name, meals = names) }.getOrNull()
}
