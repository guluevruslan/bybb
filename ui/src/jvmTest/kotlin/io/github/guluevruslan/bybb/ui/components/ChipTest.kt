package io.github.guluevruslan.bybb.ui.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChipTest {
    private val ru = Locale.forLanguageTag("ru")

    @Test
    fun disabledChipCannotBeChosen(): Unit = withLocale(ru) {
        var clicks = 0
        val scene = testScene(width = 390, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                Chip(
                    text = "Таблетки",
                    selected = false,
                    enabled = false,
                    onClick = { clicks += 1 },
                )
            }
        }
        try {
            repeat(3) { scene.frame(16_000_000L * (it + 1)) }
            val node = scene.nodeByText("Таблетки")
            assertTrue(SemanticsProperties.Disabled in node.config)
            assertTrue(node.config[SemanticsProperties.Selected] == false)
            scene.click(node.boundsInRoot.center.x, node.boundsInRoot.center.y) {
                scene.frame(16_000_000L * 10)
            }
            assertEquals(0, clicks)
            assertEquals(false, scene.nodeByText("Таблетки").config[SemanticsProperties.Selected])
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun enabledChipCanBeChosen(): Unit = withLocale(ru) {
        var clicks = 0
        val scene = testScene(width = 390, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                Chip(
                    text = "Капсулы",
                    selected = false,
                    onClick = { clicks += 1 },
                )
            }
        }
        try {
            repeat(3) { scene.frame(16_000_000L * (it + 1)) }
            val node = scene.nodeByText("Капсулы")
            scene.click(node.boundsInRoot.center.x, node.boundsInRoot.center.y) {
                scene.frame(16_000_000L * 10)
            }
            assertEquals(1, clicks)
        } finally {
            scene.closeFrames()
        }
    }
}
