package io.github.guluevruslan.bybb.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.ui.common.delayThenFrame
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_continue
import io.github.guluevruslan.bybb.ui.generated.resources.activity_first_time
import io.github.guluevruslan.bybb.ui.generated.resources.activity_log
import io.github.guluevruslan.bybb.ui.generated.resources.activity_log_hint
import io.github.guluevruslan.bybb.ui.generated.resources.activity_log_short
import io.github.guluevruslan.bybb.ui.generated.resources.activity_minus_five
import io.github.guluevruslan.bybb.ui.generated.resources.activity_pause
import io.github.guluevruslan.bybb.ui.generated.resources.activity_plus_five
import io.github.guluevruslan.bybb.ui.generated.resources.activity_start
import io.github.guluevruslan.bybb.ui.generated.resources.how_to
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_less
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_more
import io.github.guluevruslan.bybb.ui.generated.resources.plan_done_paused
import io.github.guluevruslan.bybb.ui.generated.resources.plan_done_running
import io.github.guluevruslan.bybb.ui.generated.resources.plan_minutes
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.WorkoutClock
import io.github.guluevruslan.bybb.ui.workout.setText
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private val FigureFar = Color(0xFFA9B6F2)
private val FigureAccent = Color(0xFFFF5A4F)
private val FigurePlate = Color(0xFFFFC61A)

@Composable
fun ActivityScreen(
    state: ActivityState,
    onBack: () -> Unit,
    onCard: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAddMinutes: (Int) -> Unit,
    onLog: () -> Unit,
    now: () -> Instant,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val nowState = rememberActivityNow(state.timer, now)
    val elapsed = activityElapsedSeconds(state.timer, nowState.value)
    val running = state.timer.isRunning
    val fontScale = LocalDensity.current.fontScale
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val landscape = maxHeight < 480.dp
            val figureHeight = when {
                landscape -> 0.dp
                fontScale > 1.2f || maxHeight < 700.dp -> 110.dp
                else -> 230.dp
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ActivityTop(
                    state = state,
                    figureHeight = figureHeight,
                    wide = landscape,
                    onBack = onBack,
                    onCard = onCard,
                    now = now,
                )
                if (landscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            )
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("ActivityContent")
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ActivityHeading(state)
                            ActivityTimeRow(elapsed, onAddMinutes)
                            ActivityPlan(state, elapsed, running)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Spacer(Modifier.weight(1f))
                            ActivityPrimaryButton(
                                running = running,
                                elapsed = elapsed,
                                onStart = onStart,
                                onPause = onPause,
                            )
                            ActivityLogButton(elapsed = elapsed, onLog = onLog)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ActivityHeading(state)
                            ActivityTimeRow(elapsed, onAddMinutes)
                            ActivityPlan(state, elapsed, running)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ActivityPrimaryButton(
                                running = running,
                                elapsed = elapsed,
                                onStart = onStart,
                                onPause = onPause,
                            )
                            ActivityLogButton(elapsed = elapsed, onLog = onLog)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberActivityNow(timer: ActivityTimer, now: () -> Instant): MutableState<Instant> {
    val current = remember(timer) { mutableStateOf(now()) }
    LaunchedEffect(timer) {
        val since = timer.runningSince ?: return@LaunchedEffect
        while (true) {
            val time = now()
            val previous = current.value
            if (
                activityElapsedSeconds(timer, previous) != activityElapsedSeconds(timer, time)
            ) {
                current.value = time
            }
            val elapsedMs = (time - since).inWholeMilliseconds.coerceAtLeast(0)
            delayThenFrame(1000L - elapsedMs % 1000L)
        }
    }
    return current
}

@Composable
private fun ActivityTop(
    state: ActivityState,
    figureHeight: Dp,
    wide: Boolean,
    onBack: () -> Unit,
    onCard: () -> Unit,
    now: () -> Instant,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val clockStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    )
    val howTo = stringResource(Res.string.how_to)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.primaryFill)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 760.dp else 600.dp)
                .fillMaxWidth()
                .testTag("ActivityHeader")
                .padding(bottom = 14.dp),
        ) {
            ScreenHeader(
                title = state.header.workoutName,
                onBack = onBack,
                color = onPrimary,
                trailing = {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        WorkoutClock(
                            startedAt = state.header.startedAt,
                            now = now,
                            style = clockStyle,
                            color = onPrimary,
                        )
                    }
                },
            )
            if (figureHeight > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(figureHeight)
                        .semantics { contentDescription = howTo }
                        .clickable(role = Role.Button, onClick = onCard),
                ) {
                    Figure(
                        move = state.move,
                        colors = FigureColors(
                            body = onPrimary,
                            far = FigureFar,
                            accent = FigureAccent,
                            plate = FigurePlate,
                        ),
                        animated = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityHeading(state: ActivityState) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = state.name,
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 42.sp,
                lineHeight = 42.sp,
            ),
            color = colors.text,
        )
        Text(
            text = state.last ?: stringResource(Res.string.activity_first_time),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun ActivityTimeRow(elapsed: Int, onAddMinutes: (Int) -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val text = Format.duration(elapsed)
    val clockStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 84.sp,
        lineHeight = 84.sp,
        fontFeatureSettings = "tnum",
        color = colors.text,
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gapPx = with(density) { 12.dp.roundToPx() }
        val buttonsPx = with(density) { 132.dp.roundToPx() }
        val timeWidthPx = (constraints.maxWidth - buttonsPx - gapPx).coerceAtLeast(1)
        val textMeasurer = rememberTextMeasurer()
        val fitted = remember(text, timeWidthPx, density, clockStyle) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = text,
                widthPx = timeWidthPx,
                maxHeightPx = Int.MAX_VALUE / 2,
                style = clockStyle.copy(lineHeight = TextUnit.Unspecified),
                minFontSize = 12.sp,
                maxFontSize = 84.sp,
                maxLines = 1,
                keepWordsWhole = false,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MinuteButton(
                label = stringResource(Res.string.activity_minus_five),
                description = stringResource(Res.string.minutes_less),
                onClick = { onAddMinutes(-5) },
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = text,
                    style = fitted.style,
                    maxLines = 1,
                    softWrap = true,
                )
            }
            MinuteButton(
                label = stringResource(Res.string.activity_plus_five),
                description = stringResource(Res.string.minutes_more),
                onClick = { onAddMinutes(5) },
            )
        }
    }
}

@Composable
private fun MinuteButton(
    label: String,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val style = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
        color = colors.text,
    )
    val widthPx = with(density) { 58.dp.roundToPx() }
    val heightPx = with(density) { 32.dp.roundToPx() }
    val fitted = remember(label, widthPx, heightPx, density, style) {
        fitTextStyle(
            textMeasurer = textMeasurer,
            text = label,
            widthPx = widthPx,
            maxHeightPx = heightPx,
            style = style.copy(lineHeight = TextUnit.Unspecified),
            minFontSize = 9.sp,
            maxFontSize = 16.sp,
            maxLines = 1,
            keepWordsWhole = false,
        )
    }
    Box(
        modifier = Modifier
            .width(66.dp)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = fitted.style.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActivityPlan(state: ActivityState, elapsed: Int, running: Boolean) {
    val planned = state.plannedMinutes ?: return
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val goalSeconds = planned * 60
    val progress = if (goalSeconds <= 0) {
        0f
    } else {
        (elapsed.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val reached = elapsed >= goalSeconds
    val minutes = pluralStringResource(Res.plurals.minutes_count, planned, planned)
    val planText = when {
        reached && running -> stringResource(Res.string.plan_done_running, minutes)
        reached -> stringResource(Res.string.plan_done_paused, minutes)
        else -> stringResource(Res.string.plan_minutes, minutes)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.line),
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.primaryFill),
                )
            }
        }
        Text(
            text = planText,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ActivityPrimaryButton(
    running: Boolean,
    elapsed: Int,
    onStart: () -> Unit,
    onPause: () -> Unit,
) {
    val label = when {
        running -> stringResource(Res.string.activity_pause)
        elapsed > 0 -> stringResource(Res.string.activity_continue)
        else -> stringResource(Res.string.activity_start)
    }
    if (elapsed >= 1) {
        SecondaryButton(
            text = label,
            onClick = if (running) onPause else onStart,
        )
    } else {
        PrimaryButton(
            text = label,
            onClick = if (running) onPause else onStart,
        )
    }
}

@Composable
private fun ActivityLogButton(elapsed: Int, onLog: () -> Unit) {
    val enabled = elapsed >= 1
    val label = if (enabled) {
        val time = setText(SetKind.TIME, SetValues(seconds = elapsed), activity = true)
        stringResource(Res.string.activity_log, time)
    } else {
        stringResource(Res.string.activity_log_short)
    }
    PrimaryButton(
        text = label,
        onClick = onLog,
        enabled = enabled,
        hint = stringResource(Res.string.activity_log_hint),
    )
}
