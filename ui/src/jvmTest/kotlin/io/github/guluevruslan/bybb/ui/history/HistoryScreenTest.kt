package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import org.jetbrains.skia.Bitmap
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HistoryScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

    private fun workout(
        id: String,
        name: String = "Спина",
        color: ProgramColor = ProgramColor.MAIN.first(),
        date: LocalDate = LocalDate(2026, 12, 24),
        minutes: Int = 58,
    ): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T12:00:00Z")
        return HistoryWorkout(
            id = id,
            name = name,
            color = color,
            startedAt = startedAt,
            finishedAt = startedAt + minutes.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    @Composable
    private fun Content(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        onBack: () -> Unit = {},
        onExport: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {},
        onWorkout: (String) -> Unit = {},
        onHome: () -> Unit = {},
    ) {
        HistoryScreen(
            state = historyState(history = history, month = month, today = today),
            onBack = onBack,
            onExport = onExport,
            onPrevious = onPrevious,
            onNext = onNext,
            onWorkout = onWorkout,
            onHome = onHome,
        )
    }

    private fun sceneOf(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        onWorkout: (String) -> Unit = {},
        onExport: () -> Unit = {},
    ): ImageComposeScene = testScene(width = width, height = height, density = Density(1f, fontScale)) {
        BybbTheme(dark = false) {
            Content(history = history, month = month, onWorkout = onWorkout, onExport = onExport)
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

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.description(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
        }

    @Test
    fun monthTitlePluralsInRussian() = withLocale(ru) {
        val expected = listOf(
            1 to "Декабрь, 1 тренировка",
            2 to "Декабрь, 2 тренировки",
            5 to "Декабрь, 5 тренировок",
            21 to "Декабрь, 21 тренировка",
        )
        for ((count, title) in expected) {
            val history = List(count) { index -> workout("w$index", name = "Тренировка $index") }
            val scene = sceneOf(history)
            try {
                render(scene)
                assertTrue(
                    scene.nodes().any { it.text() == title },
                    "Missing title '$title': ${scene.nodes().map { it.text() }}",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun monthTitlePluralsInEnglish() = withLocale(Locale.ENGLISH) {
        val expected = listOf(
            1 to "December, 1 workout",
            2 to "December, 2 workouts",
            5 to "December, 5 workouts",
            21 to "December, 21 workouts",
        )
        for ((count, title) in expected) {
            val history = List(count) { index -> workout("w$index", name = "Workout $index") }
            val scene = sceneOf(history)
            try {
                render(scene)
                assertTrue(
                    scene.nodes().any { it.text() == title },
                    "Missing title '$title': ${scene.nodes().map { it.text() }}",
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun yearIsAddedWhenNotCurrentAndOnlyNameWithoutWorkouts() = withLocale(ru) {
        val november = YearMonth(2025, 11)
        val withWorkouts = List(7) { index ->
            workout("w$index", name = "Спина", date = LocalDate(2025, 11, 20))
        }
        val scene = sceneOf(withWorkouts, month = november)
        try {
            render(scene)
            val texts = scene.nodes().map { it.text() }
            assertTrue("Ноябрь 2025, 7 тренировок" in texts, "Titles: $texts")
            assertTrue(
                scene.nodes().any { it.text().contains("20 ноября 2025, 58 минут") },
                "The row date must include the year: ${scene.nodes().map { it.text() }}",
            )
        } finally {
            scene.closeFrames()
        }

        val emptyScene = sceneOf(emptyList(), month = november)
        try {
            render(emptyScene)
            assertTrue(
                emptyScene.nodes().any { it.text() == "Ноябрь 2025" },
                "Empty month title must have only the name and year: ${emptyScene.nodes().map { it.text() }}",
            )
        } finally {
            emptyScene.closeFrames()
        }
    }

    @Test
    fun emptyStatesAndLoading() = withLocale(ru) {
        val allText = "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы."
        val monthText = "В этом месяце тренировок не было."

        // Before the first value of the flow neither text is shown.
        val loadingScene = sceneOf(null)
        try {
            render(loadingScene)
            val texts = loadingScene.nodes().map { it.text() }
            assertFalse(allText in texts, "The empty history text is shown before loading")
            assertFalse(monthText in texts, "The empty month text is shown before loading")
            assertTrue("Декабрь" in texts, "The month title is missing before loading: $texts")
            assertFalse(loadingScene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            loadingScene.closeFrames()
        }

        // No workouts at all.
        val emptyScene = sceneOf(emptyList())
        try {
            render(emptyScene)
            val texts = emptyScene.nodes().map { it.text() }
            assertTrue(allText in texts, "The empty history text is missing: $texts")
            assertFalse(monthText in texts)
            assertFalse(emptyScene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            emptyScene.closeFrames()
        }

        // Workouts exist, but not in the shown month.
        val otherMonth = listOf(workout("w1", name = "Спина", date = LocalDate(2026, 11, 24)))
        val gapScene = sceneOf(otherMonth, month = YearMonth(2026, 12))
        try {
            render(gapScene)
            val texts = gapScene.nodes().map { it.text() }
            assertTrue(monthText in texts, "The empty month text is missing: $texts")
            assertFalse(allText in texts)
            assertTrue(gapScene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            gapScene.closeFrames()
        }
    }

    @Test
    fun twoWorkoutsOnOneDayUseTheLatestForTheCircleAndTap() = withLocale(ru) {
        val latestId = "w-latest"
        val olderId = "w-older"
        val history = listOf(
            workout(latestId, name = "Ноги", color = ProgramColor(0xC4232A)),
            workout(olderId, name = "Спина", color = ProgramColor(0x1F3FD6)),
            workout("w-other", name = "Руки", date = LocalDate(2026, 12, 25)),
        )
        val opened = mutableListOf<String>()
        val scene = sceneOf(history, onWorkout = { opened += it })
        try {
            render(scene)
            val day = scene.nodes().first { it.description() == "24 декабря, Ноги" }
            scene.click(day.boundsInRoot.center.x, day.boundsInRoot.center.y)
            render(scene, 2)
            assertEquals(listOf(latestId), opened)

            // Every workout is also in the list, newest first.
            val rows = scene.nodes().filter { node ->
                node.text().contains("24 декабря, 58 минут")
            }
            assertEquals(2, rows.size, "Expected two rows: ${rows.map { it.text() }}")
            assertTrue(rows[0].text().startsWith("Ноги"), "Newest row must be first: ${rows.map { it.text() }}")
            assertTrue(rows[1].text().startsWith("Спина"))
            assertTrue(rows.all { it.boundsInRoot.height >= 60f }, "A row is lower than 60 dp")
            scene.click(rows[1].boundsInRoot.center.x, rows[1].boundsInRoot.center.y)
            render(scene, 2)
            assertEquals(listOf(latestId, olderId), opened)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun dayNumberUsesTheTextColorOfTheProgram() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val scene = sceneOf(listOf(workout("w1", name = "Спина", color = blue)))
        try {
            render(scene)
            val day = scene.nodes().first { it.description() == "24 декабря, Спина" }
            val center = day.boundsInRoot.center
            val image = scene.frame(16_000_000L * 5)
            val lightPixels = Bitmap.makeFromImage(image).use { bitmap ->
                var count = 0
                for (dy in -16..16) {
                    for (dx in -16..16) {
                        if (dx * dx + dy * dy > 16 * 16) continue
                        val color = bitmap.getColor((center.x + dx).toInt(), (center.y + dy).toInt())
                        val r = (color shr 16) and 0xFF
                        val g = (color shr 8) and 0xFF
                        val b = color and 0xFF
                        if (r >= 240 && g >= 240 && b >= 240) count += 1
                    }
                }
                count
            }
            assertTrue(
                lightPixels >= 3,
                "The number in a blue day must use the white text color, found $lightPixels light pixels",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun daysWithoutWorkoutsAreNotClickable() = withLocale(ru) {
        val scene = sceneOf(listOf(workout("w1", name = "Спина")))
        try {
            render(scene)
            val day = scene.nodes().first { it.text() == "1" }
            assertFalse(
                SemanticsActions.OnClick in day.config,
                "A day without a workout must not be clickable",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun arrowsAreDisabledAtBothLimits() = withLocale(ru) {
        val history = listOf(
            workout("dec", name = "Спина", date = LocalDate(2026, 12, 24)),
            workout("nov", name = "Ноги", date = LocalDate(2026, 11, 24)),
        )
        val december = sceneOf(history, month = YearMonth(2026, 12))
        try {
            render(december)
            val previous = december.nodes().first { it.description() == "Предыдущий месяц" }
            val next = december.nodes().first { it.description() == "Следующий месяц" }
            assertFalse(SemanticsProperties.Disabled in previous.config)
            assertTrue(SemanticsProperties.Disabled in next.config)
        } finally {
            december.closeFrames()
        }

        val november = sceneOf(history, month = YearMonth(2026, 11))
        try {
            render(november)
            val previous = november.nodes().first { it.description() == "Предыдущий месяц" }
            assertTrue(SemanticsProperties.Disabled in previous.config)
            val next = november.nodes().first { it.description() == "Следующий месяц" }
            assertFalse(SemanticsProperties.Disabled in next.config)
        } finally {
            november.closeFrames()
        }

        // A future workout allows going forward past the current month, but not before it.
        val future = listOf(workout("jan", name = "Спина", date = LocalDate(2027, 1, 10)))
        val current = sceneOf(future, month = YearMonth(2026, 12))
        try {
            render(current)
            val previous = current.nodes().first { it.description() == "Предыдущий месяц" }
            assertTrue(SemanticsProperties.Disabled in previous.config)
            val next = current.nodes().first { it.description() == "Следующий месяц" }
            assertFalse(SemanticsProperties.Disabled in next.config)
        } finally {
            current.closeFrames()
        }
        val january = sceneOf(future, month = YearMonth(2027, 1))
        try {
            render(january)
            val next = january.nodes().first { it.description() == "Следующий месяц" }
            assertTrue(SemanticsProperties.Disabled in next.config)
            val previous = january.nodes().first { it.description() == "Предыдущий месяц" }
            assertFalse(SemanticsProperties.Disabled in previous.config)
        } finally {
            january.closeFrames()
        }
    }

    @Test
    fun exportIsShownAndOpensOnlyWhenThereAreWorkouts() = withLocale(ru) {
        var exports = 0
        val scene = sceneOf(listOf(workout("w1")), onExport = { exports += 1 })
        try {
            render(scene)
            val export = scene.nodes().first { it.text() == "Выгрузить" }
            scene.click(export.boundsInRoot.center.x, export.boundsInRoot.center.y)
            render(scene, 2)
            assertEquals(1, exports)
        } finally {
            scene.closeFrames()
        }
    }
}
