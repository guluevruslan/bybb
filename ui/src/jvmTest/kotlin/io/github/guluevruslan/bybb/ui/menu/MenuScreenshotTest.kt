package io.github.guluevruslan.bybb.ui.menu

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlin.test.Test

class MenuScreenshotTest {
    @Composable
    private fun MenuContent() {
        MenuScreen(
            onCalendar = {},
            onBody = {},
            onWorkouts = {},
            onNutrition = {},
            onSupplements = {},
            onSettings = {},
            onFeedback = {},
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
}
