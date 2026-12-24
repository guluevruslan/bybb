package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.my_programs
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test

class TimeSheetScreenshotTest {
    @Composable
    private fun OnBackground(content: @Composable () -> Unit) {
        val colors = BybbTheme.colors
        val typography = BybbTheme.typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Text(
                text = stringResource(Res.string.my_programs),
                modifier = Modifier.padding(16.dp),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                ),
                color = colors.text,
            )
            content()
        }
    }

    @Test
    fun timeSheetRu() = screenshots("time-sheet-ru") {
        OnBackground {
            TimeSheet(
                title = "Время тренировки",
                first = 19,
                second = 0,
                kind = TimeSheetKind.CLOCK,
                onCancel = {},
                onDone = { _, _, _ -> },
                onClear = {},
                clearText = "Убрать время",
            )
        }
    }

    @Test
    fun timeSheetDayRu() = screenshots("time-sheet-day-ru") {
        OnBackground {
            TimeSheet(
                title = "Когда напомнить",
                first = 8,
                second = 0,
                kind = TimeSheetKind.CLOCK,
                onCancel = {},
                onDone = { _, _, _ -> },
                dayBefore = false,
            )
        }
    }

    @Test
    fun timeSheetDurationRu() = screenshots(
        name = "time-sheet-duration-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        OnBackground {
            TimeSheet(
                title = "Длительность",
                first = 1,
                second = 30,
                kind = TimeSheetKind.DURATION,
                onCancel = {},
                onDone = { _, _, _ -> },
            )
        }
    }

    @Test
    fun timeSheetEn() = screenshots(
        name = "time-sheet-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        OnBackground {
            TimeSheet(
                title = "Workout time",
                first = 19,
                second = 0,
                kind = TimeSheetKind.CLOCK,
                onCancel = {},
                onDone = { _, _, _ -> },
                onClear = {},
                clearText = "Clear time",
            )
        }
    }

    @Test
    fun restSheetRu() = screenshots("rest-sheet-ru") {
        OnBackground {
            TimeSheet(
                title = "Отдых между подходами",
                first = 1,
                second = 30,
                kind = TimeSheetKind.MINUTES,
                onCancel = {},
                onDone = { _, _, _ -> },
            )
        }
    }

    @Test
    fun restSheetEn() = screenshots(
        name = "rest-sheet-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        OnBackground {
            TimeSheet(
                title = "Rest between sets",
                first = 1,
                second = 30,
                kind = TimeSheetKind.MINUTES,
                onCancel = {},
                onDone = { _, _, _ -> },
            )
        }
    }
}
