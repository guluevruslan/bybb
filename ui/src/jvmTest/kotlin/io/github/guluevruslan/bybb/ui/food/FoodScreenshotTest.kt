package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test

class FoodScreenshotTest {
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
}
