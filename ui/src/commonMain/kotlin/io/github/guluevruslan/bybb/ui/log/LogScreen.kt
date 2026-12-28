package io.github.guluevruslan.bybb.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.how_to
import io.github.guluevruslan.bybb.ui.generated.resources.log_after_stop
import io.github.guluevruslan.bybb.ui.generated.resources.log_cancel
import io.github.guluevruslan.bybb.ui.generated.resources.log_correct_previous
import io.github.guluevruslan.bybb.ui.generated.resources.log_delete_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_do_not_correct
import io.github.guluevruslan.bybb.ui.generated.resources.log_done
import io.github.guluevruslan.bybb.ui.generated.resources.log_finish
import io.github.guluevruslan.bybb.ui.generated.resources.log_first_time
import io.github.guluevruslan.bybb.ui.generated.resources.log_note
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_change
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none_change
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_seconds
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest_extend
import io.github.guluevruslan.bybb.ui.generated.resources.log_rest_extend_description
import io.github.guluevruslan.bybb.ui.generated.resources.log_save_correction
import io.github.guluevruslan.bybb.ui.generated.resources.log_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_set_edit_description
import io.github.guluevruslan.bybb.ui.generated.resources.log_skip
import io.github.guluevruslan.bybb.ui.generated.resources.log_start_now
import io.github.guluevruslan.bybb.ui.generated.resources.log_start_timer
import io.github.guluevruslan.bybb.ui.generated.resources.log_stop_and_log
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_goal
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_goal_reached
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_preparing
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_set
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_set_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.log_timer_warm_up_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up_action
import io.github.guluevruslan.bybb.ui.generated.resources.log_without_timer
import io.github.guluevruslan.bybb.ui.generated.resources.log_without_timer_description
import io.github.guluevruslan.bybb.ui.generated.resources.past_warm_up_edit_description
import io.github.guluevruslan.bybb.ui.generated.resources.unit_meters
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.BybbTypography
import io.github.guluevruslan.bybb.ui.common.delayThenFrame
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
    val setId: String? = null,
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
    val extendSeconds: Int = RestTimer.DEFAULT_EXTEND_SECONDS,
    val showWarmUp: Boolean = true,
)

@Composable
fun LogScreen(
    state: LogState,
    onBack: () -> Unit,
    onCard: () -> Unit,
    onDraft: (LogDraft) -> Unit,
    onLog: () -> Unit,
    onCorrect: () -> Unit,
    onCorrectSet: (String) -> Unit,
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
    val slotsClickable = timer == null && state.draft.correction?.afterStop != true
    val onSlot: (LogSlot) -> Unit = { slot ->
        val setId = slot.setId
        if (setId != null) onCorrectSet(setId)
    }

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
                            Slots(
                                slots = state.slots,
                                correcting = correcting,
                                correctingWarmUp = state.draft.warmUp,
                                clickable = slotsClickable,
                                onSlot = onSlot,
                            )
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
                                Slots(
                                    slots = state.slots,
                                    correcting = correcting,
                                    correctingWarmUp = state.draft.warmUp,
                                    clickable = slotsClickable,
                                    onSlot = onSlot,
                                )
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
                                        if (
                                            state.draft.correction != null &&
                                            state.draft.correction?.afterStop != true
                                        ) {
                                            DeleteSetButton(onDeleteStopped)
                                        }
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
                                    extendSeconds = state.extendSeconds,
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
            val time = now()
            val previous = current.value
            val secondChanged =
                time.toEpochMilliseconds() / 1000L != previous.toEpochMilliseconds() / 1000L
            if (secondChanged || rest.isRunning(time) != rest.isRunning(previous)) {
                current.value = time
            }
            if (!rest.isRunning(time)) break
            val leftMs = (endsAt - time).inWholeMilliseconds
            if (leftMs <= 0L) break
            val remainder = leftMs % 1000L
            delayThenFrame(if (remainder == 0L) 1000L else remainder)
        }
    }
    return current
}

@Composable
private fun rememberTimerNow(timer: SetTimer?, now: () -> Instant): MutableState<Instant> {
    val current = remember(timer) { mutableStateOf(now()) }
    LaunchedEffect(timer) {
        if (timer == null) return@LaunchedEffect
        val countsFrom = timer.countsFrom
        while (true) {
            val time = now()
            val previous = current.value
            if (timerShownChanged(timer, previous, time)) {
                current.value = time
            }
            val delayMs = if (time < countsFrom) {
                val leftMs = (countsFrom - time).inWholeMilliseconds
                val remainder = leftMs % 1000L
                if (remainder == 0L) 1000L else remainder
            } else {
                val elapsedMs = (time - countsFrom).inWholeMilliseconds.coerceAtLeast(0)
                val remainder = elapsedMs % 1000L
                if (remainder == 0L) 1000L else 1000L - remainder
            }
            delayThenFrame(delayMs)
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
private fun Slots(
    slots: List<LogSlot>,
    correcting: Boolean,
    correctingWarmUp: Boolean,
    clickable: Boolean,
    onSlot: (LogSlot) -> Unit,
) {
    val padded = if (slots.size >= SLOT_COUNT) {
        slots
    } else {
        slots + List(SLOT_COUNT - slots.size) { LogSlot("", LogSlotKind.NEXT) }
    }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val currentIndex = padded.indexOfFirst { it.kind == LogSlotKind.CURRENT }
    val correctingId = padded.firstOrNull { it.kind == LogSlotKind.CORRECTING }?.setId
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val cellWidth = ((maxWidth - gap * (SLOT_COUNT - 1)) / SLOT_COUNT).coerceAtLeast(0.dp)
        val cellPx = with(density) { cellWidth.roundToPx() }
        val gapPx = with(density) { gap.roundToPx() }
        val viewportPx = constraints.maxWidth
        fun slotStart(index: Int): Int = index * (cellPx + gapPx)
        fun slotEnd(index: Int): Int = slotStart(index) + cellPx
        // Opening the screen and logging a set put CURRENT as the last visible cell.
        LaunchedEffect(currentIndex, padded.size) {
            if (currentIndex < 0) return@LaunchedEffect
            val target = (slotEnd(currentIndex) - viewportPx).coerceAtLeast(0)
            scrollState.scrollTo(target)
        }
        // A set opened for correction is scrolled into view.
        LaunchedEffect(correctingId, padded.size) {
            if (correctingId == null) return@LaunchedEffect
            val index = padded.indexOfFirst { it.setId == correctingId }
            if (index < 0) return@LaunchedEffect
            val start = slotStart(index)
            val end = slotEnd(index)
            val left = scrollState.value
            val target = when {
                start < left -> start
                end > left + viewportPx -> end - viewportPx
                else -> left
            }
            if (target != left) scrollState.scrollTo(target)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            padded.forEach { slot ->
                SlotCell(
                    slot = slot,
                    correcting = correcting,
                    correctingWarmUp = correctingWarmUp,
                    clickable = clickable && slot.setId != null,
                    onClick = { onSlot(slot) },
                    modifier = Modifier.width(cellWidth),
                )
            }
        }
    }
}

@Composable
private fun SlotCell(
    slot: LogSlot,
    correcting: Boolean,
    correctingWarmUp: Boolean,
    clickable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    val warmUp = slot.kind == LogSlotKind.WARM_UP ||
        (slot.kind == LogSlotKind.CORRECTING && correctingWarmUp)
    val description = when {
        warmUp -> stringResource(Res.string.past_warm_up_edit_description, slot.text)
        slot.kind == LogSlotKind.LOGGED || slot.kind == LogSlotKind.CORRECTING ->
            stringResource(Res.string.log_set_edit_description, slot.text)
        else -> null
    }
    val clickModifier = if (clickable && description != null) {
        Modifier
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(background)
            .border(2.dp, borderColor, shape)
            .then(clickModifier)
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
        if (state.showWarmUp) {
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
private fun DeleteSetButton(onDelete: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onDelete)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FittedText(
            text = stringResource(Res.string.log_delete_set),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
                color = colors.destructiveText,
            ),
            minFontSize = 9.sp,
            modifier = Modifier.fillMaxWidth().height(24.dp),
        )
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
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (note.isEmpty()) {
                            Text(
                                text = label,
                                style = textStyle,
                                color = colors.secondaryText,
                            )
                        }
                        innerTextField()
                    }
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
    extendSeconds: Int,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val time = nowState.value
    val clockTime = Format.duration(remainingSeconds(rest, time))
    val clockText = stringResource(Res.string.log_rest, clockTime)
    val extendText = stringResource(Res.string.log_rest_extend, extendSeconds)
    val skipText = stringResource(Res.string.log_skip)
    val description = stringResource(
        Res.string.log_rest_extend_description,
        clockTime,
        extendSeconds,
    )
    // The size is chosen from a template with the same number of digits, so
    // the clock does not jump when a digit changes every second.
    val templateClock = when {
        clockTime.length >= 7 -> "00:00:00"
        clockTime.length >= 5 -> "00:00"
        else -> "0:00"
    }
    val templateText = stringResource(Res.string.log_rest, templateClock)

    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth(),
    ) {
        val narrow = maxWidth < 360.dp
        val outerPad = 16.dp
        val leftPad = if (narrow) 12.dp else 16.dp
        val rightPad = if (narrow) 12.dp else 18.dp
        val outerPadPx = with(density) { outerPad.roundToPx() }
        val gapPx = with(density) { 8.dp.roundToPx() }
        val leftPadPx = with(density) { leftPad.roundToPx() }
        val rightPadPx = with(density) { rightPad.roundToPx() }
        val contentWidthPx = (constraints.maxWidth - outerPadPx * 2).coerceAtLeast(1)
        val metrics = remember(
            contentWidthPx,
            gapPx,
            leftPadPx,
            rightPadPx,
            skipText,
            extendText,
            templateText,
            typography,
            textMeasurer,
        ) {
            fitRestBar(
                contentWidthPx = contentWidthPx,
                gapPx = gapPx,
                leftPadPx = leftPadPx,
                rightPadPx = rightPadPx,
                skipText = skipText,
                extendText = extendText,
                templateText = templateText,
                typography = typography,
                measurer = textMeasurer,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = outerPad, end = outerPad, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.restTimer)
                    .semantics { contentDescription = description }
                    .clickable(role = Role.Button, onClick = onExtend)
                    .padding(horizontal = leftPad, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = clockText,
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = metrics.clockSp.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = RestBarText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = extendText,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = metrics.extendSp.sp,
                        ),
                        color = RestBarText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(with(density) { metrics.skipWidthPx.toDp() })
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.field)
                    .clickable(role = Role.Button, onClick = onSkip)
                    .padding(horizontal = rightPad, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = skipText,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = metrics.skipSp.sp,
                    ),
                    color = colors.text,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

private data class RestBarMetrics(
    val skipSp: Int,
    val extendSp: Int,
    val clockSp: Int,
    val skipWidthPx: Int,
)

private fun fitRestBar(
    contentWidthPx: Int,
    gapPx: Int,
    leftPadPx: Int,
    rightPadPx: Int,
    skipText: String,
    extendText: String,
    templateText: String,
    typography: BybbTypography,
    measurer: TextMeasurer,
): RestBarMetrics {
    fun bodyStyle(size: Int) = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = size.sp,
    )
    fun headingStyle(size: Int) = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = size.sp,
        fontFeatureSettings = "tnum",
    )
    fun width(text: String, style: TextStyle): Int = measurer.measure(
        text = AnnotatedString(text),
        style = style,
        maxLines = 1,
        softWrap = false,
        constraints = Constraints(),
    ).size.width

    val skipWidths = (16 downTo 9).associateWith { width(skipText, bodyStyle(it)) + rightPadPx * 2 }
    val extendWidths = (16 downTo 9).associateWith { width(extendText, bodyStyle(it)) }
    val templateWidths = (34 downTo 6).associateWith { width(templateText, headingStyle(it)) }

    fun leftWidth(skipSp: Int): Int = contentWidthPx - gapPx - skipWidths.getValue(skipSp)
    fun clockAvailable(skipSp: Int, extendSp: Int): Int =
        leftWidth(skipSp) - leftPadPx * 2 - extendWidths.getValue(extendSp) - gapPx - 1
    fun clockSize(skipSp: Int, extendSp: Int): Int {
        val available = clockAvailable(skipSp, extendSp)
        if (available <= 0) return 0
        return templateWidths.entries.firstOrNull { (_, w) -> w <= available }?.key ?: 0
    }

    val buttonRanges = listOf(
        (16 downTo 13) to (16 downTo 13),
        (16 downTo 13) to (12 downTo 9),
        (12 downTo 9) to (16 downTo 13),
        (12 downTo 9) to (12 downTo 9),
    )
    for (minClock in listOf(22, 16, 13, 10, 9, 6)) {
        for ((skipRange, extendRange) in buttonRanges) {
            for (skipSp in skipRange) {
                if (leftWidth(skipSp) <= 0) continue
                for (extendSp in extendRange) {
                    if (clockSize(skipSp, extendSp) >= minClock) {
                        return RestBarMetrics(
                            skipSp = skipSp,
                            extendSp = extendSp,
                            clockSp = clockSize(skipSp, extendSp),
                            skipWidthPx = skipWidths.getValue(skipSp),
                        )
                    }
                }
            }
        }
    }
    val skipSp = 9
    val extendSp = 9
    return RestBarMetrics(
        skipSp = skipSp,
        extendSp = extendSp,
        clockSp = clockSize(skipSp, extendSp).coerceAtLeast(6),
        skipWidthPx = skipWidths.getValue(skipSp),
    )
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
