package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshot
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

    private fun state(
        name: String = "Тяга штанги в наклоне",
        move: FigureMove = FigureMove.ROW,
        last: String? = "Прошлый раз, 21 декабря: 60×8, 60×8",
        slots: List<LogSlot> = slots(listOf("60×8", "60×8"), "3"),
        draft: LogDraft = draft(),
        canCorrect: Boolean = true,
        note: String = "",
        rest: RestTimer = RestTimer(),
        canFinish: Boolean = true,
        workoutName: String = "Спина и ноги",
        timer: SetTimer? = null,
        prepSeconds: Int = 5,
        showWarmUp: Boolean = true,
    ) = LogState(
        name = name,
        move = move,
        last = last,
        header = LogHeader(workoutName, startedAt),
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
    private fun Content(state: LogState) {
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
            now = { nowAt },
        )
    }

    @Test
    fun logWeightRu() = screenshots("log-weight-ru") {
        Content(state(rest = RestTimer(nowAt + 72.seconds)))
    }

    @Test
    fun logWorkingSetRu() = screenshots("log-working-set-ru") {
        Content(state(showWarmUp = false, rest = RestTimer()))
    }

    @Test
    fun logWorkingSetEn() = screenshots(
        name = "log-working-set-en",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
        locale = java.util.Locale.ENGLISH,
    ) {
        Content(
            state(
                name = "Bent-over barbell row",
                workoutName = "Back and legs",
                last = "Last time, 21 December: 60×8, 60×8",
                showWarmUp = false,
                rest = RestTimer(),
            ),
        )
    }

    @Test
    fun restBarLightRu() = screenshot(
        fileName = "rest-bar-light-ru.png",
        width = 390,
        height = 844,
    ) {
        Content(state(rest = RestTimer(nowAt + 45.seconds)))
    }

    @Test
    fun restBarDarkRu() = screenshot(
        fileName = "rest-bar-dark-ru.png",
        width = 390,
        height = 844,
        dark = true,
    ) {
        Content(state(rest = RestTimer(nowAt + 45.seconds)))
    }

    @Test
    fun restBarNarrowTenMinutesRu() = screenshot(
        fileName = "rest-bar-320-1000-ru.png",
        width = 320,
        height = 640,
    ) {
        Content(state(rest = RestTimer(nowAt + 600.seconds)))
    }

    @Test
    fun restBarBigFontRu() = screenshot(
        fileName = "rest-bar-font2-ru.png",
        width = 390,
        height = 844,
        fontScale = 2f,
    ) {
        Content(state(rest = RestTimer(nowAt + 45.seconds)))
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
    ) {
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 75)),
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
                prepSeconds = 5,
            ),
        )
    }

    @Test
    fun logDistanceRu() = screenshots(
        name = "log-distance-ru",
    ) {
        Content(
            state(
                name = "Бег",
                move = FigureMove.RUN,
                draft = draft(
                    kind = SetKind.DISTANCE_TIME,
                    values = SetValues(meters = 500, seconds = 120),
                ),
                last = "Прошлый раз, 21 декабря: 500 м за 2:00, 500 м за 2:00",
                slots = slots(listOf("500", "500"), "3"),
                rest = RestTimer(),
                canFinish = true,
                prepSeconds = 5,
            ),
        )
    }

    @Test
    fun logTimerRu() = screenshots(name = "log-timer-ru") {
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 75)),
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
                timer = timer(goal = 75, elapsed = 42),
            ),
        )
    }

    @Test
    fun logTimerPrepRu() = screenshots(
        name = "log-timer-prep-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 75)),
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
                timer = timer(goal = 75, elapsed = -3),
            ),
        )
    }

    @Test
    fun logTimerGoalRu() = screenshots(
        name = "log-timer-goal-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 75)),
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
                timer = timer(goal = 75, elapsed = 82),
            ),
        )
    }

    @Test
    fun logTimerHourRu() = screenshots(
        name = "log-timer-hour-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW),
    ) {
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 3600)),
                last = "Прошлый раз, 21 декабря: 1:00:00, 1:00:00",
                slots = slots(listOf("1:00:00", "1:00:00"), "3"),
                rest = RestTimer(),
                canFinish = true,
                timer = timer(goal = 3600, elapsed = 3725),
            ),
        )
    }

    @Test
    fun logStoppedRu() = screenshots(name = "log-stopped-ru") {
        val loggedSet = WorkoutSet(
            id = "s3",
            values = SetValues(seconds = 77),
            warmUp = false,
        )
        val sets = listOf(
            WorkoutSet(id = "s1", values = SetValues(seconds = 75), warmUp = false),
            WorkoutSet(id = "s2", values = SetValues(seconds = 75), warmUp = false),
            loggedSet,
        )
        val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(loggedSet, sets, emptyList())
        Content(
            state(
                name = "Планка",
                move = FigureMove.PLANK,
                draft = stopped,
                last = "Прошлый раз, 21 декабря: 1:15, 1:15",
                slots = listOf(
                    LogSlot("1:15", LogSlotKind.LOGGED),
                    LogSlot("1:17", LogSlotKind.CORRECTING),
                    LogSlot("3", LogSlotKind.CURRENT),
                    LogSlot("4", LogSlotKind.NEXT),
                ),
                rest = RestTimer(nowAt + 72.seconds),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logTimerEn() = screenshots(
        name = "log-timer-en",
        screens = listOf(TestScreen.NORMAL),
        locale = java.util.Locale.ENGLISH,
    ) {
        Content(
            state(
                name = "Plank",
                move = FigureMove.PLANK,
                workoutName = "Core",
                last = "Last time, 21 December: 1:15, 1:15",
                draft = draft(kind = SetKind.TIME, values = SetValues(seconds = 75)),
                slots = slots(listOf("1:15", "1:15"), "3"),
                rest = RestTimer(),
                canFinish = true,
                timer = timer(goal = 75, elapsed = 42),
            ),
        )
    }

    @Test
    fun logStoppedEn() = screenshots(
        name = "log-stopped-en",
        screens = listOf(TestScreen.NORMAL),
        locale = java.util.Locale.ENGLISH,
    ) {
        val loggedSet = WorkoutSet(
            id = "s3",
            values = SetValues(seconds = 77),
            warmUp = false,
        )
        val sets = listOf(
            WorkoutSet(id = "s1", values = SetValues(seconds = 75), warmUp = false),
            WorkoutSet(id = "s2", values = SetValues(seconds = 75), warmUp = false),
            loggedSet,
        )
        val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(loggedSet, sets, emptyList())
        Content(
            state(
                name = "Plank",
                move = FigureMove.PLANK,
                workoutName = "Core",
                last = "Last time, 21 December: 1:15, 1:15",
                draft = stopped,
                slots = listOf(
                    LogSlot("1:15", LogSlotKind.LOGGED),
                    LogSlot("1:17", LogSlotKind.CORRECTING),
                    LogSlot("3", LogSlotKind.CURRENT),
                    LogSlot("4", LogSlotKind.NEXT),
                ),
                rest = RestTimer(nowAt + 72.seconds),
                canFinish = true,
            ),
        )
    }

    private fun timer(goal: Int, elapsed: Int): SetTimer = SetTimer(
        goalSeconds = goal,
        meters = null,
        warmUp = false,
        countsFrom = nowAt - elapsed.seconds,
    )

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
    fun logManySetsRu() = screenshots("log-many-sets-ru") {
        val logged = listOf(
            LoggedSlotItem("s1", "60×8", false),
            LoggedSlotItem("s2", "62,5×8", false),
            LoggedSlotItem("s3", "65×8", false),
            LoggedSlotItem("s4", "65×8", false),
            LoggedSlotItem("s5", "67,5×8", false),
            LoggedSlotItem("s6", "67,5×8", false),
        )
        Content(
            state(
                slots = buildLogSlots(logged, nextWorkingNumber = 7, correctingSetId = null),
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logCorrectFirstRu() = screenshots(
        name = "log-correct-first-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        val logged = listOf(
            LoggedSlotItem("s1", "60×8", false),
            LoggedSlotItem("s2", "62,5×8", false),
            LoggedSlotItem("s3", "65×8", false),
        )
        val correcting = draft().startCorrection(
            WorkoutSet(
                id = "s1",
                values = SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            ),
        )
        Content(
            state(
                slots = buildLogSlots(logged, nextWorkingNumber = 4, correctingSetId = "s1"),
                draft = correcting,
                rest = RestTimer(),
                canFinish = true,
            ),
        )
    }

    @Test
    fun logCorrect360Ru() {
        val correcting = draft().startCorrection(
            WorkoutSet(
                id = "s2",
                values = SetValues(weightGrams = 62_500, reps = 8),
                warmUp = false,
            ),
        )
        val correctingState = state(
            slots = buildList {
                add(LogSlot("60×8", LogSlotKind.LOGGED))
                add(LogSlot("62,5×8", LogSlotKind.CORRECTING))
                add(LogSlot("3", LogSlotKind.CURRENT))
                add(LogSlot("4", LogSlotKind.NEXT))
            },
            draft = correcting,
            rest = RestTimer(),
            canFinish = true,
        )
        screenshot(
            fileName = "log-correct-360-light-ru.png",
            width = 360,
            height = 800,
        ) {
            Content(correctingState)
        }
        screenshot(
            fileName = "log-correct-360-dark-ru.png",
            width = 360,
            height = 800,
            dark = true,
        ) {
            Content(correctingState)
        }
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

    @Test
    fun logPrepRu() = screenshots("log-prep-ru") {
        PrepSheet(
            name = "Планка",
            seconds = 5,
            onSeconds = {},
            onDone = {},
            onClose = {},
        )
    }

    @Test
    fun logPrepEn() = screenshots(
        name = "log-prep-en",
        screens = listOf(TestScreen.NORMAL),
        locale = java.util.Locale.ENGLISH,
    ) {
        PrepSheet(
            name = "Plank",
            seconds = 5,
            onSeconds = {},
            onDone = {},
            onClose = {},
        )
    }
}
