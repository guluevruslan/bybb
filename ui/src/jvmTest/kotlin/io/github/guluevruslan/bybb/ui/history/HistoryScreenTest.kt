package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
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
import io.github.guluevruslan.bybb.ui.food.CalendarKind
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
import kotlin.test.assertNull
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
        selectedDay: LocalDate? = null,
    ): HistoryState {
        var result: HistoryState? = null
        val scene = testScene(width = 390, height = 844) {
            BybbTheme(dark = false) {
                result = historyState(
                    history = history,
                    month = month,
                    today = today,
                    programs = programs,
                    selectedDay = selectedDay,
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
        skippedDays: Set<LocalDate> = emptySet(),
    ): Program = Program(
        id = id,
        name = name,
        color = color,
        schedule = schedule,
        items = emptyList(),
        lastWorkout = lastWorkout,
        skippedDays = skippedDays,
    )

    @Composable
    private fun Content(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        programs: List<Program> = emptyList(),
        selectedDay: LocalDate? = null,
        backTitle: String = "Тренировки",
        onBack: () -> Unit = {},
        onExport: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {},
        onWorkout: (String) -> Unit = {},
        onSelectDay: (LocalDate) -> Unit = {},
        calendarKind: CalendarKind = CalendarKind.WORKOUTS,
        onCalendarKind: (CalendarKind) -> Unit = {},
    ) {
        HistoryScreen(
            state = historyState(
                history = history,
                month = month,
                today = today,
                programs = programs,
                selectedDay = selectedDay,
            ),
            backTitle = backTitle,
            onBack = onBack,
            onExport = onExport,
            onPrevious = onPrevious,
            onNext = onNext,
            onWorkout = onWorkout,
            onSelectDay = onSelectDay,
            calendarKind = calendarKind,
            onCalendarKind = onCalendarKind,
        )
    }

    private fun sceneOf(
        history: List<HistoryWorkout>?,
        month: YearMonth = YearMonth(2026, 12),
        programs: List<Program> = emptyList(),
        selectedDay: LocalDate? = null,
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        onWorkout: (String) -> Unit = {},
        onExport: () -> Unit = {},
        backTitle: String = "Тренировки",
        onBack: () -> Unit = {},
    ): ImageComposeScene = testScene(width = width, height = height, density = Density(1f, fontScale)) {
        BybbTheme(dark = false) {
            Content(
                history = history,
                month = month,
                programs = programs,
                selectedDay = selectedDay,
                onWorkout = onWorkout,
                onExport = onExport,
                backTitle = backTitle,
                onBack = onBack,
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
            assertTrue(
                scene.nodes().none { it.text().startsWith("Чт, 24") },
                "Another month without a selection must have no card",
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
    fun everyDaySelectsAndTheCardFollowsTheSelection() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val yellow = ProgramColor(0xFFC61A)
        val history = listOf(
            workout("late", name = "Ноги", color = red, minutes = 30, hour = 18),
            workout("early", name = "Спина", color = blue, minutes = 58, hour = 8),
        )
        val programs = listOf(
            program("p1", "Руки", yellow, weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30))),
            program("p2", "Пресс", yellow, weekly(DayOfWeek.THURSDAY)),
        )
        val opened = mutableListOf<String>()
        val scene = testScene(width = 390, height = 844) {
            var selected by remember { mutableStateOf<LocalDate?>(null) }
            BybbTheme(dark = false) {
                Content(
                    history = history,
                    programs = programs,
                    selectedDay = selected,
                    onWorkout = { opened += it },
                    onSelectDay = { selected = it },
                )
            }
        }
        try {
            render(scene)

            // Today is selected at the start.
            val todayNode = scene.nodes().first {
                it.description() == "24 декабря: Спина, Ноги, по расписанию: Руки, Пресс"
            }
            assertEquals(true, todayNode.config[SemanticsProperties.Selected])
            assertEquals(Role.Button, todayNode.config[SemanticsProperties.Role])
            assertTrue(SemanticsActions.OnClick in todayNode.config)
            assertTrue(scene.nodes().any { it.text() == "Чт, 24 декабря" })

            // Finished rows are earliest first and open the workout.
            val early = scene.nodes().first { it.text() == "Спина 58 минут" }
            val late = scene.nodes().first { it.text() == "Ноги 30 минут" }
            assertTrue(early.boundsInRoot.top < late.boundsInRoot.top, "Earliest row must be first")
            assertTrue(SemanticsActions.OnClick in early.config)
            assertTrue(scene.nodes().any { it.text() == "Руки По плану в 18:30" })
            assertTrue(scene.nodes().any { it.text() == "Пресс По плану" })
            val plannedRow = scene.nodes().first { it.text() == "Руки По плану в 18:30" }
            assertFalse(SemanticsActions.OnClick in plannedRow.config, "A planned row does not open a workout")

            scene.click(early.boundsInRoot.center.x, early.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("early"), opened)

            // A tap on a day only selects it; it never opens a workout directly.
            scene.click(todayNode.boundsInRoot.center.x, todayNode.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("early"), opened)

            // An empty past day shows the past empty text.
            val pastDay = scene.nodes().first { it.description() == "18" }
            assertEquals(false, pastDay.config[SemanticsProperties.Selected])
            assertEquals(Role.Button, pastDay.config[SemanticsProperties.Role])
            scene.click(pastDay.boundsInRoot.center.x, pastDay.boundsInRoot.center.y)
            render(scene, 4)
            assertTrue(scene.nodes().any { it.text() == "Пт, 18 декабря" })
            assertTrue(scene.nodes().any { it.text() == "Тренировки не было" })
            assertEquals(true, scene.nodes().first { it.description() == "18" }.config[SemanticsProperties.Selected])
            assertEquals(
                false,
                scene.nodes().first {
                    it.description() == "24 декабря: Спина, Ноги, по расписанию: Руки, Пресс"
                }.config[SemanticsProperties.Selected],
            )

            // An empty day today or later says that nothing is planned.
            val futureDay = scene.nodes().first { it.description() == "28" }
            scene.click(futureDay.boundsInRoot.center.x, futureDay.boundsInRoot.center.y)
            render(scene, 4)
            assertTrue(scene.nodes().any { it.text() == "Пн, 28 декабря" })
            assertTrue(scene.nodes().any { it.text() == "Тренировок в плане нет" })

            // A planned day selects and shows its programs in the card.
            val plannedDay = scene.nodes().first {
                it.description() == "31 декабря, по расписанию: Руки, Пресс"
            }
            assertEquals(Role.Button, plannedDay.config[SemanticsProperties.Role])
            scene.click(plannedDay.boundsInRoot.center.x, plannedDay.boundsInRoot.center.y)
            render(scene, 4)
            assertTrue(scene.nodes().any { it.text() == "Чт, 31 декабря" })
            assertTrue(scene.nodes().any { it.text() == "Руки По плану в 18:30" })
            assertEquals(listOf("early"), opened, "Selecting a planned day opens no workout")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardContentForFinishedPlannedAndEmptyDaysInBothLanguages() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program("p1", "Руки", blue, weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30))),
        )
        val history = listOf(
            workout("late", name = "Ноги", color = blue, minutes = 30, hour = 18),
            workout("early", name = "Спина", color = blue, minutes = 58, hour = 8),
        )
        val finished = mappedState(
            history = history,
            selectedDay = LocalDate(2026, 12, 24),
        )
        val finishedCard = requireNotNull(finished.card)
        assertEquals(LocalDate(2026, 12, 24), finishedCard.date)
        assertEquals("Чт, 24 декабря", finishedCard.title)
        assertEquals(listOf("early", "late"), finishedCard.rows.map { it.workoutId })
        assertEquals(listOf("Спина", "Ноги"), finishedCard.rows.map { it.name })
        assertEquals(listOf("58 минут", "30 минут"), finishedCard.rows.map { it.subtitle })
        assertNull(finishedCard.emptyText)

        val planned = mappedState(
            history = emptyList(),
            programs = programs,
            selectedDay = LocalDate(2026, 12, 31),
        )
        val plannedCard = requireNotNull(planned.card)
        assertEquals("Чт, 31 декабря", plannedCard.title)
        assertEquals(1, plannedCard.rows.size)
        assertNull(plannedCard.rows.single().workoutId)
        assertEquals("Руки", plannedCard.rows.single().name)
        assertEquals("По плану в 18:30", plannedCard.rows.single().subtitle)
        assertNull(plannedCard.emptyText)

        val withoutTime = mappedState(
            history = emptyList(),
            programs = listOf(program("p1", "Руки", blue, weekly(DayOfWeek.THURSDAY))),
            selectedDay = LocalDate(2026, 12, 31),
        )
        assertEquals("По плану", requireNotNull(withoutTime.card).rows.single().subtitle)

        val past = mappedState(history = emptyList(), selectedDay = LocalDate(2026, 12, 18))
        assertEquals("Пт, 18 декабря", requireNotNull(past.card).title)
        assertEquals("Тренировки не было", requireNotNull(past.card).emptyText)
        assertTrue(requireNotNull(past.card).rows.isEmpty())

        val future = mappedState(history = emptyList(), selectedDay = LocalDate(2026, 12, 28))
        assertEquals("Тренировок в плане нет", requireNotNull(future.card).emptyText)

        val todayEmpty = mappedState(history = emptyList(), selectedDay = null)
        assertEquals(LocalDate(2026, 12, 24), requireNotNull(todayEmpty.card).date)
        assertEquals("Тренировок в плане нет", requireNotNull(todayEmpty.card).emptyText)
    }

    @Test
    fun cardTextsInEnglish() = withLocale(Locale.ENGLISH) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program("p1", "Arms", blue, weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30))),
            program("p2", "Abs", blue, weekly(DayOfWeek.THURSDAY)),
        )
        val history = listOf(workout("w1", name = "Back", color = blue, minutes = 58))
        val state = mappedState(
            history = history,
            programs = programs,
            selectedDay = LocalDate(2026, 12, 24),
        )
        val card = requireNotNull(state.card)
        assertEquals("Thu, December 24", card.title)
        assertEquals(listOf("Back", "Arms", "Abs"), card.rows.map { it.name })
        assertEquals("58 minutes", card.rows[0].subtitle)
        assertEquals("Planned at 18:30", card.rows[1].subtitle)
        assertEquals("Planned", card.rows[2].subtitle)

        val past = mappedState(
            history = emptyList(),
            selectedDay = LocalDate(2026, 12, 18),
        )
        assertEquals("Fri, December 18", requireNotNull(past.card).title)
        assertEquals("No workout", requireNotNull(past.card).emptyText)

        val future = mappedState(
            history = emptyList(),
            selectedDay = LocalDate(2026, 12, 28),
        )
        assertEquals("No workouts planned", requireNotNull(future.card).emptyText)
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
    fun exportIsShownAtTheEndAndOpensOnlyWithFinishedWorkouts() = withLocale(ru) {
        var exports = 0
        val scene = sceneOf(listOf(workout("w1")), height = 1400, onExport = { exports += 1 })
        try {
            render(scene)
            val nodes = scene.nodes()
            val row = nodes.first { it.text() == "Спина 58 минут" }
            val export = nodes.first { it.text() == "Выгрузить" }
            assertTrue(
                export.boundsInRoot.top >= row.boundsInRoot.bottom,
                "Export must stand at the end of the workout calendar content",
            )
            scene.click(export.boundsInRoot.center.x, export.boundsInRoot.center.y)
            render(scene, 2)
            assertEquals(1, exports)
        } finally {
            scene.closeFrames()
        }

        val nutrition = testScene(width = 390, height = 1400, density = Density(1f)) {
            BybbTheme(dark = false) {
                Content(
                    history = listOf(workout("w1")),
                    calendarKind = CalendarKind.NUTRITION,
                )
            }
        }
        try {
            render(nutrition)
            assertFalse(
                nutrition.nodes().any { it.text() == "Выгрузить" },
                "The nutrition calendar has no export action",
            )
        } finally {
            nutrition.closeFrames()
        }
    }

    @Test
    fun calendarPageHasBackHeaderAndNoGear() = withLocale(ru) {
        var backs = 0
        val scene = sceneOf(
            listOf(workout("w1")),
            backTitle = "Меню",
            onBack = { backs += 1 },
        )
        try {
            render(scene)
            val nodes = scene.nodes()
            assertTrue(
                nodes.none { it.description() == "Настройки" },
                "The calendar must have no gear",
            )
            assertTrue(nodes.any { it.text() == "Календарь" }, "The calendar title is shown")
            val back = nodes.first {
                it.text() == "Меню" && SemanticsActions.OnClick in it.config
            }
            scene.click(back.boundsInRoot.center.x, back.boundsInRoot.center.y)
            render(scene, 2)
            assertEquals(1, backs)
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
            assertTrue(SemanticsActions.OnClick in planned.config, "Every planned day is selectable")
            assertEquals(Role.Button, planned.config[SemanticsProperties.Role])
            assertTrue(nodes.any { it.description() == "28 декабря, по расписанию: Спина" })
            assertTrue(nodes.any { it.description() == "31 декабря, по расписанию: Спина" })

            val finished = nodes.first { it.description() == "22 декабря, Ноги" }
            assertTrue(SemanticsActions.OnClick in finished.config)

            // A missed Monday is an ordinary empty selectable day.
            assertTrue(nodes.none { it.description() == "21 декабря, по расписанию: Спина" })
            val missed = nodes.first { it.description() == "21" }
            assertTrue(SemanticsActions.OnClick in missed.config)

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
            assertTrue(SemanticsActions.OnClick in day.config)
            val rows = scene.nodes().map { it.text() }
            assertTrue("Ноги По плану в 10:00" in rows, "Missing planned time row: $rows")
            assertTrue("Спина По плану в 18:00" in rows, "Missing planned time row: $rows")
            assertTrue("Руки По плану" in rows, "Missing planned row without time: $rows")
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
            assertTrue(SemanticsActions.OnClick in planned.config)
            assertTrue(plannedScene.nodes().any { it.text() == "Спина По плану" })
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
            assertTrue(opened.isEmpty(), "A day selects instead of opening a workout")
            val row = finishedScene.nodes().first { it.text() == "Спина 58 минут" }
            finishedScene.click(row.boundsInRoot.center.x, row.boundsInRoot.center.y)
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
            assertTrue(SemanticsActions.OnClick in day.config)
            assertTrue(nodes.any { it.text() == "Pale days are planned by the schedule." })
            assertTrue(nodes.any { it.text() == "Thu, December 24" })
            assertTrue(nodes.any { it.text() == "Back Planned" })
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

        val day6Card = requireNotNull(
            mappedState(history, selectedDay = LocalDate(2026, 12, 6)).card,
        )
        assertEquals(
            (0 until 6).map { "d6-$it" },
            day6Card.rows.map { it.workoutId },
            "The card keeps every finished workout of the day, earliest first",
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
        val card = requireNotNull(state.card)
        assertEquals(listOf("w1", null), card.rows.map { it.workoutId })
        assertEquals(listOf("Спина", "Ноги"), card.rows.map { it.name })
        assertEquals(listOf("58 минут", "По плану"), card.rows.map { it.subtitle })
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
        val card = requireNotNull(state.card)
        assertTrue(card.rows.isEmpty())
        assertEquals("Тренировок в плане нет", card.emptyText)
        // The same program is planned on the next scheduled day.
        assertTrue(state.days.first { it.day == 31 }.segments.isNotEmpty())
    }

    @Test
    fun deletedWorkoutLeavesOnlyTheRemainingSegmentsAndCardFollows() = withLocale(ru) {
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
        assertEquals(listOf("early", "late"), requireNotNull(before.card).rows.map { it.workoutId })

        val remaining = full.filterNot { it.id == "late" }
        val after = mappedState(remaining)
        val afterDay = after.days.first { it.day == 24 }
        assertEquals(listOf("early"), afterDay.segments.map { it.workoutId })
        assertEquals("24 декабря, Спина", afterDay.description)
        val afterCard = requireNotNull(after.card)
        assertEquals(listOf("early"), afterCard.rows.map { it.workoutId })
        assertEquals(listOf("Спина"), afterCard.rows.map { it.name })

        val empty = mappedState(emptyList())
        val emptyCard = requireNotNull(empty.card)
        assertTrue(emptyCard.rows.isEmpty())
        assertEquals("Тренировок в плане нет", emptyCard.emptyText)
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
    fun removedDayHasNoPlannedSegmentAndCardOffersRestore() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val schedule = weekly(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, time = LocalTime(18, 30))
        val removed = mappedState(
            history = emptyList(),
            programs = listOf(
                program(
                    "p1",
                    "Верх тела",
                    blue,
                    schedule,
                    skippedDays = setOf(today, LocalDate(2026, 12, 17), LocalDate(2026, 12, 25)),
                ),
            ),
            selectedDay = today,
        )
        val day = removed.days.first { it.day == 24 }
        assertTrue(day.segments.isEmpty(), "A removed program draws no planned ring")
        assertTrue(day.hasRemoved)
        assertEquals("24 декабря, убрана из плана: Верх тела", day.description)
        val card = requireNotNull(removed.card)
        assertEquals(1, card.rows.size)
        val row = card.rows.single()
        assertEquals("p1", row.programId)
        assertTrue(row.removed)
        assertEquals("Верх тела", row.name)
        assertEquals("Убрана из плана", row.subtitle)
        // The next scheduled days stay planned.
        assertEquals("31 декабря, по расписанию: Верх тела", removed.days.first { it.day == 31 }.description)
        assertEquals("28 декабря, по расписанию: Верх тела", removed.days.first { it.day == 28 }.description)
        // A past skip and a skip on a day without a schedule are not listed as removed.
        assertEquals("17", removed.days.first { it.day == 17 }.description)
        assertEquals("25", removed.days.first { it.day == 25 }.description)

        val restored = mappedState(
            history = emptyList(),
            programs = listOf(program("p1", "Верх тела", blue, schedule)),
            selectedDay = today,
        )
        val restoredDay = restored.days.first { it.day == 24 }
        assertEquals(
            listOf(HistorySegment(blue, planned = true, workoutId = null)),
            restoredDay.segments,
        )
        assertFalse(restoredDay.hasRemoved)
        assertEquals("24 декабря, по расписанию: Верх тела", restoredDay.description)
        val restoredCard = requireNotNull(restored.card)
        val restoredRow = restoredCard.rows.single()
        assertEquals("p1", restoredRow.programId)
        assertFalse(restoredRow.removed)
        assertEquals("По плану в 18:30", restoredRow.subtitle)
    }

    @Test
    fun twoPlannedProgramsWithOneRemovedKeepTheOtherRing() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val programs = listOf(
            program(
                "p1",
                "Верх тела",
                blue,
                weekly(DayOfWeek.THURSDAY),
                skippedDays = setOf(today),
            ),
            program("p2", "Ноги", red, weekly(DayOfWeek.THURSDAY)),
        )
        val state = mappedState(
            history = emptyList(),
            programs = programs,
            selectedDay = today,
        )
        val day = state.days.first { it.day == 24 }
        assertEquals(
            listOf(HistorySegment(red, planned = true, workoutId = null)),
            day.segments,
            "Only the remaining planned program draws a ring",
        )
        assertTrue(day.hasRemoved)
        assertEquals("24 декабря, по расписанию: Ноги, убрана из плана: Верх тела", day.description)
        val card = requireNotNull(state.card)
        assertEquals(listOf("Верх тела", "Ноги"), card.rows.map { it.name })
        assertEquals(listOf("p1", "p2"), card.rows.map { it.programId })
        assertEquals(listOf(true, false), card.rows.map { it.removed })
        assertEquals(listOf("Убрана из плана", "По плану"), card.rows.map { it.subtitle })

        val next = state.days.first { it.day == 31 }
        assertEquals("31 декабря, по расписанию: Верх тела, Ноги", next.description)
        assertEquals(2, next.segments.size)
    }

    @Test
    fun everyNDaysRemovedDayCountsAsStartOfTheCount() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val schedule = Schedule(Repeat.EveryDays(3))
        val programs = listOf(
            program(
                "p1",
                "Верх тела",
                blue,
                schedule,
                skippedDays = setOf(today, LocalDate(2026, 12, 25)),
            ),
        )
        val state = mappedState(
            history = emptyList(),
            programs = programs,
            selectedDay = today,
        )
        val day = state.days.first { it.day == 24 }
        assertTrue(day.segments.isEmpty())
        assertTrue(day.hasRemoved)
        assertEquals("24 декабря, убрана из плана: Верх тела", day.description)
        // The count restarts from the removed day: 27 and 30 December.
        assertEquals("27 декабря, по расписанию: Верх тела", state.days.first { it.day == 27 }.description)
        assertEquals("30 декабря, по расписанию: Верх тела", state.days.first { it.day == 30 }.description)
        // A skip on a day without a planned workout shifts nothing and is not listed.
        assertFalse(state.days.first { it.day == 25 }.hasRemoved)
        assertTrue(state.days.first { it.day == 25 }.segments.isEmpty())
        assertEquals("25", state.days.first { it.day == 25 }.description)
        assertEquals("28", state.days.first { it.day == 28 }.description)
        val card = requireNotNull(state.card)
        assertEquals("Убрана из плана", card.rows.single().subtitle)
        assertTrue(card.rows.single().removed)
    }

    @Test
    fun finishedWorkoutOnRemovedDayIsShownAsUsual() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program(
                "p1",
                "Спина",
                blue,
                weekly(DayOfWeek.THURSDAY),
                lastWorkout = today,
                skippedDays = setOf(today),
            ),
        )
        val history = listOf(workout("w1", name = "Спина", color = blue))
        val state = mappedState(
            history = history,
            programs = programs,
            selectedDay = today,
        )
        val day = state.days.first { it.day == 24 }
        assertEquals(
            listOf(HistorySegment(blue, planned = false, workoutId = "w1")),
            day.segments,
        )
        assertFalse(day.hasRemoved)
        assertEquals("24 декабря, Спина", day.description)
        val card = requireNotNull(state.card)
        val row = card.rows.single()
        assertEquals("w1", row.workoutId)
        assertNull(row.programId)
        assertFalse(row.removed)
    }

    @Test
    fun removedTextsInEnglish() = withLocale(Locale.ENGLISH) {
        val blue = ProgramColor(0x1F3FD6)
        val programs = listOf(
            program(
                "p1",
                "Upper body",
                blue,
                weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30)),
                skippedDays = setOf(today),
            ),
        )
        val state = mappedState(
            history = emptyList(),
            programs = programs,
            selectedDay = today,
        )
        val day = state.days.first { it.day == 24 }
        assertTrue(day.hasRemoved)
        assertEquals("December 24, removed from plan: Upper body", day.description)
        val card = requireNotNull(state.card)
        val row = card.rows.single()
        assertEquals("Upper body", row.name)
        assertEquals("Removed from plan", row.subtitle)

        val planned = mappedState(
            history = emptyList(),
            programs = listOf(
                program("p1", "Upper body", blue, weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30))),
            ),
            selectedDay = today,
        )
        val plannedRow = requireNotNull(planned.card).rows.single()
        assertEquals("Planned at 18:30", plannedRow.subtitle)
    }

    @Test
    fun cardButtonsKeepOwnNodeAndCallSkipAndRestore() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val schedule = weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 30))
        val calls = mutableListOf<String>()
        val scene = testScene(width = 390, height = 844) {
            var skipped by remember { mutableStateOf(emptySet<LocalDate>()) }
            BybbTheme(dark = false) {
                HistoryScreen(
                    state = historyState(
                        history = emptyList(),
                        month = YearMonth(2026, 12),
                        today = today,
                        programs = listOf(
                            program("p1", "Верх тела", blue, schedule, skippedDays = skipped),
                        ),
                    ),
                    backTitle = "Тренировки",
                    onBack = {},
                    onExport = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = {},
                    onSelectDay = {},
                    onSkipProgram = { programId, day ->
                        calls += "skip:$programId:$day"
                        skipped = skipped + day
                    },
                    onRestoreProgram = { programId, day ->
                        calls += "restore:$programId:$day"
                        skipped = skipped - day
                    },
                )
            }
        }
        try {
            render(scene)
            val plannedRow = scene.nodes().first { it.text() == "Верх тела По плану в 18:30" }
            assertFalse(SemanticsActions.OnClick in plannedRow.config, "The planned row is not a button")
            val remove = scene.nodes().first { it.description() == "Убрать из плана: Верх тела" }
            assertEquals("Убрать из плана", remove.text())
            assertTrue(SemanticsActions.OnClick in remove.config)
            assertTrue(remove.boundsInRoot.height >= 48f, "The button touch area must be at least 48 dp")
            scene.click(remove.boundsInRoot.center.x, remove.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("skip:p1:2026-12-24"), calls)

            val removedRow = scene.nodes().first { it.text() == "Верх тела Убрана из плана" }
            assertFalse(SemanticsActions.OnClick in removedRow.config, "The removed row is not a button")
            assertTrue(scene.nodes().any { it.text() == "Напоминания не будет." })
            val restore = scene.nodes().first { it.description() == "Вернуть в план: Верх тела" }
            assertEquals("Вернуть в план", restore.text())
            assertTrue(SemanticsActions.OnClick in restore.config)
            assertTrue(restore.boundsInRoot.height >= 48f, "The button touch area must be at least 48 dp")
            scene.click(restore.boundsInRoot.center.x, restore.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("skip:p1:2026-12-24", "restore:p1:2026-12-24"), calls)
            assertTrue(scene.nodes().any { it.text() == "Верх тела По плану в 18:30" })
            assertFalse(scene.nodes().any { it.text() == "Убрана из плана" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun twoProgramButtonsStandUnderTheirRowsAndSkipOnlyTheirProgram() = withLocale(ru) {
        val blue = ProgramColor(0x1F3FD6)
        val red = ProgramColor(0xC4232A)
        val calls = mutableListOf<String>()
        val scene = testScene(width = 390, height = 844) {
            BybbTheme(dark = false) {
                HistoryScreen(
                    state = historyState(
                        history = emptyList(),
                        month = YearMonth(2026, 12),
                        today = today,
                        programs = listOf(
                            program(
                                "p1",
                                "Спина",
                                blue,
                                weekly(DayOfWeek.THURSDAY, time = LocalTime(10, 0)),
                            ),
                            program(
                                "p2",
                                "Ноги",
                                red,
                                weekly(DayOfWeek.THURSDAY, time = LocalTime(18, 0)),
                            ),
                        ),
                    ),
                    backTitle = "Тренировки",
                    onBack = {},
                    onExport = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = {},
                    onSkipProgram = { programId, day -> calls += "skip:$programId:$day" },
                    onRestoreProgram = { programId, day -> calls += "restore:$programId:$day" },
                )
            }
        }
        try {
            render(scene)
            val firstRow = scene.nodes().first { it.text() == "Спина По плану в 10:00" }
            val firstButton = scene.nodes().first { it.description() == "Убрать из плана: Спина" }
            val secondRow = scene.nodes().first { it.text() == "Ноги По плану в 18:00" }
            val secondButton = scene.nodes().first { it.description() == "Убрать из плана: Ноги" }
            assertEquals("Убрать из плана", firstButton.text())
            assertEquals("Убрать из плана", secondButton.text())
            assertTrue(
                firstButton.boundsInRoot.bottom <= secondRow.boundsInRoot.top,
                "The first button lies between its row and the next row",
            )
            assertTrue(
                secondButton.boundsInRoot.top >= secondRow.boundsInRoot.bottom,
                "The second button lies under its row",
            )
            assertEquals(
                4f,
                firstButton.boundsInRoot.top - firstRow.boundsInRoot.bottom,
                1f,
                "Gap between a row and its button is 4 dp",
            )
            assertEquals(
                14f,
                secondRow.boundsInRoot.top - firstButton.boundsInRoot.bottom,
                1f,
                "Gap between programs is 14 dp",
            )
            assertTrue(SemanticsActions.OnClick in firstButton.config)
            assertTrue(SemanticsActions.OnClick in secondButton.config)

            scene.click(firstButton.boundsInRoot.center.x, firstButton.boundsInRoot.center.y)
            render(scene, 4)
            assertEquals(listOf("skip:p1:2026-12-24"), calls)
        } finally {
            scene.closeFrames()
        }
    }
}
