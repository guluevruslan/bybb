package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.components.InfoSheet
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodDishScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val usualNorm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val mainMeals = MealList("ml1", "Main", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    private val dishNutrients = Nutrients(404, 204, 89, 0)

    @Composable
    private fun SheetContent(sheetFactory: () -> AmountSheet) {
        val state = remember {
            FoodState().apply {
                openAdd(today, "Завтрак")
                showAmount(sheetFactory())
            }
        }
        val source = remember {
            FoodSource(
                mode = flowOf(FoodMode.NORM),
                plainMeals = flowOf(listOf("Завтрак", "Обед", "Ужин", "Перекус")),
                norms = flowOf(listOf(usualNorm)),
                mealLists = flowOf(listOf(mainMeals)),
                day = { date -> flowOf(FoodDay(date, emptyList(), null, null, emptyList(), null)) },
                previousDay = { null },
            )
        }
        FoodHost(
            state = state,
            source = source,
            actions = NoFoodActions,
            language = "ru",
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Composable
    private fun EditorContent(stateFactory: () -> FoodState) {
        val state = remember { stateFactory() }
        val source = remember {
            FoodSource(
                mode = flowOf(FoodMode.NORM),
                plainMeals = flowOf(listOf("Завтрак", "Обед", "Ужин", "Перекус")),
                norms = flowOf(listOf(usualNorm)),
                mealLists = flowOf(listOf(mainMeals)),
                day = { date -> flowOf(FoodDay(date, emptyList(), null, null, emptyList(), null)) },
                previousDay = { null },
            )
        }
        FoodHost(
            state = state,
            source = source,
            actions = NoFoodActions,
            language = "ru",
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    private fun sheet(
        units: List<FoodUnit>,
        amount: Int,
        unitKind: FoodUnitKind,
        countText: String,
        servings: Int? = null,
        cookedWeight: Int? = null,
    ): AmountSheet = AmountSheet(
        day = today,
        meal = "Завтрак",
        ref = "dish:1",
        name = "Жаркое",
        nutrients = dishNutrients,
        units = units,
        unitKind = unitKind,
        countText = countText,
        dishServings = servings,
        dishCookedWeight = cookedWeight,
    )

    private fun partUnits(): List<FoodUnit> = listOf(FoodUnit(FoodUnitKind.PART, 3750), FoodUnit.GRAM)

    @Test
    fun foodDishYieldEditor(): Unit = screenshots(
        name = "food-dish-yield",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        EditorContent {
            FoodState().apply {
                openOwnDish(null, "Жаркое")
                showOwnPartSearch()
                addOwnPart(
                    ref = "beef-lean-raw",
                    title = "Говядина, сырая",
                    nutrients = Nutrients(1300, 208, 45, 0),
                    units = listOf(FoodUnit.GRAM),
                    language = "ru",
                )
                changeOwnPartAmount(0, "500")
                showOwnPartSearch()
                addOwnPart(
                    ref = "potato-raw",
                    title = "Картофель, сырой",
                    nutrients = Nutrients(770, 20, 1, 175),
                    units = listOf(FoodUnit.GRAM),
                    language = "ru",
                )
                changeOwnPartAmount(1, "400")
                changeOwnWeight("3000")
                changeOwnServings("8")
            }
        }
    }

    @Test
    fun foodDishSheetServingsOnly(): Unit = screenshots(
        name = "food-dish-sheet-servings",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            sheet(
                units = partUnits(),
                amount = 3750,
                unitKind = FoodUnitKind.PART,
                countText = "1",
                servings = 8,
            )
        }
    }

    @Test
    fun foodDishSheetWeightOnly(): Unit = screenshots(
        name = "food-dish-sheet-weight",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            sheet(
                units = listOf(FoodUnit.GRAM),
                amount = 1000,
                unitKind = FoodUnitKind.GRAM,
                countText = "100",
                cookedWeight = 30000,
            )
        }
    }

    @Test
    fun foodDishSheetBoth(): Unit = screenshots(
        name = "food-dish-sheet-both",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        SheetContent {
            sheet(
                units = partUnits(),
                amount = 3750,
                unitKind = FoodUnitKind.PART,
                countText = "1",
                servings = 8,
                cookedWeight = 30000,
            )
        }
    }

    @Test
    fun foodDishSheetNothing(): Unit = screenshots(
        name = "food-dish-sheet-nothing",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            sheet(
                units = listOf(FoodUnit(FoodUnitKind.WHOLE, 30000), FoodUnit.GRAM),
                amount = 1000,
                unitKind = FoodUnitKind.GRAM,
                countText = "100",
            )
        }
    }

    @Test
    fun foodDishInfo(): Unit = screenshots(
        name = "food-dish-info",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        InfoSheet(topic = InfoTopic.DISH_YIELD, onClose = {})
    }
}
