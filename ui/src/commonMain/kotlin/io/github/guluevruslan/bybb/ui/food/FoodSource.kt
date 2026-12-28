package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/**
 * The flows and functions of the food and norm repositories, passed to the UI as one
 * parameter. The app module builds it from the repositories; tests and previews replace
 * the parts they need.
 */
data class FoodSource(
    val products: Flow<List<OwnProduct>> = flowOf(emptyList()),
    val dishes: Flow<List<Dish>> = flowOf(emptyList()),
    val history: (LocalDate) -> Flow<List<UsedFood>> = { flowOf(emptyList()) },
    val day: (LocalDate) -> Flow<FoodDay> = { day ->
        flowOf(
            FoodDay(
                day = day,
                entries = emptyList(),
                choice = null,
                meals = null,
                skippedMeals = emptyList(),
                saved = null,
            ),
        )
    },
    val range: (LocalDate, LocalDate) -> Flow<List<FoodDaySum>> = { _, _ -> flowOf(emptyList()) },
    val previousDay: suspend (LocalDate) -> LocalDate? = { null },
    val addItems: suspend (LocalDate, String, List<FoodToLog>) -> List<String> =
        { _, _, _ -> emptyList() },
    val addItem: suspend (LocalDate, String, FoodToLog) -> String = { _, _, _ -> "" },
    val addNumbers: suspend (LocalDate, String, FoodTotals, String) -> String =
        { _, _, _, _ -> "" },
    val updateAmount: suspend (String, Int, FoodUnitKind?) -> FoodLogEntry = { _, _, _ ->
        error("FoodSource.updateAmount is not available")
    },
    val remove: suspend (String) -> FoodLogEntry = { _ ->
        error("FoodSource.remove is not available")
    },
    val restore: suspend (FoodLogEntry) -> Unit = {},
    val copyMeal: suspend (LocalDate, String, LocalDate, String) -> List<String> =
        { _, _, _, _ -> emptyList() },
    val setChoice: suspend (LocalDate, DayChoice?) -> Unit = { _, _ -> },
    val setDayMeals: suspend (LocalDate, List<String>?) -> Unit = { _, _ -> },
    val setSkipped: suspend (LocalDate, Collection<String>) -> Unit = { _, _ -> },
    val saveProduct: suspend (OwnProduct) -> String = { "" },
    val updateProduct: suspend (OwnProduct, Recalculate, LocalDate) -> Unit = { _, _, _ -> },
    val archiveProduct: suspend (String) -> Unit = {},
    val saveDish: suspend (Dish) -> String = { "" },
    val updateDish: suspend (Dish, Recalculate, LocalDate) -> Unit = { _, _, _ -> },
    val archiveDish: suspend (String) -> Unit = {},
    val countEntries: suspend (String, LocalDate) -> EntryCounts = { _, _ ->
        EntryCounts(sevenDays = 0, thirtyDays = 0, allTime = 0)
    },
    val norms: Flow<List<Norm>> = flowOf(emptyList()),
    val mealLists: Flow<List<MealList>> = flowOf(emptyList()),
    val trainingDays: Flow<(LocalDate) -> Boolean> = flowOf({ _: LocalDate -> false }),
    val mode: Flow<FoodMode?> = flowOf(null),
    val plainMeals: Flow<List<String>> = flowOf(emptyList()),
    val saveNorm: suspend (String?, String, Int, Macros, String, NormDays, Boolean) -> String =
        { _, _, _, _, _, _, _ -> "" },
    val deleteNorm: suspend (String) -> Unit = {},
    val saveMealList: suspend (MealList) -> String = { "" },
    val deleteMealList: suspend (String) -> List<String> = { emptyList() },
    val setMode: suspend (FoodMode?) -> Unit = {},
    val setPlainMeals: suspend (List<String>) -> Unit = {},
    val freezePastDays: suspend () -> Unit = {},
    val bodyProfile: Flow<BodyProfile> = flowOf(BodyProfile()),
    val bodyRecords: Flow<List<BodyRecord>> = flowOf(emptyList()),
    val saveBody: suspend (BodyWrite) -> Unit = {},
    val calendarKind: Flow<CalendarKind> = flowOf(CalendarKind.WORKOUTS),
    val setCalendarKind: suspend (CalendarKind) -> Unit = {},
)

/** The body values written from the calculator when its result is applied; null fields are unchanged. */
data class BodyWrite(
    val sex: Sex? = null,
    val birthDate: LocalDate? = null,
    val heightMillimetres: Int? = null,
    val weightGrams: Int? = null,
    val bodyFatTenthsPercent: Int? = null,
    val bodyDay: LocalDate? = null,
)

/** The writes of the food screens. */
interface FoodActions {
    suspend fun setMode(mode: FoodMode?)
    suspend fun setPlainMeals(meals: List<String>)
    suspend fun freezePastDays()
}

/** The default actions for previews and tests: writes do nothing. */
object NoFoodActions : FoodActions {
    override suspend fun setMode(mode: FoodMode?) = Unit

    override suspend fun setPlainMeals(meals: List<String>) = Unit

    override suspend fun freezePastDays() = Unit
}

/** The actions of [source], used by the app when it passes one FoodSource to BybbApp. */
fun foodActionsFor(source: FoodSource): FoodActions = object : FoodActions {
    override suspend fun setMode(mode: FoodMode?) = source.setMode(mode)

    override suspend fun setPlainMeals(meals: List<String>) = source.setPlainMeals(meals)

    override suspend fun freezePastDays() = source.freezePastDays()
}
