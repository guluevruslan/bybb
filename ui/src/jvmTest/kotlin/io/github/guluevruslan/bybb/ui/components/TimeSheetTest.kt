package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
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

class TimeSheetTest {
    private val english = Locale.ENGLISH

    private inner class Controller(
        initialFirst: Int,
        initialSecond: Int,
        kind: TimeSheetKind = TimeSheetKind.CLOCK,
        dayBefore: Boolean? = null,
        clearText: String? = null,
        previewState: Map<String, List<Any?>>? = null,
        width: Int = 390,
        height: Int = 844,
        val fontScale: Float = 1f,
    ) {
        val done = mutableListOf<Triple<Int, Int, Boolean>>()
        var cancels = 0
        var clears = 0
        private var time = 1_000_000_000L
        private var pointerTime = 1_000L
        val registry: SaveableStateRegistry = SaveableStateRegistry(previewState) { true }

        val scene: ImageComposeScene = testScene(width, height, Density(1f, fontScale)) {
            BybbTheme(dark = false) {
                CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BybbTheme.colors.background),
                    ) {
                        TimeSheet(
                            title = "Workout time",
                            first = initialFirst,
                            second = initialSecond,
                            kind = kind,
                            onCancel = { cancels++ },
                            onDone = { h, m, before -> done += Triple(h, m, before) },
                            dayBefore = dayBefore,
                            onClear = clearText?.let { { clears++ } },
                            clearText = clearText ?: "",
                        )
                    }
                }
            }
        }

        init {
            repeat(3) { scene.frame(time) }
        }

        fun frame(stepNanos: Long = 16_000_000L) {
            time += stepNanos
            scene.frame(time)
        }

        fun settle(frames: Int = 60) {
            repeat(frames) { frame() }
        }

        fun press(position: Offset, waitMs: Long = 50) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Press,
                position = position,
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        fun move(position: Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Move,
                position = position,
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        fun release(position: Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(
                eventType = PointerEventType.Release,
                position = position,
                timeMillis = pointerTime,
            )
            scene.frame(time)
        }

        fun click(position: Offset) {
            press(position)
            release(position, waitMs = 10)
            repeat(2) { frame() }
        }

        fun clickText(text: String) {
            val node = nodeWithText(text) ?: error("Text was not found: $text")
            click(node.boundsInRoot.center)
        }

        fun dragWheel(label: String, rows: Float) {
            val bounds = wheelNode(label).boundsInRoot
            val start = bounds.center
            val end = Offset(start.x, start.y - rows * 48f)
            press(start)
            val steps = kotlin.math.max(2, kotlin.math.round(kotlin.math.abs(rows) * 2f).toInt())
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps
                move(Offset(start.x, start.y + (end.y - start.y) * fraction), waitMs = 100)
            }
            move(end, waitMs = 300)
            release(end, waitMs = 200)
            settle(10)
        }

        fun nodeWithText(text: String): SemanticsNode? =
            scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.joinToString(" ") { it.text } == text
            }

        fun wheelNode(label: String): SemanticsNode =
            scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.ContentDescription)
                    ?.joinToString(" ") == label
            } ?: error("Wheel was not found: $label")

        fun stateOf(label: String): String? =
            wheelNode(label).config.valueOrNull(SemanticsProperties.StateDescription)

        fun close() = scene.closeFrames()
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

    @Test
    fun doneReturnsTurnedValues() = withLocale(english) {
        val controller = Controller(initialFirst = 7, initialSecond = 5)
        try {
            controller.dragWheel("Hours", rows = 1f)
            controller.dragWheel("Minutes", rows = 2f)
            assertEquals("8", controller.stateOf("Hours"))
            assertEquals("7", controller.stateOf("Minutes"))
            controller.clickText("Done")
            assertEquals(listOf(Triple(8,7,false)), controller.done)
        } finally {
            controller.close()
        }
    }

    @Test
    fun doneDuringFlingReturnsMiddleNumber() = withLocale(english) {
        val controller = Controller(initialFirst = 7, initialSecond = 5)
        try {
            val hours = controller.wheelNode("Hours").boundsInRoot
            val start = hours.center
            controller.press(start)
            controller.move(Offset(start.x, start.y - 48f), waitMs = 16)
            controller.release(Offset(start.x, start.y - 48f), waitMs = 0)
            repeat(4) { controller.frame() }
            assertTrue(controller.stateOf("Hours") != "8", "Fling finished too early")

            val shown = controller.stateOf("Hours")?.toIntOrNull()
            assertNotNull(shown)
            controller.clickText("Done")
            assertEquals(listOf(Triple(shown, 5, false)), controller.done)
        } finally {
            controller.close()
        }
    }

    @Test
    fun cancelButtonAndDimmedAreaCallCancel() = withLocale(english) {
        val controller = Controller(initialFirst = 7, initialSecond = 5)
        try {
            controller.clickText("Cancel")
            assertEquals(1, controller.cancels)
            assertTrue(controller.done.isEmpty(), "Done fired on cancel")
            controller.click(Offset(195f, 40f))
            assertEquals(2, controller.cancels)
            assertTrue(controller.done.isEmpty(), "Done fired on the dimmed area")
        } finally {
            controller.close()
        }
    }

    @Test
    fun clearButtonCallsOnClear() = withLocale(english) {
        val controller = Controller(
            initialFirst = 19,
            initialSecond = 0,
            clearText = "Clear time",
        )
        try {
            controller.clickText("Clear time")
            assertEquals(1, controller.clears)
            assertTrue(controller.done.isEmpty(), "Done fired on clear")
            assertEquals(0, controller.cancels, "Cancel fired on clear")
        } finally {
            controller.close()
        }
    }

    @Test
    fun dayChoiceIsReturnedByDone() = withLocale(english) {
        val controller = Controller(initialFirst = 8, initialSecond = 0, dayBefore = false)
        try {
            controller.clickText("The day before")
            controller.clickText("Done")
            assertEquals(listOf(Triple(8, 0, true)), controller.done)
        } finally {
            controller.close()
        }
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun chosenValuesAreRestoredFromSavedState() = withLocale(english) {
        val first = Controller(
            initialFirst = 7,
            initialSecond = 5,
            dayBefore = false,
            clearText = "Clear time",
        )
        val saved: Map<String, List<Any?>>
        try {
            first.dragWheel("Hours", rows = 2f)
            first.dragWheel("Minutes", rows = 3f)
            first.clickText("The day before")
            assertEquals("9", first.stateOf("Hours"))
            assertEquals("8", first.stateOf("Minutes"))
            saved = first.registry.performSave()
        } finally {
            first.close()
        }
        assertTrue(saved.isNotEmpty(), "Nothing was saved")

        val second = Controller(
            initialFirst = 0,
            initialSecond = 0,
            dayBefore = false,
            clearText = "Clear time",
            previewState = saved,
            width = 390,
            height = 844,
        )
        try {
            assertEquals("9", second.stateOf("Hours"))
            assertEquals("8", second.stateOf("Minutes"))
            second.clickText("Done")
            assertEquals(listOf(Triple(9, 8, true)), second.done)
        } finally {
            second.close()
        }
    }

    @Test
    fun landscapeButtonsAreVisibleWithoutScrolling() = withLocale(english) {
        val controller = Controller(
            initialFirst = 19,
            initialSecond = 0,
            width = 844,
            height = 390,
        )
        try {
            val doneNode = controller.nodeWithText("Done")
            assertNotNull(doneNode)
            val bounds = doneNode.boundsInRoot
            assertTrue(bounds.top >= 0f && bounds.bottom <= 390f, "Done button is outside the screen: $bounds")
            controller.clickText("Done")
            assertEquals(listOf(Triple(19, 0, false)), controller.done)
        } finally {
            controller.close()
        }
    }

    @Test
    fun minutesKindShowsMinutesAndSecondsWithUnits() = withLocale(english) {
        val controller = Controller(
            initialFirst = 10,
            initialSecond = 5,
            kind = TimeSheetKind.MINUTES,
        )
        try {
            assertEquals("10", controller.stateOf("Minutes"))
            assertEquals("5", controller.stateOf("Seconds"))
            assertNotNull(controller.nodeWithText("min"))
            assertNotNull(controller.nodeWithText("sec"))
            Unit
        } finally {
            controller.close()
        }
    }

    @Test
    fun minutesKindWheelsTurnAndReturnValues() = withLocale(english) {
        val controller = Controller(
            initialFirst = 1,
            initialSecond = 30,
            kind = TimeSheetKind.MINUTES,
        )
        try {
            controller.dragWheel("Minutes", rows = 1f)
            controller.dragWheel("Seconds", rows = 2f)
            assertEquals("2", controller.stateOf("Minutes"))
            assertEquals("32", controller.stateOf("Seconds"))
            controller.clickText("Done")
            assertEquals(listOf(Triple(2, 32, false)), controller.done)
        } finally {
            controller.close()
        }
    }

    @Test
    fun unitIsNotWiderThanItsBoxOnNarrowScreenAndWithBigFont() = withLocale(english) {
        val narrow = Controller(
            initialFirst = 1,
            initialSecond = 30,
            kind = TimeSheetKind.MINUTES,
            width = 320,
            height = 640,
        )
        try {
            assertUnitFits(narrow, "min")
            assertNotNull(narrow.stateOf("Minutes"))
            assertNotNull(narrow.stateOf("Seconds"))
        } finally {
            narrow.close()
        }

        val bigFont = Controller(
            initialFirst = 1,
            initialSecond = 30,
            kind = TimeSheetKind.MINUTES,
            width = 390,
            height = 844,
            fontScale = 1.5f,
        )
        try {
            assertUnitFits(bigFont, "min")
            assertNotNull(bigFont.stateOf("Minutes"))
            assertNotNull(bigFont.stateOf("Seconds"))
        } finally {
            bigFont.close()
        }

        withLocale(Locale.forLanguageTag("ru")) {
            val ruBigFont = Controller(
                initialFirst = 1,
                initialSecond = 30,
                kind = TimeSheetKind.MINUTES,
                width = 390,
                height = 844,
                fontScale = 1.5f,
            )
            try {
                assertUnitFits(ruBigFont, "мин")
            } finally {
                ruBigFont.close()
            }
        }
    }

    private fun assertUnitFits(controller: Controller, text: String) {
        val textNode = assertNotNull(controller.nodeWithText(text), "Unit '$text' is not shown")
        val box = assertNotNull(
            controller.scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.TestTag) == "unit-$text"
            },
            "Unit '$text' has no box",
        )
        assertTrue(box.boundsInRoot.width >= 44f, "Unit box is narrower than 44 dp: ${box.boundsInRoot}")
        assertTrue(
            textNode.boundsInRoot.width <= box.boundsInRoot.width,
            "Unit '$text' is wider than its box: text ${textNode.boundsInRoot}, box ${box.boundsInRoot}",
        )
        assertTrue(
            textNode.boundsInRoot.left >= box.boundsInRoot.left &&
                textNode.boundsInRoot.right <= box.boundsInRoot.right,
            "Unit '$text' sticks out of its box: text ${textNode.boundsInRoot}, box ${box.boundsInRoot}",
        )
        val measured = measureUnitWidth(text, controller.fontScale)
        val boxWidth = box.boundsInRoot.width
        assertTrue(
            boxWidth + 0.5f >= measured,
            "Unit '$text' needs ${measured}px but its box is ${boxWidth}px",
        )
    }

    private fun measureUnitWidth(text: String, fontScale: Float): Float {
        var width = 0f
        val scene = testScene(width = 10, height = 10, density = Density(1f, fontScale)) {
            BybbTheme(dark = false) {
                val typography = BybbTheme.typography
                val measurer = rememberTextMeasurer()
                width = measurer.measure(
                    text = text,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    softWrap = false,
                    maxLines = 1,
                ).size.width.toFloat()
            }
        }
        try {
            scene.frame(FRAME_NANO)
        } finally {
            scene.closeFrames()
        }
        return width
    }

    @Test
    fun minutesKindWheelsWrapAtBounds() = withLocale(english) {
        val controller = Controller(
            initialFirst = 10,
            initialSecond = 59,
            kind = TimeSheetKind.MINUTES,
        )
        try {
            controller.dragWheel("Minutes", rows = 1f)
            assertEquals("0", controller.stateOf("Minutes"))
            controller.dragWheel("Minutes", rows = -1f)
            assertEquals("10", controller.stateOf("Minutes"))
            controller.dragWheel("Seconds", rows = 1f)
            assertEquals("0", controller.stateOf("Seconds"))
        } finally {
            controller.close()
        }
    }
}
