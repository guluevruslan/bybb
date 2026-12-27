package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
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
import kotlin.test.assertTrue

class LockLayoutTest {
    private val ru = Locale.forLanguageTag("ru")

    private fun assertOpenButtonInsideScene(width: Int, height: Int, fontScale: Float) {
        withLocale(ru) {
            val scene = testScene(
                width = width,
                height = height,
                density = Density(1f, fontScale),
            ) {
                BybbTheme(dark = false) {
                    LockScreen(onOpen = {})
                }
            }
            try {
                scene.frame(FRAME_NANO)
                val node = scene.nodes().firstOrNull { node ->
                    node.text() == "Открыть" &&
                        SemanticsActions.OnClick in node.config &&
                        node.boundsInRoot.width > 0f &&
                        node.boundsInRoot.height > 0f
                } ?: error("The 'Открыть' button was not found at ${width}x$height ($fontScale)")
                val bounds = node.boundsInRoot
                assertTrue(bounds.left >= 0f, "Button left edge is off screen: $bounds")
                assertTrue(bounds.top >= 0f, "Button top edge is off screen: $bounds")
                assertTrue(bounds.right <= width.toFloat(), "Button right edge is off screen: $bounds")
                assertTrue(bounds.bottom <= height.toFloat(), "Button bottom edge is off screen: $bounds")
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun openButtonIsFullyVisibleInLandscape() {
        assertOpenButtonInsideScene(width = 844, height = 390, fontScale = 1f)
    }

    @Test
    fun openButtonIsFullyVisibleOnLowScreenWithLargeFont() {
        assertOpenButtonInsideScene(width = 320, height = 568, fontScale = 1.3f)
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

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""
}
