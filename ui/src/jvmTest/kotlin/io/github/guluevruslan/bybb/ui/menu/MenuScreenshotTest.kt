package io.github.guluevruslan.bybb.ui.menu

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlin.test.Test

class MenuScreenshotTest {
    @Composable
    private fun MenuContent(
        workouts: MenuSubtitle = MenuSubtitle.Live("Сегодня: Спина в 19:00"),
        nutrition: MenuSubtitle = MenuSubtitle.Live("Осталось 987\u00A0ккал"),
        supplements: MenuSubtitle = MenuSubtitle.Live("Сегодня принято 2 из 5"),
    ) {
        MenuScreen(
            onCalendar = {},
            onBody = {},
            onWorkouts = {},
            onNutrition = {},
            onSupplements = {},
            onSettings = {},
            onFeedback = {},
            onPrivacy = {},
            workoutsSubtitle = workouts,
            nutritionSubtitle = nutrition,
            supplementsSubtitle = supplements,
        )
    }

    @Test
    fun menuRu() = screenshots(
        name = "menu-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        MenuContent()
    }

    @Test
    fun menuWithoutDataRu() = screenshots(
        name = "menu-no-data-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        MenuContent(
            workouts = MenuSubtitle.Fixed,
            nutrition = MenuSubtitle.Fixed,
            supplements = MenuSubtitle.Fixed,
        )
    }
}
