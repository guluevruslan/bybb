package io.github.guluevruslan.bybb.ui.feedback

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

class FeedbackScreenshotTest {
    private val info = FeedbackAppInfo(
        version = "1.0 (123)",
        phone = "OnePlus 15",
        system = "17",
    )

    @Composable
    private fun FeedbackContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            FeedbackScreen(
                backTitle = stringResource(Res.string.menu),
                info = info,
                onBack = {},
                onWriteLetter = { true },
                onGitHub = { true },
                onCopy = { true },
            )
        }
    }

    @Test
    fun feedbackRu() = screenshots(
        name = "feedback-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        FeedbackContent()
    }

    @Test
    fun feedbackEn() = screenshots(
        name = "feedback-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        FeedbackContent()
    }
}
