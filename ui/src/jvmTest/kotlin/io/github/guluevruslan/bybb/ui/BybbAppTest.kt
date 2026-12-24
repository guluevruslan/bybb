package io.github.guluevruslan.bybb.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BybbAppTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")

    private fun program(
        name: String,
        color: ProgramColor = ProgramColor.MAIN.first(),
    ) = Program(
        id = "id-$name",
        name = name,
        color = color,
        schedule = null,
        items = emptyList(),
        lastWorkout = null,
    )

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS): Image {
            time += stepNanos
            return scene.render(time)
        }

        fun renderSameTime(scene: ImageComposeScene): Image = scene.render(time)

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
            render(scene)
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
            render(scene)
        }
    }

    @Test
    fun beforeFirstValueOnlyBackgroundIsShown() = withLocale(ru) {
        val flow = MutableSharedFlow<List<Program>>(replay = 1)
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first program list value",
            )

            flow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                val next = clock.render(scene)
                if (!isBackgroundOnly(next)) sawContent = true
            }
            assertTrue(sawContent, "First launch card did not appear after the first value")
        } finally {
            scene.close()
        }
    }

    @Test
    fun firstLaunchCreateProgramAddsProgramAndReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val created = mutableListOf<NewProgram>()
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = { draft ->
                    created += draft
                    flow.value = flow.value + program(draft.name, draft.color)
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(state.canGoBack)

            state.name = "  Ноги  "
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, created.size)
            assertEquals("Ноги", created.single().name)
            assertEquals(ProgramColor.MAIN.first(), created.single().color)
            assertNull(created.single().schedule)
            assertTrue(created.single().items.isEmpty())
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })

            val homeImage = clock.render(scene)
            assertTrue(
                homeImage.hasColor(TileBlue, 16..190, 80..420),
                "Created program tile is not visible on the home screen",
            )
            saveStableScreenshot(scene, clock, "app-home-after-create-ru.png")

            // The program card is on the home screen and opens only the message for now.
            clock.click(scene, 100f, 250f)
            assertTrue(clock.render(scene).hasMessageBar(), "Program card tap did not show the message")
        } finally {
            scene.close()
        }
    }

    @Test
    fun doubleTapCreatesProgramOnlyOnce() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            state.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls, "Double tap called createProgram more than once")
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Home) break
            }
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(1, calls)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
        } finally {
            scene.close()
        }
    }

    @Test
    fun colorSheetOpenedDuringSaveDoesNotKeepTheForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            state.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.colorSheet = true
            clock.render(scene)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Home) break
            }
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(state.colorSheet)
            assertFalse(state.canGoBack)
            assertEquals(1, calls)
        } finally {
            scene.close()
        }
    }

    @Test
    fun leavingAndOpeningNewFormDuringSaveKeepsTheNewForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            state.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
            state.openNewProgram()
            state.name = "Спина"
            clock.render(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("Спина", state.name)
            assertTrue(state.canGoBack)
            assertEquals(1, calls)
        } finally {
            scene.close()
        }
    }

    @Test
    fun failingCreateStaysOnFormWithDraftAndRestartableMessage() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    error("Save failed")
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            state.name = "  Ноги  "
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }
            assertEquals(1, calls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("  Ноги  ", state.name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")

            // A new message restarts the three second timer.
            clock.click(scene, 195f, 795f)
            assertEquals(2, calls)
            clock.render(scene, 1_000_000_000L)
            assertTrue(
                clock.render(scene, 1_500_000_000L).hasMessageBar(),
                "Message disappeared before three seconds after restart",
            )
            assertFalse(
                clock.render(scene, 2_000_000_000L).hasMessageBar(),
                "Message did not disappear after three seconds",
            )
        } finally {
            scene.close()
        }
    }

    @Test
    fun messageScreenshot() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
        val state = AppState()
        val clock = Clock()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 358f, 40f)
            repeat(3) { clock.render(scene) }
            assertTrue(clock.renderSameTime(scene).hasMessageBar(), "Not ready message is not shown")
            saveStableScreenshot(scene, clock, "app-message-ru.png")
        } finally {
            scene.close()
        }
    }

    private fun waitForContent(scene: ImageComposeScene, clock: Clock) {
        var content = false
        repeat(20) {
            val image = clock.render(scene)
            if (!isBackgroundOnly(image)) content = true
            if (content) return
        }
        assertTrue(content, "Content did not appear")
    }

    private fun Image.hasMessageBar(): Boolean =
        hasColor(MessageBarColor, 0..width, (height - 145)..(height - 90), step = 1)

    private fun Image.hasColor(
        color: Int,
        xRange: IntRange,
        yRange: IntRange,
        step: Int = 2,
    ): Boolean {
        val bitmap = Bitmap.makeFromImage(this)
        var y = yRange.first
        while (y <= yRange.last) {
            var x = xRange.first
            while (x <= xRange.last) {
                if (bitmap.getColor(x, y) == color) return true
                x += step
            }
            y += step
        }
        return false
    }

    private fun isBackgroundOnly(image: Image): Boolean {
        val colors = sampledColors(image)
        return colors.size == 1 && BackgroundColor in colors
    }

    private fun hasManyColors(image: Image): Boolean = sampledColors(image).size > 10

    private fun sampledColors(image: Image): Set<Int> {
        val bitmap = Bitmap.makeFromImage(image)
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                x += 2
            }
            y += 2
        }
        return colors
    }

    private fun saveStableScreenshot(scene: ImageComposeScene, clock: Clock, fileName: String) {
        var last: ByteArray? = null
        var bytes: ByteArray? = null
        var stable = false
        var colored = false
        for (frameIndex in 1..50) {
            val image = clock.renderSameTime(scene)
            val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
                "Failed to encode the image to PNG"
            }
            val frameBytes = data.bytes
            colored = hasManyColors(image)
            if (colored && last != null && frameBytes.contentEquals(last)) {
                stable = true
                bytes = frameBytes
                break
            }
            last = frameBytes
            bytes = frameBytes
        }
        assertTrue(
            stable,
            "Screenshot $fileName did not finish loading after 50 frames (has content: $colored)",
        )
        val data = requireNotNull(bytes) { "No frame was rendered for $fileName" }
        val file = File("build/screenshots/$fileName")
        file.parentFile.mkdirs()
        file.writeBytes(data)
        assertTrue(file.length() > 0, "Screenshot file is empty")
    }

    private fun <T> withLocale(locale: Locale, block: () -> T): T {
        val previous = Locale.getDefault()
        Locale.setDefault(locale)
        return try {
            block()
        } finally {
            Locale.setDefault(previous)
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
        val BackgroundColor = LightBybbColors.background.toArgb()
        val MessageBarColor = LightBybbColors.text.toArgb()
        val TileBlue = 0xFF1F3FD6.toInt()
    }
}
