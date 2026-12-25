package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SummaryScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 26)

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = true,
        sets = sets,
        last = null,
    )

    private fun finished(
        name: String,
        items: List<WorkoutItem>,
        note: String = "",
        minutes: Int = 30,
    ) = FinishedWorkout(
        id = "w1",
        programId = "p1",
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + minutes.minutes,
        offset = UtcOffset(seconds = 10_800),
        note = note,
        items = items,
    )

    @Composable
    private fun Content(
        workout: FinishedWorkout,
        best: Map<String, Int> = emptyMap(),
        language: String = "ru",
        onDone: () -> Unit = {},
        onNote: () -> Unit = {},
    ) {
        val state = summaryState(
            workout = workout,
            best = best,
            library = ExerciseLibrary(),
            language = language,
            today = today,
        )
        SummaryScreen(state = state, onDone = onDone, onNote = onNote)
    }

    private fun sceneOf(
        workout: FinishedWorkout,
        best: Map<String, Int> = emptyMap(),
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f, fontScale),
    ) {
        BybbTheme(dark = false) {
            Content(workout = workout, best = best)
        }
    }

    private fun render(scene: ImageComposeScene, frames: Int = 4) {
        var time = 0L
        repeat(frames) {
            time += 16_000_000L
            scene.frame(time)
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

    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.layout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        val got = config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true
        assertTrue(got && layouts.isNotEmpty(), "Text layout was not available")
        return layouts.first()
    }

    @Test
    fun activitiesOnlyShowActivityCountWithoutWeight() = withLocale(ru) {
        val workout = finished(
            name = "Йога",
            items = listOf(
                item("i-yoga", "yoga", listOf(set("s1", seconds = 1800))),
            ),
            minutes = 30,
        )
        val scene = sceneOf(workout)
        try {
            render(scene)
            val texts = scene.nodes().map { it.text() }
            assertTrue("24 декабря, тренировка завершена" in texts)
            assertTrue("1" in texts)
            assertTrue("занятие" in texts)
            assertTrue("30" in texts)
            assertTrue("минут" in texts)
            assertTrue("30 минут" in texts)
            assertFalse("кг поднято" in texts)
            assertFalse("подход" in texts)
            assertFalse("Новые рекорды" in texts)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpOnlyShowsZeroSetsAndWarmUpResult() = withLocale(ru) {
        val workout = finished(
            name = "Ноги",
            items = listOf(
                item(
                    "i-row",
                    "row",
                    listOf(set("s1", weightGrams = 40_000, reps = 10, warmUp = true)),
                ),
            ),
            minutes = 10,
        )
        val scene = sceneOf(workout, best = mapOf("row" to 60_000))
        try {
            render(scene)
            val texts = scene.nodes().map { it.text() }
            assertTrue("0" in texts)
            assertTrue("подходов" in texts)
            assertFalse("кг поднято" in texts)
            assertTrue("Тяга штанги в наклоне" in texts)
            assertTrue("Разминка" in texts)
            assertFalse("Новые рекорды" in texts)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noWeightsOmitsKilograms() = withLocale(ru) {
        val workout = finished(
            name = "Турник",
            items = listOf(
                item("i-pullup", "pullup", listOf(set("s1", reps = 12))),
                item("i-plank", "plank", listOf(set("s2", seconds = 80))),
            ),
            minutes = 15,
        )
        val scene = sceneOf(workout)
        try {
            render(scene)
            val texts = scene.nodes().map { it.text() }
            assertTrue("2" in texts)
            assertTrue("подхода" in texts)
            assertFalse("кг поднято" in texts)
            assertTrue("Подтягивания" in texts)
            assertTrue("12 повторов" in texts)
            assertTrue("Планка" in texts)
            assertTrue("1:20" in texts)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun recordsCardPrintsValuesInExerciseOrder() = withLocale(ru) {
        val workout = finished(
            name = "Спина",
            items = listOf(
                item("i-row", "row", listOf(set("s1", weightGrams = 62_500, reps = 5))),
                item("i-pullup", "pullup", listOf(set("s2", reps = 12))),
                item("i-plank", "plank", listOf(set("s3", seconds = 80))),
            ),
        )
        val best = mapOf("row" to 60_000, "pullup" to 10, "plank" to 75)
        val scene = sceneOf(workout, best = best)
        try {
            render(scene)
            val texts = scene.nodes().map { it.text() }
            val header = texts.indexOf("Новые рекорды")
            val rowRecord = texts.indexOf("Тяга штанги в наклоне: 62,5\u00A0кг, было 60")
            val pullupRecord = texts.indexOf("Подтягивания: 12, было 10")
            val plankRecord = texts.indexOf("Планка: 1:20, было 1:15")
            assertTrue(header >= 0, "Records card is missing: $texts")
            assertTrue(rowRecord > header, "Row record is missing: $texts")
            assertTrue(pullupRecord > rowRecord, "Pull-up record is missing: $texts")
            assertTrue(plankRecord > pullupRecord, "Plank record is missing: $texts")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun equalOrMissingBestShowsNoRecords() = withLocale(ru) {
        val workout = finished(
            name = "Спина",
            items = listOf(
                item("i-row", "row", listOf(set("s1", weightGrams = 60_000, reps = 8))),
            ),
        )
        val scene = sceneOf(workout, best = mapOf("row" to 60_000))
        try {
            render(scene)
            assertFalse(scene.nodes().any { it.text() == "Новые рекорды" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun longNameAndMillionKilogramsFitAvailableWidth() = withLocale(ru) {
        val longName = "Очень длинная программа со спиной, ногами и прессом на целую неделю"
        val workout = finished(
            name = longName,
            items = listOf(
                item(
                    "i-row",
                    "row",
                    listOf(
                        set("s1", weightGrams = 1_000_000, reps = 1000),
                        set("s2", weightGrams = 1_000_000, reps = 234),
                        set("s3", weightGrams = 567, reps = 1000),
                    ),
                ),
            ),
            minutes = 90,
        )
        for ((width, height, fontScale) in listOf(Triple(320, 640, 1f), Triple(390, 844, 1.5f))) {
            val scene = sceneOf(workout, width = width, height = height, fontScale = fontScale)
            try {
                render(scene)
                val number = scene.nodes().first { it.text() == "1\u00A0234\u00A0567" }
                assertTrue(number.boundsInRoot.width > 0f, "The kg number is invisible")
                val numberLayout = number.layout()
                assertEquals(1, numberLayout.lineCount)
                assertFalse(
                    numberLayout.isLineEllipsized(0),
                    "The kg number is cut at ${width}x$height/$fontScale",
                )
                assertTrue(
                    numberLayout.size.width <= width,
                    "The kg number is wider than the window: ${numberLayout.size}",
                )
                assertTrue(
                    numberLayout.layoutInput.style.fontSize.value < 40f,
                    "The kg number did not shrink: ${numberLayout.layoutInput.style.fontSize}",
                )
                val title = scene.nodes().first { it.text() == longName }
                assertTrue(title.boundsInRoot.left >= 0f)
                assertTrue(title.boundsInRoot.right <= width.toFloat())
                assertTrue(
                    title.layout().lineCount <= 3,
                    "The title takes more than three lines: ${title.layout().lineCount}",
                )
                val labels = listOf("подхода", "кг поднято", "минут").map { label ->
                    scene.nodes().first { it.text() == label }
                }
                val labelTop = labels.first().boundsInRoot.top
                labels.drop(1).forEach { label ->
                    assertEquals(
                        labelTop,
                        label.boundsInRoot.top,
                        0.5f,
                        "The number labels are not on one line",
                    )
                }
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun landscapeSharesEdgesAndHeaderScrollsWithContent() = withLocale(ru) {
        val items = (0 until 8).map { index ->
            item(
                "i-$index",
                "row",
                listOf(set("s$index", weightGrams = 60_000, reps = 8)),
            )
        }
        val workout = finished(
            name = "Спина",
            items = items,
            note = "Первая строка\nВторая строка",
        )
        val scene = sceneOf(workout, width = 844, height = 390, fontScale = 1f)
        try {
            render(scene)
            val date = scene.nodes().first { it.text() == "24 декабря, тренировка завершена" }
            val rowName = scene.nodes().first { it.text() == "Тяга штанги в наклоне" }
            assertEquals(date.boundsInRoot.left, rowName.boundsInRoot.left, 0.5f)

            val done = scene.nodes().first { it.text() == "Готово" }
            val doneTop = done.boundsInRoot.top
            val headerTop = date.boundsInRoot.top
            val rowTop = rowName.boundsInRoot.top

            repeat(2) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(422f, 150f),
                    scrollDelta = Offset(0f, 10f),
                )
                render(scene, 2)
            }

            val rowAfter = scene.nodes().first { it.text() == "Тяга штанги в наклоне" }
            assertTrue(
                rowAfter.boundsInRoot.top < rowTop - 0.5f,
                "The content did not scroll: ${rowAfter.boundsInRoot.top} vs $rowTop",
            )
            val dateAfter = scene.nodes().first { it.text() == "24 декабря, тренировка завершена" }
            assertTrue(
                dateAfter.boundsInRoot.height == 0f ||
                    dateAfter.boundsInRoot.top < headerTop - 0.5f,
                "The header did not scroll with the content",
            )
            val doneAfter = scene.nodes().first { it.text() == "Готово" }
            assertEquals(doneTop, doneAfter.boundsInRoot.top, 0.5f)
            assertTrue(doneAfter.boundsInRoot.height > 0f)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noteShowsUpToSixLines() = withLocale(ru) {
        val note = (1..10).joinToString("\n") { "Строка $it" }
        val workout = finished(
            name = "Спина",
            items = listOf(
                item("i-row", "row", listOf(set("s1", weightGrams = 60_000, reps = 8))),
            ),
            note = note,
        )
        val scene = sceneOf(workout, width = 320, height = 640, fontScale = 1f)
        try {
            render(scene)
            val node = scene.unmergedNodes().first { it.text().startsWith("Строка 1") }
            assertTrue(node.text().contains("Строка 10"))
            assertTrue(node.boundsInRoot.height > 0f)
            val layout = node.layout()
            assertTrue(
                layout.lineCount <= 6,
                "The note takes more than six lines: ${layout.lineCount}",
            )
            assertTrue(
                layout.isLineEllipsized(layout.lineCount - 1),
                "The note is not ellipsized at the sixth line",
            )
        } finally {
            scene.closeFrames()
        }
    }
}
