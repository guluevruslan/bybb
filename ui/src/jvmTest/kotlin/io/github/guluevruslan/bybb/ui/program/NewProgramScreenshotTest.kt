package io.github.guluevruslan.bybb.ui.program

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewProgramScreenshotTest {
    private val emptyState = NewProgramState(
        name = "",
        color = ProgramColor(0x1F3FD6),
        scheduleText = null,
        items = emptyList(),
    )

    private val itemsState = NewProgramState(
        name = "Ноги дома",
        color = ProgramColor(0xFFC61A),
        scheduleText = "Вт, Сб в 19:00",
        items = listOf(
            NewProgramItem(
                id = "squat",
                name = "Приседание со штангой",
                details = "Отдых 2:30, шаг 2,5 кг",
                move = FigureMove.SQUAT,
            ),
            NewProgramItem(
                id = "plank",
                name = "Планка",
                details = "Отдых 1:00",
                move = FigureMove.PLANK,
            ),
        ),
    )

    private val paletteState = NewProgramState(
        name = "Утро",
        color = ProgramColor(0x1F9FB3),
        scheduleText = null,
        items = emptyList(),
        colorSheet = true,
    )

    @Test
    fun newProgramEmptyRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = emptyState,
        fileName = "new-program-empty-ru.png",
    )

    @Test
    fun newProgramEmptyRuDark() = screenshot(
        dark = true,
        locale = Locale.forLanguageTag("ru"),
        state = emptyState,
        fileName = "new-program-empty-ru-dark.png",
    )

    @Test
    fun newProgramItemsRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = itemsState,
        fileName = "new-program-items-ru.png",
    )

    @Test
    fun newProgramPaletteRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = paletteState,
        fileName = "new-program-palette-ru.png",
    )

    @Test
    fun newProgramPaletteRuDark() = screenshot(
        dark = true,
        locale = Locale.forLanguageTag("ru"),
        state = paletteState,
        fileName = "new-program-palette-ru-dark.png",
    )

    @Test
    fun newProgramEn() = screenshot(
        dark = false,
        locale = Locale.ENGLISH,
        state = emptyState,
        fileName = "new-program-en.png",
    )

    @Test
    fun newProgramLargeRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = itemsState,
        fileName = "new-program-large-ru.png",
        fontScale = 1.5f,
    )

    @Test
    fun newProgramNarrowRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = emptyState,
        fileName = "new-program-narrow-ru.png",
        width = 320,
        height = 640,
    )

    @Test
    fun newProgramPaletteNarrowRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = paletteState,
        fileName = "new-program-palette-narrow-ru.png",
        width = 320,
        height = 640,
    )

    @Test
    fun callbacksFire() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(emptyState, fired)
        try {
            scene.click(100f, 32f)
            scene.click(91f, 425f)
            scene.click(351f, 425f)
            scene.click(195f, 795f)
        } finally {
            scene.close()
        }
        assertTrue("back" in fired, "Back did not fire: $fired")
        assertTrue("color:${ProgramColor(0xC4232A).rgb}" in fired, "Main color did not fire: $fired")
        assertTrue("sheet:true" in fired, "Rainbow circle did not fire: $fired")
        assertFalse(fired.any { it.startsWith("create") }, "Create fired with an empty name: $fired")
        assertFalse(fired.any { it.startsWith("color:${ProgramColor(0xFFC61A).rgb}") }, "Wrong main color: $fired")

        val namedFired = mutableListOf<String>()
        val namedScene = scene(itemsState, namedFired)
        try {
            namedScene.click(195f, 795f)
        } finally {
            namedScene.close()
        }
        assertTrue("create" in namedFired, "Create did not fire with a name: $namedFired")

        val itemsFired = mutableListOf<String>()
        val itemsScene = scene(itemsState, itemsFired)
        try {
            itemsScene.click(150f, 642f)
            itemsScene.click(350f, 720f)
        } finally {
            itemsScene.close()
        }
        assertTrue("item:squat" in itemsFired, "Item did not fire: $itemsFired")
        assertTrue("item:plank" in itemsFired, "Row tap did not fire: $itemsFired")
    }

    @Test
    fun colorSheetCallbacks() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(paletteState, fired)
        try {
            scene.click(195f, 636f)
        } finally {
            scene.close()
        }
        assertTrue(fired.isEmpty(), "Tap on empty sheet space fired callbacks: $fired")

        val sheetFired = mutableListOf<String>()
        val sheetScene = scene(paletteState, sheetFired)
        try {
            sheetScene.click(43f, 605f)
        } finally {
            sheetScene.close()
        }
        val firstSheetColor = ProgramColor.MORE[0]
        assertTrue(
            "color:${firstSheetColor.rgb}" in sheetFired,
            "Sheet color did not fire: $sheetFired",
        )
        assertTrue("sheet:false" in sheetFired, "Sheet did not close after choosing a color: $sheetFired")

        val dimFired = mutableListOf<String>()
        val dimScene = scene(paletteState, dimFired)
        try {
            dimScene.click(195f, 200f)
        } finally {
            dimScene.close()
        }
        assertTrue("sheet:false" in dimFired, "Tap on the dimmed area did not close the sheet: $dimFired")
    }

    private fun scene(
        state: NewProgramState,
        fired: MutableList<String>,
    ): ImageComposeScene = ImageComposeScene(
        width = 390,
        height = 844,
        density = Density(1f),
    ) {
        BybbTheme(dark = false) {
            NewProgramScreen(
                state = state,
                onBack = { fired += "back" },
                onName = { fired += "name:$it" },
                onColor = { fired += "color:${it.rgb}" },
                onColorSheet = { fired += "sheet:$it" },
                onSchedule = { fired += "schedule" },
                onAddItem = { fired += "add" },
                onItem = { fired += "item:$it" },
                onCreate = { fired += "create" },
            )
        }
    }.also { scene ->
        scene.render(FRAME_NANO)
        scene.render(FRAME_NANO)
    }

    private fun screenshot(
        dark: Boolean,
        locale: Locale,
        state: NewProgramState,
        fileName: String,
        fontScale: Float = 1f,
        width: Int = 390,
        height: Int = 844,
    ) = withLocale(locale) {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f, fontScale),
        ) {
            BybbTheme(dark = dark) {
                NewProgramScreen(
                    state = state,
                    onBack = {},
                    onName = {},
                    onColor = {},
                    onColorSheet = {},
                    onSchedule = {},
                    onAddItem = {},
                    onItem = {},
                    onCreate = {},
                )
            }
        }
        var last: ByteArray? = null
        var bytes: ByteArray? = null
        var stable = false
        var colored = false
        try {
            for (frameIndex in 1..50) {
                val image = scene.render(FRAME_NANO)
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
        } finally {
            scene.close()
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

    private fun hasManyColors(image: Image): Boolean {
        val bitmap = Bitmap.makeFromImage(image)
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                if (colors.size > 10) return true
                x += 4
            }
            y += 4
        }
        return false
    }

    private fun ImageComposeScene.click(x: Float, y: Float) {
        sendPointerEvent(PointerEventType.Press, Offset(x, y))
        render(FRAME_NANO)
        sendPointerEvent(PointerEventType.Release, Offset(x, y))
        render(FRAME_NANO)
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
        const val FRAME_NANO = 1_000_000_000L
    }
}
