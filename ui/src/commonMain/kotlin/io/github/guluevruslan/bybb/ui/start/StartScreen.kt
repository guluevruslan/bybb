package io.github.guluevruslan.bybb.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.start_failed
import io.github.guluevruslan.bybb.ui.generated.resources.start_no_space
import io.github.guluevruslan.bybb.ui.generated.resources.start_retry
import io.github.guluevruslan.bybb.ui.generated.resources.start_waiting
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/** Why the data could not be opened at the start of the app. */
enum class StartFailure {
    /** There is not enough space to prepare the data; the data itself is not damaged. */
    NO_SPACE,

    /** Any other failure that is not about the space on the device. */
    OTHER,
}

/**
 * The screen shown while the database is opened at the start of the app and
 * when the opening failed. With no failure and [waiting] false it is only the
 * empty background, so a fast start does not flash another screen; with
 * [waiting] true it shows a calm line while the data is prepared after an
 * update. On a failure it shows the reason and a retry button. Common code, so
 * iOS can use it too; the theme and the interface language come from the system.
 */
@Composable
fun StartScreen(
    failure: StartFailure?,
    waiting: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (failure != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(
                        when (failure) {
                            StartFailure.NO_SPACE -> Res.string.start_no_space
                            StartFailure.OTHER -> Res.string.start_failed
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
                PrimaryButton(
                    text = stringResource(Res.string.start_retry),
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (waiting) {
            Text(
                text = stringResource(Res.string.start_waiting),
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
        }
    }
}
