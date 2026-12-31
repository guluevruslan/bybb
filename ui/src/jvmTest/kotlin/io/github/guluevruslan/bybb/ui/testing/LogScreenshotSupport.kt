package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogHeader
import io.github.guluevruslan.bybb.ui.log.LogScreen
import io.github.guluevruslan.bybb.ui.log.LogSlot
import io.github.guluevruslan.bybb.ui.log.LogSlotKind
import io.github.guluevruslan.bybb.ui.log.LogState
import kotlin.time.Instant

internal val logDefaultStartedAt: Instant = Instant.parse("2026-12-24T18:00:00Z")

internal fun logDraft(
    kind: SetKind = SetKind.WEIGHT_REPS,
    values: SetValues = SetValues(weightGrams = 60_000, reps = 8),
) = LogDraft(
    itemId = "item",
    kind = kind,
    weightStepGrams = 2500,
    values = values,
)

internal fun logSlots(
    logged: List<String>,
    current: String,
    correcting: Boolean = false,
): List<LogSlot> = buildList {
    logged.forEachIndexed { index, text ->
        add(LogSlot(text, LogSlotKind.LOGGED, "s${index + 1}"))
    }
    add(LogSlot(current, if (correcting) LogSlotKind.CORRECTING else LogSlotKind.CURRENT))
    var next = current.toIntOrNull()?.plus(1) ?: 1
    while (size < 4) {
        add(LogSlot(next.toString(), LogSlotKind.NEXT))
        next++
    }
}

internal fun logState(
    name: String = "Тяга штанги в наклоне",
    move: FigureMove = FigureMove.ROW,
    last: String? = "Прошлый раз, 21 декабря: 60×8, 60×8",
    slots: List<LogSlot> = logSlots(listOf("60×8", "60×8"), "3"),
    draft: LogDraft = logDraft(),
    canCorrect: Boolean = true,
    note: String = "",
    rest: RestTimer = RestTimer(),
    canFinish: Boolean = true,
    workoutName: String = "Спина и ноги",
    startedAt: Instant = logDefaultStartedAt,
    timer: SetTimer? = null,
    prepSeconds: Int = 5,
    showWarmUp: Boolean = true,
    color: ProgramColor = ProgramColor.MAIN.first(),
): LogState = LogState(
    name = name,
    move = move,
    last = last,
    header = LogHeader(workoutName, startedAt, color),
    slots = slots,
    draft = draft,
    canCorrect = canCorrect,
    note = note,
    rest = rest,
    canFinish = canFinish,
    timer = timer,
    prepSeconds = prepSeconds,
    showWarmUp = showWarmUp,
)

@Composable
internal fun LogScreenshotContent(
    state: LogState,
    now: () -> Instant,
) {
    LogScreen(
        state = state,
        onBack = {},
        onCard = {},
        onDraft = {},
        onLog = {},
        onCorrect = {},
        onCorrectSet = {},
        onNote = {},
        onExtend = {},
        onSkip = {},
        onFinish = {},
        onStartTimer = {},
        onStopTimer = {},
        onSkipPrep = {},
        onCancelTimer = {},
        onPrep = {},
        onDeleteStopped = {},
        now = now,
    )
}
