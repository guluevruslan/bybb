package io.github.guluevruslan.bybb.ui.activity

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ActivityScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val nowAt = startedAt + 2052.seconds // 34:12

    private fun state(
        timer: ActivityTimer = ActivityTimer(runningSince = nowAt - 754.seconds),
        plannedMinutes: Int? = 30,
        last: String? = "Прошлый раз, 21 декабря: 30 минут",
        name: String = "Йога",
        workoutName: String = "Спина и ноги",
    ) = ActivityState(
        name = name,
        move = FigureMove.YOGA,
        last = last,
        header = ActivityHeader(workoutName, startedAt),
        timer = timer,
        plannedMinutes = plannedMinutes,
    )

    private fun sceneOf(
        state: ActivityState,
        at: () -> Instant = { nowAt },
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        fired: MutableList<String> = mutableListOf(),
        timerState: androidx.compose.runtime.MutableState<ActivityState> = mutableStateOf(state),
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f, fontScale),
    ) {
        BybbTheme(dark = false) {
            ActivityScreen(
                state = timerState.value,
                onBack = { fired += "back" },
                onCard = { fired += "card" },
                onStart = { fired += "start" },
                onPause = { fired += "pause" },
                onAddMinutes = { fired += "minutes:$it" },
                onLog = { fired += "log" },
                now = at,
            )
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
    fun callbacksAndTexts() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = sceneOf(state(), fired = fired).also { render(it) }
        try {
            assertTrue(scene.nodes().any { it.text() == "Йога" })
            assertTrue(scene.nodes().any { it.text() == "Прошлый раз, 21 декабря: 30 минут" })
            assertTrue(scene.nodes().any { it.text() == "34:12" })
            assertTrue(scene.nodes().any { it.text() == "12:34" })
            assertTrue(scene.nodes().any { it.text() == "План: 30 минут" })
            val pause = scene.nodeByText("Пауза")
            assertTrue(scene.nodes().any { it.text() == "Записать 13 минут" })

            scene.clickNode(scene.nodeByDescription("Меньше на 5 минут"))
            scene.clickNode(scene.nodeByDescription("Больше на 5 минут"))
            scene.clickNode(scene.nodeByDescription("Как делать"))
            scene.clickNode(pause)
            scene.clickNode(scene.nodeByText("Записать 13 минут"))
            scene.clickNode(scene.nodeByText("Спина и ноги"))

            assertEquals(
                listOf(
                    "minutes:-5",
                    "minutes:5",
                    "card",
                    "pause",
                    "log",
                    "back",
                ),
                fired,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startAndContinueLabels() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val startScene = sceneOf(
            state(timer = ActivityTimer(), last = null),
            fired = fired,
        ).also { render(it) }
        try {
            assertTrue(startScene.nodes().any { it.text() == "Первый раз с этим занятием" })
            assertTrue(startScene.nodes().any { it.text() == "Начать" })
            startScene.clickNode(startScene.nodeByText("Начать"))
            assertEquals(listOf("start"), fired)
        } finally {
            startScene.closeFrames()
        }

        val continued = mutableListOf<String>()
        val continueScene = sceneOf(
            state(timer = ActivityTimer(accumulatedSeconds = 754)),
            fired = continued,
        ).also { render(it) }
        try {
            assertTrue(continueScene.nodes().any { it.text() == "Продолжить" })
            continueScene.clickNode(continueScene.nodeByText("Продолжить"))
            assertEquals(listOf("start"), continued)
        } finally {
            continueScene.closeFrames()
        }
    }

    @Test
    fun textsBelowMinuteOverHourPlanDoneAndNoPlan() = withLocale(ru) {
        val below = sceneOf(state(timer = ActivityTimer(accumulatedSeconds = 12))).also { render(it) }
        try {
            assertTrue(below.nodes().any { it.text() == "0:12" })
            assertTrue(below.nodes().any { it.text() == "Записать 12 с" })
            assertTrue(below.nodes().any { it.text() == "План: 30 минут" })
        } finally {
            below.closeFrames()
        }

        val hour = sceneOf(
            state(timer = ActivityTimer(runningSince = nowAt - 3725.seconds)),
        ).also { render(it) }
        try {
            assertTrue(hour.nodes().any { it.text() == "1:02:05" })
            val log = hour.nodes().first { it.text().startsWith("Записать ") }
            assertEquals("Записать 62 минуты", log.text())
        } finally {
            hour.closeFrames()
        }

        val reachedRunning = sceneOf(
            state(timer = ActivityTimer(runningSince = nowAt - 1800.seconds), plannedMinutes = 30),
        ).also { render(it) }
        try {
            assertTrue(
                reachedRunning.nodes().any {
                    it.text() == "План 30 минут выполнен, время идёт дальше"
                },
            )
        } finally {
            reachedRunning.closeFrames()
        }

        val reachedPaused = sceneOf(
            state(timer = ActivityTimer(accumulatedSeconds = 1800), plannedMinutes = 30),
        ).also { render(it) }
        try {
            assertTrue(reachedPaused.nodes().any { it.text() == "План 30 минут выполнен" })
        } finally {
            reachedPaused.closeFrames()
        }

        val noPlan = sceneOf(
            state(timer = ActivityTimer(accumulatedSeconds = 60), plannedMinutes = null),
        ).also { render(it) }
        try {
            assertFalse(noPlan.nodes().any { it.text().contains("План") })
        } finally {
            noPlan.closeFrames()
        }
    }

    @Test
    fun logBelowOneSecondIsDisabledWithHint() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = sceneOf(state(timer = ActivityTimer()), fired = fired).also { render(it) }
        try {
            assertTrue(scene.nodes().any { it.text() == "Запустите таймер или прибавьте минуты" })
            val log = scene.nodeByText("Записать")
            assertTrue(log.boundsInRoot.width > 0f && log.boundsInRoot.height > 0f)
            scene.clickNode(log)
            assertFalse("log" in fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun buttonsStayInsideWindowAtNarrowAndBigFont() = withLocale(ru) {
        val cases = listOf(
            Triple(320, 640, 1f),
            Triple(320, 640, 1.5f),
            Triple(390, 844, 1.5f),
        )
        for ((width, height, fontScale) in cases) {
            val scene = sceneOf(
                state(timer = ActivityTimer(runningSince = nowAt - 3725.seconds)),
                width = width,
                height = height,
                fontScale = fontScale,
            ).also { render(it) }
            try {
                val pause = scene.nodeByText("Пауза")
                val log = scene.nodes().first { it.text().startsWith("Записать ") }
                for (node in listOf(pause, log)) {
                    val rect = node.boundsInRoot
                    assertTrue(rect.left >= 0f, "Left outside at ${width}x$height/$fontScale: $rect")
                    assertTrue(rect.top >= 0f, "Top outside at ${width}x$height/$fontScale: $rect")
                    assertTrue(rect.right <= width, "Right outside at ${width}x$height/$fontScale: $rect")
                    assertTrue(rect.bottom <= height, "Bottom outside at ${width}x$height/$fontScale: $rect")
                    assertTrue(rect.height >= 44f, "Button too small at ${width}x$height/$fontScale: $rect")
                }
                val clock = scene.nodeByText("1:02:05")
                val layouts = mutableListOf<TextLayoutResult>()
                val got = clock.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true
                assertTrue(got && layouts.isNotEmpty(), "Clock layout was not available")
                val layout = layouts.first()
                assertEquals(1, layout.lineCount)
                assertFalse(
                    layout.isLineEllipsized(0),
                    "Clock is cut at ${width}x$height/$fontScale: layout=${layout.size}",
                )
                assertTrue(
                    layout.size.width <= width,
                    "Clock is wider than the window at ${width}x$height/$fontScale: ${layout.size}",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun landscapeHeaderAndContentShareEdgesAndStayVisible() = withLocale(ru) {
        val scene = sceneOf(
            state(timer = ActivityTimer(runningSince = nowAt - 754.seconds)),
            width = 844,
            height = 390,
        ).also { render(it) }
        try {
            val header = scene.nodes().first { it.config.valueOrNull(SemanticsProperties.TestTag) == "ActivityHeader" }
            val content = scene.nodes().first { it.config.valueOrNull(SemanticsProperties.TestTag) == "ActivityContent" }
            val headerRect = header.boundsInRoot
            val contentRect = content.boundsInRoot
            assertEquals(headerRect.left, contentRect.left, 0.5f)
            assertEquals(headerRect.right, contentRect.right, 0.5f)
            assertEquals(760f, headerRect.width, 0.5f)

            for (text in listOf("Спина и ноги", "Йога", "34:12", "План: 30 минут", "Записать 13 минут")) {
                val node = scene.nodeByText(text)
                val rect = node.boundsInRoot
                assertTrue(rect.left >= 0f && rect.top >= 0f, "$text outside at $rect")
                assertTrue(rect.right <= 844f && rect.bottom <= 390f, "$text outside at $rect")
            }
            val pause = scene.nodeByText("Пауза")
            assertTrue(pause.boundsInRoot.bottom <= 390f && pause.boundsInRoot.height >= 44f)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun clockTicksWhileRunningAndStopsWhenPaused() = withLocale(ru) {
        var current = nowAt
        val timerState = mutableStateOf(
            state(timer = ActivityTimer(runningSince = nowAt)),
        )
        val scene = sceneOf(
            state = timerState.value,
            at = { current },
            timerState = timerState,
        ).also { render(it) }
        try {
            assertTrue(scene.nodes().any { it.text() == "0:00" })
            current = nowAt + 5.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "0:05" })

            val paused = ActivityTimer(accumulatedSeconds = 5)
            timerState.value = state(timer = paused)
            render(scene)
            current = nowAt + 100.seconds
            render(scene)
            assertTrue(scene.nodes().any { it.text() == "0:05" })
        } finally {
            scene.closeFrames()
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
    }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")
}
