package io.github.guluevruslan.bybb.ui.components

import androidx.compose.ui.ImageComposeScene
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
import java.util.Locale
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
            repeat(3) { scene.frame(FRAME_NANO) }
            val nodes = scene.unmergedNodes()
            val hint = nodes.first { it.text() == "For example, dumbbell row" }
            assertTrue(hint.size.height > 30f, "The hint did not wrap: ${hint.size}")
            val input = nodes.first { SemanticsProperties.EditableText in it.config }
            assertTrue(input.size.width > 0 && input.size.height > 0)
            assertEquals(
                hint.boundsInRoot.top,
                input.boundsInRoot.top,
                2f,
                "The input does not start at the top of a two-line hint",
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
                    placeholder = "Name",
                    label = "Name",
                )
            }
        }
        try {
            repeat(3) { scene.frame(FRAME_NANO) }
            val nodes = scene.unmergedNodes()
            val hint = nodes.first { it.text() == "Name" }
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
