package io.github.guluevruslan.bybb.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.how_to
import io.github.guluevruslan.bybb.ui.generated.resources.log_after_stop
import io.github.guluevruslan.bybb.ui.generated.resources.log_cancel
import io.github.guluevruslan.bybb.ui.generated.resources.log_comma
import io.github.guluevruslan.bybb.ui.generated.resources.log_correct_previous
import io.github.guluevruslan.bybb.ui.generated.resources.log_delete_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_do_not_correct
import io.github.guluevruslan.bybb.ui.generated.resources.log_done
import io.github.guluevruslan.bybb.ui.generated.resources.log_erase
import io.github.guluevruslan.bybb.ui.generated.resources.log_finish
import io.github.guluevruslan.bybb.ui.generated.resources.log_first_time
import io.github.guluevruslan.bybb.ui.generated.resources.log_goal
import io.github.guluevruslan.bybb.ui.generated.resources.log_less
import io.github.guluevruslan.bybb.ui.generated.resources.log_more
import io.github.guluevruslan.bybb.ui.generated.resources.log_next
import io.github.guluevruslan.bybb.ui.generated.resources.log_note
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_change
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none_change
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_seconds
import io.github.guluevruslan.bybb.ui.generated.resources.log_reps
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest_extend
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest_title
import io.github.guluevruslan.bybb.ui.generated.resources.log_result
import io.github.guluevruslan.bybb.ui.generated.resources.log_save_correction
import io.github.guluevruslan.bybb.ui.generated.resources.log_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_skip
import io.github.guluevruslan.bybb.ui.generated.resources.log_start_now
import io.github.guluevruslan.bybb.ui.generated.resources.log_start_timer
import io.github.guluevruslan.bybb.ui.generated.resources.log_stop_and_log
import io.github.guluevruslan.bybb.ui.generated.resources.log_time
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_goal
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_goal_reached
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_preparing
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_set_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_warm_up_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up_action
import io.github.guluevruslan.bybb.ui.generated.resources.log_weight
import io.github.guluevruslan.bybb.ui.generated.resources.log_without_timer
import io.github.guluevruslan.bybb.ui.generated.resources.log_without_timer_description
import io.github.guluevruslan.bybb.ui.generated.resources.unit_meters
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.WorkoutClock
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

private val FigureFar = Color(0xFFA9B6F2)
private val FigureAccent = Color(0xFFFF5A4F)
private val FigurePlate = Color(0xFFFFC61A)
private val RestBarText = Color(0xFF17181A)

data class LogHeader(
    val workoutName: String,
    val startedAt: Instant,
)

enum class LogSlotKind {
    LOGGED,
    WARM_UP,
    CORRECTING,
    CURRENT,
    NEXT,
}

data class LogSlot(
    val text: String,
    val kind: LogSlotKind,
)

data class LogState(
    val name: String,
    val move: FigureMove,
    val last: String?,
    val header: LogHeader,
    val slots: List<LogSlot>,
    val draft: LogDraft,
    val canCorrect: Boolean,
    val note: String,
    val rest: RestTimer,
    val canFinish: Boolean,
    val timer: SetTimer? = null,
    val prepSeconds: Int = SetTimer.DEFAULT_PREP_SECONDS,
)

@Composable
fun LogScreen(
    state: LogState,
    onBack: () -> Unit,
    onCard: () -> Unit,
    onDraft: (LogDraft) -> Unit,
    onLog: () -> Unit,
    onCorrect: () -> Unit,
    onNote: (String) -> Unit,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onStartTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSkipPrep: () -> Unit,
    onCancelTimer: () -> Unit,
    onPrep: () -> Unit,
    onDeleteStopped: () -> Unit,
    now: () -> Instant,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val timer = state.timer
    val restNow = rememberRestNow(state.rest, now)
    val timerNow = rememberTimerNow(timer, now)
    val nowTime = restNow.value
    val timerTime = timerNow.value
    val keypadOpen = timer == null && state.draft.field != null
    val restRunning = state.rest.isRunning(nowTime)
    var noteFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val typingNote = noteFocused && imeVisible
    val correcting = state.draft.correction != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // BoxWithConstraints measures the full window so that the landscape
        // check and the figure height do not change when the keyboard opens.
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val landscape = maxHeight < 480.dp
            val figureHeight = when {
                landscape -> 0.dp
                timer != null && maxHeight < 700.dp -> 48.dp
                keypadOpen || maxHeight < 700.dp -> 96.dp
                else -> 138.dp
            }
            val runningTimeHeight = if (maxHeight < 700.dp) 96.dp else 132.dp
            val scroll = rememberScrollState()
            LaunchedEffect(keypadOpen, typingNote, scroll.maxValue) {
                if ((keypadOpen || typingNote) && scroll.maxValue > 0) {
                    scroll.scrollTo(scroll.maxValue)
                }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LogTop(
                    state = state,
                    keypadOpen = keypadOpen,
                    restRunning = restRunning,
                    nowTime = nowTime,
                    figureHeight = figureHeight,
                    onBack = onBack,
                    onCard = onCard,
                    now = now,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (timer != null && landscape) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            LogHeading(state)
                            Slots(state.slots, correcting = correcting)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RunningCard(
                                    state = state,
                                    timer = timer,
                                    time = timerTime,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RunningMainButton(
                                        timer = timer,
                                        time = timerTime,
                                        onStopTimer = onStopTimer,
                                        onSkipPrep = onSkipPrep,
                                    )
                                    RunningCancelButton(onCancelTimer)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(scroll),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(11.dp),
                            ) {
                                LogHeading(state)
                                Slots(state.slots, correcting = correcting)
                                if (timer != null) {
                                    RunningCard(
                                        state = state,
                                        timer = timer,
                                        time = timerTime,
                                        compact = false,
                                        timeHeight = runningTimeHeight,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else if (landscape && keypadOpen) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            ValueBlocks(state.draft, onDraft)
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Keypad(state.draft, onDraft, compact = true)
                                            MainButton(
                                                state = state,
                                                keypadOpen = true,
                                                onDraft = onDraft,
                                                onLog = onLog,
                                            )
                                        }
                                    }
                                } else {
                                    ValueBlocks(state.draft, onDraft)
                                    if (keypadOpen) {
                                        Keypad(state.draft, onDraft)
                                        MainButton(
                                            state = state,
                                            keypadOpen = true,
                                            onDraft = onDraft,
                                            onLog = onLog,
                                        )
                                    } else {
                                        TimerAwareMainButton(
                                            state = state,
                                            prepSeconds = state.prepSeconds,
                                            onDraft = onDraft,
                                            onLog = onLog,
                                            onStartTimer = onStartTimer,
                                            onPrep = onPrep,
                                        )
                                        StepRow(
                                            state = state,
                                            onDraft = onDraft,
                                            onCorrect = onCorrect,
                                            onDeleteStopped = onDeleteStopped,
                                        )
                                        NoteField(
                                            note = state.note,
                                            onNote = onNote,
                                            onFocus = { noteFocused = it },
                                        )
                                    }
                                }
                            }
                        }
                        if (timer != null) {
                            // The stop button stays pinned at the bottom so it
                            // is always one tap away while the timer runs.
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RunningMainButton(
                                    timer = timer,
                                    time = timerTime,
                                    onStopTimer = onStopTimer,
                                    onSkipPrep = onSkipPrep,
                                )
                                RunningCancelButton(onCancelTimer)
                            }
                        } else {
                            val bottomBarVisible = !keypadOpen && !typingNote
                            if (bottomBarVisible && restRunning) {
                                RestBar(
                                    rest = state.rest,
                                    nowState = restNow,
                                    onExtend = onExtend,
                                    onSkip = onSkip,
                                )
                            } else if (bottomBarVisible && state.canFinish) {
                                FinishButton(onFinish)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberRestNow(rest: RestTimer, now: () -> Instant): MutableState<Instant> {
    val current = remember(rest.endsAt) { mutableStateOf(now()) }
    LaunchedEffect(rest.endsAt) {
        val endsAt = rest.endsAt ?: return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val time = now()
            val previous = current.value
            val secondChanged =
                time.toEpochMilliseconds() / 1000L != previous.toEpochMilliseconds() / 1000L
            if (secondChanged || rest.isRunning(time) != rest.isRunning(previous)) {
                current.value = time
            }
            if (!rest.isRunning(time)) break
        }
    }
    return current
}

@Composable
private fun rememberTimerNow(timer: SetTimer?, now: () -> Instant): MutableState<Instant> {
    val current = remember(timer) { mutableStateOf(now()) }
    LaunchedEffect(timer) {
        if (timer == null) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val time = now()
            val previous = current.value
            if (timerShownChanged(timer, previous, time)) {
                current.value = time
            }
        }
    }
    return current
}

private fun timerShownChanged(timer: SetTimer, previous: Instant, time: Instant): Boolean {
    val preparingBefore = timer.isPreparing(previous)
    if (preparingBefore != timer.isPreparing(time)) return true
    return if (preparingBefore) {
        timer.prepLeft(previous) != timer.prepLeft(time)
    } else {
        timer.elapsedSeconds(previous) != timer.elapsedSeconds(time)
    }
}

private fun remainingSeconds(rest: RestTimer, now: Instant): Int {
    val millis = rest.remaining(now).inWholeMilliseconds
    if (millis <= 0L) return 0
    return ((millis + 999L) / 1000L).toInt()
}

@Composable
private fun LogTop(
    state: LogState,
    keypadOpen: Boolean,
    restRunning: Boolean,
    nowTime: Instant,
    figureHeight: Dp,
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
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            ScreenHeader(
                title = state.header.workoutName,
                onBack = onBack,
                color = onPrimary,
                trailing = {
                    // ScreenHeader has 8 dp end padding; another 8 dp put the
                    // trailing text on the 16 dp line of the content below.
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        if (keypadOpen && restRunning) {
                            Text(
                                text = stringResource(
                                    Res.string.log_rest,
                                    Format.duration(remainingSeconds(state.rest, nowTime)),
                                ),
                                style = clockStyle,
                                color = onPrimary,
                                maxLines = 1,
                            )
                        } else {
                            WorkoutClock(
                                startedAt = state.header.startedAt,
                                now = now,
                                style = clockStyle,
                                color = onPrimary,
                            )
                        }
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
private fun LogHeading(state: LogState) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val afterStop = state.draft.correction?.afterStop == true
    val subtitle = when {
        afterStop -> stringResource(Res.string.log_after_stop)
        else -> state.last ?: stringResource(Res.string.log_first_time)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = state.name,
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 34.sp,
                lineHeight = 34.sp,
            ),
            color = colors.text,
        )
        Text(
            text = subtitle,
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
private fun Slots(slots: List<LogSlot>, correcting: Boolean) {
    val padded = if (slots.size >= SLOT_COUNT) {
        slots.take(SLOT_COUNT)
    } else {
        slots + List(SLOT_COUNT - slots.size) { LogSlot("", LogSlotKind.NEXT) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        padded.forEach { slot ->
            SlotCell(slot = slot, correcting = correcting, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SlotCell(slot: LogSlot, correcting: Boolean, modifier: Modifier = Modifier) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val shape = RoundedCornerShape(12.dp)
    val softBackground = colors.field
    val softText = colors.secondaryText
    val background: Color
    val borderColor: Color
    val textColor: Color
    when (slot.kind) {
        LogSlotKind.LOGGED -> {
            background = colors.text
            borderColor = colors.text
            textColor = colors.background
        }

        LogSlotKind.WARM_UP -> {
            background = colors.background
            borderColor = colors.secondaryText
            textColor = colors.secondaryText
        }

        LogSlotKind.CORRECTING -> {
            background = colors.background
            borderColor = colors.primaryFill
            textColor = colors.primaryText
        }

        LogSlotKind.CURRENT -> {
            if (correcting) {
                background = softBackground
                borderColor = softBackground
                textColor = softText
            } else {
                background = colors.background
                borderColor = colors.primaryFill
                textColor = colors.primaryText
            }
        }

        LogSlotKind.NEXT -> {
            background = softBackground
            borderColor = softBackground
            textColor = softText
        }
    }
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(background)
            .border(2.dp, borderColor, shape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        FittedText(
            text = slot.text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = textColor,
            ),
            minFontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FittedText(
    text: String,
    style: TextStyle,
    minFontSize: TextUnit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    keepWordsWhole: Boolean = false,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        if (widthPx <= 0 || heightPx <= 0 || text.isEmpty()) return@BoxWithConstraints
        val measureStyle = style.copy(lineHeight = TextUnit.Unspecified)
        val fitted = remember(text, widthPx, heightPx, measureStyle, minFontSize, maxLines, keepWordsWhole) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = text,
                widthPx = widthPx,
                maxHeightPx = heightPx,
                style = measureStyle,
                minFontSize = minFontSize,
                maxFontSize = measureStyle.fontSize,
                maxLines = maxLines,
                keepWordsWhole = keepWordsWhole,
            )
        }
        BasicText(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = fitted.style.copy(textAlign = TextAlign.Center),
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ValueBlocks(draft: LogDraft, onDraft: (LogDraft) -> Unit) {
    val fields = when (draft.kind) {
        SetKind.WEIGHT_REPS, SetKind.DISTANCE_TIME -> listOf(LogField.FIRST, LogField.SECOND)
        SetKind.REPS, SetKind.TIME -> listOf(LogField.SECOND)
    }
    if (fields.size == 2) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            fields.forEach { field ->
                ValueBlock(
                    draft = draft,
                    field = field,
                    onDraft = onDraft,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        ValueBlock(
            draft = draft,
            field = fields.first(),
            onDraft = onDraft,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ValueBlock(
    draft: LogDraft,
    field: LogField,
    onDraft: (LogDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = when {
        draft.kind == SetKind.WEIGHT_REPS && field == LogField.FIRST -> stringResource(Res.string.log_weight)
        draft.kind == SetKind.DISTANCE_TIME && field == LogField.FIRST -> stringResource(Res.string.log_distance)
        draft.kind == SetKind.WEIGHT_REPS || draft.kind == SetKind.REPS -> stringResource(Res.string.log_reps)
        draft.correction?.afterStop == true -> stringResource(Res.string.log_result)
        draft.kind == SetKind.TIME && draft.correction == null && draft.field == null ->
            stringResource(Res.string.log_goal)
        else -> stringResource(Res.string.log_time)
    }
    val less = stringResource(Res.string.log_less)
    val more = stringResource(Res.string.log_more)
    val separator = stringResource(Res.string.decimal_separator).first()
    val open = draft.field == field
    val valueText = draft.text(field, separator)
    val numberBackground = if (open) colors.primaryFill else colors.buttonOnCard
    val numberColor = if (open) Color.White else colors.text

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
            color = colors.secondaryText,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(numberBackground)
                .clickable(role = Role.Button) { onDraft(draft.open(field)) }
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            FittedText(
                text = valueText,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 68.sp,
                    lineHeight = 62.sp,
                    fontFeatureSettings = "tnum",
                    color = numberColor,
                ),
                minFontSize = 24.sp,
                modifier = Modifier.fillMaxWidth().height(62.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepButton(
                icon = BybbIconKind.MINUS,
                description = "$label: $less",
                onClick = { onDraft(draft.minus(field)) },
                modifier = Modifier.weight(1f),
            )
            StepButton(
                icon = BybbIconKind.PLUS,
                description = "$label: $more",
                onClick = { onDraft(draft.plus(field)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.buttonOnCard)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun Keypad(draft: LogDraft, onDraft: (LogDraft) -> Unit, compact: Boolean = false) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val separatorActive =
        draft.field == LogField.FIRST && draft.kind == SetKind.WEIGHT_REPS
    val separatorLabel = stringResource(Res.string.log_comma)
    val eraseLabel = stringResource(Res.string.log_erase)
    val nextLabel = if (draft.field == LogField.FIRST) {
        stringResource(Res.string.log_next)
    } else {
        stringResource(Res.string.log_done)
    }
    val gap = 4.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellWidth = (maxWidth - gap * 3) / 4
        val cellHeight = if (compact) 44.dp else 52.dp
        val fullHeight = cellHeight * 4 + gap * 3
        Box(modifier = Modifier.fillMaxWidth().height(fullHeight)) {
            val digits = listOf(
                Triple("1", 0, 0), Triple("2", 1, 0), Triple("3", 2, 0),
                Triple("4", 0, 1), Triple("5", 1, 1), Triple("6", 2, 1),
                Triple("7", 0, 2), Triple("8", 1, 2), Triple("9", 2, 2),
            )
            digits.forEach { (text, col, row) ->
                KeyButton(
                    text = text,
                    onClick = { onDraft(draft.digit(text.first())) },
                    modifier = Modifier
                        .offset(
                            x = (cellWidth + gap) * col.toFloat(),
                            y = (cellHeight + gap) * row.toFloat(),
                        )
                        .size(width = cellWidth, height = cellHeight),
                )
            }
            KeyButton(
                text = stringResource(Res.string.decimal_separator),
                onClick = { onDraft(draft.separator()) },
                enabled = separatorActive,
                description = separatorLabel,
                textColor = if (separatorActive) {
                    colors.text
                } else {
                    colors.secondaryText.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .offset(
                        x = 0.dp,
                        y = (cellHeight + gap) * 3f,
                    )
                    .size(width = cellWidth, height = cellHeight),
            )
            KeyButton(
                text = "0",
                onClick = { onDraft(draft.digit('0')) },
                modifier = Modifier
                    .offset(
                        x = cellWidth + gap,
                        y = (cellHeight + gap) * 3f,
                    )
                    .size(width = cellWidth * 2 + gap, height = cellHeight),
            )
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + gap) * 3f,
                        y = 0.dp,
                    )
                    .size(width = cellWidth, height = cellHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.line)
                    .semantics { contentDescription = eraseLabel }
                    .clickable(role = Role.Button) { onDraft(draft.erase()) },
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = BybbIconKind.ERASE,
                    contentDescription = null,
                    size = 26.dp,
                    color = colors.text,
                )
            }
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + gap) * 3f,
                        y = cellHeight + gap,
                    )
                    .size(width = cellWidth, height = cellHeight * 3 + gap * 2)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.text)
                    .clickable(role = Role.Button) { onDraft(draft.next()) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = nextLabel,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.background,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
    textColor: Color? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val semanticsModifier = if (description != null) {
        Modifier.semantics { contentDescription = description }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .then(semanticsModifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 24.sp,
                lineHeight = 30.sp,
            ),
            color = textColor ?: colors.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun StepRow(
    state: LogState,
    onDraft: (LogDraft) -> Unit,
    onCorrect: () -> Unit,
    onDeleteStopped: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val draft = state.draft
    val afterStop = draft.correction?.afterStop == true
    val correcting = draft.correction != null && !afterStop
    val warmUpLabel = stringResource(Res.string.log_warm_up)
    val correctLabel = when {
        afterStop -> stringResource(Res.string.log_delete_set)
        correcting -> stringResource(Res.string.log_do_not_correct)
        else -> stringResource(Res.string.log_correct_previous)
    }
    val warmUpBackground = if (draft.warmUp) colors.text else colors.field
    val warmUpText = if (draft.warmUp) colors.background else colors.text
    val correctBackground = if (correcting) colors.text else colors.field
    val correctText = if (correcting) colors.background else colors.text
    val correctEnabled = afterStop || correcting || state.canCorrect
    val buttonStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(warmUpBackground)
                .semantics { selected = draft.warmUp }
                .clickable(role = Role.Button) { onDraft(draft.toggleWarmUp()) }
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            FittedText(
                text = warmUpLabel,
                style = buttonStyle.copy(color = warmUpText),
                minFontSize = 9.sp,
                modifier = Modifier.fillMaxWidth().height(24.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .alpha(if (correctEnabled) 1f else 0.45f)
                .clip(RoundedCornerShape(12.dp))
                .background(correctBackground)
                .clickable(enabled = correctEnabled, role = Role.Button) {
                    if (afterStop) {
                        onDeleteStopped()
                    } else if (correcting) {
                        onDraft(draft.cancelCorrection())
                    } else {
                        onCorrect()
                    }
                }
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            FittedText(
                text = correctLabel,
                style = buttonStyle.copy(color = correctText),
                minFontSize = 9.sp,
                modifier = Modifier.fillMaxWidth().height(24.dp),
            )
        }
    }
}

@Composable
private fun NoteField(note: String, onNote: (String) -> Unit, onFocus: (Boolean) -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = stringResource(Res.string.log_note)
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
        color = colors.text,
    )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicTextField(
            value = note,
            onValueChange = onNote,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .onFocusChanged { onFocus(it.isFocused) }
                .semantics { contentDescription = label },
            textStyle = textStyle,
            singleLine = false,
            cursorBrush = SolidColor(colors.primaryText),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (note.isEmpty()) {
                        Text(
                            text = label,
                            style = textStyle,
                            color = colors.secondaryText,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun MainButton(
    state: LogState,
    keypadOpen: Boolean,
    onDraft: (LogDraft) -> Unit,
    onLog: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val draft = state.draft
    val label = when {
        draft.correction?.afterStop == true -> stringResource(Res.string.log_done)
        draft.correction != null -> stringResource(Res.string.log_save_correction)
        draft.warmUp -> stringResource(Res.string.log_warm_up_action)
        else -> {
            val number = state.slots.firstOrNull { it.kind == LogSlotKind.CURRENT }
                ?.text
                ?.toIntOrNull()
                ?: 1
            stringResource(Res.string.log_set, number)
        }
    }
    val height = if (keypadOpen) 50.dp else 60.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryFill)
            .clickable(role = Role.Button) {
                val problem = draft.problem
                if (problem == null) {
                    onLog()
                } else if (draft.field != problem) {
                    onDraft(draft.open(problem))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TimerAwareMainButton(
    state: LogState,
    prepSeconds: Int,
    onDraft: (LogDraft) -> Unit,
    onLog: () -> Unit,
    onStartTimer: () -> Unit,
    onPrep: () -> Unit,
) {
    val draft = state.draft
    val timedControls = draft.correction == null &&
        (draft.kind == SetKind.TIME || draft.kind == SetKind.DISTANCE_TIME)
    if (!timedControls) {
        MainButton(state = state, keypadOpen = false, onDraft = onDraft, onLog = onLog)
        return
    }
    val problem = draft.problem
    val logWithGuard = {
        if (problem == null) {
            onLog()
        } else if (draft.field != problem) {
            onDraft(draft.open(problem))
        }
    }
    val startTimer = {
        if (problem == null) {
            onStartTimer()
        } else if (draft.field != problem) {
            onDraft(draft.open(problem))
        }
    }
    if (draft.kind == SetKind.TIME) {
        PrimaryButton(
            label = stringResource(Res.string.log_start_timer),
            height = 60.dp,
            onClick = { startTimer() },
        )
        TimerButtons(
            firstLabel = stringResource(Res.string.log_without_timer),
            firstDescription = stringResource(
                Res.string.log_without_timer_description,
                draft.text(LogField.SECOND),
            ),
            firstOnClick = { logWithGuard() },
            secondLabel = prepLabel(prepSeconds),
            secondDescription = prepDescription(prepSeconds),
            secondOnClick = onPrep,
        )
    } else {
        MainButton(state = state, keypadOpen = false, onDraft = onDraft, onLog = onLog)
        TimerButtons(
            firstLabel = stringResource(Res.string.log_start_timer),
            firstDescription = null,
            firstOnClick = { startTimer() },
            secondLabel = prepLabel(prepSeconds),
            secondDescription = prepDescription(prepSeconds),
            secondOnClick = onPrep,
        )
    }
}

@Composable
private fun prepLabel(seconds: Int): String =
    if (seconds > 0) {
        stringResource(Res.string.log_prep_seconds, seconds)
    } else {
        stringResource(Res.string.log_prep_none)
    }

@Composable
private fun prepDescription(seconds: Int): String =
    if (seconds > 0) {
        stringResource(Res.string.log_prep_change, seconds)
    } else {
        stringResource(Res.string.log_prep_none_change)
    }

@Composable
private fun TimerButtons(
    firstLabel: String,
    firstDescription: String?,
    firstOnClick: () -> Unit,
    secondLabel: String,
    secondDescription: String,
    secondOnClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TimerButton(
            label = firstLabel,
            description = firstDescription,
            onClick = firstOnClick,
            modifier = Modifier.weight(1f),
        )
        TimerButton(
            label = secondLabel,
            description = secondDescription,
            onClick = secondOnClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TimerButton(
    label: String,
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val descriptionModifier = if (description != null) {
        Modifier.semantics { contentDescription = description }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .then(descriptionModifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FittedText(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
                color = colors.text,
            ),
            minFontSize = 9.sp,
            modifier = Modifier.fillMaxWidth().height(24.dp),
        )
    }
}

@Composable
private fun PrimaryButton(
    label: String,
    height: Dp,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryFill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RunningCard(
    state: LogState,
    timer: SetTimer,
    time: Instant,
    compact: Boolean,
    modifier: Modifier = Modifier,
    timeHeight: Dp = 132.dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val preparing = timer.isPreparing(time)
    val prepLeft = timer.prepLeft(time)
    val elapsed = timer.elapsedSeconds(time)
    val reached = timer.goalReached(time)
    val timeText = if (preparing) prepLeft.toString() else Format.duration(elapsed)
    val goalText = Format.duration(timer.goalSeconds)
    val number = state.slots.firstOrNull { it.kind == LogSlotKind.CURRENT }
        ?.text
        ?.toIntOrNull()
        ?: 1
    val meters = timer.meters
    val title = when {
        preparing -> stringResource(Res.string.log_timer_preparing)
        timer.warmUp && meters != null -> stringResource(
            Res.string.log_timer_warm_up_distance,
            stringResource(Res.string.unit_meters, meters),
        )
        timer.warmUp -> stringResource(Res.string.log_timer_warm_up)
        meters != null -> stringResource(
            Res.string.log_timer_set_distance,
            number,
            stringResource(Res.string.unit_meters, meters),
        )
        else -> stringResource(Res.string.log_timer_set, number)
    }
    val goalLine = if (!preparing && reached) {
        stringResource(Res.string.log_timer_goal_reached, goalText)
    } else {
        stringResource(Res.string.log_timer_goal, goalText)
    }
    val progress = if (preparing || timer.goalSeconds <= 0) {
        0f
    } else {
        (elapsed.toFloat() / timer.goalSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val verticalPadding = if (compact) 12.dp else 18.dp
    val gap = if (compact) 8.dp else 12.dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .semantics { contentDescription = timeText }
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        FittedText(
            text = timeText,
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 112.sp,
                lineHeight = 106.sp,
                fontFeatureSettings = "tnum",
                color = colors.text,
            ),
            minFontSize = 12.sp,
            modifier = if (compact) {
                Modifier.fillMaxWidth().weight(1f)
            } else {
                Modifier.fillMaxWidth().height(timeHeight)
            },
        )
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
            text = goalLine,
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
private fun RunningMainButton(
    timer: SetTimer,
    time: Instant,
    onStopTimer: () -> Unit,
    onSkipPrep: () -> Unit,
) {
    val preparing = timer.isPreparing(time)
    PrimaryButton(
        label = if (preparing) {
            stringResource(Res.string.log_start_now)
        } else {
            stringResource(Res.string.log_stop_and_log)
        },
        height = 60.dp,
        onClick = if (preparing) onSkipPrep else onStopTimer,
    )
}

@Composable
private fun RunningCancelButton(onCancelTimer: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onCancelTimer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.log_cancel),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RestBar(
    rest: RestTimer,
    nowState: MutableState<Instant>,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = stringResource(Res.string.log_rest_title)
    val extend = stringResource(Res.string.log_rest_extend)
    val skip = stringResource(Res.string.log_skip)
    val titleStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
        color = RestBarText,
    )
    Row(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.restTimer)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            val density = LocalDensity.current
            val textMeasurer = rememberTextMeasurer()
            val widthPx = constraints.maxWidth
            val gapPx = with(density) { 8.dp.roundToPx() }
            val fittedTitle = remember(title, widthPx, titleStyle, density) {
                fitTextStyle(
                    textMeasurer = textMeasurer,
                    text = title,
                    widthPx = (widthPx * 0.45f).toInt().coerceAtLeast(1),
                    maxHeightPx = with(density) { 48.dp.roundToPx() },
                    style = titleStyle.copy(lineHeight = TextUnit.Unspecified),
                    minFontSize = 9.sp,
                    maxFontSize = titleStyle.fontSize,
                    maxLines = 1,
                    keepWordsWhole = false,
                )
            }
            val titleWidthPx = remember(fittedTitle, title) {
                textMeasurer.measure(
                    text = AnnotatedString(title),
                    style = fittedTitle.style,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
            }
            val clockWidthPx = (widthPx - titleWidthPx - gapPx).coerceAtLeast(1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(
                    text = title,
                    style = fittedTitle.style,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline(),
                )
                RestClock(
                    rest = rest,
                    nowState = nowState,
                    maxWidthPx = clockWidthPx,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        RestBarAction(text = extend, onClick = onExtend)
        RestBarAction(text = skip, onClick = onSkip)
    }
}

@Composable
private fun RestClock(
    rest: RestTimer,
    nowState: MutableState<Instant>,
    maxWidthPx: Int,
    modifier: Modifier = Modifier,
) {
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val time = nowState.value
    val text = Format.duration(remainingSeconds(rest, time))
    val style = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = "tnum",
        color = RestBarText,
    )
    val fitted = remember(text, maxWidthPx, density, style) {
        fitTextStyle(
            textMeasurer = textMeasurer,
            text = text,
            widthPx = maxWidthPx,
            maxHeightPx = with(density) { 48.dp.roundToPx() },
            style = style.copy(lineHeight = TextUnit.Unspecified),
            minFontSize = 9.sp,
            maxFontSize = style.fontSize,
            maxLines = 1,
            keepWordsWhole = false,
        )
    }
    BasicText(
        text = text,
        style = fitted.style,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

@Composable
private fun RestBarAction(text: String, onClick: () -> Unit) {
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .width(76.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FittedText(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
                color = RestBarText,
            ),
            minFontSize = 10.sp,
            modifier = Modifier.fillMaxWidth().height(32.dp),
        )
    }
}

@Composable
private fun FinishButton(onFinish: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .clickable(role = Role.Button, onClick = onFinish),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.log_finish),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private const val SLOT_COUNT = 4
