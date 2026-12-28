package io.github.guluevruslan.bybb.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.menu
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import org.jetbrains.compose.resources.stringResource

class PrivacyScreenshotTest {
    @Composable
    private fun PrivacyContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            PrivacyScreen(
                backTitle = stringResource(Res.string.menu),
                onBack = {},
                onOpenBrowser = { true },
            )
        }
    }

    @Test
    fun privacyRu() = screenshots(
        name = "privacy-ru",
        screens = listOf(
            TestScreen.NARROW,
            TestScreen.PHONE360,
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.BIG_FONT,
        ),
    ) {
        PrivacyContent()
    }

    @Test
    fun privacyEn() = screenshots(
        name = "privacy-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        PrivacyContent()
    }
}
