package io.github.guluevruslan.bybb.ui.figure

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.onUiThread
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class FigureScreenshotTest {
    @Test
    fun figuresLight1() = renderSheet(false, FigureMove.entries.take(60), "figures-light-1.png")

    @Test
    fun figuresLight2() = renderSheet(false, FigureMove.entries.drop(60), "figures-light-2.png")

    @Test
    fun figuresDark1() = renderSheet(true, FigureMove.entries.take(60), "figures-dark-1.png")

    @Test
    fun figuresDark2() = renderSheet(true, FigureMove.entries.drop(60), "figures-dark-2.png")

    // Scenes must run on the AWT event thread, see onUiThread in Screens.kt.
    private fun renderSheet(dark: Boolean, moves: List<FigureMove>, fileName: String) = onUiThread {
        val scene = testScene(width = 1680, height = 2000, density = Density(1f)) {
            Sheet(dark, moves)
        }
        try {
            // The first frame composes the fonts and the sheet; the second frame paints them.
            scene.frame()
            val image = scene.frame()
            val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
                "Failed to encode the image to PNG"
            }
            val bytes = data.use { it.bytes }
            val file = File("build/screenshots/$fileName")
            file.parentFile.mkdirs()
            file.writeBytes(bytes)

            assertTrue(file.length() > 0, "Screenshot file is empty")
            val colors = Bitmap.makeFromImage(image).use { bitmap ->
                val result = mutableSetOf<Int>()
                loop@ for (y in 0 until bitmap.height) {
                    for (x in 0 until bitmap.width) {
                        result += bitmap.getColor(x, y)
                        if (result.size > 10) break@loop
                    }
                }
                result
            }
            assertTrue(colors.size > 10, "Screenshot has too few colors: ${colors.size}")
        } finally {
            scene.closeFrames()
        }
    }
}

@androidx.compose.runtime.Composable
private fun Sheet(dark: Boolean, moves: List<FigureMove>) {
    BybbTheme(dark = dark) {
        val colors = BybbTheme.colors
        val typography = BybbTheme.typography
        val figureColors = FigureColors(
            body = colors.text,
            far = colors.figureFar,
            accent = colors.workingMuscle,
            plate = colors.restTimer,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            moves.chunked(5).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { move ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.field)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = move.key,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W600,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = colors.text,
                                ),
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(0f, 0.5f, 1f).forEach { phase ->
                                    Box(modifier = Modifier.size(96.dp)) {
                                        Figure(
                                            move = move,
                                            colors = figureColors,
                                            animated = false,
                                            modifier = Modifier.fillMaxSize(),
                                            contentDescription = "${move.key} $phase",
                                            t = phase,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(5 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
