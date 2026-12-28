package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.home.HomeScreen
import io.github.guluevruslan.bybb.ui.home.HomeState

@Composable
internal fun HomeScreenshotContent(state: HomeState) {
    HomeScreen(
        state = state,
        onResume = {},
        onCreate = {},
        onRestore = {},
        onProgram = {},
        onStart = {},
        onHistory = {},
    )
}
