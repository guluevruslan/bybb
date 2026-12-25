package io.github.guluevruslan.bybb.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.NumberRow
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_done
import io.github.guluevruslan.bybb.ui.generated.resources.prep_label
import io.github.guluevruslan.bybb.ui.generated.resources.prep_less
import io.github.guluevruslan.bybb.ui.generated.resources.prep_more
import io.github.guluevruslan.bybb.ui.generated.resources.prep_title
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrepSheet(
    name: String,
    seconds: Int,
    onSeconds: (Int) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.prep_title),
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 28.sp,
                    lineHeight = 28.sp,
                ),
                color = colors.text,
            )
            Text(
                text = name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.secondaryText,
            )
        }
        NumberRow(
            label = stringResource(Res.string.prep_label),
            value = seconds.toString(),
            lessDescription = stringResource(Res.string.prep_less),
            moreDescription = stringResource(Res.string.prep_more),
            onLess = {
                if (seconds > 0) onSeconds(seconds - 1)
            },
            onMore = {
                if (seconds < SetTimer.MAX_PREP_SECONDS) onSeconds(seconds + 1)
            },
        )
        PrimaryButton(
            text = stringResource(Res.string.log_done),
            onClick = onDone,
        )
    }
}
