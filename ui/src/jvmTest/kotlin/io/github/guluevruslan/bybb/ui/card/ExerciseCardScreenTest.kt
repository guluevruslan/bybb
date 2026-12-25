package io.github.guluevruslan.bybb.ui.card

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExerciseCardScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 17)

    private fun best(
        day: Int,
        month: Int,
        weightGrams: Int,
        reps: Int = 10,
    ) = BestSet(
        workoutId = "w-$month-$day",
        date = LocalDate(2026, month, day),
        values = SetValues(weightGrams = weightGrams, reps = reps),
    )

    private val chartSets = listOf(
        best(5, 11, 50_000),
        best(10, 11, 52_500),
        best(15, 11, 52_500),
        best(22, 11, 55_000),
        best(29, 11, 57_500),
        best(5, 12, 57_500),
        best(17, 12, 60_000),
    )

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
        fontScale: Float = 1f,
        dark: Boolean = false,
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f, fontScale),
    ) {
        BybbTheme(dark = dark) {
            ExerciseCardScreen(
                state = state,
                backTitle = "Упражнения",
                onBack = { fired += "back" },
                onAdd = { fired += "add" },
                onEdit = { fired += "edit" },
                onDone = { fired += "done" },
                today = today,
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

    @Test
    fun bestSetRowShowsTheThreeKinds() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val weight = row.copy(kind = SetKind.WEIGHT_REPS, bestSets = chartSets)
        val weightScene = scene(weight, fired)
        try {
            assertTrue(weightScene.nodes().any { it.text() == "Лучший подход" })
            assertTrue(weightScene.nodes().any { it.text() == "60 кг × 10" })
        } finally {
            weightScene.closeFrames()
        }

        val reps = row.copy(
            kind = SetKind.REPS,
            bestSets = listOf(
                BestSet("w1", LocalDate(2026, 11, 5), SetValues(reps = 10)),
                BestSet("w2", LocalDate(2026, 12, 17), SetValues(reps = 12)),
            ),
        )
        val repsScene = scene(reps, fired)
        try {
            assertTrue(repsScene.nodes().any { it.text() == "12 повторов" })
            assertTrue(
                repsScene.nodes().any {
                    it.description() == "Лучший подход: с 10 повторов (5 ноября) до 12 повторов (17 декабря)"
                },
            )
        } finally {
            repsScene.closeFrames()
        }

        val time = row.copy(
            kind = SetKind.TIME,
            bestSets = listOf(
                BestSet("w1", LocalDate(2026, 11, 5), SetValues(seconds = 60)),
                BestSet("w2", LocalDate(2026, 12, 17), SetValues(seconds = 80)),
            ),
        )
        val timeScene = scene(time, fired)
        try {
            assertTrue(timeScene.nodes().any { it.text() == "1:20" })
            assertTrue(
                timeScene.nodes().any {
                    it.description() == "Лучший подход: с 1:00 (5 ноября) до 1:20 (17 декабря)"
                },
            )
        } finally {
            timeScene.closeFrames()
        }
    }

    @Test
    fun bestSetAndChartSpeakEnglish() = withLocale(Locale.ENGLISH) {
        val fired = mutableListOf<String>()
        val scene = scene(
            row.copy(kind = SetKind.WEIGHT_REPS, bestSets = listOf(best(5, 11, 50_000), best(17, 12, 60_000))),
            fired,
        )
        try {
            assertTrue(scene.nodes().any { it.text() == "Best set" })
            assertTrue(scene.nodes().any { it.text() == "60 kg × 10" })
            assertEquals(
                "Best set: from 50 kg (November 5) to 60 kg (December 17)",
                scene.chartNode("Best set").description(),
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noBestSetsShowsNoBlockAndDistanceHasNone() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val none = scene(row, fired)
        try {
            assertFalse(none.nodes().any { it.text().contains("Лучший подход") })
            assertFalse(none.nodes().any { it.description().contains("Лучший подход") })
        } finally {
            none.closeFrames()
        }

        val distance = scene(row.copy(kind = SetKind.DISTANCE_TIME, bestSets = chartSets), fired)
        try {
            assertFalse(distance.nodes().any { it.text().contains("Лучший подход") })
            assertFalse(distance.nodes().any { it.description().contains("Лучший подход") })
        } finally {
            distance.closeFrames()
        }
    }

    @Test
    fun oneWorkoutShowsOnlyTheRowWithoutTheChart() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val one = scene(row.copy(bestSets = listOf(best(17, 12, 60_000))), fired)
        try {
            assertTrue(one.nodes().any { it.text() == "60 кг × 10" })
            assertFalse(one.nodes().any { it.description().contains("Лучший подход") })
        } finally {
            one.closeFrames()
        }
    }

    @Test
    fun twoWorkoutsShowTheChartWithItsDescription() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val two = scene(
            row.copy(bestSets = listOf(best(5, 11, 50_000), best(17, 12, 60_000))),
            fired,
        )
        try {
            val chart = two.chartNode()
            assertEquals(
                "Лучший подход: с 50 кг (5 ноября) до 60 кг (17 декабря)",
                chart.description(),
            )
            assertTrue(chart.boundsInRoot.width > 0f && chart.boundsInRoot.height > 0f)

            // Clicking the chart is not interactive.
            two.click(chart.center().x, chart.center().y)
        } finally {
            two.closeFrames()
        }
        assertTrue(fired.isEmpty())
    }

    @Test
    fun chartShowsTheLastTwentyWorkouts() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val many = (1..25).map { day ->
            best(day, 11, 10_000 + day * 1_000)
        }
        val scene = scene(row.copy(bestSets = many), fired)
        try {
            assertEquals("35 кг × 10", scene.nodeByText("35 кг × 10").text())
            val chart = scene.chartNode()
            assertEquals(
                "Лучший подход: с 16 кг (6 ноября) до 35 кг (25 ноября)",
                chart.description(),
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun equalValuesGiveALineInTheMiddleAndOnlyTheLastValue() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val equal = scene(
            row.copy(bestSets = listOf(best(5, 11, 50_000), best(17, 12, 50_000))),
            fired,
        )
        try {
            val chart = equal.chartNode()
            assertEquals(
                "Лучший подход: с 50 кг (5 ноября) до 50 кг (17 декабря)",
                chart.description(),
            )
            val rows = equal.primaryRows(chart.boundsInRoot, LightBybbColors.primaryFill.toArgb())
            assertNotNull(rows, "The chart line was not drawn")
            assertTrue(
                rows.last - rows.first <= 16,
                "Equal values must give a horizontal line in the middle, rows $rows",
            )
        } finally {
            equal.closeFrames()
        }

        val rising = scene(
            row.copy(bestSets = listOf(best(5, 11, 50_000), best(17, 12, 60_000))),
            fired,
        )
        try {
            val chart = rising.chartNode()
            val rows = rising.primaryRows(chart.boundsInRoot, LightBybbColors.primaryFill.toArgb())
            assertNotNull(rows, "The chart line was not drawn")
            assertTrue(
                rows.last - rows.first > 40,
                "Different values must rise across the chart, rows $rows",
            )
        } finally {
            rising.closeFrames()
        }
    }

    @Test
    fun chartFitsEveryScreenSizeAndDarkTheme() = withLocale(ru) {
        val fired = mutableListOf<String>()
        for (screen in TestScreen.entries) {
            val scene = scene(
                state = row.copy(bestSets = chartSets),
                fired = fired,
                width = screen.width,
                height = screen.height,
                fontScale = screen.fontScale,
                dark = screen.dark,
            )
            try {
                val nodes = scene.nodes()
                assertTrue(nodes.any { it.text() == "Лучший подход" })
                assertTrue(nodes.any { it.text() == "60 кг × 10" })
                assertTrue(nodes.any { it.description() == "Лучший подход: с 50 кг (5 ноября) до 60 кг (17 декабря)" })
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun nothingIsCutAt320DpAndFontScale2() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(
            state = row.copy(bestSets = chartSets),
            fired = fired,
            width = 320,
            height = 2400,
            fontScale = 2f,
        )
        try {
            val nodes = scene.nodes()
            val heading = scene.nodeByText("Лучший подход")
            val value = scene.nodeByText("60 кг × 10")
            assertTrue(heading.boundsInRoot.left >= 0f && heading.boundsInRoot.right <= 320f)
            assertTrue(value.boundsInRoot.left >= 0f && value.boundsInRoot.right <= 320f)
            val sameRow = value.boundsInRoot.left >= heading.boundsInRoot.right - 0.5f
            val underHeading = value.boundsInRoot.top >= heading.boundsInRoot.bottom - 0.5f
            assertTrue(
                sameRow || underHeading,
                "The value must sit beside or under the heading",
            )
            val chart = scene.chartNode()
            assertTrue(chart.boundsInRoot.left >= 0f && chart.boundsInRoot.right <= 320f)
            assertTrue(chart.boundsInRoot.height > 0f)
            for (text in listOf("50 кг", "60 кг", "5 ноября", "17 декабря")) {
                val node = scene.unmergedNodeByText(text)
                assertTrue(
                    node.boundsInRoot.left >= 0f && node.boundsInRoot.right <= 320f,
                    "Chart text '$text' leaves the screen: ${node.boundsInRoot}",
                )
                assertTrue(
                    node.boundsInRoot.height <= 40f,
                    "Chart text '$text' wraps into a cut line: ${node.boundsInRoot}",
                )
            }
            for (node in nodes) {
                if (node.text().isEmpty()) continue
                assertTrue(
                    node.boundsInRoot.left >= -0.5f && node.boundsInRoot.right <= 320.5f,
                    "Text '${node.text()}' leaves the screen: ${node.boundsInRoot}",
                )
            }
        } finally {
            scene.closeFrames()
        }
    }

    private fun ImageComposeScene.primaryRows(bounds: androidx.compose.ui.geometry.Rect, color: Int): IntRange? {
        val image = frame(FRAME_NANO)
        return Bitmap.makeFromImage(image).use { bitmap ->
            val left = bounds.left.toInt().coerceIn(0, bitmap.width - 1)
            val right = bounds.right.toInt().coerceIn(0, bitmap.width)
            val top = bounds.top.toInt().coerceIn(0, bitmap.height - 1)
            val bottom = bounds.bottom.toInt().coerceIn(0, bitmap.height)
            var first = Int.MAX_VALUE
            var last = -1
            for (y in top until bottom) {
                for (x in left until right) {
                    if (bitmap.getColor(x, y) == color) {
                        if (y < first) first = y
                        if (y > last) last = y
                    }
                }
            }
            if (last < 0) null else first..last
        }
    }

    private fun ImageComposeScene.chartNode(prefix: String = "Лучший подход"): SemanticsNode =
        nodes().single { it.description().startsWith(prefix) }

    private fun SemanticsNode.description(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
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

    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
        return result
    }

    private fun ImageComposeScene.unmergedNodeByText(text: String): SemanticsNode =
        unmergedNodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Unmerged node '$text' was not found")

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
