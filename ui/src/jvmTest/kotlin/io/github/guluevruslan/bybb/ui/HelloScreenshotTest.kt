package io.github.guluevruslan.bybb.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class HelloScreenshotTest {
    @Test
    fun helloScreenshot() {
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            Hello()
        }
        val image = try {
            scene.render()
        } finally {
            scene.close()
        }

        val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
            "Failed to encode the image to PNG"
        }
        val file = File("build/screenshots/hello.png")
        file.parentFile.mkdirs()
        file.writeBytes(data.bytes)

        assertTrue(file.length() > 0, "Screenshot file is empty")
        assertTrue(data.bytes.isNotEmpty(), "Encoded PNG data is empty")

        val bitmap = Bitmap.makeFromImage(image)
        val colors = mutableSetOf<Int>()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                colors += bitmap.getColor(x, y)
                if (colors.size > 1) break
            }
            if (colors.size > 1) break
        }
        assertTrue(colors.size > 1, "Screenshot has only one color")
    }
}
