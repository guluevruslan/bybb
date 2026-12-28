package io.github.guluevruslan.bybb.ui.start

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StartScreenTest {
    private val ru = Locale.forLanguageTag("ru")

    private fun scene(
        failure: StartFailure?,
        waiting: Boolean,
        onRetry: () -> Unit,
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbTheme(dark = false) {
            StartScreen(failure = failure, waiting = waiting, onRetry = onRetry)
        }
    }

    private fun ImageComposeScene.settle() {
        var time = 0L
        repeat(10) {
            time += 16_000_000L
            frame(time)
        }
    }

    @Test
    fun noSpaceFailureShowsTextAndRetry(): Unit = withLocale(ru) {
        var retries = 0
        val scene = scene(StartFailure.NO_SPACE, waiting = false, onRetry = { retries++ })
        try {
            scene.settle()
            assertTrue(
                scene.nodes().any {
                    it.text() ==
                        "Не хватает места, чтобы обновить данные. Они не пострадали. " +
                        "Освободите место и попробуйте ещё раз."
                },
            )
            val button = scene.nodeByText("Попробовать ещё раз")
            val center = button.boundsInRoot.center
            scene.click(center.x, center.y) { err ->
                var time = 0L
                repeat(4) {
                    time += 16_000_000L
                    err.frame(time)
                }
            }
            assertEquals(1, retries)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun otherFailureHasNoWordsAboutSpace(): Unit = withLocale(ru) {
        val scene = scene(StartFailure.OTHER, waiting = false, onRetry = {})
        try {
            scene.settle()
            val texts = scene.nodes().map { it.text() }.filter { it.isNotEmpty() }
            assertTrue(texts.any { it == "Не получилось открыть данные. Попробуйте ещё раз." })
            assertFalse(texts.any { it.contains("места", ignoreCase = true) })
            assertTrue(texts.any { it == "Попробовать ещё раз" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun waitingLineAppearsOnlyWhileWaiting(): Unit = withLocale(ru) {
        val waitingScene = scene(null, waiting = true, onRetry = {})
        try {
            waitingScene.settle()
            assertTrue(waitingScene.nodes().any { it.text() == "Подготавливаем данные…" })
        } finally {
            waitingScene.closeFrames()
        }
        val emptyScene = scene(null, waiting = false, onRetry = {})
        try {
            emptyScene.settle()
            assertTrue(emptyScene.nodes().all { it.text().isEmpty() })
        } finally {
            emptyScene.closeFrames()
        }
    }

    @Test
    fun retryButtonIsReachableOnSmallLandscapeScreenWithBigFont(): Unit = withLocale(ru) {
        var retries = 0
        val label = "Попробовать ещё раз"
        val scene = testScene(width = 640, height = 320, density = Density(1f, 2f)) {
            BybbTheme(dark = false) {
                StartScreen(failure = StartFailure.NO_SPACE, waiting = false, onRetry = { retries++ })
            }
        }
        try {
            var time = 0L
            repeat(10) {
                time += 16_000_000L
                scene.frame(time)
            }
            fun buttonFullyVisible() = scene.nodes()
                .firstOrNull { it.text() == label }
                ?.let { node ->
                    val bounds = node.boundsInRoot
                    bounds.height > 0f && bounds.top >= 0f && bounds.bottom <= 320f
                } == true
            for (step in 0 until 60) {
                if (buttonFullyVisible()) break
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(320f, 160f),
                    scrollDelta = Offset(0f, 10f),
                )
                time += 16_000_000L
                scene.frame(time)
            }
            assertTrue(buttonFullyVisible(), "The retry button did not become visible")
            val button = scene.nodes().first { it.text() == label }
            val center = button.boundsInRoot.center
            scene.click(center.x, center.y) { err ->
                repeat(4) {
                    time += 16_000_000L
                    err.frame(time)
                }
            }
            assertEquals(1, retries)
        } finally {
            scene.closeFrames()
        }
    }
}
