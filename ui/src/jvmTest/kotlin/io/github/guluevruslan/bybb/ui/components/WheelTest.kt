package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WheelTest {
    private val english = Locale.ENGLISH

    private inner class Controller(
        initial: Int,
        val wheelSize: Int = 24,
        echo: Boolean = true,
        val visibleRows: Int = 5,
    ) {
        var value by mutableStateOf(initial)
        val events = mutableListOf<Int>()
        private var time = 1_000_000_000L
        private var pointerTime = 1_000L

        val scene: ImageComposeScene = testScene(200, 400, Density(1f)) {
            BybbTheme(dark = false) {
                Box {
                    NumberWheel(
                        value = value,
                        size = wheelSize,
                        onValue = {
                            events += it
                            if (echo) value = it
                        },
                        label = "Hours",
                        twoDigits = false,
                        visibleRows = visibleRows,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }

        val centerX = 60f
        val centerY = visibleRows * 24f
        val rowHeight = 48f

        init {
            repeat(3) { scene.frame(time) }
        }

        fun frame(stepNanos: Long = 16_000_000L) {
            time += stepNanos
            scene.frame(time)
        }

        fun settle() {
            repeat(80) { frame() }
        }

        fun press(y: Float = centerY) {
            pointerTime += 100
            scene.sendPointerEvent(
                eventType = PointerEventType.Press,
                position = Offset(centerX, y),
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        fun move(y: Float, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Move,
                position = Offset(centerX, y),
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        // Sends a move without rendering, so several numbers can be passed within one frame.
        fun moveWithoutRender(y: Float, waitMs: Long = 16) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Move,
                position = Offset(centerX, y),
                timeMillis = pointerTime,
            )
        }

        fun release(y: Float = centerY, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Release,
                position = Offset(centerX, y),
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        fun tap(y: Float) {
            press(y)
            release(y, waitMs = 10)
        }

        fun close() = scene.closeFrames()

        fun node(): SemanticsNode? =
            scene.allNodes().firstOrNull {
                it.config.valueOrNull(SemanticsProperties.ContentDescription)
                    ?.joinToString(" ") == "Hours"
            }

        fun stateDescription(): String? =
            node()?.config?.valueOrNull(SemanticsProperties.StateDescription)
    }

    private fun ImageComposeScene.allNodes(): List<SemanticsNode> {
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

    private fun SemanticsNode.actions(): List<String> =
        config.valueOrNull(SemanticsActions.CustomActions)?.map { it.label } ?: emptyList()

    @Test
    fun slowDragOfTwoRowsReportsEveryNumber() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60)
        try {
            controller.press()
            controller.move(controller.centerY - 24f, waitMs = 100)
            controller.move(controller.centerY - 48f, waitMs = 100)
            controller.move(controller.centerY - 72f, waitMs = 100)
            controller.move(controller.centerY - 96f, waitMs = 100)
            controller.move(controller.centerY - 96f, waitMs = 300)
            controller.release(controller.centerY - 96f, waitMs = 200)
            controller.settle()
            assertEquals(listOf(1, 2), controller.events)
            assertEquals("2", controller.stateDescription())
        } finally {
            controller.close()
        }
    }

    @Test
    fun dragWrapsFromLastToFirst() = withLocale(english) {
        val controller = Controller(initial = 23, wheelSize = 24)
        try {
            controller.press()
            controller.move(controller.centerY - 48f, waitMs = 200)
            controller.move(controller.centerY - 48f, waitMs = 300)
            controller.release(controller.centerY - 48f, waitMs = 200)
            controller.settle()
            assertEquals(listOf(0), controller.events)
            assertEquals("0", controller.stateDescription())
        } finally {
            controller.close()
        }
    }

    @Test
    fun dragWrapsFromFirstToLast() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60)
        try {
            controller.press()
            controller.move(controller.centerY + 48f, waitMs = 200)
            controller.move(controller.centerY + 48f, waitMs = 300)
            controller.release(controller.centerY + 48f, waitMs = 200)
            controller.settle()
            assertEquals(listOf(59), controller.events)
            assertEquals("59", controller.stateDescription())
        } finally {
            controller.close()
        }
    }

    @Test
    fun flingEndsExactlyOnWholeRow() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60)
        try {
            controller.press()
            controller.move(controller.centerY - 48f, waitMs = 100)
            controller.release(controller.centerY - 48f, waitMs = 0)
            controller.settle()
            val finalValue = controller.stateDescription()?.toIntOrNull()
            assertNotNull(finalValue)
            assertTrue(finalValue > 1, "Fling did not move far enough: $finalValue")
            assertEquals(finalValue, controller.events.last())
            val eventsAfterSettle = controller.events.size
            repeat(30) { controller.frame() }
            assertEquals(eventsAfterSettle, controller.events.size, "Wheel kept moving after settling")
            assertEquals(finalValue.toString(), controller.stateDescription())
        } finally {
            controller.close()
        }
    }

    @Test
    fun echoOfValueDoesNotBreakFling() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60, echo = true)
        try {
            controller.press()
            controller.move(controller.centerY - 48f, waitMs = 100)
            controller.release(controller.centerY - 48f, waitMs = 0)
            controller.settle()
            val target = controller.stateDescription()?.toIntOrNull()
            assertNotNull(target)
            assertTrue(target > 1, "Fling did not move far enough: $target")
            assertTrue(
                controller.events.zipWithNext().all { (first, second) ->
                    second == WheelMath.wrap(first + 1, 60)
                },
                "Echo interrupted the sequence: ${controller.events}",
            )
            assertEquals(target, controller.events.last())
        } finally {
            controller.close()
        }
    }

    @Test
    fun touchDuringFlingStopsAndSettlesOnRow() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60)
        try {
            controller.press()
            controller.move(controller.centerY - 48f, waitMs = 100)
            controller.release(controller.centerY - 48f, waitMs = 0)
            repeat(5) { controller.frame() }
            controller.press()
            val stopped = controller.events.size
            repeat(20) { controller.frame() }
            assertEquals(stopped, controller.events.size, "Fling continued after the touch")
            controller.release(waitMs = 10)
            controller.settle()
            val settled = controller.events.size
            repeat(30) { controller.frame() }
            assertEquals(settled, controller.events.size, "Wheel did not settle after the touch")
            assertEquals(controller.events.last().toString(), controller.stateDescription())
        } finally {
            controller.close()
        }
    }

    @Test
    fun tapMovesToRowAboveAndBelow() = withLocale(english) {
        val above = Controller(initial = 10, wheelSize = 24)
        try {
            above.tap(above.centerY - above.rowHeight)
            above.settle()
            assertEquals("9", above.stateDescription())
        } finally {
            above.close()
        }
        val below = Controller(initial = 10, wheelSize = 24)
        try {
            below.tap(below.centerY + below.rowHeight)
            below.settle()
            assertEquals("11", below.stateDescription())
        } finally {
            below.close()
        }
    }

    @Test
    fun externalValueMovesWithoutOnValue() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 24, echo = false)
        try {
            controller.value = 7
            repeat(5) { controller.frame() }
            assertEquals("7", controller.stateDescription())
            assertTrue(controller.events.isEmpty(), "External change called onValue: ${controller.events}")

            controller.value = 23
            repeat(5) { controller.frame() }
            assertEquals("23", controller.stateDescription())
            assertTrue(controller.events.isEmpty(), "External change called onValue: ${controller.events}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun externalChangeToNumberPassedInOneFrameShowsIt() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60, echo = false)
        try {
            controller.press()
            controller.moveWithoutRender(controller.centerY - 48f)
            controller.moveWithoutRender(controller.centerY - 96f)
            controller.moveWithoutRender(controller.centerY - 144f)
            controller.frame()
            controller.move(controller.centerY - 144f, waitMs = 300)
            controller.release(controller.centerY - 144f, waitMs = 200)
            controller.settle()
            assertEquals("3", controller.stateDescription())
            assertTrue(controller.events.containsAll(listOf(1, 2, 3)), "Events: ${controller.events}")

            controller.value = 2
            val eventCount = controller.events.size
            repeat(5) { controller.frame() }
            assertEquals("2", controller.stateDescription())
            assertEquals(eventCount, controller.events.size, "External change called onValue")
        } finally {
            controller.close()
        }
    }

    @Test
    fun semanticsExposeLabelValueAndActions() = withLocale(english) {
        val controller = Controller(initial = 23, wheelSize = 24, echo = true)
        try {
            val node = controller.node()
            assertNotNull(node)
            val allNodes = controller.scene.allNodes()
            assertEquals(
                1,
                allNodes.count {
                    it.config.valueOrNull(SemanticsProperties.ContentDescription)
                        ?.joinToString(" ") == "Hours"
                },
                "Wheel must be a single semantics node",
            )
            assertTrue(
                allNodes.none { it.config.valueOrNull(SemanticsProperties.Text) != null },
                "Wheel rows must have no semantics",
            )
            assertEquals("23", node.config.valueOrNull(SemanticsProperties.StateDescription))
            val range = node.config.valueOrNull(SemanticsProperties.ProgressBarRangeInfo)
            assertNotNull(range)
            assertEquals(23f, range.current)
            assertEquals(0f, range.range.start)
            assertEquals(23f, range.range.endInclusive)
            assertEquals(listOf("One more", "One less"), node.actions())

            node.runAction("One more")
            controller.settle()
            assertEquals("0", controller.stateDescription())

            node.runAction("One less")
            controller.settle()
            assertEquals("23", controller.stateDescription())

            val setProgress = node.config[SemanticsActions.SetProgress]
            val action = setProgress.action
            assertNotNull(action)
            assertTrue(action(5f))
            controller.settle()
            assertEquals("5", controller.stateDescription())
            assertEquals(5, controller.events.last())
        } finally {
            controller.close()
        }
    }

    @Test
    fun semanticsActionWrapsBackwards() = withLocale(english) {
        val controller = Controller(initial = 0, wheelSize = 60, echo = true)
        try {
            val node = controller.node()
            assertNotNull(node)
            node.runAction("One less")
            controller.settle()
            assertEquals("59", controller.stateDescription())
            assertEquals(listOf(59), controller.events)
        } finally {
            controller.close()
        }
    }

    private fun SemanticsNode.runAction(label: String) {
        val action = config[SemanticsActions.CustomActions].first { it.label == label }
        assertTrue(action.action())
    }
}
