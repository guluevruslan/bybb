package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.testing.FoodDiaryScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.emptyFoodDay
import io.github.guluevruslan.bybb.ui.testing.foodEntry
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test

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
        unit: FoodUnitKind? = null,
        state: String? = null,
    ): FoodLogEntry = foodEntry(
        id = id,
        day = day,
        meal = meal,
        name = name,
        amount = amount,
        kcalTenths = kcalTenths,
        proteinTenths = proteinTenths,
        fatTenths = fatTenths,
        carbsTenths = carbsTenths,
        position = position,
        foodRef = foodRef,
        unit = unit,
        state = state,
    )

    private fun emptyDay(day: LocalDate) = emptyFoodDay(day)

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
            "b1", today, "Завтрак", "Омлет с сыром", grams(160), 1720, 75, 63, 12,
            position = 0,
        ),
        entry(
            "b2", today, "Завтрак", "Хлеб цельнозерновой", grams(40), 3700, 100, 75, 500,
            position = 1, foodRef = "cheese-gouda",
        ),
        entry(
            "b3", today, "Завтрак", "Кофе с молоком", grams(200), 350, 75, 65, 50,
            position = 2, foodRef = "coffee",
        ),
    )

    private val lunchEntries = listOf(
        entry(
            "l1", today, "Обед", "Лосось запечённый", grams(150), 2000, 220, 100, 0,
            position = 0,
        ),
        entry(
            "l2", today, "Обед", "Гречка варёная", grams(180), 1000, 22, 6, 167,
            position = 1,
        ),
        entry(
            "l3", today, "Обед", "Овощной салат", grams(200), 750, 85, 5, 150,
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
            entry("p1", yesterday, "Ужин", "Лосось запечённый", grams(150), 2000, 220, 100, 0),
            entry("p2", yesterday, "Ужин", "Гречка", grams(180), 1000, 22, 6, 167, position = 1),
            entry("p3", yesterday, "Ужин", "Овощной салат", grams(200), 750, 85, 5, 150, position = 2),
            entry("p0", yesterday, "Перекус", "Протеин порошковый", grams(50), 3600, 400, 40, 100),
            entry("p4", yesterday, "Перекус", "Яблоко", grams(180), 520, 5, 2, 138, position = 1),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val plainDay = FoodDay(
        day = today,
        entries = breakfastEntries + lunchEntries,
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val pastDay = FoodDay(
        day = yesterday,
        entries = listOf(
            entry("a1", yesterday, "Завтрак", "Каша овсяная", grams(250), 800, 41, 32, 132),
            entry("a2", yesterday, "Завтрак", "Хлеб цельнозерновой", grams(40), 3125, 66, 92, 233, 1),
            entry("a3", yesterday, "Обед", "Борщ", grams(300), 470, 38, 5, 38),
            entry("a4", yesterday, "Обед", "Куриная грудка запечённая", grams(150), 1667, 300, 80, 0, 1),
            entry("a5", yesterday, "Обед", "Гречка варёная", grams(180), 1000, 44, 6, 167, 2),
            entry("a6", yesterday, "Ужин", "Лосось запечённый", grams(150), 2000, 201, 167, 0),
            entry("a7", yesterday, "Ужин", "Овощной салат", grams(200), 785, 26, 23, 46, 1),
        ),
        choice = null,
        meals = listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
        skippedMeals = emptyList(),
        saved = null,
    )

    private val englishDay = FoodDay(
        day = today,
        entries = listOf(
            entry("e1", today, "Breakfast", "Cheese omelette", grams(160), 1720, 75, 63, 12),
            entry(
                "e2", today, "Breakfast", "Wholegrain bread", grams(40), 3700, 100, 75, 500,
                position = 1, foodRef = "cheese-gouda",
            ),
            entry("e3", today, "Breakfast", "Coffee with milk", grams(200), 350, 75, 65, 50, 2, "coffee"),
            entry("e4", today, "Lunch", "Baked salmon", grams(150), 2000, 220, 100, 0),
            entry("e5", today, "Lunch", "Buckwheat", grams(180), 1000, 22, 6, 167, 1),
            entry("e6", today, "Lunch", "Vegetable salad", grams(200), 750, 85, 5, 150, 2),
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
            entry("f1", yesterday, "Dinner", "Baked salmon", grams(150), 2000, 220, 100, 0),
            entry("f2", yesterday, "Dinner", "Buckwheat", grams(180), 1000, 22, 6, 167, 1),
            entry("f3", yesterday, "Dinner", "Vegetable salad", grams(200), 750, 85, 5, 150, 2),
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
            entry("q1", dayBefore, "Второй обед", "Борщ", grams(300), 500, 200, 100, 500),
            entry(
                "q2",
                dayBefore,
                "Второй обед",
                "Хлеб цельнозерновой",
                grams(40),
                3125,
                80,
                50,
                480,
                1,
                "cheese-gouda",
            ),
            entry("q3", dayBefore, "Второй обед", "Куриная грудка", grams(150), 1650, 300, 36, 0, 2),
            entry("q4", dayBefore, "Перекус", "Миндаль", grams(30), 5790, 211, 499, 216),
            entry("q5", dayBefore, "Перекус", "Банан", grams(120), 890, 11, 3, 228, 1),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val overDay = FoodDay(
        day = today,
        entries = listOf(
            entry("o1", today, "Завтрак", "Омлет с сыром", grams(200), 1500, 90, 100, 15),
            entry("o2", today, "Завтрак", "Хлеб цельнозерновой", grams(60), 3000, 150, 100, 400, 1, "cheese-gouda"),
            entry("o3", today, "Завтрак", "Кофе с молоком", grams(300), 502, 47, 36, 20, 2, "coffee"),
            entry("o4", today, "Обед", "Лосось запечённый", grams(200), 2000, 225, 80, 0),
            entry("o5", today, "Обед", "Гречка варёная", grams(180), 1000, 23, 6, 167, 1),
            entry("o6", today, "Обед", "Овощной салат", grams(200), 704, 31, 1, 250, 2),
            entry("o7", today, "Ужин", "Стейк", grams(200), 2500, 250, 119, 0),
            entry("o8", today, "Ужин", "Картофель", grams(200), 709, 17, 11, 250, 1),
            entry("o9", today, "Перекус", "Протеин порошковый", grams(50), 3600, 400, 40, 100),
            entry("o10", today, "Перекус", "Банан", grams(120), 1108, 43, 8, 408, 1),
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
            onCalendar = {},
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
        FoodDiaryScreenshotContent(
            mode = mode,
            day = day,
            previous = previous,
            today = today,
            language = language,
            norm = norm,
            mealLists = mealLists,
            stateFactory = stateFactory,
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
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.PHONE360),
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
    fun foodDayUnits() = screenshots(
        name = "food-day-units",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.PHONE360,
            TestScreen.BIG_FONT,
        ),
    ) {
        DiaryContent(
            mode = FoodMode.NORM,
            day = FoodDay(
                day = today,
                entries = listOf(
                    entry(
                        "u1", today, "Завтрак", "Яйцо куриное", grams(110), 1430, 126, 95, 7,
                        foodRef = "egg", unit = FoodUnitKind.PIECE,
                    ),
                    entry(
                        "u2", today, "Завтрак", "Овсянка на воде", grams(200), 710, 25, 15, 120,
                        position = 1,
                    ),
                    entry(
                        "u3", today, "Обед", "Гречка варёная", grams(180), 1000, 22, 6, 167,
                    ),
                    entry(
                        "u4", today, "Обед", "Куриная грудка запечённая", grams(150), 1667, 300, 80, 0,
                        position = 1,
                    ),
                ),
                choice = null,
                meals = null,
                skippedMeals = emptyList(),
                saved = null,
            ),
            previous = usualPrevious,
            norm = usualNorm,
            mealLists = listOf(usualMealList),
            stateFactory = {
                FoodState().apply {
                    toggleMealOpen("Завтрак")
                    toggleMealOpen("Обед")
                }
            },
        )
    }

    @Test
    fun foodDayPlain() = screenshots(
        name = "food-day-plain",
        screens = plainScreens + TestScreen.NORMAL,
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
    fun foodDayBrand() = screenshots(
        name = "food-day-brand",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val brandDay = FoodDay(
            day = today,
            entries = listOf(
                entry(
                    "br1", today, "Завтрак", "Кетчуп", grams(100), 1145, 10, 1, 274,
                    position = 0, foodRef = "own:1", state = "Heinz",
                ),
                entry(
                    "br2", today, "Завтрак", "Яйцо", grams(100), 1550, 126, 106, 11,
                    position = 1, foodRef = "egg-boiled", state = "варёное",
                ),
            ),
            choice = null,
            meals = null,
            skippedMeals = emptyList(),
            saved = null,
        )
        DiaryContent(
            mode = FoodMode.NORM,
            day = brandDay,
            previous = null,
            norm = usualNorm,
            mealLists = listOf(usualMealList),
            stateFactory = {
                FoodState().apply { toggleMealOpen("Завтрак") }
            },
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

    private val addPreviousBreakfast = FoodDay(
        day = yesterday,
        entries = listOf(
            entry("ab1", yesterday, "Завтрак", "Овсянка на молоке", grams(250), 1020, 40, 30, 130),
            entry("ab2", yesterday, "Завтрак", "Банан", grams(120), 890, 11, 3, 228, position = 1),
            entry("ab3", yesterday, "Завтрак", "Кофе с молоком", grams(200), 350, 75, 65, 50, 2, "coffee"),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val pickedDay = FoodDay(
        day = today,
        entries = listOf(
            entry("pk1", today, "Завтрак", "Яйцо", grams(100), 1550, 126, 106, 11, 0, "egg-boiled"),
            entry("pk2", today, "Завтрак", "Хлеб цельнозерновой", grams(40), 3700, 100, 75, 500, 1),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val editDay = FoodDay(
        day = today,
        entries = listOf(
            entry("ed1", today, "Завтрак", "Омлет с сыром", grams(160), 1720, 75, 63, 12),
            entry("ed2", today, "Завтрак", "Яйцо", grams(100), 1550, 126, 106, 11, 1, "egg-boiled"),
            entry("ed3", today, "Завтрак", "Кофе чёрный", grams(200), 1, 1, 0, 0, 2, "coffee"),
        ),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    @Composable
    private fun AddContent(
        day: FoodDay,
        previous: FoodDay?,
        language: String = "ru",
        hasNorm: Boolean = true,
        products: List<OwnProduct> = emptyList(),
        dishes: List<Dish> = emptyList(),
        stateFactory: () -> FoodState,
    ) {
        val state = remember { stateFactory() }
        val plain = if (language == "ru") {
            listOf("Завтрак", "Обед", "Ужин", "Перекус")
        } else {
            listOf("Breakfast", "Lunch", "Dinner", "Snack")
        }
        val mealList = if (language == "ru") {
            usualMealList
        } else {
            MealList("ml1", "Main", listOf("Breakfast", "Lunch", "Dinner", "Snack"))
        }
        val norm = if (hasNorm) usualNorm.copy(name = if (language == "ru") "Обычная" else "Norm") else null
        val source = remember(day, previous, language, hasNorm, products, dishes) {
            FoodSource(
                mode = flowOf(if (hasNorm) FoodMode.NORM else FoodMode.PLAIN),
                plainMeals = flowOf(plain),
                norms = flowOf(listOfNotNull(norm)),
                mealLists = flowOf(if (hasNorm) listOf(mealList) else emptyList()),
                products = flowOf(products),
                dishes = flowOf(dishes),
                day = { date ->
                    flowOf(
                        when {
                            date == day.day -> day
                            previous != null && date == previous.day -> previous
                            else -> emptyDay(date)
                        },
                    )
                },
                previousDay = { date -> if (date == day.day) previous?.day else null },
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

    @Test
    fun foodAdd() = screenshots(
        name = "food-add",
        screens = TestScreen.entries,
    ) {
        AddContent(
            day = emptyDay(today),
            previous = addPreviousBreakfast,
            stateFactory = { FoodState().apply { openAdd(today, "Завтрак") } },
        )
    }

    @Test
    fun foodAddPicked() = screenshots(
        name = "food-add-picked",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        AddContent(
            day = pickedDay,
            previous = addPreviousBreakfast,
            stateFactory = { FoodState().apply { openAdd(today, "Завтрак") } },
        )
    }

    @Test
    fun foodEdit() = screenshots(
        name = "food-edit",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        AddContent(
            day = editDay,
            previous = addPreviousBreakfast,
            stateFactory = { FoodState().apply { openAdd(today, "Завтрак") } },
        )
    }

    @Test
    fun foodSearch() = screenshots(
        name = "food-search",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    changeAddQuery("рис")
                }
            },
        )
    }

    @Test
    fun foodSearchNothingFound() = screenshots(
        name = "food-search-nothing-found",
        screens = listOf(TestScreen.NORMAL),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    changeAddQuery("кимчи")
                }
            },
        )
    }

    @Test
    fun foodSearchOwnAndBuiltIn() = screenshots(
        name = "food-search-own",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val products = remember {
            listOf(
                OwnProduct(
                    id = "own:1",
                    name = "Плесень сырная выдержанная с грецким орехом",
                    nutrients = Nutrients(3531, 214, 287, 23),
                    brand = "Heinz",
                ),
            )
        }
        val dishes = remember {
            listOf(
                Dish(
                    id = "dish:1",
                    name = "Плесень с орехами",
                    totalWeight = null,
                    parts = listOf(
                        DishPart(
                            "own:1",
                            "Плесень сырная выдержанная с грецким орехом Heinz",
                            1000,
                            Nutrients(3531, 214, 287, 23),
                        ),
                    ),
                ),
            )
        }
        AddContent(
            day = emptyDay(today),
            previous = null,
            products = products,
            dishes = dishes,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    changeAddQuery("плесень")
                }
            },
        )
    }

    @Test
    fun foodSearchTwoBrands() = screenshots(
        name = "food-search-two-brands",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW),
    ) {
        val products = remember {
            listOf(
                OwnProduct(
                    id = "own:1",
                    name = "Кетчуп",
                    nutrients = Nutrients(1145, 10, 1, 274),
                    brand = "Heinz",
                ),
                OwnProduct(
                    id = "own:2",
                    name = "Кетчуп",
                    nutrients = Nutrients(912, 8, 0, 220),
                    brand = "Махеевъ",
                ),
            )
        }
        AddContent(
            day = emptyDay(today),
            previous = null,
            products = products,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    changeAddQuery("кетчуп")
                }
            },
        )
    }

    @Test
    fun foodSearchLongBrand() = screenshots(
        name = "food-search-long-brand",
        screens = listOf(TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val products = remember {
            listOf(
                OwnProduct(
                    id = "own:1",
                    name = "Кетчуп томатный с базиликом и оливковым маслом",
                    nutrients = Nutrients(1145, 10, 1, 274),
                    brand = "Heinz Tomato",
                ),
            )
        }
        AddContent(
            day = emptyDay(today),
            previous = null,
            products = products,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    changeAddQuery("кетчуп")
                }
            },
        )
    }

    @Test
    fun foodAmountGrams() = screenshots(
        name = "food-amount-grams",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Завтрак")
                    showAmount(
                        newAmountSheet(
                            day = today,
                            meal = "Завтрак",
                            ref = "buckwheat",
                            name = "Гречка",
                            state = "варёная",
                            nutrients = Nutrients(920, 34, 6, 199),
                            units = listOf(FoodUnit.GRAM),
                            amount = 1000,
                            language = "ru",
                        ),
                    )
                }
            },
        )
    }

    /** Macros without a norm: the longest rows on the narrow, the user's and the big font screen. */
    private val plainScreens = listOf(
        TestScreen.NARROW,
        TestScreen.PHONE360,
        TestScreen.NORMAL_DARK,
        TestScreen.BIG_FONT,
    )

    @Test
    fun foodPlainAmount() = screenshots(
        name = "food-plain-amount",
        screens = plainScreens,
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            hasNorm = false,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    showAmount(
                        newAmountSheet(
                            day = today,
                            meal = "Обед",
                            ref = "cucumber",
                            name = "Огурец",
                            state = null,
                            nutrients = Nutrients(150, 8, 1, 28),
                            units = listOf(FoodUnit.GRAM, FoodUnit(FoodUnitKind.PIECE, 1200)),
                            amount = 1200,
                            language = "ru",
                        ),
                    )
                }
            },
        )
    }

    @Test
    fun foodPlainAmountEn() = screenshots(
        name = "food-plain-amount-en",
        locale = Locale.ENGLISH,
        screens = plainScreens,
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            language = "en",
            hasNorm = false,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Lunch")
                    showAmount(
                        newAmountSheet(
                            day = today,
                            meal = "Lunch",
                            ref = "cucumber",
                            name = "Cucumber",
                            state = null,
                            nutrients = Nutrients(150, 8, 1, 28),
                            units = listOf(FoodUnit.GRAM, FoodUnit(FoodUnitKind.PIECE, 1200)),
                            amount = 1200,
                            language = "en",
                        ),
                    )
                }
            },
        )
    }

    @Test
    fun foodPlainAdd() = screenshots(
        name = "food-plain-add",
        screens = plainScreens,
    ) {
        AddContent(
            day = pickedDay,
            previous = null,
            hasNorm = false,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Завтрак")
                }
            },
        )
    }

    @Test
    fun foodPlainAddEn() = screenshots(
        name = "food-plain-add-en",
        locale = Locale.ENGLISH,
        screens = plainScreens,
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            language = "en",
            hasNorm = false,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Breakfast")
                }
            },
        )
    }

    @Test
    fun foodAmountEggGrams() = screenshots(
        name = "food-amount-egg-grams",
        screens = listOf(TestScreen.NORMAL),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Завтрак")
                    showAmount(
                        newAmountSheet(
                            day = today,
                            meal = "Завтрак",
                            ref = "egg-boiled",
                            name = "Яйцо",
                            state = "варёное",
                            nutrients = Nutrients(1550, 126, 106, 11),
                            units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
                            amount = 500,
                            language = "ru",
                        ),
                    )
                }
            },
        )
    }

    @Test
    fun foodAmountEggPieces() = screenshots(
        name = "food-amount-egg-pieces",
        screens = listOf(TestScreen.NORMAL),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Завтрак")
                    showAmount(
                        newAmountSheet(
                            day = today,
                            meal = "Завтрак",
                            ref = "egg-boiled",
                            name = "Яйцо",
                            state = "варёное",
                            nutrients = Nutrients(1550, 126, 106, 11),
                            units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
                            amount = 500,
                            language = "ru",
                        ),
                    )
                    selectAmountUnit(FoodUnitKind.PIECE, "ru")
                }
            },
        )
    }

    @Test
    fun foodNumbers() = screenshots(
        name = "food-numbers",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = null,
            stateFactory = {
                FoodState().apply {
                    openAdd(today, "Обед")
                    openNumbers(today, "Обед")
                    changeNumbersProtein("20")
                    changeNumbersFat("10")
                    changeNumbersCarbs("30")
                }
            },
        )
    }

    @Test
    fun foodAddEn() = screenshots(
        name = "food-add-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        AddContent(
            day = emptyDay(today),
            previous = FoodDay(
                day = yesterday,
                entries = listOf(
                    entry("en1", yesterday, "Breakfast", "Oatmeal", grams(250), 1020, 40, 30, 130),
                    entry("en2", yesterday, "Breakfast", "Banana", grams(120), 890, 11, 3, 228, 1),
                ),
                choice = null,
                meals = null,
                skippedMeals = emptyList(),
                saved = null,
            ),
            language = "en",
            stateFactory = { FoodState().apply { openAdd(today, "Breakfast") } },
        )
    }

    private val ruMealLists = listOf(
        MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        MealList("ml2", "Два обеда", listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус")),
    )
    private val fatNorm = Norm(
        id = "n3",
        name = "Высокие жиры",
        color = 0x0B7A4B,
        macros = Macros(140, 85, 175),
        mealListId = "ml1",
        days = NormDays.None,
        taken = 3L,
    )
    private val trainingNorm = unusualNorm.copy(
        days = NormDays.ByTraining(training = true, rest = false),
    )
    private val plainCarbsNorm = unusualNorm.copy(days = NormDays.None)
    private val trainingProgram = Program(
        id = "p1",
        name = "Верх тела",
        color = ProgramColor.MAIN.first(),
        schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null))),
        items = emptyList(),
        lastWorkout = null,
        skippedDays = emptySet(),
    )

    @Composable
    private fun DaySheetContent(
        mode: FoodMode,
        day: FoodDay,
        previous: FoodDay?,
        language: String,
        norms: List<Norm>,
        mealLists: List<MealList>,
        openListId: String?,
        trainingDays: (LocalDate) -> Boolean = { false },
        programs: List<Program> = emptyList(),
    ) {
        val state = remember {
            FoodState().apply { openDaySheet(day.day, choice = null, meals = null, listId = openListId) }
        }
        val plain = if (language == "ru") {
            listOf("Завтрак", "Обед", "Ужин", "Перекус")
        } else {
            listOf("Breakfast", "Lunch", "Dinner", "Snack")
        }
        val source = remember(mode, day, previous, language, norms, mealLists) {
            FoodSource(
                mode = flowOf(mode),
                plainMeals = flowOf(plain),
                norms = flowOf(norms),
                mealLists = flowOf(mealLists),
                trainingDays = flowOf(trainingDays),
                day = { date ->
                    flowOf(
                        when {
                            date == day.day -> day
                            previous != null && date == previous.day -> previous
                            else -> emptyDay(date)
                        },
                    )
                },
                previousDay = { date -> if (date == day.day) previous?.day else null },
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
            programs = remember(programs) { flowOf(programs) },
            workoutHistoryFlow = remember { flowOf(emptyList<HistoryWorkout>()) },
        )
    }

    @Test
    fun foodToday() = screenshots(
        name = "food-today",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        DaySheetContent(
            mode = FoodMode.NORM,
            day = usualDay,
            previous = usualPrevious,
            language = "ru",
            norms = listOf(usualNorm, plainCarbsNorm, fatNorm),
            mealLists = ruMealLists,
            openListId = "ml1",
        )
    }

    @Test
    fun foodTodayTraining() = screenshots(
        name = "food-today-training",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        DaySheetContent(
            mode = FoodMode.NORM,
            day = usualDay,
            previous = usualPrevious,
            language = "ru",
            norms = listOf(usualNorm, trainingNorm),
            mealLists = ruMealLists,
            openListId = "ml2",
            trainingDays = { it == today },
            programs = listOf(trainingProgram),
        )
    }

    @Test
    fun foodTodayEn() = screenshots(
        name = "food-today-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val norm = usualNorm.copy(name = "Norm")
        val highCarbs = plainCarbsNorm.copy(name = "High carbs", mealListId = "ml2")
        DaySheetContent(
            mode = FoodMode.NORM,
            day = englishDay,
            previous = englishPrevious,
            language = "en",
            norms = listOf(norm, highCarbs),
            mealLists = listOf(
                MealList("ml1", "Main", listOf("Breakfast", "Lunch", "Dinner", "Snack")),
                MealList("ml2", "Two lunches", listOf("Breakfast", "Lunch", "Second lunch", "Dinner", "Snack")),
            ),
            openListId = "ml1",
        )
    }
}
