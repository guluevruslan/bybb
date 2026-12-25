package io.github.guluevruslan.bybb.ui.card

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExerciseCardScreenTest {
    private val ru = Locale.forLanguageTag("ru")

    private val row = ExerciseCardState(
        name = "Тяга штанги в наклоне",
        move = FigureMove.ROW,
        muscles = "Широчайшие, середина спины",
        equipment = "штанга",
        steps = listOf(
            "Наклонитесь, спина прямая, колени чуть согнуты.",
            "Тяните штангу к животу, локти идут назад.",
            "Опускайте медленно, спину не округляйте.",
        ),
        action = CardAction.Add("Добавить в программу"),
    )

    private fun scene(
        state: ExerciseCardState,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f),
    ) {
        BybbTheme(dark = false) {
            ExerciseCardScreen(
                state = state,
                backTitle = "Упражнения",
                onBack = { fired += "back" },
                onAdd = { fired += "add" },
                onEdit = { fired += "edit" },
                onDone = { fired += "done" },
                onNote = { fired += "note" },
            )
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }

    @Test
    fun showsExerciseContentAndAddCallsBack() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(row, fired)
        try {
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })
            assertTrue(scene.nodes().any { it.text() == "Широчайшие, середина спины" })
            assertTrue(scene.nodes().any { it.text() == "Штанга" })
            assertTrue(scene.nodes().any { it.text() == "1." })
            assertTrue(scene.nodes().any { it.text() == "2." })
            assertTrue(scene.nodes().any { it.text() == "3." })
            assertTrue(scene.nodes().any { it.text() == row.steps.first() })
            assertFalse(scene.nodes().any { it.text() == "Добавлено" })

            val add = scene.nodeByText("Добавить в программу")
            scene.click(add.center().x, add.center().y)
            scene.click(15f, 34f)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("add", "back"), fired)
    }

    @Test
    fun addedRowOpensEditAndDoneCallsBack() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val state = row.copy(action = CardAction.Added("Отдых 1:30, шаг 2,5 кг"))
        val scene = scene(state, fired)
        try {
            val added = scene.nodeContaining("Добавлено")
            assertTrue(added.text().contains("Отдых 1:30, шаг 2,5 кг"))
            assertFalse(scene.nodes().any { it.text() == "Добавить в программу" })

            scene.click(added.center().x, added.center().y)
            val done = scene.nodeByText("Готово")
            scene.click(done.center().x, done.center().y)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("edit", "done"), fired)
    }

    @Test
    fun noteBlockShowsTextAsOneButtonAndOpensTheSheet() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val note = "Локти ближе к корпусу,\nспина прямая."
        val scene = scene(row.copy(note = note), fired)
        try {
            val block = scene.nodeContaining("Моя заметка")
            assertTrue(block.text().contains(note))
            assertEquals(Role.Button, block.config[SemanticsProperties.Role])
            assertTrue(
                block.boundsInRoot.height >= 48f,
                "Note block is too low: ${block.boundsInRoot.height}",
            )
            assertEquals(
                1,
                scene.nodes().count { it.text().contains("Моя заметка") },
                "The note block must be a single semantics node",
            )
            assertFalse(scene.nodes().any { it.text() == "Добавить заметку" })

            scene.click(block.center().x, block.center().y)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("note"), fired)
    }

    @Test
    fun activityCardShowsTheSameNoteBlock() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val yoga = ExerciseCardState(
            name = "Йога",
            move = FigureMove.YOGA,
            muscles = null,
            equipment = null,
            steps = emptyList(),
            action = CardAction.Add("Добавить в программу"),
            note = "Дышать ровно",
        )
        val scene = scene(yoga, fired)
        try {
            val block = scene.nodeContaining("Моя заметка")
            assertTrue(block.text().contains("Дышать ровно"))
            scene.click(block.center().x, block.center().y)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("note"), fired)
    }

    @Test
    fun noNoteShowsTheAddNoteAction() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(row, fired)
        try {
            val add = scene.nodeByText("Добавить заметку")
            assertFalse(scene.nodes().any { it.text().contains("Моя заметка") })
            scene.click(add.center().x, add.center().y)
        } finally {
            scene.closeFrames()
        }
        assertEquals(listOf("note"), fired)
    }

    @Test
    fun noneHasNoBottomAction() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(row.copy(action = CardAction.None), fired)
        try {
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            assertFalse(scene.nodes().any { it.text() == "Добавить в программу" })
            assertFalse(scene.nodes().any { it.text() == "Добавлено" })
            assertFalse(scene.nodes().any { it.text() == "Готово" })
        } finally {
            scene.closeFrames()
        }
        assertTrue(fired.isEmpty())
    }

    @Test
    fun activityHasNoDotAndNoSteps() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val yoga = ExerciseCardState(
            name = "Йога",
            move = FigureMove.YOGA,
            muscles = null,
            equipment = null,
            steps = emptyList(),
            action = CardAction.Add("Добавить в программу"),
        )
        val activityScene = scene(yoga, fired)
        try {
            assertTrue(activityScene.nodes().any { it.text() == "Занятие, по времени" })
            assertFalse(activityScene.nodes().any { it.text() == "1." })
            assertFalse(
                activityScene.frame(FRAME_NANO).hasColor(LightBybbColors.workingMuscle.toArgb(), 0..389, 300..500),
                "Activity card must not draw the working muscle dot",
            )
        } finally {
            activityScene.closeFrames()
        }

        val rowScene = scene(row, fired)
        try {
            assertTrue(
                rowScene.frame(FRAME_NANO).hasColor(LightBybbColors.workingMuscle.toArgb(), 0..389, 300..500),
                "Exercise card must draw the working muscle dot",
            )
        } finally {
            rowScene.closeFrames()
        }
    }

    @Test
    fun compactHeightShrinksFigureAndScrollsTheButton() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val primary = LightBybbColors.primaryFill.toArgb()
        val normal = scene(row, fired, width = 390, height = 844)
        try {
            val image = normal.frame(FRAME_NANO)
            val bottom = image.primaryBottom(primary, x = 5)
            assertTrue(bottom >= 280, "Normal figure should make the header block taller, got $bottom")
            assertTrue(
                image.hasColor(primary, 0..389, 780..830),
                "Pinned Add button is not at the bottom",
            )
        } finally {
            normal.closeFrames()
        }

        val compact = scene(row, fired, width = 390, height = 400)
        try {
            val image = compact.frame(FRAME_NANO)
            val bottom = image.primaryBottom(primary, x = 5)
            assertTrue(bottom <= 230, "Compact figure should be 140 dp, block ends at $bottom")
            assertFalse(
                image.hasColor(primary, 0..389, bottom + 15..399),
                "In compact mode the button must scroll with the content, not stay pinned",
            )
        } finally {
            compact.closeFrames()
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

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
    }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeContaining(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            text in node.text() && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node containing '$text' was not found")

    private fun Image.hasColor(color: Int, xRange: IntRange, yRange: IntRange): Boolean =
        Bitmap.makeFromImage(this).use { bitmap ->
            for (y in yRange) {
                for (x in xRange) {
                    if (bitmap.getColor(x, y) == color) return@use true
                }
            }
            false
        }

    private fun Image.primaryBottom(color: Int, x: Int): Int =
        Bitmap.makeFromImage(this).use { bitmap ->
            var y = 0
            while (y < bitmap.height && bitmap.getColor(x, y) == color) y += 1
            y
        }
}
