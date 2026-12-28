package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.defaultMealKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

internal object FoodSettingKeys {
    const val MODE = "food_mode"
}

class NormRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = { Uuid.random().toString() },
    private val today: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
    private val now: () -> Instant = { Clock.System.now() },
    private val trainingDays: suspend () -> (LocalDate) -> Boolean = { { false } },
) {
    private val normDao = database.normDao()
    private val settingDao = database.settingDao()
    private val normInvalidations = database.invalidationTracker.createFlow(
        "food_norm",
        "food_norm_date",
    )
    private val mealListInvalidations = database.invalidationTracker.createFlow(
        "meal_list",
        "meal_list_item",
    )

    val norms: Flow<List<Norm>> = normInvalidations
        .map {
            val snapshot = normDao.normsSnapshot()
            val byNorm = snapshot.dates.groupBy({ it.normId }, { it.toLocalDate() })
            snapshot.norms.mapNotNull { entity -> entity.toNorm(byNorm[entity.id].orEmpty()) }
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    val mealLists: Flow<List<MealList>> = mealListInvalidations
        .map {
            val snapshot = normDao.mealListSnapshot()
            val byList = snapshot.items.groupBy { it.mealListId }
            snapshot.lists.mapNotNull { entity -> entity.toMealList(byList[entity.id].orEmpty()) }
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /** Null until the first setup chooses how to keep the diary; afterwards only the mark. */
    val mode: Flow<FoodMode?> = settingDao.all()
        .map { rows ->
            val raw = rows.firstOrNull { it.key == FoodSettingKeys.MODE }?.value
            FoodMode.entries.firstOrNull { it.name == raw }
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    val plainMeals: Flow<List<String>> = normDao.mealItemsFlow(PLAIN_MEAL_LIST_ID)
        .map { items -> items.map { it.name } }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * Inserts or updates a norm. When [daysGiven] is true the norm gets a new taken
     * value, so it wins the days it covers over older norms; otherwise the stored
     * taken value stays.
     */
    suspend fun saveNorm(
        id: String? = null,
        name: String,
        color: Int,
        macros: Macros,
        mealListId: String,
        days: NormDays,
        daysGiven: Boolean = true,
    ): String {
        val cleaned = cleanName(name)
        val normId = id ?: newId()
        val entity = FoodNormEntity(
            id = normId,
            name = cleaned,
            color = color,
            proteinG = macros.protein,
            fatG = macros.fat,
            carbsG = macros.carbs,
            mealListId = mealListId,
            rule = days.ruleName(),
            weekdays = days.weekdayMaskValue(),
            training = days.isTrainingFlag(),
            rest = days.isRestFlag(),
            priority = 0,
            position = 0,
            updatedAt = now().toEpochMilliseconds(),
        )
        val dates = when (days) {
            is NormDays.Dates -> days.dates.sorted().map { date ->
                FoodNormDateEntity(normId, date.toEpochDays().toInt())
            }
            else -> emptyList()
        }
        return normDao.saveNorm(
            norm = entity,
            daysGiven = daysGiven,
            dates = dates,
            todayEpoch = today().toEpochDays().toInt(),
            isTraining = trainingDays(),
        )
    }

    /** Deletes the norm; its choice on today and later days becomes no choice. */
    suspend fun deleteNorm(id: String) {
        normDao.deleteNorm(
            id = id,
            todayEpoch = today().toEpochDays().toInt(),
            isTraining = trainingDays(),
        )
    }

    suspend fun saveMealList(list: MealList): String {
        val id = list.id.ifBlank { newId() }
        val entity = MealListEntity(
            id = id,
            name = cleanName(list.name),
            position = 0,
            updatedAt = now().toEpochMilliseconds(),
        )
        val items = list.meals.mapIndexed { index, name ->
            MealListItemEntity(
                mealListId = id,
                position = index,
                name = name.trim(),
                kind = defaultMealKind(name)?.name,
            )
        }
        return normDao.saveMealList(entity, items)
    }

    /**
     * Deletes the meal list when no norm uses it. Returns the names of the norms
     * that use it; when the list is not empty, the meal list is kept.
     */
    suspend fun deleteMealList(id: String): List<String> = normDao.deleteMealListIfUnused(id)

    suspend fun setMode(mode: FoodMode?) {
        normDao.setMode(
            todayEpoch = today().toEpochDays().toInt(),
            isTraining = trainingDays(),
            mode = mode?.name,
        )
    }

    suspend fun setPlainMeals(meals: List<String>) {
        normDao.savePlainMeals(cleanLines(meals), now().toEpochMilliseconds())
    }

    /**
     * Saves the norm that was valid on every day before today that has entries and no
     * snapshot yet, then remembers the training state of today, all in one transaction.
     * A remembered day keeps the state it had while it was today; days without a norm
     * are saved as "no norm". Calling it again changes nothing. Called at the start of
     * the app and when the day changes; changes of norms, their days, a deletion and
     * the mode freeze the past days themselves.
     */
    suspend fun freezePastDays() {
        normDao.freezePastDaysAndRememberToday(
            todayEpoch = today().toEpochDays().toInt(),
            isTraining = trainingDays(),
        )
    }
}
