package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.ui.settings.SettingsLockSheet
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlin.test.Test

class LockScreenshotTest {
    @Composable
    private fun Screen(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            content()
        }
    }

    @Test
    fun lockScreenRu() = screenshots(
        name = "lock-screen-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        Screen {
            LockScreen(onOpen = {})
        }
    }

    @Test
    fun lockSheetRu() = screenshots(
        name = "lock-sheet-ru",
        screens = TestScreen.entries,
    ) {
        Screen {
            SettingsLockSheet(
                choice = AppLockChoice.OFF,
                onSelect = {},
                onClose = {},
            )
        }
    }
}
