package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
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
        logged.takeLast(3).forEach { add(LogSlot(it, LogSlotKind.LOGGED)) }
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
        val at: MutableState<Instant>,
        val fired: MutableList<String> = mutableListOf(),
    )

    private fun scene(
        host: Host,
        name: String = "Тяга штанги в наклоне",
        last: String? = "Прошлый раз, 21 декабря: 60×8, 60×8",
        slotList: List<LogSlot> = slots(),
        workoutName: String = "Спина и ноги",
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbTheme(dark = false) {
            LogScreen(
                state = LogState(
                    name = name,
                    move = FigureMove.ROW,
                    last = last,
                    header = LogHeader(workoutName, startedAt),
                    slots = slotList,
                    draft = host.draft.value,
                    canCorrect = host.canCorrect.value,
                    note = host.note.value,
                    rest = host.rest.value,
                    canFinish = host.canFinish.value,
                ),
                onBack = { host.fired += "back" },
                onCard = { host.fired += "card" },
                onDraft = {
                    host.fired += "draft"
                    host.draft.value = it
                },
                onLog = { host.fired += "log" },
                onCorrect = { host.fired += "correct" },
                onNote = {
                    host.note.value = it
                    host.fired += "note:$it"
                },
                onExtend = { host.fired += "extend" },
                onSkip = { host.fired += "skip" },
                onFinish = { host.fired += "finish" },
                now = { host.at.value },
            )
        }
    }.also { scene ->
        render(scene)
    }

    private fun render(scene: ImageComposeScene, frames: Int = 4) {
        repeat(frames) { scene.render(FRAME_NANO) }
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
            scene.close()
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
            scene.close()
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
            scene.close()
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
            scene.close()
        }

        host.canCorrect.value = true
        val enabledScene = scene(host)
        try {
            enabledScene.clickNode(enabledScene.nodeByText("Исправить прошлый"))
            assertTrue("correct" in host.fired, "Correction did not fire: ${host.fired}")
        } finally {
            enabledScene.close()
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
            correctingScene.close()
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
            assertTrue(scene.nodes().any { it.text() == "Отдых" })
            assertTrue(scene.nodes().any { it.text() == "1:12" })
            assertFalse(scene.nodes().any { it.text() == "Закончить упражнение" })

            scene.clickNode(scene.nodeByText("+30 с"))
            assertTrue("extend" in host.fired)
            scene.clickNode(scene.nodeByText("Дальше"))
            assertTrue("skip" in host.fired)

            host.at.value = nowAt + 30.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "0:42" }, "Clock did not tick")

            host.at.value = nowAt + 72.seconds
            render(scene)
            assertFalse(scene.nodes().any { it.text() == "Отдых" }, "Rest bar did not disappear")
            assertFalse(scene.nodes().any { it.text() == "0:42" })
            assertTrue(scene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            scene.close()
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
            assertFalse(scene.nodes().any { it.text() == "Отдых" })
        } finally {
            scene.close()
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
            scene.close()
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
            repsScene.close()
        }

        val validHost = Host(draft = mutableStateOf(draft()), at = mutableStateOf(nowAt))
        val validScene = scene(validHost)
        try {
            validScene.clickNode(validScene.nodeByText("Записать подход 3"))
            assertTrue("log" in validHost.fired)
        } finally {
            validScene.close()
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
            scene.close()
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
            scene.close()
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
            scene.close()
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
                        onNote = {},
                        onExtend = {},
                        onSkip = {},
                        onFinish = {},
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
                scene.close()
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
                scene.close()
            }
        }
    }

    @Test
    fun restBarLabelAndTimeShareABaselineAndFitBigFont() = withLocale(ru) {
        val rest = RestTimer(nowAt + 600.seconds)
        val host = Host(
            draft = mutableStateOf(draft()),
            rest = mutableStateOf(rest),
            at = mutableStateOf(nowAt),
        )
        val scene = sizedScene(320, 640, 1.5f, host)
        try {
            val title = scene.nodeByText("Отдых").boundsInRoot
            val time = scene.nodeByText("10:00").boundsInRoot
            assertTrue(title.width > 0f && time.width > 0f)
            assertTrue(time.left >= title.right - 1f, "Time overlaps the label: $title, $time")
            assertTrue(time.right <= 320f + 1f, "Time does not fit on 320 dp: $time")
            assertTrue(time.height > 0f)
        } finally {
            scene.close()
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
            scene.close()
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
            restScene.close()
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
                    ),
                    onBack = {},
                    onCard = {},
                    onDraft = { host.draft.value = it },
                    onLog = {},
                    onCorrect = {},
                    onNote = {},
                    onExtend = {},
                    onSkip = {},
                    onFinish = {},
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
