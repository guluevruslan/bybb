package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.food.FoodHost
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.FoodState
import io.github.guluevruslan.bybb.ui.food.NoFoodActions
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

internal fun foodEntry(
    id: String,
    day: LocalDate,
    meal: String,
    name: String,
    amount: Int,
    kcalTenths: Int,
    proteinTenths: Int? = null,
    fatTenths: Int? = null,
    carbsTenths: Int? = null,
    position: Int = 0,
    foodRef: String? = null,
    unit: FoodUnitKind? = null,
    state: String? = null,
): FoodLogEntry = FoodLogEntry(
    id = id,
    day = day,
    meal = meal,
    position = position,
    foodRef = foodRef,
    name = name,
    state = state,
    amount = amount,
    nutrients = Nutrients(kcalTenths, proteinTenths, fatTenths, carbsTenths),
    totals = null,
    createdAt = 0L,
    unit = unit,
)

internal fun emptyFoodDay(day: LocalDate) =
    FoodDay(day, emptyList(), null, null, emptyList(), null)

@Composable
internal fun FoodDiaryScreenshotContent(
    mode: FoodMode,
    day: FoodDay,
    previous: FoodDay?,
    today: LocalDate,
    language: String = "ru",
    norm: Norm? = null,
    mealLists: List<MealList> = emptyList(),
    stateFactory: () -> FoodState = { FoodState() },
) {
    val state = remember { stateFactory() }
    val plain = if (language == "ru") {
        listOf("Завтрак", "Обед", "Ужин", "Перекус")
    } else {
        listOf("Breakfast", "Lunch", "Dinner", "Snack")
    }
    val source = remember {
        FoodSource(
            mode = flowOf(mode),
            plainMeals = flowOf(plain),
            norms = flowOf(listOfNotNull(norm)),
            mealLists = flowOf(mealLists),
            day = { date ->
                flowOf(
                    when {
                        date == day.day -> day
                        previous != null && date == previous.day -> previous
                        else -> emptyFoodDay(date)
                    },
                )
            },
            previousDay = { date ->
                if (date == day.day) previous?.day else null
            },
        )
    }
    FoodHost(
        state = state,
        source = source,
        actions = NoFoodActions,
        language = language,
        today = today,
        onMessage = {},
        onCalendar = {},
    )
}
