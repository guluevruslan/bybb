package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ItemRow
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScheduleRow
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_exercise_first
import io.github.guluevruslan.bybb.ui.generated.resources.continue_workout
import io.github.guluevruslan.bybb.ui.generated.resources.edit
import io.github.guluevruslan.bybb.ui.generated.resources.exercise_or_activity
import io.github.guluevruslan.bybb.ui.generated.resources.running_other
import io.github.guluevruslan.bybb.ui.generated.resources.running_this
import io.github.guluevruslan.bybb.ui.generated.resources.start_workout
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toComposeColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
fun ProgramScreen(
    state: ProgramState,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onEdit: () -> Unit,
    onSchedule: () -> Unit,
    onItem: (String) -> Unit,
    onAddItem: () -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val dark = colors == DarkBybbColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = stringResource(Res.string.title_workouts),
                onBack = onBack,
                onMenu = onMenu,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val pinButton = maxHeight >= 480.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ProgramTitle(state.name)
                                MetaRow(state, dark, onEdit)
                            }
                            Spacer(Modifier.height(10.dp))
                            ScheduleRow(
                                text = state.scheduleText,
                                onClick = onSchedule,
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.items.forEach { item ->
                                    ItemRow(
                                        name = item.name,
                                        details = item.details,
                                        move = item.move,
                                        onClick = { onItem(item.id) },
                                    )
                                }
                                TextAction(
                                    text = stringResource(Res.string.exercise_or_activity),
                                    icon = BybbIconKind.PLUS,
                                    onClick = onAddItem,
                                )
                            }
                        }
                        if (!pinButton) {
                            StartButton(state, onStart, onResume)
                        }
                    }
                    if (pinButton) {
                        StartButton(state, onStart, onResume)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramTitle(name: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val widthPx = with(density) { maxWidth.roundToPx() }
        val baseStyle = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            lineHeight = 1.em,
        )
        val fitted = remember(name, widthPx, baseStyle, textMeasurer) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = name,
                widthPx = widthPx,
                maxHeightPx = Int.MAX_VALUE,
                style = baseStyle,
                minFontSize = 32.sp,
                maxFontSize = 52.sp,
                maxLines = Int.MAX_VALUE,
                keepWordsWhole = true,
            )
        }
        Text(
            text = name,
            modifier = Modifier.fillMaxWidth(),
            style = fitted.style,
            color = colors.text,
        )
    }
}

@Composable
private fun MetaRow(
    state: ProgramState,
    dark: Boolean,
    onEdit: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(state.color.fill(dark).toComposeColor())
                .border(1.dp, colors.line, CircleShape),
        )
        Text(
            text = state.countText,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field)
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.PEN,
                contentDescription = null,
                size = 18.dp,
                color = colors.text,
            )
            Text(
                text = stringResource(Res.string.edit),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
        }
    }
}

@Composable
private fun StartButton(
    state: ProgramState,
    onStart: () -> Unit,
    onResume: () -> Unit,
) {
    val running = state.start == ProgramStart.RUNNING_THIS || state.start == ProgramStart.RUNNING_OTHER
    val text = stringResource(if (running) Res.string.continue_workout else Res.string.start_workout)
    val enabled = state.start != ProgramStart.EMPTY
    val hint = when (state.start) {
        ProgramStart.READY -> null
        ProgramStart.EMPTY -> stringResource(Res.string.add_exercise_first)
        ProgramStart.RUNNING_THIS -> stringResource(Res.string.running_this)
        ProgramStart.RUNNING_OTHER -> stringResource(Res.string.running_other, state.runningName)
    }
    PrimaryButton(
        text = text,
        onClick = if (running) onResume else onStart,
        enabled = enabled,
        hint = hint,
        hintWhenEnabled = running,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
    )
}
