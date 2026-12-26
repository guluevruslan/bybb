package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodCalcScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val profile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 1, 19),
        heightMillimetres = 1680,
    )

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 1, 19), 68000),
        BodyRecord(BodyMetric.FAT, LocalDate(2026, 1, 19), 250),
    )

    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val meals = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    private fun source(language: String): FoodSource = FoodSource(
        mode = flowOf(FoodMode.NORM),
        plainMeals = flowOf(
            if (language == "ru") {
                listOf("Завтрак", "Обед", "Ужин", "Перекус")
            } else {
                listOf("Breakfast", "Lunch", "Dinner", "Snack")
            },
        ),
        norms = flowOf(listOf(norm)),
        mealLists = flowOf(listOf(meals)),
        day = { day -> flowOf(FoodDay(day, emptyList(), null, null, emptyList(), null)) },
        previousDay = { null },
        bodyProfile = flowOf(profile),
        bodyRecords = flowOf(records),
    )

    @Composable
    private fun CalcContent(
        state: FoodState,
        language: String = "ru",
    ) {
        FoodHost(
            state = state,
            source = remember(language) { source(language) },
            actions = NoFoodActions,
            language = language,
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Test
    fun foodCalc() = screenshots(
        name = "food-calc",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETUP).apply {
                openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
                changeCalcGoal("62")
            }
        }
        CalcContent(state)
    }

    @Test
    fun foodCalcHand() = screenshots(
        name = "food-calc-hand",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETUP).apply {
                openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
                selectCalcSource(CalcSource.HAND)
                changeCalcGoal("62")
            }
        }
        CalcContent(state)
    }

    @Test
    fun foodCalcEn() = screenshots(
        name = "food-calc-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val state = remember {
            FoodState(screen = FoodScreen.SETUP).apply {
                openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
                changeCalcGoal("62")
            }
        }
        CalcContent(state, language = "en")
    }
}
