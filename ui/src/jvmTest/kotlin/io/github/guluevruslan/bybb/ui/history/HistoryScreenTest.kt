package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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
        hour: Int = 12,
        minute: Int = 0,
    ): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val hourText = hour.toString().padStart(2, '0')
        val minuteText = minute.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T$hourText:$minuteText:00Z")
        return HistoryWorkout(
            id = id,
            name = name,
            color = color,
            startedAt = startedAt,
            finishedAt = startedAt + minutes.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    private fun mappedState(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        programs: List<Program> = emptyList(),
        today: LocalDate = this.today,
    ): HistoryState {
        var result: HistoryState? = null
        val scene = testScene(width = 390, height = 844) {
            BybbTheme(dark = false) {
                result = historyState(
                    history = history,
                    month = month,
                    today = today,
                    programs = programs,
                )
            }
        }
        try {
            render(scene, 4)
            return requireNotNull(result)
        } finally {
            scene.closeFrames()
        }
    }

    private fun program(
        id: String,
        name: String,
        color: ProgramColor,
        schedule: Schedule?,
        lastWorkout: LocalDate? = null,
    ): Program = Program(
        id = id,
        name = name,
        color = color,
        schedule = schedule,
        items = emptyList(),
        lastWorkout = lastWorkout,
    )

    @Composable
    private fun Content(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        programs: List<Program> = emptyList(),
        onBack: () -> Unit = {},
        onExport: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {},
        onWorkout: (String) -> Unit = {},
        onHome: () -> Unit = {},
    ) {
        HistoryScreen(
            state = historyState(history = history, month = month, today = today, programs = programs),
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
        programs: List<Program> = emptyList(),
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        onWorkout: (String) -> Unit = {},
        onExport: () -> Unit = {},
    ): ImageComposeScene = testScene(width = width, height = height, density = Density(1f, fontScale)) {
        BybbTheme(dark = false) {
            Content(
                history = history,
                month = month,
                programs = programs,
                onWorkout = onWorkout,
                onExport = onExport,
            )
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
    fun twoWorkoutsOnOneDayOpenTheSheetAndRowsStillOpenWorkouts() = withLocale(ru) {
        val latestId = "w-late"
        val olderId = "w-early"
        val history = listOf(
            workout(latestId, name = "Ноги", color = ProgramColor(0xC4232A), hour = 18),
            workout(olderId, name = "Спина", color = ProgramColor(0x1F3FD6), hour = 8),
            workout("w-other", name = "Руки", date = LocalDate(2026, 12, 25)),
        )
        val opened = mutableListOf<String>()
        val openedDays = mutableListOf<LocalDate>()
        val scene = testScene(width = 390, height = 844) {
            var sheetDay by remember { mutableStateOf<LocalDate?>(null) }
            BybbTheme(dark = false) {
                HistoryScreen(
                    state = historyState(
                        history = history,
                        month = YearMonth(2026, 12),
                        today = today,
                    ),
                    onBack = {},
                    onExport = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = { opened += it },
                    onHome = {},
                    sheetDay = sheetDay,
                    onDay = { date ->
                        openedDays += date
                        sheetDay = date
                    },
                    onCloseDay = { sheetDay = null },
                )
            }
        }
        try {
            render(scene)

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
            assertEquals(listOf(olderId), opened)

            // The day with two finished workouts opens the day sheet.
            val day = scene.nodes().first { it.description() == "24 декабря: Спина, Ноги" }
            assertTrue(SemanticsActions.OnClick in day.config)
            scene.click(day.boundsInRoot.center.x, day.boundsInRoot.center.y)
            render(scene, 20)
            assertEquals(listOf(LocalDate(2026, 12, 24)), openedDays)
            assertEquals(listOf(olderId), opened, "A day with two finished workouts must not open one")
            val sheetNodes = scene.nodes()
            assertTrue(sheetNodes.any { it.text() == "24 декабря" }, "Missing sheet title")
            val earlyRow = sheetNodes.first { it.text() == "Спина 58 минут" }
            val lateRow = sheetNodes.first { it.text() == "Ноги 58 минут" }
            assertTrue(earlyRow.boundsInRoot.top < lateRow.boundsInRoot.top, "Earliest row must be first")
            assertTrue(SemanticsActions.OnClick in earlyRow.config)
            scene.click(lateRow.boundsInRoot.center.x, lateRow.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf(olderId, latestId), opened)

            // Closing the sheet returns to the calendar.
            val close = scene.nodes().first { it.description() == "Закрыть" }
            scene.click(close.boundsInRoot.center.x, close.boundsInRoot.center.y)
            render(scene, 20)
            assertTrue(scene.nodes().none { it.text() == "Ноги 58 минут" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ringNumberUsesTheTextColorInsideTheHole() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val scene = sceneOf(listOf(workout("w1", name = "Спина", color = blue)))
        try {
            render(scene)
            val day = scene.nodes().first { it.description() == "24 декабря, Спина" }
            val center = day.boundsInRoot.center
            val image = scene.frame(16_000_000L * 5)
            val textPixels = Bitmap.makeFromImage(image).use { bitmap ->
                var count = 0
                for (dy in -12..12) {
                    for (dx in -12..12) {
                        if (dx * dx + dy * dy > 12 * 12) continue
                        val color = bitmap.getColor((center.x + dx).toInt(), (center.y + dy).toInt())
                        val r = (color shr 16) and 0xFF
                        val g = (color shr 8) and 0xFF
                        val b = color and 0xFF
                        if (r < 80 && g < 80 && b < 80) count += 1
                    }
                }
                count
            }
            assertTrue(
                textPixels >= 3,
                "The number in the hole must use the dark text color, found $textPixels dark pixels",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ringOfTwoColorsShowsBothColors() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val history = listOf(
            workout("late", name = "Ноги", color = red, hour = 18),
            workout("early", name = "Спина", color = blue, hour = 8),
        )
        val scene = sceneOf(history)
        try {
            render(scene)
            val day = scene.nodes().first { it.description() == "24 декабря: Спина, Ноги" }
            val center = day.boundsInRoot.center
            val image = scene.frame(16_000_000L * 5)
            var bluePixels = 0
            var redPixels = 0
            Bitmap.makeFromImage(image).use { bitmap ->
                for (dy in -20..20) {
                    for (dx in -20..20) {
                        if (dx * dx + dy * dy > 20 * 20) continue
                        val color = bitmap.getColor((center.x + dx).toInt(), (center.y + dy).toInt())
                        val r = (color shr 16) and 0xFF
                        val g = (color shr 8) and 0xFF
                        val b = color and 0xFF
                        if (b >= 180 && r <= 70 && g <= 100) bluePixels += 1
                        if (r >= 160 && g <= 70 && b <= 80) redPixels += 1
                    }
                }
            }
            assertTrue(bluePixels >= 10, "The blue arc is missing: $bluePixels pixels")
            assertTrue(redPixels >= 10, "The red arc is missing: $redPixels pixels")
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

    private fun weekly(vararg days: DayOfWeek, time: LocalTime? = null): Schedule =
        Schedule(Repeat.Weekly(days.associateWith { time }))

    @Test
    fun plannedFinishedAndMissedDays() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val programs = listOf(
            program("p1", "Спина", blue, weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
        )
        // 24 December 2026 is Thursday; 22 December is Tuesday, 21 December is Monday.
        val history = listOf(workout("w1", name = "Ноги", color = red, date = LocalDate(2026, 12, 22)))
        val scene = sceneOf(history, programs = programs)
        try {
            render(scene)
            val nodes = scene.nodes()

            val planned = nodes.first { it.description() == "24 декабря, по расписанию: Спина" }
            assertFalse(
                SemanticsActions.OnClick in planned.config,
                "A planned day must not be clickable",
            )
            assertTrue(nodes.any { it.description() == "28 декабря, по расписанию: Спина" })
            assertTrue(nodes.any { it.description() == "31 декабря, по расписанию: Спина" })

            val finished = nodes.first { it.description() == "22 декабря, Ноги" }
            assertTrue(SemanticsActions.OnClick in finished.config)

            // A missed Monday stays an empty day without a description.
            assertTrue(nodes.none { it.description() == "21 декабря, по расписанию: Спина" })
            val missed = nodes.first { it.text() == "21" }
            assertFalse(SemanticsActions.OnClick in missed.config)

            // Only finished workouts count in the title.
            assertTrue(nodes.any { it.text() == "Декабрь, 1 тренировка" })
            assertTrue(nodes.any { it.text() == "Бледным отмечены дни по расписанию." })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun twoProgramsOnOneDayPutEarlierTimeFirstAndNameAll() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val yellow = ProgramColor(0xFFC61A)
        val programs = listOf(
            program("p1", "Спина", blue, weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 0))),
            program("p2", "Ноги", red, weekly(DayOfWeek.THURSDAY, time = LocalTime(10, 0))),
            program("p3", "Руки", yellow, weekly(DayOfWeek.THURSDAY)),
        )
        val scene = sceneOf(emptyList(), programs = programs)
        try {
            render(scene)
            val day = scene.nodes().first {
                it.description() == "24 декабря, по расписанию: Ноги, Спина, Руки"
            }
            assertFalse(SemanticsActions.OnClick in day.config)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun todayPlannedBecomesFinishedAfterWorkout() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program("p1", "Спина", blue, weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
        )
        val plannedScene = sceneOf(emptyList(), programs = programs)
        try {
            render(plannedScene)
            val planned = plannedScene.nodes().first {
                it.description() == "24 декабря, по расписанию: Спина"
            }
            assertFalse(SemanticsActions.OnClick in planned.config)
        } finally {
            plannedScene.closeFrames()
        }

        val opened = mutableListOf<String>()
        val finishedScene = sceneOf(
            listOf(workout("w1", name = "Спина", color = blue)),
            programs = listOf(
                program(
                    "p1",
                    "Спина",
                    blue,
                    weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                    lastWorkout = today,
                ),
            ),
            onWorkout = { opened += it },
        )
        try {
            render(finishedScene)
            val nodes = finishedScene.nodes()
            assertTrue(nodes.none { it.description() == "24 декабря, по расписанию: Спина" })
            val finished = nodes.first { it.description() == "24 декабря, Спина" }
            assertTrue(SemanticsActions.OnClick in finished.config)
            finishedScene.click(finished.boundsInRoot.center.x, finished.boundsInRoot.center.y)
            render(finishedScene, 2)
            assertEquals(listOf("w1"), opened)
        } finally {
            finishedScene.closeFrames()
        }
    }

    @Test
    fun scheduleAllowsTwelveMonthsAheadAndHidesFutureEmptyTexts() = withLocale(ru) {
        val programs = listOf(
            program(
                "p1",
                "Спина",
                ProgramColor(0x1F3FD6),
                weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            ),
        )
        val history = listOf(workout("w1", name = "Спина", date = LocalDate(2026, 12, 24)))

        val december = sceneOf(history, month = YearMonth(2026, 12), programs = programs)
        try {
            render(december)
            val next = december.nodes().first { it.description() == "Следующий месяц" }
            assertFalse(SemanticsProperties.Disabled in next.config)
        } finally {
            december.closeFrames()
        }

        val lastAllowed = sceneOf(history, month = YearMonth(2027, 12), programs = programs)
        try {
            render(lastAllowed)
            val next = lastAllowed.nodes().first { it.description() == "Следующий месяц" }
            assertTrue(SemanticsProperties.Disabled in next.config)
        } finally {
            lastAllowed.closeFrames()
        }

        val beforeLast = sceneOf(history, month = YearMonth(2027, 11), programs = programs)
        try {
            render(beforeLast)
            val next = beforeLast.nodes().first { it.description() == "Следующий месяц" }
            assertFalse(SemanticsProperties.Disabled in next.config)
        } finally {
            beforeLast.closeFrames()
        }

        // Without a schedule the next arrow is disabled in the current month.
        val noSchedule = sceneOf(
            history,
            month = YearMonth(2026, 12),
            programs = listOf(program("p1", "Спина", ProgramColor(0x1F3FD6), schedule = null)),
        )
        try {
            render(noSchedule)
            val next = noSchedule.nodes().first { it.description() == "Следующий месяц" }
            assertTrue(SemanticsProperties.Disabled in next.config)
        } finally {
            noSchedule.closeFrames()
        }

        // A future month hides both empty texts.
        val emptyFuture = sceneOf(emptyList(), month = YearMonth(2027, 1), programs = programs)
        try {
            render(emptyFuture)
            val texts = emptyFuture.nodes().map { it.text() }
            assertFalse(
                "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы." in texts,
            )
            assertFalse("В этом месяце тренировок не было." in texts)
            assertTrue("Бледным отмечены дни по расписанию." in texts)
        } finally {
            emptyFuture.closeFrames()
        }

        val nonEmptyFuture = sceneOf(history, month = YearMonth(2027, 1), programs = programs)
        try {
            render(nonEmptyFuture)
            val texts = nonEmptyFuture.nodes().map { it.text() }
            assertFalse("В этом месяце тренировок не было." in texts)
            assertTrue(texts.any { it.startsWith("Январь 2027") })
        } finally {
            nonEmptyFuture.closeFrames()
        }

        // A past month without a planned day shows no pale-days note.
        val november = sceneOf(history, month = YearMonth(2026, 11), programs = programs)
        try {
            render(november)
            val texts = november.nodes().map { it.text() }
            assertFalse("Бледным отмечены дни по расписанию." in texts)
        } finally {
            november.closeFrames()
        }
    }

    @Test
    fun plannedTextsAndDescriptionInEnglish() = withLocale(Locale.ENGLISH) {
        val programs = listOf(
            program(
                "p1",
                "Back",
                ProgramColor(0x1F3FD6),
                weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            ),
        )
        val scene = sceneOf(emptyList(), programs = programs)
        try {
            render(scene)
            val nodes = scene.nodes()
            val day = nodes.first { it.description() == "December 24, planned: Back" }
            assertFalse(SemanticsActions.OnClick in day.config)
            assertTrue(nodes.any { it.text() == "Pale days are planned by the schedule." })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishedSegmentsKeepEarliestOrderAndLatestFive() = withLocale(ru) {
        val colors = ProgramColor.MAIN
        val history = mutableListOf<HistoryWorkout>()
        history += workout("d1", name = "Один", color = colors[0], date = LocalDate(2026, 12, 1), hour = 10)
        history += workout("d2-late", name = "Позже", color = colors[1], date = LocalDate(2026, 12, 2), hour = 18)
        history += workout("d2-early", name = "Раньше", color = colors[2], date = LocalDate(2026, 12, 2), hour = 8)
        for (i in 0 until 5) {
            history += workout(
                "d5-$i",
                name = "Пять $i",
                color = colors[i],
                date = LocalDate(2026, 12, 5),
                hour = 7 + i * 2,
            )
        }
        for (i in 5 downTo 0) {
            history += workout(
                "d6-$i",
                name = "Шесть $i",
                color = colors[i],
                date = LocalDate(2026, 12, 6),
                hour = 7 + i * 2,
            )
        }
        val state = mappedState(history)

        val day1 = state.days.first { it.day == 1 }
        assertEquals(listOf("d1"), day1.segments.map { it.workoutId })
        assertTrue(day1.segments.none { it.planned })
        assertEquals("1 декабря, Один", day1.description)

        val day2 = state.days.first { it.day == 2 }
        assertEquals(listOf("d2-early", "d2-late"), day2.segments.map { it.workoutId })
        assertEquals(listOf(colors[2], colors[1]), day2.segments.map { it.color })
        assertEquals("2 декабря: Раньше, Позже", day2.description)

        val day5 = state.days.first { it.day == 5 }
        assertEquals((0 until 5).map { "d5-$it" }, day5.segments.map { it.workoutId })
        assertEquals(5, day5.segments.size)

        val day6 = state.days.first { it.day == 6 }
        assertEquals(
            listOf("d6-1", "d6-2", "d6-3", "d6-4", "d6-5"),
            day6.segments.map { it.workoutId },
            "Of more than five finished workouts the latest five stay, earliest first",
        )
        assertEquals(5, day6.segments.size)
        assertEquals(
            (0 until 6).map { "d6-$it" },
            state.dayWorkouts.getValue(6).map { it.id },
            "The sheet keeps every finished workout of the day, earliest first",
        )
    }

    @Test
    fun mixedDayPutsFinishedFirstThenPlannedAndSkipsDoneProgram() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val programs = listOf(
            program("p-done", "Спина", blue, weekly(DayOfWeek.THURSDAY), lastWorkout = today),
            program("p-planned", "Ноги", red, weekly(DayOfWeek.THURSDAY)),
        )
        val history = listOf(workout("w1", name = "Спина", color = blue))
        val state = mappedState(history, programs = programs)
        val day = state.days.first { it.day == 24 }
        assertEquals(
            listOf(
                HistorySegment(blue, planned = false, workoutId = "w1"),
                HistorySegment(red, planned = true, workoutId = null),
            ),
            day.segments,
        )
        assertEquals("24 декабря: Спина, по расписанию: Ноги", day.description)
        assertTrue(day.segments.any { it.planned })
        assertTrue(state.showPlannedHint)
    }

    @Test
    fun plannedProgramDoneTodayLeavesNoPlannedSegment() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program("p1", "Спина", blue, weekly(DayOfWeek.THURSDAY), lastWorkout = today),
        )
        val state = mappedState(emptyList(), programs = programs)
        val day = state.days.first { it.day == 24 }
        assertTrue(day.segments.isEmpty(), "A program finished today has no planned segment: ${day.segments}")
        assertEquals("24", day.description)
        assertTrue(state.dayWorkouts[24].isNullOrEmpty())
        // The same program is planned on the next scheduled day.
        assertTrue(state.days.first { it.day == 31 }.segments.isNotEmpty())
    }

    @Test
    fun deletedWorkoutLeavesOnlyTheRemainingSegments() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val full = listOf(
            workout("late", name = "Ноги", color = red, hour = 18),
            workout("early", name = "Спина", color = blue, hour = 8),
        )
        val before = mappedState(full)
        val beforeDay = before.days.first { it.day == 24 }
        assertEquals(listOf("early", "late"), beforeDay.segments.map { it.workoutId })
        assertEquals("24 декабря: Спина, Ноги", beforeDay.description)
        assertEquals(2, before.dayWorkouts.getValue(24).size)

        val remaining = full.filterNot { it.id == "late" }
        val after = mappedState(remaining)
        val afterDay = after.days.first { it.day == 24 }
        assertEquals(listOf("early"), afterDay.segments.map { it.workoutId })
        assertEquals("24 декабря, Спина", afterDay.description)
        assertEquals(listOf("early"), after.dayWorkouts.getValue(24).map { it.id })
    }

    @Test
    fun mixedDescriptionInRussian() = withLocale(ru) {
        val state = mappedState(
            history = listOf(
                workout(
                    "w1",
                    name = "Грудь и бицепс",
                    color = ProgramColor(0x1F3FD6),
                    date = LocalDate(2026, 12, 25),
                    hour = 8,
                ),
                workout(
                    "w2",
                    name = "Спина",
                    color = ProgramColor(0xC4232A),
                    date = LocalDate(2026, 12, 25),
                    hour = 18,
                ),
            ),
            programs = listOf(
                program("p1", "Ноги", ProgramColor(0xFFC61A), weekly(DayOfWeek.FRIDAY)),
            ),
            today = LocalDate(2026, 12, 25),
        )
        val day = state.days.first { it.day == 25 }
        assertEquals("25 декабря: Грудь и бицепс, Спина, по расписанию: Ноги", day.description)
    }

    @Test
    fun mixedDescriptionInEnglish() = withLocale(Locale.ENGLISH) {
        val state = mappedState(
            history = listOf(
                workout(
                    "w1",
                    name = "Chest and biceps",
                    color = ProgramColor(0x1F3FD6),
                    date = LocalDate(2026, 12, 25),
                    hour = 8,
                ),
                workout(
                    "w2",
                    name = "Back",
                    color = ProgramColor(0xC4232A),
                    date = LocalDate(2026, 12, 25),
                    hour = 18,
                ),
            ),
            programs = listOf(
                program("p1", "Legs", ProgramColor(0xFFC61A), weekly(DayOfWeek.FRIDAY)),
            ),
            today = LocalDate(2026, 12, 25),
        )
        val day = state.days.first { it.day == 25 }
        assertEquals("December 25: Chest and biceps, Back, planned: Legs", day.description)
    }

    @Test
    fun singleFinishedTapOpensWorkoutEvenWithPlanned() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val history = listOf(workout("w1", name = "Спина", color = blue))
        val programs = listOf(
            program("p1", "Ноги", red, weekly(DayOfWeek.THURSDAY)),
        )
        val openedDays = mutableListOf<LocalDate>()
        val openedWorkouts = mutableListOf<String>()
        val scene = testScene(width = 390, height = 844) {
            BybbTheme(dark = false) {
                HistoryScreen(
                    state = historyState(
                        history = history,
                        month = YearMonth(2026, 12),
                        today = today,
                        programs = programs,
                    ),
                    onBack = {},
                    onExport = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = { openedWorkouts += it },
                    onHome = {},
                    onDay = { openedDays += it },
                )
            }
        }
        try {
            render(scene)
            val day = scene.nodes().first {
                it.description() == "24 декабря: Спина, по расписанию: Ноги"
            }
            assertTrue(SemanticsActions.OnClick in day.config)
            scene.click(day.boundsInRoot.center.x, day.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("w1"), openedWorkouts)
            assertTrue(openedDays.isEmpty(), "One finished workout opens directly, not through a sheet")
            val plannedDay = scene.nodes().first {
                it.description() == "31 декабря, по расписанию: Ноги"
            }
            assertFalse(SemanticsActions.OnClick in plannedDay.config)
        } finally {
            scene.closeFrames()
        }
    }
}
