package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class LogScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val nowAt = startedAt + 34.seconds

    private fun draft(
        kind: SetKind = SetKind.WEIGHT_REPS,
        values: SetValues = SetValues(weightGrams = 60_000, reps = 8),
    ) = LogDraft(
        itemId = "item",
        kind = kind,
        weightStepGrams = 2500,
        values = values,
    )

    private fun slots(current: String = "3", logged: List<String> = listOf("60×8", "60×8")) = buildList {
        logged.forEachIndexed { index, text ->
            add(LogSlot(text, LogSlotKind.LOGGED, "set-${index + 1}"))
        }
        add(LogSlot(current, LogSlotKind.CURRENT))
        var next = current.toIntOrNull()?.plus(1) ?: 1
        while (size < 4) {
            add(LogSlot(next.toString(), LogSlotKind.NEXT))
            next++
        }
    }

    private class Host(
        val draft: MutableState<LogDraft>,
        val note: MutableState<String> = mutableStateOf(""),
        val rest: MutableState<RestTimer> = mutableStateOf(RestTimer()),
        val canCorrect: MutableState<Boolean> = mutableStateOf(true),
        val canFinish: MutableState<Boolean> = mutableStateOf(true),
        val timer: MutableState<SetTimer?> = mutableStateOf(null),
        val prepSeconds: Int = 5,
        val extendSeconds: Int = 10,
        val showWarmUp: MutableState<Boolean> = mutableStateOf(true),
        val at: MutableState<Instant>,
        val slots: MutableState<List<LogSlot>>? = null,
        val fired: MutableList<String> = mutableListOf(),
    )

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun click(scene: ImageComposeScene, node: SemanticsNode) {
            scene.click(node.boundsInRoot.center.x, node.boundsInRoot.center.y) { render(it) }
        }

        // Renders frames for 320 ms so that a layer change settles before the next check.
        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    private fun scene(
        host: Host,
        name: String = "Тяга штанги в наклоне",
        last: String? = "Прошлый раз, 21 декабря: 60×8, 60×8",
        slotList: List<LogSlot> = slots(),
        workoutName: String = "Спина и ноги",
        clock: Clock? = null,
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbTheme(dark = false) {
            LogScreen(
                state = LogState(
                    name = name,
                    move = FigureMove.ROW,
                    last = last,
                    header = LogHeader(workoutName, startedAt),
                    slots = host.slots?.value ?: slotList,
                    draft = host.draft.value,
                    canCorrect = host.canCorrect.value,
                    note = host.note.value,
                    rest = host.rest.value,
                    canFinish = host.canFinish.value,
                    timer = host.timer.value,
                    prepSeconds = host.prepSeconds,
                    extendSeconds = host.extendSeconds,
                    showWarmUp = host.showWarmUp.value,
                ),
                onBack = { host.fired += "back" },
                onCard = { host.fired += "card" },
                onDraft = {
                    host.fired += "draft"
                    host.draft.value = it
                },
                onLog = { host.fired += "log" },
                onCorrect = { host.fired += "correct" },
                onCorrectSet = { host.fired += "correctSet:$it" },
                onNote = {
                    host.note.value = it
                    host.fired += "note:$it"
                },
                onExtend = { host.fired += "extend" },
                onSkip = { host.fired += "skip" },
                onFinish = { host.fired += "finish" },
                onStartTimer = { host.fired += "startTimer" },
                onStopTimer = { host.fired += "stopTimer" },
                onSkipPrep = { host.fired += "skipPrep" },
                onCancelTimer = { host.fired += "cancelTimer" },
                onPrep = { host.fired += "prep" },
                onDeleteStopped = { host.fired += "deleteStopped" },
                now = { host.at.value },
            )
        }
    }.also { scene ->
        if (clock != null) {
            repeat(4) { clock.render(scene) }
        } else {
            render(scene)
        }
    }

    private fun render(scene: ImageComposeScene, frames: Int = 4) {
        repeat(frames) { scene.frame(FRAME_NANO) }
    }

    private fun ImageComposeScene.clickNode(node: SemanticsNode) {
        click(node.center().x, node.center().y)
        render(this)
    }

    @Test
    fun stepsUpdateTheValueBlock() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            val more = scene.nodeByDescription("Вес, кг: Больше")
            scene.clickNode(more)
            assertEquals(62_500, host.draft.value.values.weightGrams)
            assertTrue(scene.nodes().any { it.text() == "62,5" })

            val less = scene.nodeByDescription("Вес, кг: Меньше")
            scene.clickNode(less)
            assertEquals(60_000, host.draft.value.values.weightGrams)
            assertTrue(scene.nodes().any { it.text() == "60" })

            val repsMore = scene.nodeByDescription("Повторы: Больше")
            scene.clickNode(repsMore)
            assertEquals(9, host.draft.value.values.reps)
            val repsLess = scene.nodeByDescription("Повторы: Меньше")
            scene.clickNode(repsLess)
            assertEquals(8, host.draft.value.values.reps)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun typingDecimalErasingAndNextWithKeypad() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            scene.clickNode(scene.nodeByText("60"))
            assertEquals(LogField.FIRST, host.draft.value.field)
            assertTrue(scene.nodes().any { it.text() == "Далее" })

            scene.clickNode(scene.nodeByText("6"))
            scene.clickNode(scene.nodeByText("1"))
            scene.clickNode(scene.nodeByDescription("Запятая"))
            assertEquals("61,", host.draft.value.text(LogField.FIRST, ','))
            scene.clickNode(scene.nodeByText("2"))
            scene.clickNode(scene.nodeByText("5"))
            assertEquals(61_250, host.draft.value.values.weightGrams)
            assertEquals("61,25", host.draft.value.text(LogField.FIRST, ','))
            assertTrue(scene.nodes().any { it.text() == "61,25" })

            scene.clickNode(scene.nodeByDescription("Стереть"))
            assertEquals("61,2", host.draft.value.text(LogField.FIRST, ','))
            assertEquals(61_200, host.draft.value.values.weightGrams)

            scene.clickNode(scene.nodeByText("Далее"))
            assertEquals(LogField.SECOND, host.draft.value.field)
            assertTrue(scene.nodes().any { it.text() == "Готово" })
            assertFalse(scene.nodes().any { it.text() == "Далее" })

            scene.clickNode(scene.nodeByText("Готово"))
            assertNull(host.draft.value.field)
            assertNull(host.draft.value.input)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun separatorIsInactiveOutsideWeight() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(
                draft(kind = SetKind.REPS, values = SetValues(reps = 12)).open(LogField.SECOND),
            ),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host, slotList = slots(current = "3", logged = listOf("10", "10")))
        try {
            val comma = scene.nodeByDescription("Запятая")
            scene.clickNode(comma)
            assertEquals(LogField.SECOND, host.draft.value.field)
            assertEquals(12, host.draft.value.values.reps)
            assertTrue(host.fired.isEmpty(), "Inactive separator changed the draft: ${host.fired}")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun correctionIsDisabledWithoutSetsAndCancelsWhileCorrecting() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(draft()),
            canCorrect = mutableStateOf(false),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            val disabled = scene.nodeByText("Исправить прошлый")
            scene.clickNode(disabled)
            assertTrue(host.fired.isEmpty(), "Disabled correction fired: ${host.fired}")
        } finally {
            scene.closeFrames()
        }

        host.canCorrect.value = true
        val enabledScene = scene(host)
        try {
            enabledScene.clickNode(enabledScene.nodeByText("Исправить прошлый"))
            assertTrue("correct" in host.fired, "Correction did not fire: ${host.fired}")
        } finally {
            enabledScene.closeFrames()
        }

        val correcting = draft().startCorrection(
            WorkoutSet(
                id = "s2",
                values = SetValues(weightGrams = 62_500, reps = 8),
                warmUp = false,
            ),
        )
        host.draft.value = correcting
        host.fired.clear()
        val correctingScene = scene(host)
        try {
            assertTrue(correctingScene.nodes().any { it.text() == "Сохранить исправление" })
            correctingScene.clickNode(correctingScene.nodeByText("Не исправлять"))
            assertNull(host.draft.value.correction)
            assertEquals(60_000, host.draft.value.values.weightGrams)
        } finally {
            correctingScene.closeFrames()
        }
    }

    @Test
    fun restBarAppearsTicksAndEndsWithChangingNow() = withLocale(ru) {
        val rest = RestTimer(nowAt + 72.seconds)
        val host = Host(
            draft = mutableStateOf(draft()),
            rest = mutableStateOf(rest),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            assertTrue(
                scene.nodes().any { it.description() == "Отдых 1:12, прибавить 10 секунд" },
            )
            assertFalse(scene.nodes().any { it.text() == "Закончить упражнение" })

            scene.clickNode(scene.nodeByDescription("Отдых 1:12, прибавить 10 секунд"))
            assertTrue("extend" in host.fired)
            scene.clickNode(scene.nodeByText("Продолжить"))
            assertTrue("skip" in host.fired)

            host.at.value = nowAt + 30.seconds
            render(scene)
            assertTrue(
                scene.nodes().any { it.description() == "Отдых 0:42, прибавить 10 секунд" },
                "Clock did not tick",
            )

            host.at.value = nowAt + 72.seconds
            render(scene)
            assertFalse(
                scene.nodes().any { it.description().startsWith("Отдых ") },
                "Rest bar did not disappear",
            )
            assertTrue(scene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarUsesExtendSecondsFromSettings() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(draft()),
            rest = mutableStateOf(RestTimer(nowAt + 72.seconds)),
            at = mutableStateOf(nowAt),
            extendSeconds = 15,
        )
        val scene = scene(host)
        try {
            val button = scene.nodeByDescription("Отдых 1:12, прибавить 15 секунд")
            assertEquals(
                listOf("Отдых 1:12", "+15"),
                button.config.valueOrNull(SemanticsProperties.Text)?.map { it.text },
            )
            assertFalse(scene.nodes().any { it.text() == "+10" })
            scene.clickNode(button)
            assertEquals(listOf("extend"), host.fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarTapOnClockOrPlusCallsExtendOnceAndContinueCallsSkip() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(draft()),
            rest = mutableStateOf(RestTimer(nowAt + 72.seconds)),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            val clock = scene.unmergedNodeByText("Отдых 1:12")
            scene.clickNode(clock)
            assertEquals(listOf("extend"), host.fired)

            host.fired.clear()
            val plus = scene.unmergedNodeByText("+10")
            scene.clickNode(plus)
            assertEquals(listOf("extend"), host.fired)

            host.fired.clear()
            // The left button is one merged node with the description and both texts.
            val extendButton = scene.nodeByDescription("Отдых 1:12, прибавить 10 секунд")
            assertEquals(
                androidx.compose.ui.semantics.Role.Button,
                extendButton.config.valueOrNull(SemanticsProperties.Role),
            )
            assertFalse(SemanticsProperties.LiveRegion in extendButton.config)
            assertEquals(
                listOf("Отдых 1:12", "+10"),
                extendButton.config.valueOrNull(SemanticsProperties.Text)?.map { it.text },
            )
            scene.clickNode(extendButton)
            assertEquals(listOf("extend"), host.fired)

            host.fired.clear()
            val skip = scene.nodeByText("Продолжить")
            scene.clickNode(skip)
            assertEquals(listOf("skip"), host.fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarFitsEverySizeLanguageAndClockWithoutCuttingText() {
        data class Case(val width: Int, val height: Int, val fontScale: Float)
        val sizes = listOf(
            Case(320, 640, 1f),
            Case(390, 844, 1f),
            Case(430, 932, 1f),
            Case(844, 390, 1f),
            Case(320, 640, 2f),
            Case(390, 844, 2f),
            Case(430, 932, 2f),
            Case(844, 390, 2f),
        )
        val clocks = listOf(45 to "0:45", 600 to "10:00")
        for (locale in listOf(ru, en)) {
            val russian = locale == ru
            for (case in sizes) {
                for ((seconds, clockText) in clocks) {
                    withLocale(locale) {
                        val host = Host(
                            draft = mutableStateOf(draft()),
                            rest = mutableStateOf(RestTimer(nowAt + seconds.seconds)),
                            at = mutableStateOf(nowAt),
                        )
                        val scene = sizedScene(
                            case.width,
                            case.height,
                            case.fontScale,
                            host,
                        )
                        try {
                            val clock = scene.unmergedNodeByText(
                                if (russian) "Отдых $clockText" else "Rest $clockText",
                            )
                            val plus = scene.unmergedNodeByText("+10")
                            val skipText = if (russian) "Продолжить" else "Continue"
                            val skipButton = scene.nodeByText(skipText)
                            val skip = scene.unmergedNodeByText(skipText)
                            val extend = scene.nodeByDescription(
                                if (russian) {
                                    "Отдых $clockText, прибавить 10 секунд"
                                } else {
                                    "Rest $clockText, add 10 seconds"
                                },
                            )
                            val label = "${case.width}x${case.height}@${case.fontScale} " +
                                "$clockText $locale"
                            val extendRect = extend.boundsInRoot
                            val skipRect = skipButton.boundsInRoot
                            val clockRect = clock.boundsInRoot
                            val plusRect = plus.boundsInRoot
                            for ((name, rect) in listOf(
                                "left" to extendRect,
                                "right" to skipRect,
                            )) {
                                assertTrue(
                                    rect.width > 0f &&
                                        rect.height > 0f &&
                                        rect.left >= -1f &&
                                        rect.right <= case.width + 1f &&
                                        rect.top >= -1f &&
                                        rect.bottom <= case.height + 1f,
                                    "$label: $name button is not inside the screen: $rect",
                                )
                                assertTrue(
                                    rect.height >= 60f - 1f,
                                    "$label: $name button is shorter than 60 dp: $rect",
                                )
                            }
                            assertTrue(
                                extendRect.right <= skipRect.left + 1f,
                                "$label: buttons overlap: $extendRect, $skipRect",
                            )
                            assertTrue(
                                clockRect.right <= plusRect.left + 1f,
                                "$label: clock overlaps +10: $clockRect, $plusRect",
                            )
                            assertTrue(
                                plusRect.right <= extendRect.right + 1f,
                                "$label: +10 is outside the left button: $plusRect, $extendRect",
                            )
                            assertTrue(
                                plusRect.left - clockRect.right >= 8f - 1f,
                                "$label: gap between clock and +10 is under 8 dp: " +
                                    "$clockRect, $plusRect",
                            )
                            for ((name, node) in listOf(
                                "clock" to clock,
                                "plus" to plus,
                                "skip" to skip,
                            )) {
                                val layouts = mutableListOf<TextLayoutResult>()
                                val got = node.config[SemanticsActions.GetTextLayoutResult]
                                    .action
                                    ?.invoke(layouts) == true
                                assertTrue(got && layouts.isNotEmpty(), "$label: no layout for $name")
                                for (layout in layouts) {
                                    assertTrue(
                                        layout.lineCount == 1,
                                        "$label: $name wraps: ${layout.lineCount} lines",
                                    )
                                    assertTrue(
                                        layout.getLineRight(0) - layout.getLineLeft(0) <=
                                            node.boundsInRoot.width + 1f,
                                        "$label: $name text is wider than the node: " +
                                            "${layout.getLineRight(0) - layout.getLineLeft(0)} vs " +
                                            "${node.boundsInRoot.width}",
                                    )
                                    assertTrue(
                                        layout.getLineBottom(0) - layout.getLineTop(0) <=
                                            node.boundsInRoot.height + 1f,
                                        "$label: $name line is taller than the node",
                                    )
                                    assertTrue(
                                        kotlin.math.abs(node.size.width - node.boundsInRoot.width) <= 1f &&
                                            kotlin.math.abs(node.size.height - node.boundsInRoot.height) <= 1f,
                                        "$label: $name is clipped: size ${node.size}, " +
                                            "bounds ${node.boundsInRoot}",
                                    )
                                }
                            }
                        } finally {
                            scene.closeFrames()
                        }
                    }
                }
            }
        }
    }

    @Test
    fun restInHeaderWhileKeypadIsOpen() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(draft().open(LogField.FIRST)),
            rest = mutableStateOf(RestTimer(nowAt + 72.seconds)),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            assertTrue(scene.nodes().any { it.text() == "Отдых 1:12" })
            assertFalse(
                scene.nodes().any { it.description() == "Отдых 1:12, прибавить 10 секунд" },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun loggingWithAProblemOpensKeypadOnThatField() = withLocale(ru) {
        val host = Host(
            draft = mutableStateOf(draft(values = SetValues(weightGrams = null, reps = 8))),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            scene.clickNode(scene.nodeByText("Записать подход 3"))
            assertFalse("log" in host.fired)
            assertEquals(LogField.FIRST, host.draft.value.field)

            scene.clickNode(scene.nodeByText("Записать подход 3"))
            assertFalse("log" in host.fired)
            assertEquals(LogField.FIRST, host.draft.value.field)
        } finally {
            scene.closeFrames()
        }

        val repsHost = Host(
            draft = mutableStateOf(draft(values = SetValues(weightGrams = 60_000, reps = null))),
            at = mutableStateOf(nowAt),
        )
        val repsScene = scene(repsHost)
        try {
            repsScene.clickNode(repsScene.nodeByText("Записать подход 3"))
            assertEquals(LogField.SECOND, repsHost.draft.value.field)
            assertFalse("log" in repsHost.fired)
        } finally {
            repsScene.closeFrames()
        }

        val validHost = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val validScene = scene(validHost)
        try {
            validScene.clickNode(validScene.nodeByText("Записать подход 3"))
            assertTrue("log" in validHost.fired)
        } finally {
            validScene.closeFrames()
        }
    }

    @Test
    fun backCardNoteAndFinishCallbacksFire() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            val card = scene.nodeByDescription("Как делать")
            scene.clickNode(card)
            assertTrue("card" in host.fired)

            scene.clickNode(scene.nodeByText("Закончить упражнение"))
            assertTrue("finish" in host.fired)

            assertTrue(scene.nodes().any { node -> node.description() == "Заметка к упражнению" })
            val back = scene.nodes().first { it.text() == "Спина и ноги" }
            scene.clickNode(back)
            assertTrue("back" in host.fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun headerShowsWorkoutNameAndHeadingShowsExerciseName() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host, workoutName = "Спина и ноги")
        try {
            assertTrue(scene.nodes().any { it.text() == "Спина и ноги" })
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            scene.clickNode(scene.nodeByText("Спина и ноги"))
            assertTrue("back" in host.fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpButtonTogglesSelectedState() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            val warmUp = scene.nodeByText("Разминка")
            assertEquals(false, warmUp.config.valueOrNull(SemanticsProperties.Selected))
            scene.clickNode(warmUp)
            assertTrue(host.draft.value.warmUp)
            val selected = scene.nodeByText("Разминка")
            assertEquals(true, selected.config.valueOrNull(SemanticsProperties.Selected))
            assertTrue(scene.nodes().any { it.text() == "Записать разминку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun correctionButtonTakesTheWholeWidthWhenWarmUpIsHidden() = withLocale(ru) {
        val working = WorkoutSet(
            id = "s2",
            values = SetValues(weightGrams = 62_500, reps = 8),
            warmUp = false,
        )
        data class Case(val draft: LogDraft, val label: String)
        val cases = listOf(
            Case(draft(), "Исправить прошлый"),
            Case(draft().startCorrection(working), "Не исправлять"),
            Case(draft().afterStop(working, listOf(working), emptyList()), "Удалить подход"),
        )
        for (case in cases) {
            val host = Host(
                draft = mutableStateOf(case.draft),
                showWarmUp = mutableStateOf(false),
                at = mutableStateOf(nowAt),
            )
            val scene = scene(host)
            try {
                assertFalse(scene.nodes().any { it.text() == "Разминка" })
                val rect = scene.nodeByText(case.label).boundsInRoot
                assertEquals(16f, rect.left, 1f, "${case.label} does not start on the content line")
                assertEquals(374f, rect.right, 1f, "${case.label} does not end on the content line")
                assertEquals(44f, rect.height, 1f, "${case.label} height changed")
            } finally {
                scene.closeFrames()
            }
        }

        val bothHost = Host(
            draft = mutableStateOf(draft()),
            at = mutableStateOf(nowAt),
        )
        val bothScene = scene(bothHost)
        try {
            val warmUp = bothScene.nodeByText("Разминка").boundsInRoot
            val correct = bothScene.nodeByText("Исправить прошлый").boundsInRoot
            assertEquals(warmUp.height, correct.height, 1f)
            assertTrue(warmUp.right < correct.left, "Buttons overlap: $warmUp, $correct")
        } finally {
            bothScene.closeFrames()
        }
    }

    @Test
    fun openKeypadShowsFieldNumberKeypadAndMainButtonTogether() = withLocale(ru) {
        val screens = listOf(
            Triple(320, 640, 1f),
            Triple(390, 844, 1f),
            Triple(390, 844, 1.5f),
        )
        for ((width, height, fontScale) in screens) {
            val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
            val scene = testScene(
                width = width,
                height = height,
                density = Density(1f, fontScale),
            ) {
                BybbTheme(dark = false) {
                    LogScreen(
                        state = LogState(
                            name = "Тяга штанги в наклоне",
                            move = FigureMove.ROW,
                            last = "Прошлый раз, 21 декабря: 60×8, 60×8",
                            header = LogHeader("Спина и ноги", startedAt),
                            slots = slots(),
                            draft = host.draft.value,
                            canCorrect = true,
                            note = "",
                            rest = RestTimer(),
                            canFinish = true,
                        ),
                        onBack = {},
                        onCard = {},
                        onDraft = { host.draft.value = it },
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
            }.also { render(it) }
            try {
                scene.clickNode(scene.nodeByText("60"))
                render(scene)
                for (label in listOf("60", "Далее", "Записать подход 3")) {
                    val node = scene.nodeByText(label)
                    val rect = node.boundsInRoot
                    assertTrue(
                        rect.width > 0f &&
                            rect.height > 0f &&
                            rect.top >= -1f &&
                            rect.bottom <= height + 1f &&
                            rect.left >= -1f &&
                            rect.right <= width + 1f,
                        "$label is not visible on ${width}x$height@$fontScale: $rect",
                    )
                }
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun landscapeKeypadShowsFieldNumberAllKeysAndMainButton() = withLocale(ru) {
        val screens = listOf(
            Triple(844, 390, 1f),
            Triple(640, 360, 1f),
        )
        for ((width, height, fontScale) in screens) {
            val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
            val scene = sizedScene(width, height, fontScale, host)
            try {
                scene.clickNode(scene.nodeByText("60"))
                render(scene)
                val labels = listOf("60", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "Далее", "Записать подход 3")
                for (label in labels) {
                    val node = scene.nodeByText(label)
                    val rect = node.boundsInRoot
                    assertTrue(
                        rect.width > 0f &&
                            rect.height > 0f &&
                            rect.top >= -1f &&
                            rect.bottom <= height + 1f &&
                            rect.left >= -1f &&
                            rect.right <= width + 1f,
                        "$label is not visible on ${width}x$height@$fontScale: $rect",
                    )
                }
                val number = scene.nodeByText("60").boundsInRoot
                val next = scene.nodeByText("Далее").boundsInRoot
                assertTrue(next.left > number.right, "Keypad is not beside the value block: $number, $next")
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun headerClockAndRestTextEndOnTheContentRightLine() = withLocale(ru) {
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            val clock = scene.nodeByText("0:34").boundsInRoot
            assertEquals(374f, clock.right, 1f)
        } finally {
            scene.closeFrames()
        }

        val restHost = Host(
            draft = mutableStateOf(draft().open(LogField.FIRST)),
            rest = mutableStateOf(RestTimer(nowAt + 72.seconds)),
            at = mutableStateOf(nowAt),
        )
        val restScene = scene(restHost)
        try {
            val rest = restScene.nodeByText("Отдых 1:12").boundsInRoot
            assertEquals(374f, rest.right, 1f)
        } finally {
            restScene.closeFrames()
        }
    }

    @Test
    fun timeControlsAndWrongValueOpensTheField() = withLocale(ru) {
        val timed = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
        val host = Host(draft = mutableStateOf(timed), at = mutableStateOf(nowAt))
        val scene = scene(host)
        try {
            assertTrue(scene.nodes().any { it.text() == "Цель" })
            assertTrue(scene.nodes().any { it.text() == "Запустить таймер" })
            assertTrue(scene.nodes().any { it.text() == "Без таймера" })
            assertTrue(scene.nodes().any { it.text() == "Подготовка 5 с" })
            assertEquals("Записать 1:15 без таймера", scene.nodeByDescription("Записать 1:15 без таймера").description())

            scene.clickNode(scene.nodeByDescription("Записать 1:15 без таймера"))
            assertTrue("log" in host.fired)
            scene.clickNode(scene.nodeByText("Запустить таймер"))
            assertTrue("startTimer" in host.fired)
            scene.clickNode(scene.nodeByDescription("Подготовка 5 с: изменить"))
            assertTrue("prep" in host.fired)
        } finally {
            scene.closeFrames()
        }

        val wrongHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = null))),
            at = mutableStateOf(nowAt),
        )
        val wrongScene = scene(wrongHost)
        try {
            wrongScene.clickNode(wrongScene.nodeByText("Запустить таймер"))
            assertEquals(LogField.SECOND, wrongHost.draft.value.field)
            assertFalse("startTimer" in wrongHost.fired)
        } finally {
            wrongScene.closeFrames()
        }

        val distance = draft(
            kind = SetKind.DISTANCE_TIME,
            values = SetValues(meters = 500, seconds = 120),
        )
        val distanceHost = Host(draft = mutableStateOf(distance), at = mutableStateOf(nowAt), prepSeconds = 0)
        val distanceScene = scene(distanceHost)
        try {
            assertTrue(distanceScene.nodes().any { it.text() == "Записать подход 3" })
            assertTrue(distanceScene.nodes().any { it.text() == "Запустить таймер" })
            assertTrue(distanceScene.nodes().any { it.text() == "Без подготовки" })
            assertEquals(
                "Без подготовки: изменить",
                distanceScene.nodeByDescription("Без подготовки: изменить").description(),
            )
            distanceScene.clickNode(distanceScene.nodeByText("Запустить таймер"))
            assertTrue("startTimer" in distanceHost.fired)
        } finally {
            distanceScene.closeFrames()
        }

        val wrongDistance = Host(
            draft = mutableStateOf(
                draft(
                    kind = SetKind.DISTANCE_TIME,
                    values = SetValues(meters = null, seconds = 120),
                ),
            ),
            at = mutableStateOf(nowAt),
        )
        val wrongDistanceScene = scene(wrongDistance)
        try {
            wrongDistanceScene.clickNode(wrongDistanceScene.nodeByText("Запустить таймер"))
            assertEquals(LogField.FIRST, wrongDistance.draft.value.field)
            assertFalse("startTimer" in wrongDistance.fired)
        } finally {
            wrongDistanceScene.closeFrames()
        }
    }

    @Test
    fun preparationCountsDownAndTurnsIntoCountingAtTheGoal() = withLocale(ru) {
        val start = startedAt
        val timer = SetTimer.start(
            now = start,
            prepSeconds = 5,
            goalSeconds = 75,
            meters = null,
            warmUp = false,
        )
        val host = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            rest = mutableStateOf(RestTimer(start + 72.seconds)),
            timer = mutableStateOf(timer),
            at = mutableStateOf(start),
        )
        val scene = scene(host)
        try {
            assertTrue(scene.nodes().any { it.text() == "Приготовьтесь" })
            assertTrue(scene.nodes().any { it.text() == "5" })
            assertTrue(scene.nodes().any { it.text() == "Цель 1:15, на ней будет сигнал" })
            assertTrue(scene.nodes().any { it.text() == "Начать сразу" })
            assertTrue(scene.nodes().any { it.text() == "Отменить" })
            assertEquals("5", scene.nodeByDescription("5").description())
            // The note, value blocks and the bottom bar are hidden while running.
            assertFalse(scene.nodes().any { it.text() == "Заметка к упражнению" })
            assertFalse(scene.nodes().any { it.text() == "Цель" && it.boundsInRoot.height > 0f })
            assertFalse(scene.nodes().any { it.description().startsWith("Отдых ") })
            assertFalse(scene.nodes().any { it.text() == "Закончить упражнение" })

            host.at.value = start + 2.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "3" }, "Preparation did not tick")

            host.at.value = start + 5.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "Идёт подход 3" })
            assertTrue(scene.nodes().any { it.text() == "0:00" })
            assertTrue(scene.nodes().any { it.text() == "Стоп и записать" })
            assertFalse(scene.nodes().any { it.text() == "Начать сразу" })

            host.at.value = start + 5.seconds + 42.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "0:42" })
            assertTrue(scene.nodes().any { it.text() == "Цель 1:15, на ней будет сигнал" })
            assertEquals("0:42", scene.nodeByDescription("0:42").description())

            host.at.value = start + 5.seconds + 74.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "1:14" })
            assertTrue(scene.nodes().any { it.text() == "Цель 1:15, на ней будет сигнал" })
            assertFalse(scene.nodes().any { it.text() == "Цель 1:15 достигнута, время идёт дальше" })

            host.at.value = start + 5.seconds + 75.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "1:15" })
            assertTrue(scene.nodes().any { it.text() == "Цель 1:15 достигнута, время идёт дальше" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningCallbacksAndKeypadYieldingToTheTimer() = withLocale(ru) {
        val start = startedAt
        val prepTimer = SetTimer(
            goalSeconds = 75,
            meters = null,
            warmUp = false,
            countsFrom = start + 5.seconds,
        )
        val prepHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(prepTimer),
            at = mutableStateOf(start),
        )
        val prepScene = scene(prepHost)
        try {
            prepScene.clickNode(prepScene.nodeByText("Начать сразу"))
            assertTrue("skipPrep" in prepHost.fired)
            prepScene.clickNode(prepScene.nodeByText("Отменить"))
            assertTrue("cancelTimer" in prepHost.fired)
        } finally {
            prepScene.closeFrames()
        }

        val counting = SetTimer(
            goalSeconds = 75,
            meters = null,
            warmUp = false,
            countsFrom = start,
        )
        val countingHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(counting),
            at = mutableStateOf(start),
        )
        val countingScene = scene(countingHost)
        try {
            // Below one second the stop callback is still called.
            countingScene.clickNode(countingScene.nodeByText("Стоп и записать"))
            assertTrue("stopTimer" in countingHost.fired)
            countingScene.clickNode(countingScene.nodeByText("Отменить"))
            assertTrue("cancelTimer" in countingHost.fired)
        } finally {
            countingScene.closeFrames()
        }

        val keypadHost = Host(
            draft = mutableStateOf(
                draft(kind = SetKind.TIME, values = SetValues(seconds = 75)).open(LogField.SECOND),
            ),
            timer = mutableStateOf(counting),
            at = mutableStateOf(start),
        )
        val keypadScene = scene(keypadHost)
        try {
            assertTrue(keypadScene.nodes().any { it.text() == "Стоп и записать" })
            assertFalse(keypadScene.nodes().any { it.text() == "Далее" })
            assertFalse(keypadScene.nodes().any { it.text() == "Записать подход 3" })
        } finally {
            keypadScene.closeFrames()
        }
    }

    @Test
    fun timerTitleComesFromTimerAndSlots() = withLocale(ru) {
        val start = startedAt
        val warmUpHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(
                SetTimer(goalSeconds = 75, meters = null, warmUp = true, countsFrom = start),
            ),
            at = mutableStateOf(start),
        )
        val warmUpScene = scene(warmUpHost)
        try {
            assertTrue(warmUpScene.nodes().any { it.text() == "Идёт разминка" })
            assertFalse(warmUpScene.nodes().any { it.text() == "Идёт подход 3" })
        } finally {
            warmUpScene.closeFrames()
        }

        val distanceHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(
                SetTimer(goalSeconds = 120, meters = 500, warmUp = false, countsFrom = start),
            ),
            at = mutableStateOf(start),
        )
        val distanceScene = scene(
            distanceHost,
            slotList = slots(current = "2"),
        )
        try {
            assertTrue(distanceScene.nodes().any { it.text() == "Идёт подход 2, 500 м" })
        } finally {
            distanceScene.closeFrames()
        }

        val warmDistanceHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(
                SetTimer(goalSeconds = 120, meters = 500, warmUp = true, countsFrom = start),
            ),
            at = mutableStateOf(start),
        )
        val warmDistanceScene = scene(warmDistanceHost)
        try {
            assertTrue(warmDistanceScene.nodes().any { it.text() == "Идёт разминка, 500 м" })
        } finally {
            warmDistanceScene.closeFrames()
        }
    }

    @Test
    fun stoppedSetCorrectsStepsAndDeletes() = withLocale(ru) {
        val logged = WorkoutSet(id = "s3", values = SetValues(seconds = 77), warmUp = false)
        val sets = listOf(
            WorkoutSet(id = "s1", values = SetValues(seconds = 75), warmUp = false),
            WorkoutSet(id = "s2", values = SetValues(seconds = 75), warmUp = false),
            logged,
        )
        val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(logged, sets, emptyList())
        val host = Host(
            draft = mutableStateOf(stopped),
            rest = mutableStateOf(RestTimer(nowAt + 72.seconds)),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host)
        try {
            assertTrue(scene.nodes().any { it.text() == "Получилось" })
            assertTrue(
                scene.nodes().any {
                    it.text() == "Подход записан. Если остановили не сразу, поправьте время."
                },
            )
            assertTrue(scene.nodes().any { it.text() == "Готово" })
            assertTrue(scene.nodes().any { it.text() == "Удалить подход" })
            assertTrue(
                scene.nodes().any { it.description() == "Отдых 1:12, прибавить 10 секунд" },
            )
            assertFalse(scene.nodes().any { it.text() == "Запустить таймер" })
            assertFalse(scene.nodes().any { it.text() == "Без таймера" })

            scene.clickNode(scene.nodeByDescription("Получилось: Больше"))
            assertEquals(78, host.draft.value.values.seconds)
            assertTrue(scene.nodes().any { it.text() == "1:18" })

            scene.clickNode(scene.nodeByText("Удалить подход"))
            assertTrue("deleteStopped" in host.fired)
            scene.clickNode(scene.nodeByText("Готово"))
            assertTrue("log" in host.fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun englishButtonsFitNarrowScreen() = withLocale(en) {
        val host = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            at = mutableStateOf(nowAt),
        )
        // A tall window keeps the whole column visible while the width stays 320 dp.
        val scene = sizedScene(320, 1200, 1f, host)
        try {
            for (label in listOf("Start the timer", "Without the timer", "Get ready: 5 s")) {
                val node = scene.nodes().firstOrNull { it.text() == label }
                    ?: error("Button '$label' was not found")
                val rect = node.boundsInRoot
                assertTrue(rect.width > 0f && rect.height > 0f, "$label has no size: $rect")
                assertTrue(rect.left >= -1f && rect.right <= 321f, "$label does not fit: $rect")
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningFitsLandscapeAndSmallScreenWithBigFont() = withLocale(ru) {
        val start = startedAt
        val landscapeHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
            timer = mutableStateOf(
                SetTimer(
                    goalSeconds = 75,
                    meters = null,
                    warmUp = false,
                    countsFrom = start - 42.seconds,
                ),
            ),
            at = mutableStateOf(start),
        )
        val landscapeScene = sizedScene(844, 390, 1f, landscapeHost)
        try {
            val time = landscapeScene.nodeByText("0:42")
            val stop = landscapeScene.nodeByText("Стоп и записать")
            val cancel = landscapeScene.nodeByText("Отменить")
            for ((label, node) in listOf("time" to time, "stop" to stop, "cancel" to cancel)) {
                val rect = node.boundsInRoot
                assertTrue(
                    rect.width > 0f &&
                        rect.height > 0f &&
                        rect.top >= -1f &&
                        rect.bottom <= 391f &&
                        rect.left >= -1f &&
                        rect.right <= 845f,
                    "$label is not visible in landscape: $rect",
                )
            }
            assertTrue(
                stop.boundsInRoot.left > time.boundsInRoot.right,
                "Stop is not beside the card: $time, $stop",
            )
            assertTrue(
                cancel.boundsInRoot.left > time.boundsInRoot.right,
                "Cancel is not beside the card: $time, $cancel",
            )
        } finally {
            landscapeScene.closeFrames()
        }

        val hourHost = Host(
            draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 3600))),
            timer = mutableStateOf(
                SetTimer(
                    goalSeconds = 3600,
                    meters = null,
                    warmUp = false,
                    countsFrom = start - 3725.seconds,
                ),
            ),
            at = mutableStateOf(start),
        )
        val hourScene = sizedScene(320, 640, 1.5f, hourHost)
        try {
            val time = hourScene.nodeByText("1:02:05")
            val rect = time.boundsInRoot
            assertTrue(rect.width > 0f && rect.height > 0f)
            assertTrue(rect.left >= -1f && rect.right <= 321f, "Time does not fit 320 dp: $rect")
            assertTrue(rect.top >= -1f && rect.bottom <= 641f, "Time does not fit the screen: $rect")
        } finally {
            hourScene.closeFrames()
        }
    }

    @Test
    fun runningButtonsStayInsideTheWindowAndBelowTheCard() = withLocale(ru) {
        val start = startedAt
        data class Case(
            val width: Int,
            val height: Int,
            val fontScale: Float,
            val elapsedSeconds: Int,
            val time: String,
        )

        val cases = listOf(
            Case(320, 640, 1f, 42, "0:42"),
            Case(320, 640, 1f, 3725, "1:02:05"),
            Case(390, 844, 1.5f, 42, "0:42"),
        )
        for (case in cases) {
            val host = Host(
                draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 3600))),
                timer = mutableStateOf(
                    SetTimer(
                        goalSeconds = 3600,
                        meters = null,
                        warmUp = false,
                        countsFrom = start - case.elapsedSeconds.seconds,
                    ),
                ),
                at = mutableStateOf(start),
            )
            val scene = sizedScene(case.width, case.height, case.fontScale, host)
            try {
                val card = scene.nodeByDescription(case.time).boundsInRoot
                val stop = scene.nodeByText("Стоп и записать").boundsInRoot
                val cancel = scene.nodeByText("Отменить").boundsInRoot
                for ((label, rect) in listOf("Stop" to stop, "Cancel" to cancel)) {
                    assertTrue(
                        rect.width > 0f &&
                            rect.height > 0f &&
                            rect.top >= -1f &&
                            rect.bottom <= case.height + 1f &&
                            rect.left >= -1f &&
                            rect.right <= case.width + 1f,
                        "$label is not inside ${case.width}x${case.height}@${case.fontScale}: $rect",
                    )
                }
                assertTrue(
                    card.bottom <= stop.top + 1f,
                    "The visible card overlaps the stop button at ${case.width}x${case.height}: $card, $stop",
                )
                assertTrue(
                    stop.bottom <= cancel.top + 1f,
                    "Stop and cancel overlap at ${case.width}x${case.height}: $stop, $cancel",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun loggedSlotsAreButtonsWithEditDescriptionsInBothLanguages() {
        data class Case(val locale: Locale, val set: String, val warmUp: String)
        val cases = listOf(
            Case(ru, "20×10: исправить", "20×10, разминка: исправить"),
            Case(en, "20×10: correct", "20×10, warm-up: correct"),
        )
        for (case in cases) {
            withLocale(case.locale) {
                val slotList = listOf(
                    LogSlot("20×10", LogSlotKind.WARM_UP, "s1"),
                    LogSlot("20×10", LogSlotKind.LOGGED, "s2"),
                    LogSlot("3", LogSlotKind.CURRENT),
                    LogSlot("4", LogSlotKind.NEXT),
                )
                val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
                val scene = scene(host, slotList = slotList)
                try {
                    val warmUp = scene.nodeByDescription(case.warmUp)
                    assertEquals(
                        Role.Button,
                        warmUp.config.valueOrNull(SemanticsProperties.Role),
                    )
                    val set = scene.nodes().first { it.description() == case.set }
                    assertEquals(Role.Button, set.config.valueOrNull(SemanticsProperties.Role))
                    assertEquals(42f, set.boundsInRoot.height, 1f)
                    scene.clickNode(set)
                    assertTrue(
                        "correctSet:s2" in host.fired,
                        "Logged slot tap did not fire: ${host.fired}",
                    )
                    host.fired.clear()
                    scene.clickNode(warmUp)
                    assertTrue(
                        "correctSet:s1" in host.fired,
                        "Warm-up slot tap did not fire: ${host.fired}",
                    )
                } finally {
                    scene.closeFrames()
                }
            }
        }
    }

    @Test
    fun correctingWarmUpSlotKeepsItsDescription() = withLocale(ru) {
        val set = WorkoutSet("s1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true)
        val slotList = buildLogSlots(
            logged = listOf(LoggedSlotItem("s1", "20×10", warmUp = true)),
            nextWorkingNumber = 1,
            correctingSetId = "s1",
        )
        val host = Host(
            draft = mutableStateOf(draft().startCorrection(set)),
            at = mutableStateOf(nowAt),
        )
        val scene = scene(host, slotList = slotList)
        try {
            val node = scene.nodeByDescription("20×10, разминка: исправить")
            scene.clickNode(node)
            assertTrue("correctSet:s1" in host.fired, "Correcting slot tap did not fire: ${host.fired}")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun slotsAreNotClickableWithRunningTimerOrAfterStop() {
        withLocale(ru) {
            val timer = SetTimer(
                goalSeconds = 75,
                meters = null,
                warmUp = false,
                countsFrom = nowAt,
            )
            val timerHost = Host(
                draft = mutableStateOf(draft(kind = SetKind.TIME, values = SetValues(seconds = 75))),
                timer = mutableStateOf(timer),
                at = mutableStateOf(nowAt),
            )
            val timerSlots = listOf(
                LogSlot("75", LogSlotKind.LOGGED, "s1"),
                LogSlot("2", LogSlotKind.CURRENT),
                LogSlot("3", LogSlotKind.NEXT),
                LogSlot("4", LogSlotKind.NEXT),
            )
            val timerScene = scene(timerHost, slotList = timerSlots)
            try {
                assertTrue(timerScene.nodes().any { it.text() == "Стоп и записать" })
                assertFalse(timerScene.nodes().any { it.description() == "75: исправить" })
                val slot = timerScene.nodes().first { it.text() == "75" }
                timerScene.clickNode(slot)
                assertTrue(
                    timerHost.fired.none { it.startsWith("correctSet") },
                    "A slot fired while the timer runs: ${timerHost.fired}",
                )
            } finally {
                timerScene.closeFrames()
            }

            val sets = listOf(
                WorkoutSet("s1", SetValues(seconds = 75), warmUp = false),
                WorkoutSet("s2", SetValues(seconds = 76), warmUp = false),
                WorkoutSet("s3", SetValues(seconds = 77), warmUp = false),
            )
            val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
                .afterStop(sets.last(), sets, emptyList())
            val stoppedHost = Host(draft = mutableStateOf(stopped), at = mutableStateOf(nowAt))
            val stoppedSlots = buildLogSlots(
                logged = listOf(
                    LoggedSlotItem("s1", "1:15", false),
                    LoggedSlotItem("s2", "1:16", false),
                    LoggedSlotItem("s3", "1:17", false),
                ),
                nextWorkingNumber = 3,
                correctingSetId = "s3",
            )
            val stoppedScene = scene(stoppedHost, slotList = stoppedSlots)
            try {
                assertTrue(stoppedScene.nodes().any { it.text() == "Удалить подход" })
                assertFalse(stoppedScene.nodes().any { it.description() == "1:17: исправить" })
                val slot = stoppedScene.nodes().first { it.text() == "1:16" }
                stoppedScene.clickNode(slot)
                assertTrue(
                    stoppedHost.fired.none { it.startsWith("correctSet") },
                    "A slot fired after a stopped timer: ${stoppedHost.fired}",
                )
            } finally {
                stoppedScene.closeFrames()
            }
        }
    }

    @Test
    fun sixSetsScrollToCurrentAndFirstSetIsReachableAndCorrectable() = withLocale(ru) {
        val logged = (1..6).map { LoggedSlotItem("s$it", "60×$it", false) }
        val slotList = buildLogSlots(logged, nextWorkingNumber = 7, correctingSetId = null)
        val host = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val clock = Clock()
        val scene = scene(host, slotList = slotList, clock = clock)
        try {
            val last = scene.nodeByDescription("60×6: исправить")
            assertEquals(83.5f, last.boundsInRoot.width, 1f, "A slot cell width changed")
            assertEquals(42f, last.boundsInRoot.height, 1f, "A slot cell height changed")
            val current = scene.nodeByText("7")
            assertTrue(
                current.boundsInRoot.left > last.boundsInRoot.right,
                "CURRENT is not after the last logged set",
            )
            assertTrue(
                current.boundsInRoot.right <= 374f + 1f,
                "CURRENT is not the last visible cell: ${current.boundsInRoot}",
            )
            assertTrue(
                scene.nodes().none {
                    it.description() == "60×1: исправить" && it.boundsInRoot.width > 0f
                },
                "The first set is visible before scrolling",
            )
            val anchor = scene.nodeByText("7").center()
            repeat(30) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = anchor,
                    scrollDelta = Offset(-40f, 0f),
                )
                clock.render(scene)
            }
            clock.settle(scene)
            val first = scene.nodes().firstOrNull {
                it.description() == "60×1: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The first slot did not become visible after scrolling")
            clock.click(scene, first)
            assertTrue(
                "correctSet:s1" in host.fired,
                "First slot tap did not fire: ${host.fired}",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun openingCorrectionScrollsItsSlotIntoView() = withLocale(ru) {
        val logged = (1..6).map { LoggedSlotItem("s$it", "60×$it", false) }
        val slotState = mutableStateOf(
            buildLogSlots(logged, nextWorkingNumber = 7, correctingSetId = null),
        )
        val host = Host(
            draft = mutableStateOf(draft()),
            at = mutableStateOf(nowAt),
            slots = slotState,
        )
        val clock = Clock()
        val scene = scene(host, clock = clock)
        try {
            val anchor = scene.nodeByText("7").center()
            repeat(30) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = anchor,
                    scrollDelta = Offset(-40f, 0f),
                )
                clock.render(scene)
            }
            clock.settle(scene)
            assertTrue(
                scene.nodes().any {
                    it.description() == "60×1: исправить" && it.boundsInRoot.width > 0f
                },
            )
            host.draft.value = draft().startCorrection(
                WorkoutSet("s6", SetValues(weightGrams = 60_000, reps = 6), warmUp = false),
            )
            slotState.value = buildLogSlots(logged, nextWorkingNumber = 7, correctingSetId = "s6")
            repeat(8) { clock.render(scene) }
            val corrected = scene.nodes().firstOrNull {
                it.description() == "60×6: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The corrected slot was not scrolled into view")
            assertTrue(corrected.boundsInRoot.right <= 374f + 1f)
        } finally {
            scene.closeFrames()
        }
    }

    private fun sizedScene(width: Int, height: Int, fontScale: Float, host: Host): ImageComposeScene =
        testScene(
            width = width,
            height = height,
            density = Density(1f, fontScale),
        ) {
            BybbTheme(dark = false) {
                LogScreen(
                    state = LogState(
                        name = "Тяга штанги в наклоне",
                        move = FigureMove.ROW,
                        last = "Прошлый раз, 21 декабря: 60×8, 60×8",
                        header = LogHeader("Спина и ноги", startedAt),
                        slots = slots(),
                        draft = host.draft.value,
                        canCorrect = true,
                        note = "",
                        rest = host.rest.value,
                        canFinish = true,
                        timer = host.timer.value,
                        prepSeconds = host.prepSeconds,
                        showWarmUp = host.showWarmUp.value,
                    ),
                    onBack = {},
                    onCard = {},
                    onDraft = { host.draft.value = it },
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
                    now = { host.at.value },
                )
            }
        }.also { render(it) }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
        return result
    }

    private fun ImageComposeScene.unmergedNodeByText(text: String): SemanticsNode =
        unmergedNodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Unmerged node '$text' was not found")

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.center(): Offset = boundsInRoot.center

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")
}
