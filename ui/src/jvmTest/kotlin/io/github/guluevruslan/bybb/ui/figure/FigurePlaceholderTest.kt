package io.github.guluevruslan.bybb.ui.figure

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.onUiThread
import io.github.guluevruslan.bybb.ui.testing.testScene
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FigurePlaceholderTest {
    private val body = Color(0xFFFF0000)
    private val far = Color(0xFF00FF00)
    private val accent = Color(0xFF0000FF)
    private val plate = Color(0xFFFF00FF)
    private val background = Color.White

    private val colors = FigureColors(
        body = body,
        far = far,
        accent = accent,
        plate = plate,
    )

    @Test
    fun placeholderDrawsBodyColorInTheMiddleAndNothingAtTheFloor(): Unit = onUiThread {
        val scene = testScene(width = 200, height = 200, density = Density(1f)) {
            Box(modifier = Modifier.fillMaxSize().background(background)) {
                Figure(
                    move = FigureMove.NONE,
                    colors = colors,
                    animated = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        try {
            scene.frame(FRAME_NANO)
            val image = scene.frame(FRAME_NANO)
            Bitmap.makeFromImage(image).use { bitmap ->
                val white = background.toArgb()
                val bodyArgb = body.toArgb()
                val forbidden = setOf(far.toArgb(), accent.toArgb(), plate.toArgb())

                var bodyPixels = 0
                for (y in 0 until bitmap.height) {
                    for (x in 0 until bitmap.width) {
                        val color = bitmap.getColor(x, y)
                        if (color == bodyArgb) bodyPixels += 1
                        assertFalse(color in forbidden, "Unexpected figure color at ($x, $y)")
                        val outsideMiddle = x < 50 || x >= 150 || y < 50 || y >= 150
                        if (outsideMiddle) {
                            assertEquals(white, color, "Placeholder drew outside the middle at ($x, $y)")
                        }
                    }
                }
                assertTrue(bodyPixels > 50, "Placeholder drew too few body pixels: $bodyPixels")

                // No floor line or plate at the bottom of the box.
                for (y in 160 until bitmap.height) {
                    for (x in 0 until bitmap.width) {
                        assertEquals(white, bitmap.getColor(x, y), "Placeholder drew at the floor line ($x, $y)")
                    }
                }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun placeholderNeverAnimates(): Unit = onUiThread {
        val scene = testScene(width = 200, height = 200, density = Density(1f)) {
            Box(modifier = Modifier.fillMaxSize().background(background)) {
                Figure(
                    move = FigureMove.NONE,
                    colors = colors,
                    animated = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        try {
            val first = pixels(scene.frame(0L))
            val second = pixels(scene.frame(1_400_000_000L))
            assertTrue(first.contentEquals(second), "The placeholder changed between frames")
        } finally {
            scene.closeFrames()
        }
    }

    private fun pixels(image: org.jetbrains.skia.Image): IntArray =
        Bitmap.makeFromImage(image).use { bitmap ->
            IntArray(bitmap.width * bitmap.height) { index ->
                bitmap.getColor(index % bitmap.width, index / bitmap.width)
            }
        }
}
