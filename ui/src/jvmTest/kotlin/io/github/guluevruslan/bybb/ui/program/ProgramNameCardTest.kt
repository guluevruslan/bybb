package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProgramNameCardTest {
    private val ru = Locale.forLanguageTag("ru")
    private val description = "Название программы"

    private class FakeKeyboardController : SoftwareKeyboardController {
        var showCalls = 0
        var hideCalls = 0

        override fun show() {
            showCalls += 1
        }

        override fun hide() {
            hideCalls += 1
        }
    }

    @Composable
    private fun NewProgramHost(
        initialName: String,
        onName: (String) -> Unit,
        onCreate: () -> Unit,
        color: ProgramColor = ProgramColor(0x1F3FD6),
        onPictureOpen: (Boolean) -> Unit = {},
    ) {
        var name by remember { mutableStateOf(initialName) }
        BybbTheme(dark = false) {
            NewProgramScreen(
                state = NewProgramState(
                    name = name,
                    color = color,
                    scheduleText = null,
                    items = emptyList(),
                ),
                onBack = {},
                onName = {
                    name = it
                    onName(it)
                },
                onColor = {},
                onColorSheet = {},
                onSchedule = {},
                onMove = { _, _ -> },
                onAddItem = {},
                onItem = {},
                onCreate = onCreate,
                onPictureOpen = onPictureOpen,
            )
        }
    }

    @Composable
    private fun EditProgramHost(
        initialName: String,
        onName: (String) -> Unit,
        onSave: () -> Unit,
    ) {
        var name by remember { mutableStateOf(initialName) }
        BybbTheme(dark = false) {
            EditProgramScreen(
                state = EditProgramState(
                    name = name,
                    color = ProgramColor(0x1F3FD6),
                    move = FigureMove.SQUAT,
                    items = emptyList(),
                ),
                backTitle = "Спина",
                onBack = {},
                onName = {
                    name = it
                    onName(it)
                },
                onColor = {},
                onColorSheet = {},
                onMove = { _, _ -> },
                onRemove = {},
                onAddItem = {},
                onSave = onSave,
            )
        }
    }

    @Test
    fun tapOnTheFigureOpensThePictureChooserAndDoesNotFocusTheName() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = testScene(390, 844, Density(1f)) {
            NewProgramHost(
                initialName = "Ноги дома",
                onName = { fired += it },
                onCreate = {},
                onPictureOpen = { fired += "picture:$it" },
            )
        }
        try {
            renderFrames(scene)
            val field = scene.nodeByDescription(description)
            val editable = scene.nodes().filter { it.hasProperty(SemanticsProperties.EditableText) }
            assertEquals(1, editable.size, "Expected one editable node in the card: $editable")
            val picture = scene.nodeByDescription("Выбрать картинку")
            assertTrue(picture.boundsInRoot.width >= 48f, "Picture button is too narrow: ${picture.boundsInRoot}")
            assertTrue(picture.boundsInRoot.height >= 48f, "Picture button is too short: ${picture.boundsInRoot}")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            renderFrames(scene)

            assertEquals(listOf("picture:true"), fired)
            val focused = scene.nodeByDescription(description)
            assertFalse(
                focused.valueOrNull(SemanticsProperties.Focused) == true,
                "Tap on the figure focused the name field",
            )
            // The name field keeps its place next to the picture.
            val after = scene.nodeByDescription(description).boundsInRoot
            assertTrue(field.boundsInRoot.left == after.left, "Name field moved after the picture change")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapOnTheFigureHidesTheKeyboard() = withLocale(ru) {
        val keyboard = FakeKeyboardController()
        val fired = mutableListOf<String>()
        val scene = testScene(390, 844, Density(1f)) {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                NewProgramHost(
                    initialName = "Ноги дома",
                    onName = {},
                    onCreate = {},
                    onPictureOpen = { fired += "picture:$it" },
                )
            }
        }
        try {
            renderFrames(scene)
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            renderFrames(scene)
            assertTrue(keyboard.hideCalls >= 1, "Tap on the figure did not hide the keyboard")
            assertEquals(0, keyboard.showCalls, "Tap on the figure showed the keyboard")
            assertEquals(listOf("picture:true"), fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun typingInTheMiddleDoesNotMoveTheCursor() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = testScene(390, 844, Density(1f)) {
            NewProgramHost(initialName = "Ноги дома", onName = { fired += it }, onCreate = {})
        }
        try {
            renderFrames(scene)
            val setSelection = scene.nodeByDescription(description).action(SemanticsActions.SetSelection)
            assertTrue(setSelection.action!!.invoke(4, 4, false))
            renderFrames(scene)
            val insert = scene.nodeByDescription(description).action(SemanticsActions.InsertTextAtCursor)
            assertTrue(insert.action!!.invoke(AnnotatedString(" и")))
            renderFrames(scene)

            assertEquals(listOf("Ноги и дома"), fired)
            val field = scene.nodeByDescription(description)
            assertEquals("Ноги и дома", field.valueOrNull(SemanticsProperties.EditableText)?.text)
            assertEquals(
                TextRange(6, 6),
                field.valueOrNull(SemanticsProperties.TextSelectionRange),
                "The cursor jumped while typing in the middle",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pastedLineBreaksBecomeSpaces() = withLocale(ru) {
        assertEquals("Ноги дома", cleanProgramName("Ноги\nдома"))
        assertEquals("Ноги дома", cleanProgramName("Ноги\r\nдома"))
        assertEquals("Ноги дома", cleanProgramName("Ноги\rдома"))

        val fired = mutableListOf<String>()
        val scene = testScene(390, 844, Density(1f)) {
            NewProgramHost(initialName = "", onName = { fired += it }, onCreate = {})
        }
        try {
            renderFrames(scene)
            val setText = scene.nodeByDescription(description).action(SemanticsActions.SetText)
            assertTrue(setText.action!!.invoke(AnnotatedString("Ноги\nдома")))
            renderFrames(scene)
            assertEquals(listOf("Ноги дома"), fired)
            val field = scene.nodeByDescription(description)
            assertEquals("Ноги дома", field.valueOrNull(SemanticsProperties.EditableText)?.text)
            assertFalse("Ноги дома".contains('\n'))

            val nextSetText = scene.nodeByDescription(description).action(SemanticsActions.SetText)
            assertTrue(nextSetText.action!!.invoke(AnnotatedString("Спина\r\nруки")))
            renderFrames(scene)
            assertEquals(listOf("Ноги дома", "Спина руки"), fired)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun emptyAndBlankNamesKeepTheButtonDisabled() = withLocale(ru) {
        listOf("", "   ").forEach { name ->
            val newFired = mutableListOf<String>()
            val newScene = testScene(390, 844, Density(1f)) {
                NewProgramHost(initialName = name, onName = {}, onCreate = { newFired += name })
            }
            try {
                renderFrames(newScene)
                val create = newScene.nodeByText("Создать программу")
                newScene.click(create.center().x, create.center().y)
                renderFrames(newScene)
            } finally {
                newScene.closeFrames()
            }
            assertTrue(newFired.isEmpty(), "Create fired for name '$name'")

            val editFired = mutableListOf<String>()
            val editScene = testScene(390, 844, Density(1f)) {
                EditProgramHost(initialName = name, onName = {}, onSave = { editFired += name })
            }
            try {
                renderFrames(editScene)
                val save = editScene.nodeByText("Сохранить")
                editScene.click(save.center().x, save.center().y)
                renderFrames(editScene)
            } finally {
                editScene.closeFrames()
            }
            assertTrue(editFired.isEmpty(), "Save fired for name '$name'")
        }
    }

    @Test
    fun longNameAndLongWordAreNotCutOnNarrowWithBigFont() = withLocale(ru) {
        val longName = "Восстановительная тренировка после болезни и долгой больницы"
        assertEquals(60, longName.length)
        val longWord = "высокопревосходительствам"
        assertEquals(25, longWord.length)

        listOf(
            longName to "Долгое название обрезано",
            longWord to "Длинное слово обрезано",
        ).forEach { (name, message) ->
            val scene = testScene(
                width = TestScreen.NARROW.width,
                height = 2000,
                density = Density(1f, TestScreen.BIG_FONT.fontScale),
            ) {
                NewProgramHost(initialName = name, onName = {}, onCreate = {})
            }
            try {
                val image = renderFrames(scene)
                val field = scene.nodeByDescription(description)
                assertEquals(name, field.valueOrNull(SemanticsProperties.EditableText)?.text, message)
                val bounds = field.boundsInRoot
                assertTrue(
                    bounds.height > 80f,
                    "$message: field height ${bounds.height} looks like a single clipped line",
                )
                val cardBottomBand = (bounds.bottom + 16f).toInt()..(bounds.bottom + 22f).toInt()
                assertTrue(
                    image.hasColor(CARD_BLUE, 18, 30, cardBottomBand),
                    "$message: the card did not grow with the text",
                )
                val lastLineBand = (bounds.bottom - 40f).toInt()..bounds.bottom.toInt()
                assertTrue(
                    image.hasColor(0xFFFFFFFF.toInt(), bounds.left.toInt(), bounds.right.toInt(), lastLineBand),
                    "$message: the last line of the name is not drawn",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    private fun renderFrames(scene: ImageComposeScene): org.jetbrains.skia.Image {
        scene.frame(FRAME_NANO)
        return scene.frame(FRAME_NANO)
    }

    private fun org.jetbrains.skia.Image.hasColor(
        color: Int,
        xRange: IntRange,
        yRange: IntRange,
    ): Boolean = hasColor(color, xRange.first, xRange.last, yRange)

    private fun org.jetbrains.skia.Image.hasColor(
        color: Int,
        fromX: Int,
        toX: Int,
        yRange: IntRange,
    ): Boolean = org.jetbrains.skia.Bitmap.makeFromImage(this).use { bitmap ->
        val y0 = yRange.first.coerceIn(0, bitmap.height - 1)
        val y1 = yRange.last.coerceIn(0, bitmap.height - 1)
        if (y0 > y1) return@use false
        for (y in y0..y1) {
            for (x in fromX.coerceIn(0, bitmap.width - 1)..toX.coerceIn(0, bitmap.width - 1)) {
                if (bitmap.getColor(x, y) == color) return@use true
            }
        }
        false
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.description(): String =
        valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset = boundsInRoot.center

    private fun <T> SemanticsNode.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in config) config[key] else null

    private fun SemanticsNode.hasProperty(key: SemanticsPropertyKey<*>): Boolean = key in config

    private fun <T> SemanticsNode.action(key: SemanticsPropertyKey<T>): T =
        assertNotNull(valueOrNull(key), "Semantics action $key is missing")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private companion object {
        const val CARD_BLUE = 0xFF1F3FD6.toInt()
    }
}
