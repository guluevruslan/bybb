package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodScreenshotTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)
    private val dayBefore = LocalDate(2026, 12, 22)

    private fun grams(value: Int): Int = value * 10

    private fun entry(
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
    ): FoodLogEntry = FoodLogEntry(
        id = id,
        day = day,
        meal = meal,
        position = position,
        foodRef = foodRef,
        name = name,
        state = null,
        amount = amount,
        nutrients = Nutrients(kcalTenths, proteinTenths, fatTenths, carbsTenths),
        totals = null,
        createdAt = 0L,
    )

    private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

    private val usualNorm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val usualMealList = MealList("ml1", "Main", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    private val unusualNorm = Norm(
        id = "n2",
        name = "Высокие углеводы",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.EveryDay,
        taken = 2L,
    )

    private val pastMealList = MealList(
        "ml2",
        "Past",
        listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
    )

    private val breakfastEntries = listOf(
        entry(
            "b1", today, "Завтрак", "Омлет с сыром", grams(160), 1720, 940, 1400, 180,
            position = 0,
        ),
        entry(
            "b2", today, "Завтрак", "Хлеб цельнозерновой", grams(40), 3500, 1200, 500, 4500,
            position = 1, foodRef = "cheese-gouda",
        ),
        entry(
            "b3", today, "Завтрак", "Кофе с молоком", grams(200), 350, 100, 150, 500,
            position = 2, foodRef = "coffee",
        ),
    )

    private val lunchEntries = listOf(
        entry(
            "l1", today, "Обед", "Лосось запечённый", grams(150), 2060, 2210, 1230, 0,
            position = 0,
        ),
        entry(
            "l2", today, "Обед", "Гречка варёная", grams(180), 920, 340, 60, 1990,
            position = 1,
        ),
        entry(
            "l3", today, "Обед", "Овощной салат", grams(200), 800, 300, 600, 300,
            position = 2,
        ),
    )

    private val usualDay = FoodDay(
        day = today,
        entries = breakfastEntries + lunchEntries,
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val usualPrevious = FoodDay(
        day = yesterday,
        entries = listOf(
            entry("p1", yesterday, "Ужин", "Лосось запечённый", grams(150), 2060, 2210, 1230, 0),
            entry("p2", yesterday, "Ужин", "Гречка варёная", grams(180), 920, 340, 60, 1990, position = 1),
            entry("p3", yesterday, "Ужин", "Овощной салат", grams(200), 800, 300, 600, 300, position = 2),
            entry("p4", yesterday, "Перекус", "Яблоко", grams(180), 520, 5, 2, 138, position = 0),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val plainDay = FoodDay(
        day = today,
        entries = breakfastEntries + lunchEntries + listOf(
            entry("s1", today, "Перекус", "Яблоко", grams(180), 520),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val pastDay = FoodDay(
        day = yesterday,
        entries = listOf(
            entry("a1", yesterday, "Завтрак", "Каша овсяная", grams(250), 710, 250, 150, 1200),
            entry("a2", yesterday, "Завтрак", "Хлеб цельнозерновой", grams(40), 3500, 1200, 500, 4500, 1),
            entry("a3", yesterday, "Обед", "Борщ", grams(300), 500, 200, 500, 500),
            entry("a4", yesterday, "Обед", "Куриная грудка запечённая", grams(150), 1650, 3100, 360, 0, 1),
            entry("a5", yesterday, "Обед", "Гречка варёная", grams(180), 920, 340, 60, 1990, 2),
            entry("a6", yesterday, "Ужин", "Лосось запечённый", grams(150), 2060, 2210, 1230, 0),
            entry("a7", yesterday, "Ужин", "Овощной салат", grams(200), 750, 300, 600, 300, 1),
        ),
        choice = null,
        meals = listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
        skippedMeals = emptyList(),
        saved = null,
    )

    private val englishDay = FoodDay(
        day = today,
        entries = listOf(
            entry("e1", today, "Breakfast", "Cheese omelette", grams(160), 1720, 940, 1400, 180),
            entry(
                "e2", today, "Breakfast", "Wholegrain bread", grams(40), 3500, 1200, 500, 4500,
                position = 1, foodRef = "cheese-gouda",
            ),
            entry("e3", today, "Breakfast", "Coffee with milk", grams(200), 350, 100, 150, 500, 2, "coffee"),
            entry("e4", today, "Lunch", "Baked salmon", grams(150), 2060, 2210, 1230, 0),
            entry("e5", today, "Lunch", "Buckwheat", grams(180), 920, 340, 60, 1990, 1),
            entry("e6", today, "Lunch", "Vegetable salad", grams(200), 800, 300, 600, 300, 2),
            entry("e7", today, "Snack", "Apple", grams(180), 520),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val englishPrevious = FoodDay(
        day = yesterday,
        entries = listOf(
            entry("f1", yesterday, "Dinner", "Baked salmon", grams(150), 2060, 2210, 1230, 0),
            entry("f2", yesterday, "Dinner", "Buckwheat", grams(180), 920, 340, 60, 1990, 1),
            entry("f3", yesterday, "Dinner", "Vegetable salad", grams(200), 800, 300, 600, 300, 2),
            entry("f4", yesterday, "Snack", "Apple", grams(180), 520, 5, 2, 138),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val pastPrevious = FoodDay(
        day = dayBefore,
        entries = listOf(
            entry("q1", dayBefore, "Второй обед", "Борщ", grams(300), 500, 200, 500, 500),
            entry("q2", dayBefore, "Второй обед", "Хлеб цельнозерновой", grams(40), 3500, 1200, 500, 4500, 1),
            entry("q3", dayBefore, "Второй обед", "Куриная грудка", grams(150), 1650, 3100, 360, 0, 2),
            entry("q4", dayBefore, "Перекус", "Миндаль", grams(30), 5790, 2110, 4990, 2160),
            entry("q5", dayBefore, "Перекус", "Банан", grams(120), 890, 110, 30, 2280, 1),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val overDay = FoodDay(
        day = today,
        entries = breakfastEntries + lunchEntries + listOf(
            entry("d1", today, "Ужин", "Стейк", grams(200), 2340, 2790, 1270, 0),
            entry("d2", today, "Ужин", "Картофель", grams(200), 860, 170, 10, 2000, 1),
            entry("s1", today, "Перекус", "Орехи", grams(100), 5790, 2110, 4990, 2160),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    @Composable
    private fun FoodContent(screen: FoodScreen, language: String) {
        val source = remember { FoodSource() }
        val state = remember {
            if (screen == FoodScreen.FIRST) {
                FoodState()
            } else {
                FoodState().apply { openMeals(emptyList(), language, FoodScreen.FIRST) }
            }
        }
        FoodHost(
            state = state,
            source = source,
            actions = NoFoodActions,
            language = language,
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Composable
    private fun DiaryContent(
        mode: FoodMode,
        day: FoodDay,
        previous: FoodDay?,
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
                            else -> emptyDay(date)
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
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Test
    fun foodFirstRu() = screenshots("food-first-ru") {
        FoodContent(FoodScreen.FIRST, "ru")
    }

    @Test
    fun foodFirstLargeRu() = screenshots(
        name = "food-first-large-ru",
        screens = listOf(TestScreen.BIG_FONT),
    ) {
        FoodContent(FoodScreen.FIRST, "ru")
    }

    @Test
    fun foodMealsRu() = screenshots("food-meals-ru") {
        FoodContent(FoodScreen.MEALS, "ru")
    }

    @Test
    fun foodMealsEn() = screenshots(
        name = "food-meals-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        FoodContent(FoodScreen.MEALS, "en")
    }

    @Test
    fun foodDay() = screenshots(
        name = "food-day",
        screens = TestScreen.entries,
    ) {
        DiaryContent(
            mode = FoodMode.NORM,
            day = usualDay,
            previous = usualPrevious,
            norm = usualNorm,
            mealLists = listOf(usualMealList),
        )
    }

    @Test
    fun foodDayOpen() = screenshots(
        name = "food-day-open",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        DiaryContent(
            mode = FoodMode.NORM,
            day = usualDay,
            previous = usualPrevious,
            norm = usualNorm,
            mealLists = listOf(usualMealList),
            stateFactory = {
                FoodState().apply { toggleMealOpen("Завтрак") }
            },
        )
    }

    @Test
    fun foodDayPlain() = screenshots(
        name = "food-day-plain",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        DiaryContent(
            mode = FoodMode.PLAIN,
            day = plainDay,
            previous = usualPrevious,
        )
    }

    @Test
    fun foodDayPlainEn() = screenshots(
        name = "food-day-plain-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        DiaryContent(
            mode = FoodMode.PLAIN,
            day = englishDay,
            previous = englishPrevious,
            language = "en",
        )
    }

    @Test
    fun foodPast() = screenshots(
        name = "food-past",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        DiaryContent(
            mode = FoodMode.NORM,
            day = pastDay,
            previous = pastPrevious,
            norm = unusualNorm,
            mealLists = listOf(pastMealList),
            stateFactory = {
                FoodState().apply { goPrevious(today) }
            },
        )
    }

    @Test
    fun foodOver() = screenshots(
        name = "food-over",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        DiaryContent(
            mode = FoodMode.NORM,
            day = overDay,
            previous = usualPrevious,
            norm = usualNorm,
            mealLists = listOf(usualMealList),
        )
    }
}
