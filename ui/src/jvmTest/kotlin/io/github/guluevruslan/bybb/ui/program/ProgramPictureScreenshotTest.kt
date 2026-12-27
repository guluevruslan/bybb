package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProgramPictureScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")

    private val items = listOf(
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
    )

    private fun state(
        color: ProgramColor = ProgramColor(0x1F3FD6),
        figure: String? = null,
        pictureOpen: Boolean = false,
    ) = NewProgramState(
        name = "Ноги дома",
        color = color,
        scheduleText = "Вт, Сб в 19:00",
        items = items,
        figure = figure,
        pictureOpen = pictureOpen,
    )

    @Composable
    private fun Form(state: NewProgramState) {
        NewProgramScreen(
            state = state,
            onBack = {},
            onName = {},
            onColor = {},
            onColorSheet = {},
            onSchedule = {},
            onMove = { _, _ -> },
            onAddItem = {},
            onItem = {},
            onCreate = {},
            onPictureOpen = {},
            onFigure = {},
        )
    }

    @Test
    fun formScreens() = screenshots(
        name = "program-picture-form",
        screens = listOf(
            TestScreen.PHONE360,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        Form(state(figure = "row"))
    }

    @Test
    fun gridScreens() = screenshots(
        name = "program-picture-grid",
        screens = listOf(
            TestScreen.PHONE360,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.NORMAL_DARK,
            TestScreen.LANDSCAPE,
        ),
    ) {
        Form(state(figure = "row", pictureOpen = true))
    }

    @Test
    fun yellowCardScreens() = screenshots(
        name = "program-picture-card-yellow",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        Form(state(color = ProgramColor(0xFFC61A)))
    }

    @Test
    fun lightGreyCardScreens() = screenshots(
        name = "program-picture-card-grey",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        Form(state(color = ProgramColor(0xE4E4E0)))
    }

    @Test
    fun gridShowsGroupHeadingsAndExerciseNames() = withLocale(ru) {
        for (screen in listOf(TestScreen.PHONE360, TestScreen.NARROW, TestScreen.BIG_FONT, TestScreen.NORMAL_DARK)) {
            val scene = testScene(screen.width, screen.height, Density(1f, screen.fontScale)) {
                BybbTheme(dark = screen.dark) {
                    Form(state(figure = "row", pictureOpen = true))
                }
            }
            try {
                scene.frame(FRAME_NANO)
                scene.frame(FRAME_NANO)
                assertNotNull(scene.nodeByText("Картинка"), "Title on ${screen.name}")
                assertNotNull(scene.nodeByText("Спина"), "First group heading on ${screen.name}")
                assertNotNull(
                    scene.nodeContainingText("Автоматически"),
                    "Automatic tile on ${screen.name}",
                )
                val tile = scene.nodeByDescription("Подтягивания")
                assertNotNull(scene.nodeContainingText("По первому упражнению"), "Automatic subtitle")
                assertTrue(tile.boundsInRoot.height >= 48f, "Tile is too small on ${screen.name}: ${tile.boundsInRoot}")
            } finally {
                scene.closeFrames()
            }
        }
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
        config.getOrElseNullable(SemanticsProperties.ContentDescription) { null }
            ?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.getOrElseNullable(SemanticsProperties.Text) { null }
            ?.joinToString(" ") { it.text } ?: ""

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode? =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeContainingText(text: String): SemanticsNode? =
        nodes().firstOrNull { node ->
            text in node.text() && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")
}
