package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertTrue

class WeightStepTest {
    @Test
    fun chipsKeepOneLineAt320Dp(): Unit = withLocale(Locale.forLanguageTag("ru")) {
        val scene = testScene(width = 320, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WeightStepSection(
                        selectedGrams = 1250,
                        ownStep = null,
                        onPreset = {},
                        onOwn = {},
                        decimalSeparator = ',',
                    )
                }
            }
        }
        try {
            repeat(3) { scene.frame(16_000_000L * (it + 1)) }
            for (label in listOf("0,5", "1", "1,25", "2,5", "5", "Свой")) {
                val height = scene.nodeByText(label).boundsInRoot.height
                assertTrue(height <= 48.5f, "Chip '$label' wraps at 320 dp: height $height")
            }
        } finally {
            scene.closeFrames()
        }
    }
}
