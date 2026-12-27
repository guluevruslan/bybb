package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.figureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.programFigureGroups
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProgramPictureTest {
    private val ru = Locale.forLanguageTag("ru")
    private val items = listOf(
        NewProgramItem(
            id = "squat",
            name = "Приседание со штангой",
            details = "Отдых 2:30",
            move = FigureMove.SQUAT,
        ),
    )

    @Composable
    private fun Host(
        initialFigure: String? = null,
        programItems: List<NewProgramItem>,
        color: ProgramColor = ProgramColor(0x1F3FD6),
        dark: Boolean = false,
        figureOut: MutableList<String?>? = null,
        openOut: MutableList<Boolean>? = null,
    ) {
        var figure by remember { mutableStateOf(initialFigure) }
        var pictureOpen by remember { mutableStateOf(false) }
        BybbTheme(dark = dark) {
            NewProgramScreen(
                state = NewProgramState(
                    name = "Ноги дома",
                    color = color,
                    scheduleText = null,
                    items = programItems,
                    figure = figure,
                    pictureOpen = pictureOpen,
                ),
                onBack = {},
                onName = {},
                onColor = {},
                onColorSheet = {},
                onSchedule = {},
                onMove = { _, _ -> },
                onAddItem = {},
                onItem = {},
                onCreate = {},
                onPictureOpen = {
                    pictureOpen = it
                    openOut?.add(it)
                },
                onFigure = {
                    figure = it
                    figureOut?.add(it)
                },
            )
        }
    }

    private fun scene(
        initialFigure: String? = null,
        items: List<NewProgramItem> = this.items,
        color: ProgramColor = ProgramColor(0x1F3FD6),
        dark: Boolean = false,
        width: Int = 360,
        height: Int = 800,
        fontScale: Float = 1f,
        figureOut: MutableList<String?>? = null,
        openOut: MutableList<Boolean>? = null,
    ): ImageComposeScene = testScene(width, height, Density(1f, fontScale)) {
        Host(
            initialFigure = initialFigure,
            programItems = items,
            color = color,
            dark = dark,
            figureOut = figureOut,
            openOut = openOut,
        )
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }

    private fun firstFigureName(): Pair<String, String> {
        val option = programFigureGroups().first().options.first()
        return option.move.key to option.exercise.nameRu
    }

    @Test
    fun tapOnPictureOpensTheGridWithAutomaticAndThreeColumns(): Unit = withLocale(ru) {
        val scene = scene()
        try {
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)

            assertNotNull(scene.optionalNodeByText("Картинка"))
            assertNotNull(scene.nodeContainingText("Автоматически"))
            assertNotNull(scene.nodeContainingText("По первому упражнению"))
            val automatic = scene.nodeByDescription("Автоматически. По первому упражнению")
            assertEquals(true, automatic.selected(), "Automatic must be selected by default")

            val names = programFigureGroups().first().options.take(4).map { it.exercise.nameRu }
            val nodes = names.map { scene.nodeByDescription(it) }
            assertEquals(nodes[0].boundsInRoot.top, nodes[1].boundsInRoot.top, "First row must pair tiles")
            assertEquals(nodes[0].boundsInRoot.top, nodes[2].boundsInRoot.top, "Three columns at 360 dp")
            assertTrue(nodes[1].boundsInRoot.left > nodes[0].boundsInRoot.left, "Tiles must go left to right")
            assertTrue(nodes[2].boundsInRoot.left > nodes[1].boundsInRoot.left, "Tiles must go left to right")
            assertTrue(nodes[3].boundsInRoot.top > nodes[0].boundsInRoot.top, "Fourth tile is on the second row")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun bigFontUsesTwoColumns(): Unit = withLocale(ru) {
        val scene = scene(fontScale = 1.5f)
        try {
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)

            val names = programFigureGroups().first().options.take(3).map { it.exercise.nameRu }
            val nodes = names.map { scene.nodeByDescription(it) }
            assertEquals(nodes[0].boundsInRoot.top, nodes[1].boundsInRoot.top, "Two columns with big font")
            assertTrue(nodes[2].boundsInRoot.top > nodes[0].boundsInRoot.top, "Third tile is on the next row")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tappingAFigureChoosesItAndClosesTheSheet(): Unit = withLocale(ru) {
        val figures = mutableListOf<String?>()
        val opens = mutableListOf<Boolean>()
        val (key, name) = firstFigureName()
        val scene = scene(figureOut = figures, openOut = opens)
        try {
            val before = scene.pictureCardPixels()
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val tile = scene.nodeByDescription(name)
            assertEquals(false, tile.selected(), "Fresh automatic draft has no chosen tile")
            scene.click(tile.boundsInRoot.center.x, tile.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)

            assertEquals(listOf<String?>(key), figures)
            assertEquals(listOf(true, false), opens)
            assertTrue(scene.nodes().none { it.description() == "Автоматически. По первому упражнению" })
            assertNotNull(scene.optionalNodeByDescription("Выбрать картинку"), "Form is visible again")

            // The card now shows the chosen figure, not the automatic one.
            val after = scene.pictureCardPixels()
            assertTrue(before != after, "The picture on the card did not change")

            // Reopening marks the chosen tile.
            val again = scene.nodeByDescription("Выбрать картинку")
            scene.click(again.boundsInRoot.center.x, again.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            assertEquals(true, scene.nodeByDescription(name).selected())
            assertEquals(false, scene.nodeByDescription("Автоматически. По первому упражнению").selected())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun backClosesTheGridWithoutAChange(): Unit = withLocale(ru) {
        val figures = mutableListOf<String?>()
        val scene = scene(initialFigure = "curl", figureOut = figures)
        try {
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val title = scene.nodeByText("Картинка")
            scene.click(title.boundsInRoot.left + 20f, title.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)

            assertTrue(scene.nodes().none { it.text() == "Картинка" }, "Grid did not close on back")
            assertTrue(figures.isEmpty(), "Back changed the choice: $figures")
            assertNotNull(scene.optionalNodeByDescription("Выбрать картинку"))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun automaticCanBeChosenAgain(): Unit = withLocale(ru) {
        val figures = mutableListOf<String?>()
        val scene = scene(initialFigure = "curl", figureOut = figures)
        try {
            val picture = scene.nodeByDescription("Выбрать картинку")
            scene.click(picture.boundsInRoot.center.x, picture.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val automatic = scene.nodeByDescription("Автоматически. По первому упражнению")
            scene.click(automatic.boundsInRoot.center.x, automatic.boundsInRoot.center.y)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)

            assertEquals(listOf<String?>(null), figures)
            assertTrue(scene.nodes().none { it.text() == "Картинка" }, "Grid did not close")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun badgeIsReadableOnYellowAndLightGreyInBothThemes(): Unit = withLocale(ru) {
        val colors = listOf(ProgramColor(0xFFC61A), ProgramColor(0xE4E4E0))
        for (color in colors) {
            for (dark in listOf(false, true)) {
                val scene = scene(color = color, dark = dark)
                try {
                    val picture = scene.nodeByDescription("Выбрать картинку")
                    val bounds = picture.boundsInRoot
                    val image = scene.frame(FRAME_NANO)
                    val badge = 0xFF000000.toInt() or figureColors(color).text.rgb
                    val pencil = 0xFF000000.toInt() or color.rgb
                    val badgeColors = image.colorsIn(
                        bounds.right.toInt() - 19,
                        bounds.right.toInt() - 5,
                        bounds.bottom.toInt() - 19,
                        bounds.bottom.toInt() - 5,
                    )
                    assertTrue(
                        badge in badgeColors,
                        "Badge circle is not visible on #${color.rgb.toString(16)} dark=$dark",
                    )
                    assertTrue(
                        badgeColors.any { near(it, pencil) },
                        "Pencil is not readable on #${color.rgb.toString(16)} dark=$dark",
                    )
                } finally {
                    scene.closeFrames()
                }
            }
        }
    }

    private fun near(actual: Int, expected: Int): Boolean {
        for (shift in listOf(0, 8, 16)) {
            val a = (actual shr shift) and 0xFF
            val e = (expected shr shift) and 0xFF
            if (kotlin.math.abs(a - e) > 24) return false
        }
        return true
    }

    private fun ImageComposeScene.pictureCardPixels(): List<Int> {
        val bounds = nodeByDescription("Название программы").boundsInRoot
        val image = frame(FRAME_NANO)
        val x0 = (bounds.right + 10f).toInt().coerceIn(0, image.width - 1)
        val y0 = (bounds.center.y - 40f).toInt().coerceIn(0, image.height - 1)
        return image.colorsIn(x0, x0 + 100, y0, y0 + 80)
    }

    private fun Image.colorsIn(x0: Int, x1: Int, y0: Int, y1: Int): List<Int> =
        Bitmap.makeFromImage(this).use { bitmap ->
            buildList {
                for (y in y0.coerceIn(0, bitmap.height - 1)..y1.coerceIn(0, bitmap.height - 1)) {
                    for (x in x0.coerceIn(0, bitmap.width - 1)..x1.coerceIn(0, bitmap.width - 1)) {
                        add(bitmap.getColor(x, y))
                    }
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

    private fun SemanticsNode.selected(): Boolean =
        config.getOrElseNullable(SemanticsProperties.Selected) { null } == true

    private fun ImageComposeScene.optionalNodeByDescription(description: String): SemanticsNode? =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        optionalNodeByDescription(description)
            ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.optionalNodeByText(text: String): SemanticsNode? =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeContainingText(text: String): SemanticsNode? =
        nodes().firstOrNull { node ->
            text in node.text() && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        optionalNodeByText(text) ?: error("Node with text '$text' was not found")
}
