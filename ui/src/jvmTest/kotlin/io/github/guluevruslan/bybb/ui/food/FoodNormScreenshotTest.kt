package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class FoodNormScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val usual = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val carbs = Norm(
        id = "n2",
        name = "Высокие углеводы",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
        taken = 2L,
    )

    private val fat = Norm(
        id = "n3",
        name = "Высокие жиры",
        color = 0x0B7A4B,
        macros = Macros(140, 85, 175),
        mealListId = "ml1",
        days = NormDays.Weekdays(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
        taken = 3L,
    )

    private val usualMeals = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
    private val twoLunches = MealList(
        "ml2",
        "Два обеда",
        listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
    )

    private val englishMeals = listOf(
        MealList("ml1", "Regular", listOf("Breakfast", "Lunch", "Dinner", "Snack")),
        MealList(
            "ml2",
            "Two lunches",
            listOf("Breakfast", "Lunch", "Second lunch", "Dinner", "Snack"),
        ),
    )

    private val englishCarbs = Norm(
        id = "n2",
        name = "High carbs",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
        taken = 2L,
    )

    private val curd = OwnProduct(
        id = "own:1",
        name = "Творог домашний",
        nutrients = Nutrients(1490, 140, 90, 30),
    )

    private fun source(
        mode: FoodMode?,
        norms: List<Norm>,
        lists: List<MealList>,
        products: List<OwnProduct> = emptyList(),
        language: String = "ru",
        trainingDays: (LocalDate) -> Boolean = { false },
    ): FoodSource = FoodSource(
        mode = flowOf(mode),
        plainMeals = flowOf(
            if (language == "ru") {
                listOf("Завтрак", "Обед", "Ужин", "Перекус")
            } else {
                listOf("Breakfast", "Lunch", "Dinner", "Snack")
            },
        ),
        norms = flowOf(norms),
        mealLists = flowOf(lists),
        trainingDays = flowOf(trainingDays),
        products = flowOf(products),
        day = { day -> flowOf(FoodDay(day, emptyList(), null, null, emptyList(), null)) },
        previousDay = { null },
    )

    @Composable
    private fun NormContent(
        state: FoodState,
        source: FoodSource,
        language: String = "ru",
        day: LocalDate = today,
    ) {
        FoodHost(
            state = state,
            source = source,
            actions = NoFoodActions,
            language = language,
            today = day,
            onMessage = {},
            onCalendar = {},
        )
    }

    @Test
    fun foodSetNorm() = screenshots(
        name = "food-set-norm",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember { FoodState(screen = FoodScreen.SETUP) }
        val src = remember { source(null, emptyList(), emptyList()) }
        NormContent(state, src)
    }

    @Test
    fun foodNorm() = screenshots(
        name = "food-norm",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        val state = remember {
            FoodState().apply { openNormEdit(carbs, NormOrigin.SETTINGS) }
        }
        val src = remember { source(FoodMode.NORM, listOf(usual, carbs), listOf(usualMeals, twoLunches)) }
        NormContent(state, src)
    }

    @Test
    fun foodNormEn() = screenshots(
        name = "food-norm-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val state = remember {
            FoodState().apply { openNormEdit(englishCarbs, NormOrigin.SETTINGS) }
        }
        val src = remember {
            source(FoodMode.NORM, listOf(usual.copy(name = "Regular"), englishCarbs), englishMeals, language = "en")
        }
        NormContent(state, src, language = "en")
    }

    @Test
    fun foodRegime() = screenshots(
        name = "food-regime",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETTINGS).apply {
                openMealListEdit(twoLunches, MealListOrigin.SETTINGS)
            }
        }
        val src = remember { source(FoodMode.NORM, listOf(usual), listOf(usualMeals, twoLunches)) }
        NormContent(state, src)
    }

    @Test
    fun foodSetPlan() = screenshots(
        name = "food-set-plan",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember { FoodState(screen = FoodScreen.SETUP_CHECK) }
        val src = remember { source(null, listOf(usual), listOf(usualMeals)) }
        NormContent(state, src)
    }

    @Test
    fun foodSettings() = screenshots(
        name = "food-settings",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        val state = remember { FoodState(screen = FoodScreen.SETTINGS) }
        val src = remember {
            source(
                mode = FoodMode.PLAIN,
                norms = listOf(usual, carbs, fat),
                lists = listOf(usualMeals, twoLunches),
                products = listOf(curd),
            )
        }
        NormContent(state, src)
    }

    @Test
    fun foodSettingsNoNorms() = screenshots(
        name = "food-settings-no-norms",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        val state = remember { FoodState(screen = FoodScreen.SETTINGS) }
        val src = remember {
            source(
                mode = FoodMode.PLAIN,
                norms = emptyList(),
                lists = emptyList(),
                products = listOf(curd),
            )
        }
        NormContent(state, src)
    }

    @Test
    fun foodDaysWeek() = screenshots(
        name = "food-days-week",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        val state = remember {
            FoodState().apply {
                openNormEdit(carbs, NormOrigin.SETTINGS)
                norm.openScheduleSheet()
            }
        }
        val src = remember { source(FoodMode.NORM, listOf(usual, carbs, fat), listOf(usualMeals, twoLunches)) }
        NormContent(state, src)
    }

    @Test
    fun foodDaysTraining() = screenshots(
        name = "food-days-training",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        val saturday = LocalDate(2026, 12, 26)
        val state = remember {
            FoodState().apply {
                openNormEdit(carbs, NormOrigin.SETTINGS)
                norm.openScheduleSheet()
                norm.selectScheduleKind(ScheduleOptionKind.BY_TRAINING)
                norm.toggleScheduleTraining()
            }
        }
        val src = remember {
            source(
                mode = FoodMode.NORM,
                norms = listOf(usual, carbs, fat),
                lists = listOf(usualMeals, twoLunches),
                trainingDays = { day -> day.dayOfWeek == DayOfWeek.FRIDAY },
            )
        }
        NormContent(state, src, day = saturday)
    }

    @Test
    fun foodDaysDates() = screenshots(
        name = "food-days-dates",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState().apply {
                openNormEdit(carbs, NormOrigin.SETTINGS)
                norm.openScheduleSheet()
                norm.selectScheduleKind(ScheduleOptionKind.DATES)
                norm.toggleScheduleDate(LocalDate(2027, 1, 7), today)
                norm.toggleScheduleDate(LocalDate(2027, 1, 14), today)
                norm.toggleScheduleDate(LocalDate(2027, 1, 21), today)
            }
        }
        val src = remember { source(FoodMode.NORM, listOf(usual, carbs, fat), listOf(usualMeals, twoLunches)) }
        NormContent(state, src)
    }

    @Test
    fun foodDaysClash() = screenshots(
        name = "food-days-clash",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState().apply {
                openNewNorm(NormOrigin.SETTINGS, "ml1", firstNorm = false, usedColors = listOf(usual.color))
                norm.changeName("Тренировка")
                norm.changeProtein("140")
                norm.changeFat("55")
                norm.changeCarbs("320")
                norm.openScheduleSheet()
                norm.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
                norm.toggleScheduleWeekday(DayOfWeek.MONDAY)
                norm.toggleScheduleWeekday(DayOfWeek.WEDNESDAY)
                norm.finishSchedule()
                norm.openClash()
            }
        }
        val src = remember { source(FoodMode.NORM, listOf(usual), listOf(usualMeals)) }
        NormContent(state, src)
    }

    @Test
    fun foodDaysWeekEn() = screenshots(
        name = "food-days-week-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val state = remember {
            FoodState().apply {
                openNormEdit(englishCarbs, NormOrigin.SETTINGS)
                norm.openScheduleSheet()
            }
        }
        val src = remember {
            source(
                mode = FoodMode.NORM,
                norms = listOf(
                    usual.copy(name = "Regular"),
                    englishCarbs,
                    fat.copy(name = "High fat"),
                ),
                lists = englishMeals,
                language = "en",
            )
        }
        NormContent(state, src, language = "en")
    }
}
