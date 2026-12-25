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
    fun figuresLight() = renderSheet(dark = false, fileName = "figures-light.png")

    @Test
    fun figuresDark() = renderSheet(dark = true, fileName = "figures-dark.png")

    // Scenes must run on the AWT event thread, see onUiThread in Screens.kt.
    private fun renderSheet(dark: Boolean, fileName: String) = onUiThread {
        val scene = testScene(width = 1024, height = 2000, density = Density(1f)) {
            Sheet(dark)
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
private fun Sheet(dark: Boolean) {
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
                .padding(24.dp),
        ) {
            Text(
                text = if (dark) "Exercise figures — dark" else "Exercise figures — light",
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 44.sp,
                    lineHeight = 44.sp,
                    color = colors.text,
                ),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Съешь ещё этих мягких французских булок",
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    color = colors.text,
                ),
            )
            Spacer(Modifier.height(16.dp))
            FigureMove.entries.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    row.forEach { move ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.field)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = move.key,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W600,
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    color = colors.text,
                                ),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(0f, 1f).forEach { phase ->
                                    Box(
                                        modifier = Modifier
                                            .size(130.dp)
                                            .background(colors.field),
                                    ) {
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
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
