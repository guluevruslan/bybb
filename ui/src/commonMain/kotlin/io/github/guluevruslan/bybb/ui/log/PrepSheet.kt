package io.github.guluevruslan.bybb.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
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

@Composable
private fun NumberRow(
    label: String,
    value: String,
    lessDescription: String,
    moreDescription: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 230.dp * fontScale + 90.dp
        val labelContent: @Composable () -> Unit = {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
        }
        val controls: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepButton(
                    icon = BybbIconKind.MINUS,
                    description = lessDescription,
                    onClick = onLess,
                )
                Text(
                    text = value,
                    modifier = Modifier
                        .widthIn(min = 62.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 34.sp,
                        lineHeight = 34.sp,
                    ),
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                StepButton(
                    icon = BybbIconKind.PLUS,
                    description = moreDescription,
                    onClick = onMore,
                )
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labelContent()
                controls()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    labelContent()
                }
                controls()
            }
        }
    }
}

@Composable
private fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .width(56.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
    }
}
