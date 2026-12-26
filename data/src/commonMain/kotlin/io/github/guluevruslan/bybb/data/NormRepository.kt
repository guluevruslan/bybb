package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import kotlin.time.Clock
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal object FoodSettingKeys {
    const val MODE = "food_mode"
    const val PLAIN_MEALS = "food_plain_meals"
}

class NormRepository(
    database: BybbDatabase,
    private val newId: () -> String = { Uuid.random().toString() },
    private val today: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
    private val trainingDays: suspend () -> (LocalDate) -> Boolean = { { false } },
) {
    private val normDao = database.normDao()
    private val settingDao = database.settingDao()

    val norms: Flow<List<Norm>> = combine(normDao.allNorms(), normDao.allDates()) { rows, dates ->
        val byNorm = dates.groupBy({ it.normId }, { it.toLocalDate() })
        rows.mapNotNull { entity -> entity.toNorm(byNorm[entity.id].orEmpty()) }
    }.distinctUntilChanged()

    val mealLists: Flow<List<MealList>> = normDao.allMealLists()
        .map { rows -> rows.mapNotNull { it.toMealList() } }
        .distinctUntilChanged()

    /** Null until the first setup chooses how to keep the diary; afterwards only the mark. */
    val mode: Flow<FoodMode?> = settingDao.all()
        .map { rows ->
            val raw = rows.firstOrNull { it.key == FoodSettingKeys.MODE }?.value
            FoodMode.entries.firstOrNull { it.name == raw }
        }
        .distinctUntilChanged()

    val plainMeals: Flow<List<String>> = settingDao.all()
        .map { rows ->
            linesToList(rows.firstOrNull { it.key == FoodSettingKeys.PLAIN_MEALS }?.value) ?: emptyList()
        }
        .distinctUntilChanged()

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
        require(normDao.mealListById(mealListId) != null) { "Meal list $mealListId does not exist" }
        val normId = id ?: newId()
        val entity = FoodNormEntity(
            id = normId,
            name = cleaned,
            color = color,
            protein = macros.protein,
            fat = macros.fat,
            carbs = macros.carbs,
            mealListId = mealListId,
            rule = days.ruleName(),
            weekdays = days.weekdayMaskValue(),
            training = days.isTrainingFlag(),
            rest = days.isRestFlag(),
            taken = 0,
            position = 0,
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
            meals = listToLines(list.meals),
            position = 0,
        )
        return normDao.saveMealList(entity)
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
        settingDao.put(SettingEntity(FoodSettingKeys.PLAIN_MEALS, listToLines(cleanLines(meals))))
    }

    /**
     * Saves the norm that was valid on every day before today that has entries and no
     * snapshot yet. Days without a norm are saved as "no norm". One transaction; calling
     * it again changes nothing. Called at the start of the app; changes of norms, their
     * days, a deletion and the mode freeze the past days themselves.
     */
    suspend fun freezePastDays() {
        normDao.freezePastDays(
            todayEpoch = today().toEpochDays().toInt(),
            isTraining = trainingDays(),
        )
    }
}
