package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.test.Test

class LogScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val nowAt = startedAt + 34.minutesAndSeconds()

    private fun Int.minutesAndSeconds() = (this * 60 + 12).seconds

    private fun draft(
        kind: SetKind = SetKind.WEIGHT_REPS,
        values: SetValues = SetValues(weightGrams = 60_000, reps = 8),
    ) = LogDraft(
        itemId = "item",
        kind = kind,
        weightStepGrams = 2500,
        values = values,
    )

    private fun slots(logged: List<String>, current: String, correcting: Boolean = false) = buildList {
        logged.takeLast(3).forEach { add(LogSlot(it, LogSlotKind.LOGGED)) }
        add(LogSlot(current, if (correcting) LogSlotKind.CORRECTING else LogSlotKind.CURRENT))
        var next = current.toIntOrNull()?.plus(1) ?: 1
        while (size < 4) {
            add(LogSlot(next.toString(), LogSlotKind.NEXT))
            next++
        }
    }

    private fun state(
        name: String = "Тяга штанги в наклоне",
        last: String? = "Прошлый раз, 21 декабря: 60×8, 60×8",
        slots: List<LogSlot> = slots(listOf("60×8", "60×8"), "3"),
        draft: LogDraft = draft(),
        canCorrect: Boolean = true,
        note: String = "",
        rest: RestTimer = RestTimer(),
        canFinish: Boolean = true,
        workoutName: String = "Спина и ноги",
    ) = LogState(
        name = name,
        move = FigureMove.ROW,
        last = last,
        header = LogHeader(workoutName, startedAt),
        slots = slots,
        draft = draft,
        canCorrect = canCorrect,
        note = note,
        rest = rest,
        canFinish = canFinish,
    )

    @Composable
    private fun Content(state: LogState) {
        LogScreen(
            state = state,
            onBack = {},
            onCard = {},
            onDraft = {},
            onLog = {},
            onCorrect = {},
            onNote = {},
            onExtend = {},
            onSkip = {},
            onFinish = {},
            now = { nowAt },
        )
    }

    @Test
    fun logWeightRu() = screenshots("log-weight-ru") {
        Content(state(rest = RestTimer(nowAt + 72.seconds)))
    }

    @Test
    fun logKeypadRu() = screenshots("log-keypad-ru") {
        val typed = draft()
            .open(LogField.FIRST)
            .digit('6')
            .digit('1')
            .separator()
            .digit('2')
            .digit('5')
        Content(state(draft = typed, rest = RestTimer()))
    }

    @Test
    fun logRepsRu() = screenshots(
        name = "log-reps-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            state(
                draft = draft(kind = SetKind.REPS, values = SetValues(reps = 12)),
                last = "Прошлый раз, 21 декабря: 12, 12",
                slots = slots(listOf("12", "12"), "3"),
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logTimeRu() = screenshots(
        name = "log-time-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            state(
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 60)),
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logDistanceRu() = screenshots(
        name = "log-distance-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW),
    ) {
        Content(
            state(
                draft = draft(
                    kind = SetKind.DISTANCE_TIME,
                    values = SetValues(meters = 500, seconds = 120),
                ),
                last = "Прошлый раз, 21 декабря: 500 м за 2:00, 500 м за 2:00",
                slots = slots(listOf("500", "500"), "3"),
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logCorrectRu() = screenshots(
        name = "log-correct-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        val correcting = draft().startCorrection(
            WorkoutSet(
                id = "s2",
                values = SetValues(weightGrams = 62_500, reps = 8),
                warmUp = false,
            ),
        )
        Content(
            state(
                slots = buildList {
                    add(LogSlot("60×8", LogSlotKind.LOGGED))
                    add(LogSlot("62,5×8", LogSlotKind.CORRECTING))
                    add(LogSlot("3", LogSlotKind.CURRENT))
                    add(LogSlot("4", LogSlotKind.NEXT))
                },
                draft = correcting,
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logFirstEn() = screenshots(
        name = "log-first-en",
        screens = listOf(TestScreen.NORMAL),
        locale = java.util.Locale.ENGLISH,
    ) {
        Content(
            state(
                name = "Bent-over barbell row",
                workoutName = "Back and legs",
                last = null,
                canCorrect = false,
                draft = draft(values = SetValues(weightGrams = 20_000, reps = 10)),
                slots = slots(emptyList(), "1"),
                rest = RestTimer(),
                canFinish = false,
            ),
        )
    }
}
