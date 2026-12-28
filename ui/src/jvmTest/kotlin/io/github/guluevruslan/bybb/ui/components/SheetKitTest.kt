package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.role
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import androidx.compose.ui.semantics.SemanticsProperties
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SheetKitTest {
    @Test
    fun sheetTitleShowsItsTextFullWidth() = withLocale(Locale.ENGLISH) {
        val scene = testScene(width = 390, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                Column {
                    SheetTitle("Sheet title")
                }
            }
        }
        try {
            var time = 1_000_000_000L
            repeat(3) {
                time += 16_000_000L
                scene.frame(time)
            }
            val title = scene.nodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.joinToString(" ") { it.text } == "Sheet title"
            }
            assertNotNull(title)
            assertEquals(390f, title.boundsInRoot.width, 1f)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deleteActionHasRoleTextAndCallback() = withLocale(Locale.ENGLISH) {
        var clicks = 0
        var time = 1_000_000_000L
        val scene = testScene(width = 390, height = 200, density = Density(1f)) {
            BybbTheme(dark = false) {
                SheetDeleteAction(text = "Remove exercise", onClick = { clicks++ })
            }
        }
        try {
            repeat(3) {
                time += 16_000_000L
                scene.frame(time)
            }
            val node = scene.nodes().firstOrNull { it.text() == "Remove exercise" }
            assertNotNull(node)
            assertEquals(Role.Button, node.role())
            val center = node.boundsInRoot.center
            val position = Offset(center.x, center.y)
            scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = 1_000L)
            time += 16_000_000L
            scene.frame(time)
            scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = 1_050L)
            time += 16_000_000L
            scene.frame(time)
            assertEquals(1, clicks)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun loadingButtonsShowIndicatorAndIgnoreTaps() = withLocale(Locale.ENGLISH) {
        var primaryClicks = 0
        var secondaryClicks = 0
        var time = 1_000_000_000L
        val scene = testScene(width = 390, height = 400, density = Density(1f)) {
            BybbTheme(dark = false) {
                Column {
                    PrimaryButton(
                        text = "Saving",
                        onClick = { primaryClicks++ },
                        loading = true,
                    )
                    SecondaryButton(
                        text = "Opening",
                        onClick = { secondaryClicks++ },
                        loading = true,
                    )
                }
            }
        }
        try {
            repeat(3) {
                time += 16_000_000L
                scene.frame(time)
            }
            val indicators = scene.nodes().count { node ->
                node.config.valueOrNull(SemanticsProperties.ProgressBarRangeInfo) != null
            }
            assertEquals(2, indicators)
            for (label in listOf("Saving", "Opening")) {
                val node = scene.nodes().firstOrNull { it.text() == label }
                assertNotNull(node, "Button '$label' is not shown")
                val center = node.boundsInRoot.center
                val position = Offset(center.x, center.y)
                scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = 1_000L)
                time += 16_000_000L
                scene.frame(time)
                scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = 1_050L)
                time += 16_000_000L
                scene.frame(time)
            }
            assertEquals(0, primaryClicks)
            assertEquals(0, secondaryClicks)
        } finally {
            scene.closeFrames()
        }
    }
}
