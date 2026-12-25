package io.github.guluevruslan.bybb.ui.components

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import org.jetbrains.skia.Bitmap
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ControlsTest {
    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    @Test
    fun twoLineHintStartsTheInputAtTheTopOfTheHint() = withLocale(Locale.ENGLISH) {
        val scene = testScene(width = 160, height = 220, density = Density(1f)) {
            BybbTheme(dark = false) {
                BybbTextField(
                    value = "",
                    onValueChange = {},
                    placeholder = "For example, dumbbell row",
                    label = "Name",
                )
            }
        }
        try {
            var time = 0L
            fun render() {
                time += 16_000_000L
                scene.frame(time)
            }
            repeat(3) { render() }
            val nodes = scene.unmergedNodes()
            val hint = nodes.first { it.text() == "For example, dumbbell row" }
            assertTrue(hint.size.height > 30f, "The hint did not wrap: ${hint.size}")
            val input = nodes.first { SemanticsProperties.EditableText in it.config }
            assertTrue(input.size.width > 0 && input.size.height > 0)

            val center = input.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, Offset(center.x, center.y))
            render()
            scene.sendPointerEvent(PointerEventType.Release, Offset(center.x, center.y))
            render()

            val cursorColor = LightBybbColors.primaryText.toArgb()
            fun isCursor(color: Int): Boolean =
                abs(((color shr 16) and 0xFF) - ((cursorColor shr 16) and 0xFF)) <= 12 &&
                    abs(((color shr 8) and 0xFF) - ((cursorColor shr 8) and 0xFF)) <= 12 &&
                    abs((color and 0xFF) - (cursorColor and 0xFF)) <= 12

            val field = input.boundsInRoot
            var cursorPixels: List<Pair<Int, Int>> = emptyList()
            repeat(40) {
                if (cursorPixels.isEmpty()) {
                    time += 16_000_000L
                    val image = scene.frame(time)
                    cursorPixels = Bitmap.makeFromImage(image).use { bitmap ->
                        val points = mutableListOf<Pair<Int, Int>>()
                        val left = field.left.toInt().coerceAtLeast(0)
                        val right = field.right.toInt().coerceAtMost(bitmap.width)
                        val top = field.top.toInt().coerceAtLeast(0)
                        val bottom = field.bottom.toInt().coerceAtMost(bitmap.height)
                        for (y in top until bottom) {
                            for (x in left until right) {
                                if (isCursor(bitmap.getColor(x, y))) points += x to y
                            }
                        }
                        points
                    }
                }
            }
            assertTrue(cursorPixels.isNotEmpty(), "The cursor was not visible inside the field")
            val cursorTop = cursorPixels.minOf { it.second }.toFloat()
            val cursorBottom = cursorPixels.maxOf { it.second + 1 }.toFloat()
            val hintTop = hint.boundsInRoot.top
            val hintMiddle = hintTop + hint.boundsInRoot.height / 2f
            assertTrue(
                cursorTop >= hintTop - 2f,
                "The cursor starts above the hint: $cursorTop < $hintTop",
            )
            assertTrue(
                cursorBottom <= hintMiddle + 2f,
                "The cursor is below the first line of the hint: $cursorBottom > $hintMiddle",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun oneLineHintStaysVerticallyCentred() = withLocale(Locale.ENGLISH) {
        val scene = testScene(width = 390, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                BybbTextField(
                    value = "",
                    onValueChange = {},
                    placeholder = "Type a name",
                    label = "Name",
                )
            }
        }
        try {
            repeat(3) { scene.frame(FRAME_NANO) }
            val nodes = scene.unmergedNodes()
            val hint = nodes.first { it.text() == "Type a name" }
            assertTrue(hint.size.height < 30f, "The hint wrapped: ${hint.size}")
            val field = nodes.first {
                it.config.valueOrNull(SemanticsProperties.ContentDescription)?.contains("Name") == true
            }
            assertEquals(
                field.boundsInRoot.center.y,
                hint.boundsInRoot.center.y,
                2f,
                "The one-line hint is not centred in the field",
            )
        } finally {
            scene.closeFrames()
        }
    }
}
