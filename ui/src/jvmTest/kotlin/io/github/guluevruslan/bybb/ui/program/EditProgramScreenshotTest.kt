package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditProgramScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")

    private val ruItems = listOf(
        ReorderItem(id = "squat", name = "Приседания со штангой"),
        ReorderItem(id = "bench", name = "Жим лёжа"),
        ReorderItem(id = "row", name = "Тяга штанги в наклоне одной рукой"),
        ReorderItem(id = "plank", name = "Планка"),
        ReorderItem(id = "stretch", name = "Растяжка"),
    )

    private val ruState = EditProgramState(
        name = "Ноги дома",
        color = ProgramColor(0xFFC61A),
        move = FigureMove.SQUAT,
        items = ruItems,
    )

    private val emptyState = EditProgramState(
        name = "Ноги",
        color = ProgramColor(0xFFC61A),
        move = FigureMove.SQUAT,
        items = emptyList(),
    )

    private val enItems = listOf(
        ReorderItem(id = "squat", name = "Barbell squat"),
        ReorderItem(id = "bench", name = "Bench press"),
        ReorderItem(id = "row", name = "Bent-over barbell row with a long name"),
        ReorderItem(id = "plank", name = "Plank"),
        ReorderItem(id = "stretch", name = "Stretching"),
    )

    private val enState = EditProgramState(
        name = "Home legs",
        color = ProgramColor(0x1F3FD6),
        move = FigureMove.SQUAT,
        items = enItems,
    )

    @Composable
    private fun EditProgramContent(state: EditProgramState, backTitle: String = "Спина") {
        EditProgramScreen(
            state = state,
            backTitle = backTitle,
            onBack = {},
            onName = {},
            onColor = {},
            onColorSheet = {},
            onMove = { _, _ -> },
            onRemove = {},
            onAddItem = {},
            onSave = {},
        )
    }

    @Test
    fun editProgramRu() = screenshots("edit-program-ru") {
        EditProgramContent(ruState)
    }

    @Test
    fun editProgramEmptyRu() = screenshots(
        name = "edit-program-empty-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        EditProgramContent(emptyState)
    }

    @Test
    fun editProgramEn() = screenshots(
        name = "edit-program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        EditProgramContent(enState, backTitle = "Legs")
    }

    private val listItems = (1..11).map { number ->
        ReorderItem(
            id = "item$number",
            name = if (number == 3) {
                "Тяга штанги в наклоне одной рукой"
            } else {
                "Упражнение $number"
            },
        )
    }

    private val listState = EditProgramState(
        name = "Ноги дома",
        color = ProgramColor(0xFFC61A),
        move = FigureMove.SQUAT,
        items = listItems,
    )

    @Test
    fun editProgramListRu() = withLocale(ru) {
        TestScreen.entries.forEach { screen ->
            listScreenshot(screen)
        }
    }

    private fun listScreenshot(screen: TestScreen) {
        val scene = testScene(
            width = screen.width,
            height = screen.height,
            density = Density(1f, screen.fontScale),
        ) {
            BybbTheme(dark = screen.dark) {
                EditProgramContent(listState)
            }
        }
        try {
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val scrollPosition = Offset(screen.width / 2f, screen.height / 2f)
            repeat(300) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = scrollPosition,
                    scrollDelta = Offset(0f, 10f),
                )
                scene.frame(FRAME_NANO)
            }
            val row = scene.handle("Упражнение 11: место 11 из 11")
            val start = row.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, start)
            scene.frame(FRAME_NANO)
            val end = Offset(start.x, start.y - 70f)
            scene.sendPointerEvent(PointerEventType.Move, end)
            scene.frame(FRAME_NANO)
            var time = FRAME_NANO
            saveStableScreenshot("edit-program-list-ru-${screen.name.lowercase()}.png") {
                time += 200_000_000L
                scene.frame(time)
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editProgramDragRu() = withLocale(ru) {
        TestScreen.entries.forEach { screen ->
            dragScreenshot(screen)
        }
    }

    private fun dragScreenshot(screen: TestScreen) {
        val scene = testScene(
            width = screen.width,
            height = screen.height,
            density = Density(1f, screen.fontScale),
        ) {
            BybbTheme(dark = screen.dark) {
                EditProgramContent(ruState)
            }
        }
        try {
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val first = scene.handle("Приседания со штангой: место 1 из 5")
            val second = scene.handle("Жим лёжа: место 2 из 5")
            val third = scene.handle("Тяга штанги в наклоне одной рукой: место 3 из 5")
            val targetY = (first.boundsInRoot.center.y + second.boundsInRoot.center.y) / 2f
            val start = third.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, start)
            scene.frame(FRAME_NANO)
            scene.sendPointerEvent(PointerEventType.Move, Offset(start.x, start.y + (targetY - start.y)))
            scene.frame(FRAME_NANO)
            var time = FRAME_NANO
            saveStableScreenshot("edit-program-drag-ru-${screen.name.lowercase()}.png") {
                time += 200_000_000L
                scene.frame(time)
            }
        } finally {
            scene.closeFrames()
        }
    }

    private fun ImageComposeScene.handle(description: String): SemanticsNode {
        val nodes = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            nodes += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return nodes.firstOrNull { node ->
            val descriptions = node.config.getOrElseNullable(
                SemanticsProperties.ContentDescription,
                { null },
            )?.joinToString(" ") ?: ""
            description in descriptions
        } ?: error("Handle '$description' was not found")
    }

    @Test
    fun saveReachableInLandscape() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(ruState, fired, width = 844, height = 390)
        try {
            scene.scrollDown(422f, 200f)
            scene.click(422f, 341f)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("save"), fired, "Save did not fire in landscape: $fired")
    }

    @Test
    fun saveNeedsAName() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val unnamed = emptyState.copy(name = "   ")
        val scene = scene(unnamed, fired)
        try {
            scene.click(195f, 795f)
        } finally {
            scene.closeFrames()
        }
        assertTrue(fired.isEmpty(), "Save fired without a name: $fired")

        val namedFired = mutableListOf<String>()
        val namedScene = scene(emptyState, namedFired)
        try {
            namedScene.click(195f, 795f)
        } finally {
            namedScene.closeFrames()
        }
        assertEquals(listOf("save"), namedFired, "Save did not fire: $namedFired")
    }

    private fun scene(
        state: EditProgramState,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): ImageComposeScene = testScene(width, height, Density(1f)) {
        BybbTheme(dark = false) {
            EditProgramScreen(
                state = state,
                backTitle = "Спина",
                onBack = { fired += "back" },
                onName = { fired += "name:$it" },
                onColor = { fired += "color:${it.rgb}" },
                onColorSheet = { fired += "sheet:$it" },
                onMove = { from, to -> fired += "move:$from:$to" },
                onRemove = { fired += "remove:$it" },
                onAddItem = { fired += "add" },
                onSave = { fired += "save" },
            )
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }

    private fun ImageComposeScene.click(
        x: Float, y: Float,
        render: (ImageComposeScene) -> Unit = {
            it.frame(FRAME_NANO)
        },
    ) {
        sendPointerEvent(PointerEventType.Press, Offset(x, y))
        render(this)
        sendPointerEvent(PointerEventType.Release, Offset(x, y))
        render(this)
    }

    private fun ImageComposeScene.scrollDown(x: Float, y: Float, times: Int = 150) {
        repeat(times) {
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(x, y),
                scrollDelta = Offset(0f, 10f),
            )
            render(FRAME_NANO)
        }
    }
}
