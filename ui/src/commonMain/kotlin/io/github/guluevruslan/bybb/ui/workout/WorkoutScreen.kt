package io.github.guluevruslan.bybb.ui.workout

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.EditPill
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.card_done
import io.github.guluevruslan.bybb.ui.generated.resources.exercise_or_activity
import io.github.guluevruslan.bybb.ui.generated.resources.finish_hint
import io.github.guluevruslan.bybb.ui.generated.resources.finish_workout
import io.github.guluevruslan.bybb.ui.generated.resources.status_running
import io.github.guluevruslan.bybb.ui.generated.resources.workout_done_count
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlin.time.Instant
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private val RunningFigureBody = Color.White
private val RunningFigureFar = Color(0xFFA9B6F2)
private val RunningFigureAccent = Color(0xFFFF5A4F)
private val RunningFigurePlate = Color(0xFFFFC61A)

@Composable
fun WorkoutScreen(
    state: WorkoutState,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onEdit: () -> Unit,
    onRow: (String) -> Unit,
    onAdd: () -> Unit,
    onFinish: () -> Unit,
    now: () -> Instant,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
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
                title = state.backTitle,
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
                            WorkoutHeading(state, now)
                            Spacer(Modifier.height(4.dp))
                            WorkoutMeta(state, onEdit)
                            Spacer(Modifier.height(14.dp))
                            ProgressBars(state.rows)
                            Spacer(Modifier.height(14.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.rows.forEach { row ->
                                    WorkoutRowItem(row) { onRow(row.id) }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            TextAction(
                                text = stringResource(Res.string.exercise_or_activity),
                                icon = BybbIconKind.PLUS,
                                onClick = onAdd,
                            )
                        }
                        if (!pinButton) {
                            FinishButton(state, onFinish)
                        }
                    }
                    if (pinButton) {
                        FinishButton(state, onFinish)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutHeading(state: WorkoutState, now: () -> Instant) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val nameStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 52.sp,
        lineHeight = 52.sp,
    )
    val clockStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        fontFeatureSettings = "tnum",
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val maxWidthPx = constraints.maxWidth
        val gapPx = with(density) { 12.dp.roundToPx() }
        val fitsOneRow = remember(state.name, maxWidthPx, nameStyle, clockStyle, density, textMeasurer) {
            val nameWidth = textMeasurer.measure(
                text = state.name,
                style = nameStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width
            val clockWidth = textMeasurer.measure(
                text = "0:00:00",
                style = clockStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width
            nameWidth + clockWidth + gapPx <= maxWidthPx
        }
        if (fitsOneRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = state.name,
                    modifier = Modifier.weight(1f),
                    style = nameStyle,
                    color = colors.text,
                )
                WorkoutClock(state.startedAt, now, clockStyle, colors.text)
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.name,
                    modifier = Modifier.fillMaxWidth(),
                    style = nameStyle,
                    color = colors.text,
                )
                Spacer(Modifier.height(2.dp))
                WorkoutClock(state.startedAt, now, clockStyle, colors.text)
            }
        }
    }
}

@Composable
private fun WorkoutClock(
    startedAt: Instant,
    now: () -> Instant,
    style: TextStyle,
    color: Color,
) {
    var seconds by remember(startedAt) {
        mutableStateOf(elapsedSeconds(startedAt, now()))
    }
    LaunchedEffect(startedAt) {
        while (true) {
            val current = now()
            seconds = elapsedSeconds(startedAt, current)
            val elapsedMs = (current - startedAt).inWholeMilliseconds.coerceAtLeast(0)
            delay(1000L - elapsedMs % 1000L)
        }
    }
    Text(
        text = Format.duration(seconds),
        style = style,
        color = color,
        maxLines = 1,
    )
}

private fun elapsedSeconds(startedAt: Instant, now: Instant): Int =
    (now - startedAt).inWholeSeconds.coerceAtLeast(0).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

@Composable
private fun WorkoutMeta(state: WorkoutState, onEdit: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.workout_done_count, state.done, state.total),
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        EditPill(onClick = onEdit)
    }
}

@Composable
private fun ProgressBars(rows: List<WorkoutRow>) {
    val colors = BybbTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rows.forEach { row ->
            val color = when (row.status) {
                WorkoutRowStatus.DONE -> colors.text
                WorkoutRowStatus.CURRENT -> colors.primaryFill
                WorkoutRowStatus.PENDING -> colors.line
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun WorkoutRowItem(row: WorkoutRow, onClick: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val current = row.status == WorkoutRowStatus.CURRENT
    val done = row.status == WorkoutRowStatus.DONE
    val background = when (row.status) {
        WorkoutRowStatus.CURRENT -> colors.primaryFill
        WorkoutRowStatus.DONE -> colors.background
        WorkoutRowStatus.PENDING -> colors.field
    }
    val borderColor = when (row.status) {
        WorkoutRowStatus.CURRENT -> colors.primaryFill
        WorkoutRowStatus.DONE -> colors.line
        WorkoutRowStatus.PENDING -> colors.field
    }
    val textColor = if (current) Color.White else colors.text
    val detailsColor = if (current) Color.White else colors.secondaryText
    val figureColors = if (current) {
        FigureColors(
            body = RunningFigureBody,
            far = RunningFigureFar,
            accent = RunningFigureAccent,
            plate = RunningFigurePlate,
        )
    } else {
        FigureColors(
            body = colors.text,
            far = colors.figureFar,
            accent = colors.workingMuscle,
            plate = colors.restTimer,
        )
    }
    val stateText = when (row.status) {
        WorkoutRowStatus.DONE -> stringResource(Res.string.card_done)
        WorkoutRowStatus.CURRENT -> stringResource(Res.string.status_running)
        WorkoutRowStatus.PENDING -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(2.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (stateText != null) stateDescription = stateText
            }
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Figure(
            move = row.move,
            colors = figureColors,
            animated = false,
            modifier = Modifier.size(width = 60.dp, height = 56.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = textColor,
            )
            Text(
                text = row.details,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = detailsColor,
            )
        }
        if (done) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.text),
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = BybbIconKind.CHECK,
                    contentDescription = null,
                    size = 20.dp,
                    color = colors.background,
                    strokeWidth = 3f,
                )
            }
        } else {
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 22.dp,
                color = textColor,
            )
        }
    }
}

@Composable
private fun FinishButton(state: WorkoutState, onFinish: () -> Unit) {
    val colors = BybbTheme.colors
    PrimaryButton(
        text = stringResource(Res.string.finish_workout),
        onClick = onFinish,
        enabled = state.canFinish,
        hint = if (state.canFinish) null else stringResource(Res.string.finish_hint),
        background = colors.text,
        textColor = colors.background,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
    )
}
