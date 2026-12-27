package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import java.util.Locale
import org.jetbrains.skia.Bitmap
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

    @Test
    fun figureIsDrawnAboveTheTitleAtNormalSize() {
        withLocale(ru) {
            val textColor = LightBybbColors.text.toArgb()
            val scene = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbTheme(dark = false) {
                    LockScreen(onOpen = {})
                }
            }
            try {
                scene.frame(FRAME_NANO)
                val title = scene.nodes().firstOrNull { it.text() == "bybb" }
                    ?: error("The 'bybb' title was not found")
                val titleTop = title.boundsInRoot.top
                val image = scene.frame(FRAME_NANO)
                var figurePixels = 0
                Bitmap.makeFromImage(image).use { bitmap ->
                    for (y in 0 until titleTop.toInt().coerceAtLeast(0)) {
                        for (x in 0 until bitmap.width) {
                            if (bitmap.getColor(x, y) == textColor) figurePixels += 1
                        }
                    }
                }
                assertTrue(
                    figurePixels > 0,
                    "The figure has no pixels above the 'bybb' title (top=$titleTop)",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

}
