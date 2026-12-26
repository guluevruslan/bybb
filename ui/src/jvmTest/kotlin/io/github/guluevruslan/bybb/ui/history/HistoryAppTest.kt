package io.github.guluevruslan.bybb.ui.history

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HistoryAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T18:24:00Z")

    private fun historyWorkout(
        id: String,
        name: String = "Спина",
        color: ProgramColor = ProgramColor.MAIN.first(),
        date: LocalDate = LocalDate(2026, 12, 24),
        minutes: Int = 58,
        hour: Int = 18,
    ): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val hourText = hour.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T$hourText:00:00Z")
        return HistoryWorkout(
            id = id,
            name = name,
            color = color,
            startedAt = startedAt,
            finishedAt = startedAt + minutes.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    private fun finished(
        id: String,
        name: String = "Спина",
        date: LocalDate = LocalDate(2026, 12, 24),
        minutes: Int = 58,
        note: String = "",
    ): FinishedWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T18:00:00Z")
        return FinishedWorkout(
            id = id,
            programId = null,
            name = name,
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + minutes.minutes,
            offset = UtcOffset(seconds = 0),
            note = note,
            items = listOf(
                WorkoutItem(
                    id = "i-row",
                    exerciseId = "row",
                    restSeconds = null,
                    weightStepGrams = null,
                    prepSeconds = null,
                    plannedMinutes = null,
                    done = true,
                    sets = listOf(
                        WorkoutSet(
                            id = "s1",
                            values = SetValues(weightGrams = 60_000, reps = 8),
                            warmUp = false,
                        ),
                    ),
                    last = null,
                ),
            ),
        )
    }

    private object NoProgramActions : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")
        override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) =
            error("Not used")
        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")
        override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")
        override suspend fun copy(id: String, name: String): String = error("Not used")
        override suspend fun delete(id: String) = error("Not used")
        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) =
            error("Not used")
        override suspend fun restoreDay(programId: String, day: LocalDate) = error("Not used")
    }

    private class RecordingProgramActions(
        private val flow: MutableStateFlow<List<Program>>,
    ) : ProgramActions {
        val skipped = mutableListOf<Triple<String, LocalDate, LocalDate>>()
        val restored = mutableListOf<Pair<String, LocalDate>>()

        override suspend fun create(new: NewProgram): String = error("Not used")

        override suspend fun changeItems(
            id: String,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")

        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")

        override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")

        override suspend fun copy(id: String, name: String): String = error("Not used")

        override suspend fun delete(id: String) = error("Not used")

        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
            skipped += Triple(programId, day, today)
            flow.value = flow.value.map {
                if (it.id == programId) it.copy(skippedDays = it.skippedDays + day) else it
            }
        }

        override suspend fun restoreDay(programId: String, day: LocalDate) {
            restored += programId to day
            flow.value = flow.value.map {
                if (it.id == programId) it.copy(skippedDays = it.skippedDays - day) else it
            }
        }
    }

    private class RecordingWorkoutActions : WorkoutActions {
        val savedNotes = mutableListOf<Pair<String, String>>()
        val deleted = mutableListOf<String>()
        var deleteGate: CompletableDeferred<Unit>? = null
        var deleteError: Exception? = null
        var onDelete: (String) -> Unit = {}

        override suspend fun setNote(workoutId: String, note: String) {
            savedNotes += workoutId to note
        }

        override suspend fun deleteFinished(id: String) {
            deleted += id
            deleteGate?.await()
            deleteError?.let { throw it }
            onDelete(id)
        }

        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) =
            error("Not used")

        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
            error("Not used")

        override suspend fun addFinishedSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")

        override suspend fun correctFinishedSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) = error("Not used")

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) =
            error("Not used")

        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")

        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun deleteSet(setId: String) = error("Not used")
        override suspend fun setDone(itemId: String, done: Boolean) = error("Not used")
        override suspend fun extendRest(workoutId: String) = error("Not used")
        override suspend fun skipRest(workoutId: String) = error("Not used")
        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun skipTimerPrep(itemId: String) = error("Not used")
        override suspend fun cancelTimer(itemId: String) = error("Not used")
        override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
        override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
        override suspend fun startActivity(itemId: String) = error("Not used")
        override suspend fun pauseActivity(itemId: String) = error("Not used")
        override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
        override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setStart(workoutId: String, at: Instant) = error("Not used")
        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String = error("Not used")
        override suspend fun removeItem(itemId: String) = error("Not used")
        override suspend fun moveItem(itemId: String, toIndex: Int) = error("Not used")
    }

    private class Clock {
        var time = 0L
        fun render(scene: ImageComposeScene, frames: Int = 1) {
            repeat(frames) {
                time += 16_000_000L
                scene.frame(time)
            }
        }

        fun settle(scene: ImageComposeScene) = render(scene, 20)

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }
    }

    private class Harness(
        val state: AppState = AppState(),
        val history: Flow<List<HistoryWorkout>>,
        val finishedFlow: MutableStateFlow<FinishedWorkout?> = MutableStateFlow(null),
        val bestFlow: MutableStateFlow<Map<String, Int>> = MutableStateFlow(emptyMap()),
        val workoutActions: RecordingWorkoutActions = RecordingWorkoutActions(),
        val programs: MutableStateFlow<List<Program>> = MutableStateFlow(emptyList()),
        programActions: ProgramActions = NoProgramActions,
        width: Int = 390,
        height: Int = 844,
    ) {
        val clock = Clock()
        val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        private val finishedLookup: (String) -> Flow<FinishedWorkout?> = { id ->
            finishedFlow.map { value -> value?.takeIf { it.id == id } }
        }
        private val bestLookup: (String) -> Flow<Map<String, Int>> = { bestFlow }
        val scene = testScene(width = width, height = height, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = programActions,
                createExercise = { error("Not used") },
                workoutActions = workoutActions,
                today = LocalDate(2026, 12, 24),
                dark = false,
                now = { Instant.parse("2026-12-24T18:24:00Z") },
                finishedWorkout = finishedLookup,
                bestBefore = bestLookup,
                history = history,
            )
        }

        fun waitUntil(condition: () -> Boolean) {
            repeat(80) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun waitForContent() = waitUntil {
            scene.nodes().any { node -> node.text().isNotEmpty() || node.description().isNotEmpty() }
        }

        fun close() = scene.closeFrames()
    }

    private fun Harness.clickNode(node: SemanticsNode) {
        val center = node.boundsInRoot.center
        clock.click(scene, center.x, center.y)
    }

    @Test
    fun historyTabBackRowWorkoutsTabAndSystemBackLeadHome() = withLocale(ru) {
        val h = Harness(history = MutableStateFlow(listOf(historyWorkout("w1"))))
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)

            h.clickNode(h.scene.tab("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            assertTrue(h.scene.nodes().any { it.text() == "Календарь" })
            assertEquals(
                true,
                h.scene.tab("Календарь").config[SemanticsProperties.Selected],
            )
            assertEquals(
                false,
                h.scene.tab("Тренировки").config[SemanticsProperties.Selected],
            )

            // A tap on the selected tab does nothing.
            h.clickNode(h.scene.tab("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)

            // The calendar root has no back label: "Тренировки" is only the chip and the tab.
            assertTrue(
                h.scene.nodes().none { node ->
                    node.text() == "Тренировки" &&
                        SemanticsProperties.Selected !in node.config
                },
                "The calendar must not show a back label",
            )
            assertTrue(h.scene.nodes().any { it.description() == "Настройки" })

            // The Workouts tab also leads Home.
            h.clickNode(h.scene.tab("Тренировки"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
            assertNull(h.state.historyMonth)

            // System back from History leads Home.
            h.clickNode(h.scene.tab("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
            assertFalse(h.state.canGoBack)
        } finally {
            h.close()
        }
    }

    @Test
    fun calendarShowsExportAtTheEndOnlyWithFinishedWorkouts() = withLocale(ru) {
        val withWorkouts = Harness(
            state = AppState().apply { openHistory() },
            history = MutableStateFlow(listOf(historyWorkout("w1"))),
            height = 1400,
        )
        try {
            withWorkouts.waitForContent()
            withWorkouts.waitUntil {
                withWorkouts.scene.nodes().any { it.text() == "Спина 58 минут" }
            }
            withWorkouts.clock.settle(withWorkouts.scene)
            val nodes = withWorkouts.scene.nodes()
            val row = nodes.first { it.text() == "Спина 58 минут" }
            val export = nodes.first { it.text() == "Выгрузить" }
            assertTrue(
                export.boundsInRoot.top >= row.boundsInRoot.bottom,
                "The export action stands at the end of the workout calendar",
            )
            withWorkouts.clock.settle(withWorkouts.scene)
            withWorkouts.clickNode(export)
            withWorkouts.waitUntil {
                withWorkouts.scene.nodes().any { it.text() == "Этот экран ещё не готов" }
            }
        } finally {
            withWorkouts.close()
        }

        val empty = Harness(
            state = AppState().apply { openHistory() },
            history = MutableStateFlow(emptyList()),
            height = 1400,
        )
        try {
            empty.waitForContent()
            empty.waitUntil {
                empty.scene.nodes().any {
                    it.text() ==
                        "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы."
                }
            }
            empty.clock.settle(empty.scene)
            assertFalse(empty.scene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            empty.close()
        }
    }

    @Test
    fun monthsGoBackAndForthWithLimitsAtBothEnds() = withLocale(ru) {
        val history = listOf(
            historyWorkout("dec", name = "Спина", date = LocalDate(2026, 12, 24)),
            historyWorkout("nov", name = "Ноги", date = LocalDate(2026, 11, 24)),
        )
        val h = Harness(
            state = AppState().apply { openHistory() },
            history = MutableStateFlow(history),
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Декабрь, 1 тренировка" })
            assertTrue(h.scene.nodes().any { it.text() == "Чт, 24 декабря" })
            val next = h.scene.nodeByDescription("Следующий месяц")
            assertTrue(SemanticsProperties.Disabled in next.config)

            // A selection is cleared by a month change.
            h.clickNode(h.scene.nodeByDescription("10"))
            h.clock.settle(h.scene)
            assertEquals(LocalDate(2026, 12, 10), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Чт, 10 декабря" })

            h.clickNode(h.scene.nodeByDescription("Предыдущий месяц"))
            h.clock.settle(h.scene)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)
            assertNull(h.state.historyDay)
            assertFalse(h.scene.nodes().any { it.text() == "Чт, 10 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Ноябрь, 1 тренировка" })
            val previous = h.scene.nodeByDescription("Предыдущий месяц")
            assertTrue(SemanticsProperties.Disabled in previous.config)
            val nextInNovember = h.scene.nodeByDescription("Следующий месяц")
            assertFalse(SemanticsProperties.Disabled in nextInNovember.config)

            // A disabled previous arrow does nothing at the earliest month.
            h.clickNode(previous)
            h.clock.settle(h.scene)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)

            // Returning to the current month selects today again.
            h.clickNode(h.scene.nodeByDescription("Следующий месяц"))
            h.clock.settle(h.scene)
            assertNull(h.state.historyMonth, "The current month is stored as null to follow midnight")
            assertTodaySelected(h)
            assertTrue(h.scene.nodes().any { it.text() == "Декабрь, 1 тренировка" })
            assertTrue(
                SemanticsProperties.Disabled in
                    h.scene.nodeByDescription("Следующий месяц").config,
            )
        } finally {
            h.close()
        }
    }

    private fun assertTodaySelected(h: Harness) {
        assertTrue(h.scene.nodes().any { it.text() == "Чт, 24 декабря" })
        val today = h.scene.nodeByDescription("24 декабря, Спина")
        assertEquals(true, today.config[SemanticsProperties.Selected])
    }

    @Test
    fun dayAndRowOpenWorkoutAndBackReturnsToSameMonth() = withLocale(ru) {
        val history = listOf(
            historyWorkout("dec", name = "Спина", date = LocalDate(2026, 12, 24)),
            historyWorkout("nov", name = "Ноги", date = LocalDate(2026, 11, 24), minutes = 30),
        )
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("nov", "Ноги", LocalDate(2026, 11, 24), 30))
        val h = Harness(
            state = AppState().apply {
                openHistory()
                historyMonth = YearMonth(2026, 11)
            },
            history = MutableStateFlow(history),
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Ноябрь, 1 тренировка" })
            assertFalse(h.scene.nodes().any { it.text().startsWith("Вт, 24 ноября") })

            // A tap on a day selects it and shows its card.
            h.clickNode(h.scene.nodeByDescription("24 ноября, Ноги"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Вт, 24 ноября" })

            // A row of the card opens the workout.
            h.clickNode(h.scene.nodeByText("Ноги 30 минут"))
            h.clock.settle(h.scene)
            h.waitUntil { h.state.screen == AppScreen.Summary }
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            assertEquals(listOf("Home", "Home/History", "Home/History/Summary:nov"), h.state.screenPaths)
            assertTrue(h.state.summaryFromHistory)
            val texts = h.scene.nodes().map { it.text() }
            assertTrue("24 ноября" in texts, "A past workout has only the date above its name: $texts")
            assertFalse(texts.any { "тренировка завершена" in it })
            assertFalse(h.scene.nodes().any { it.text() == "Готово" })
            assertNotNull(h.scene.backRow("Календарь"))

            // The back row returns to History with the same month and selection.
            h.clickNode(h.scene.backRow("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Ноябрь, 1 тренировка" })
            assertTrue(h.scene.nodes().any { it.text() == "Вт, 24 ноября" })

            // A row of the month also opens the workout; system back returns to History.
            h.clickNode(h.scene.nodeByText("Ноги 24 ноября, 30 минут"))
            h.clock.settle(h.scene)
            h.waitUntil { h.state.screen == AppScreen.Summary }
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Ноябрь, 1 тренировка" })
        } finally {
            h.close()
        }
    }

    @Test
    fun pastWorkoutNoteOpensBackClosesOnlySheetAndSaves() = withLocale(ru) {
        val history = listOf(historyWorkout("w1", name = "Спина"))
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина", note = "Старое"))
        val workoutActions = RecordingWorkoutActions()
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = MutableStateFlow(history),
            finishedFlow = finishedFlow,
            workoutActions = workoutActions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.waitUntil { h.scene.nodes().any { it.text() == "Заметка Старое" } }
            h.clock.settle(h.scene)

            // Opening the note and pressing back closes only the sheet.
            h.clickNode(h.scene.nodeByText("Заметка Старое"))
            h.waitUntil { h.state.summaryNoteOpen }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Заметка к тренировке" })
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Summary, h.state.screen)
            assertFalse(h.state.summaryNoteOpen)

            // The note saves from the past workout too.
            h.clickNode(h.scene.nodeByText("Заметка Старое"))
            h.waitUntil { h.state.summaryNoteOpen }
            h.clock.settle(h.scene)
            h.scene.setTextFieldText("Заметка к тренировке", "Из истории")
            h.clock.render(h.scene)
            h.clickNode(h.scene.nodeByText("Сохранить"))
            h.waitUntil { workoutActions.savedNotes.isNotEmpty() }
            h.clock.settle(h.scene)
            assertEquals(listOf("w1" to "Из истории"), workoutActions.savedNotes)
        } finally {
            h.close()
        }
    }

    @Test
    fun deletedWorkoutReturnsToHistoryNotHome() = withLocale(ru) {
        val history = listOf(
            historyWorkout("dec", name = "Спина"),
            historyWorkout("nov", name = "Ноги", date = LocalDate(2026, 11, 24)),
        )
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("nov", "Ноги", LocalDate(2026, 11, 24)))
        val h = Harness(
            state = AppState().apply {
                openHistory()
                historyMonth = YearMonth(2026, 11)
            },
            history = MutableStateFlow(history),
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("24 ноября, Ноги"))
            h.clock.settle(h.scene)
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            h.clickNode(h.scene.nodeByText("Ноги 58 минут"))
            h.waitUntil { h.state.screen == AppScreen.Summary }
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }

            // The workout is deleted while its summary is open.
            finishedFlow.value = null
            h.clock.settle(h.scene)
            h.waitUntil { h.state.screen == AppScreen.History }
            assertNull(h.state.summaryWorkoutId)
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Ноябрь, 1 тренировка" })
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreKeepsHistoryMonthAndPastWorkout() {
        val state = AppState().apply {
            openHistory()
            historyMonth = YearMonth(2025, 11)
        }
        val saved = with(AppState.Saver) {
            with(androidx.compose.runtime.saveable.SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.History, restored.screen)
        assertEquals(YearMonth(2025, 11), restored.historyMonth)
        assertEquals(listOf("Home", "Home/History"), restored.screenPaths)

        restored.openPastWorkout("w1")
        assertEquals(AppScreen.Summary, restored.screen)
        assertEquals("w1", restored.summaryWorkoutId)
        assertTrue(restored.summaryFromHistory)
        assertEquals(YearMonth(2025, 11), restored.historyMonth)
        assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w1"), restored.screenPaths)

        val savedAgain = with(AppState.Saver) {
            with(androidx.compose.runtime.saveable.SaverScope { true }) { save(restored) }
        }
        val kept = assertNotNull(AppState.Saver.restore(assertNotNull(savedAgain)))
        assertEquals(AppScreen.Summary, kept.screen)
        assertTrue(kept.summaryFromHistory)
        assertEquals(YearMonth(2025, 11), kept.historyMonth)
        assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w1"), kept.screenPaths)

        kept.back()
        assertEquals(AppScreen.History, kept.screen)
        assertEquals(YearMonth(2025, 11), kept.historyMonth)
        assertNull(kept.summaryWorkoutId)

        // A fresh summary is not marked as coming from History.
        val fresh = AppState().apply { openSummary("w1") }
        assertFalse(fresh.summaryFromHistory)
        assertEquals(listOf("Home", "Home/Summary:w1"), fresh.screenPaths)
    }

    @Test
    fun noTextBeforeTheFirstHistoryValue() = withLocale(ru) {
        val historyFlow = MutableSharedFlow<List<HistoryWorkout>>(extraBufferCapacity = 1)
        val h = Harness(
            state = AppState().apply { openHistory() },
            history = historyFlow,
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            val allText = "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы."
            val monthText = "В этом месяце тренировок не было."
            val texts = h.scene.nodes().map { it.text() }
            assertFalse(allText in texts, "The empty history text is shown before loading")
            assertFalse(monthText in texts, "The empty month text is shown before loading")
            assertFalse(h.scene.nodes().any { it.text() == "Выгрузить" })

            assertTrue(historyFlow.tryEmit(emptyList()), "The history value was not delivered")
            h.waitUntil { h.scene.nodes().any { it.text() == allText } }
            assertFalse(h.scene.nodes().any { it.text() == monthText })
            assertFalse(h.scene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            h.close()
        }
    }

    @Test
    fun scrollPositionAndMonthSurviveAVisitToAWorkout() = withLocale(ru) {
        val history = (1..15).map { day ->
            historyWorkout(
                id = "w$day",
                name = "Тренировка $day",
                date = LocalDate(2026, 12, day),
                minutes = 30,
            )
        }.reversed()
        val finishedMap = MutableStateFlow(
            history.associate { workout ->
                workout.id to finished(workout.id, workout.name, workout.date, workout.minutes)
            },
        )
        val state = AppState().apply { openHistory() }
        val programs = MutableStateFlow(emptyList<Program>())
        val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        val workoutActions = RecordingWorkoutActions()
        val historyFlow = MutableStateFlow(history)
        val finishedLookup: (String) -> Flow<FinishedWorkout?> = { id -> finishedMap.map { it[id] } }
        val bestLookup: (String) -> Flow<Map<String, Int>> = { flowOf(emptyMap()) }
        val clock = Clock()
        val scene = testScene(width = 390, height = 640, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = workoutActions,
                today = today,
                dark = false,
                now = { now },
                finishedWorkout = finishedLookup,
                bestBefore = bestLookup,
                history = historyFlow,
            )
        }
        fun waitUntil(condition: () -> Boolean) {
            repeat(80) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }
        try {
            waitUntil { scene.nodes().any { it.text().isNotEmpty() } }
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == "Декабрь, 15 тренировок" })
            val monthHeader = "Декабрь, 15 тренировок"
            val beforeTop = scene.nodes().first { it.text() == monthHeader }.positionInRoot.y
            repeat(12) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(195f, 400f),
                    scrollDelta = Offset(0f, 10f),
                )
                clock.render(scene)
            }
            clock.render(scene, 4)
            val afterTop = scene.nodes().first { it.text() == monthHeader }.positionInRoot.y
            assertTrue(afterTop < beforeTop - 0.5f, "The history did not scroll: $afterTop vs $beforeTop")

            val visible = scene.nodes().first { node ->
                node.text().startsWith("Тренировка ") &&
                    SemanticsActions.OnClick in node.config &&
                    node.boundsInRoot.height >= 60f &&
                    node.boundsInRoot.top >= 0f &&
                    node.boundsInRoot.bottom <= 640f
            }
            val rowText = visible.text()
            val rowTop = visible.boundsInRoot.top
            val center = visible.boundsInRoot.center
            clock.click(scene, center.x, center.y)
            clock.settle(scene)
            assertEquals(AppScreen.Summary, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.History, state.screen)
            assertNull(state.historyMonth)
            assertTrue(scene.nodes().any { it.text() == "Декабрь, 15 тренировок" })
            val returned = scene.nodes().first { it.text() == rowText }
            assertEquals(rowTop, returned.boundsInRoot.top, 0.5f, "The scroll position was lost")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pastWorkoutMenuAndQuestionOpenAndBackClosesThemInTwoSteps() = withLocale(ru) {
        val historyFlow = MutableStateFlow(listOf(historyWorkout("w1", name = "Спина")))
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(
            finished("w1", "Спина", note = "Старое"),
        )
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.waitUntil { h.scene.nodes().any { it.text() == "Заметка Старое" } }
            h.clock.settle(h.scene)

            // The note cannot open over the menu and the menu cannot open over the note.
            h.clickNode(h.scene.nodeByText("Заметка Старое"))
            h.waitUntil { h.state.summaryNoteOpen }
            h.clock.settle(h.scene)
            h.state.openMenu()
            assertEquals(ProgramMenu.NONE, h.state.menu)
            h.state.back()
            h.waitUntil { !h.state.summaryNoteOpen }
            h.clock.settle(h.scene)

            // The header menu lists only the danger action.
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Спина, 24 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Удалить тренировку" })
            assertFalse(
                h.scene.nodes().any { it.text() == "Что сделано" },
                "The summary under the menu stays visible to screen readers",
            )
            h.state.openSummaryNote("Старое")
            assertFalse(h.state.summaryNoteOpen)

            // The danger action asks for confirmation.
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Удалить тренировку?" })
            assertTrue(h.scene.nodes().any { it.text() == "Она исчезнет из истории и статистики." })
            assertTrue(h.scene.nodes().any { it.text() == "Удалить" })
            assertFalse(h.scene.nodes().any { it.text() == "Что сделано" })

            // Back closes the question and leaves the workout open.
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Summary, h.state.screen)
            assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w1"), h.state.screenPaths)
            assertEquals(ProgramMenu.NONE, h.state.menu)
            assertTrue(h.scene.nodes().any { it.text() == "Что сделано" })
            assertFalse(h.scene.nodes().any { it.text() == "Удалить тренировку?" })

            // Back also closes the main menu without leaving the workout.
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Summary, h.state.screen)
            assertEquals(ProgramMenu.NONE, h.state.menu)
            assertTrue(h.scene.nodes().any { it.text() == "Что сделано" })
        } finally {
            h.close()
        }
    }

    @Test
    fun deleteConfirmLeavesToHistoryInTheSameMonthEvenWhenTheListLags() = withLocale(ru) {
        val historyFlow = MutableStateFlow(
            listOf(
                historyWorkout("dec", name = "Спина", date = LocalDate(2026, 12, 24)),
                historyWorkout("nov", name = "Ноги", date = LocalDate(2026, 11, 24), minutes = 30),
            ),
        )
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(
            finished("nov", "Ноги", LocalDate(2026, 11, 24), 30),
        )
        val actions = RecordingWorkoutActions()
        val gate = CompletableDeferred<Unit>()
        actions.deleteGate = gate
        actions.onDelete = { finishedFlow.value = null }
        val h = Harness(
            state = AppState().apply {
                openHistory()
                historyMonth = YearMonth(2026, 11)
                selectHistoryDay(LocalDate(2026, 11, 24))
                openPastWorkout("nov")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
            workoutActions = actions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)

            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.clock.render(h.scene)
            assertEquals(listOf("nov"), actions.deleted)

            // A second tap does not call the action again.
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.clock.render(h.scene)
            assertEquals(listOf("nov"), actions.deleted)

            gate.complete(Unit)
            h.waitUntil { h.state.screen == AppScreen.History }
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            assertEquals(YearMonth(2026, 11), h.state.historyMonth)
            assertNull(h.state.summaryWorkoutId)
            assertEquals(ProgramMenu.NONE, h.state.menu)

            // The history flow still has the deleted workout, but it is hidden at once.
            assertTrue(historyFlow.value.any { it.id == "nov" })
            assertEquals(LocalDate(2026, 11, 24), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "В этом месяце тренировок не было." })
            assertTrue(h.scene.nodes().any { it.text() == "Вт, 24 ноября" })
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки не было" })
            assertFalse(h.scene.nodes().any { it.text() == "Ноги 30 минут" })
            assertFalse(h.scene.nodes().any { it.text() == "Ноги 24 ноября, 30 минут" })
            assertFalse(h.scene.nodes().any { it.description() == "24 ноября, Ноги" })
        } finally {
            h.close()
        }
    }

    @Test
    fun deleteFinishedLeavesAnotherWorkoutOpenedMeanwhileAlone() = withLocale(ru) {
        val historyFlow = MutableStateFlow(
            listOf(
                historyWorkout("w1", name = "Спина"),
                historyWorkout("w2", name = "Ноги", minutes = 30),
            ),
        )
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val actions = RecordingWorkoutActions()
        val gate = CompletableDeferred<Unit>()
        actions.deleteGate = gate
        actions.onDelete = { id ->
            historyFlow.value = historyFlow.value.filterNot { it.id == id }
        }
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
            workoutActions = actions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.clock.render(h.scene)
            assertEquals(listOf("w1"), actions.deleted)

            // While the write is still in flight the user leaves w1 and opens w2.
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(ProgramMenu.NONE, h.state.menu)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            finishedFlow.value = finished("w2", "Ноги", minutes = 30)
            h.state.openPastWorkout("w2")
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.state.openMenu()
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)

            gate.complete(Unit)
            h.waitUntil { historyFlow.value.none { it.id == "w1" } }
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Summary, h.state.screen)
            assertEquals("w2", h.state.summaryWorkoutId)
            assertEquals(ProgramMenu.MAIN, h.state.menu)
            assertTrue(h.scene.nodes().any { it.text() == "Удалить тренировку" })
            assertEquals(listOf("w1"), actions.deleted)

            // History shows w2 and no longer shows w1.
            h.state.closeMenu()
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertFalse(h.scene.nodes().any { it.text().startsWith("Спина") })
            assertTrue(h.scene.nodes().any { it.text() == "Ноги 24 декабря, 30 минут" })
        } finally {
            h.close()
        }
    }

    @Test
    fun deleteFlowNeverShowsAnEmptySummaryOrLeavesPastHistory() = withLocale(ru) {
        val historyFlow = MutableStateFlow(listOf(historyWorkout("w1", name = "Спина")))
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val actions = RecordingWorkoutActions()
        val gate = CompletableDeferred<Unit>()
        actions.deleteGate = gate
        actions.onDelete = { id ->
            historyFlow.value = historyFlow.value.filterNot { it.id == id }
            finishedFlow.value = null
        }
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
            workoutActions = actions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.clock.render(h.scene)
            assertEquals(listOf("w1"), actions.deleted)

            // The missing summary arrives while the write is still in flight: the
            // screen is never blank and then leaves to History exactly once.
            finishedFlow.value = null
            var left = false
            repeat(60) {
                if (left) return@repeat
                if (h.state.screen == AppScreen.History) {
                    left = true
                    return@repeat
                }
                val texts = h.scene.nodes().map { it.text() }
                assertTrue(
                    texts.any { it == "Что сделано" || it == "Удалить тренировку?" } ||
                        texts.any { it.startsWith("Спина, ") },
                    "The screen went blank before leaving to History: $texts",
                )
                h.clock.render(h.scene)
            }
            assertTrue(left, "The deleted workout did not leave for History")
            gate.complete(Unit)
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            assertEquals(1, actions.deleted.size)
            val allText = "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы."
            assertTrue(h.scene.nodes().any { it.text() == allText })
            assertFalse(h.scene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            h.close()
        }
    }

    @Test
    fun deleteErrorShowsTheMessageAndKeepsTheWorkoutOpenWithTheMenuClosed() = withLocale(ru) {
        val historyFlow = MutableStateFlow(listOf(historyWorkout("w1", name = "Спина")))
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val actions = RecordingWorkoutActions()
        actions.deleteError = IllegalStateException("No delete")
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
            workoutActions = actions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.waitUntil { actions.deleted.isNotEmpty() }
            h.waitUntil { h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" } }
            h.clock.settle(h.scene)
            assertEquals(listOf("w1"), actions.deleted)
            assertEquals(AppScreen.Summary, h.state.screen)
            assertEquals(ProgramMenu.NONE, h.state.menu)
            assertTrue(h.state.summaryFromHistory)
            assertEquals("w1", h.state.summaryWorkoutId)
            assertTrue(h.scene.nodes().any { it.text() == "Что сделано" })
            assertFalse(h.scene.nodes().any { it.text() == "Удалить тренировку?" })
            assertEquals(listOf("w1"), historyFlow.value.map { it.id })
        } finally {
            h.close()
        }
    }

    @Test
    fun deletingTheOnlyWorkoutShowsEmptyHistoryWithoutExport() = withLocale(ru) {
        val historyFlow = MutableStateFlow(listOf(historyWorkout("w1", name = "Спина")))
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val actions = RecordingWorkoutActions()
        actions.onDelete = { id ->
            historyFlow.value = historyFlow.value.filterNot { it.id == id }
            finishedFlow.value = null
        }
        val h = Harness(
            state = AppState().apply {
                openHistory()
                openPastWorkout("w1")
            },
            history = historyFlow,
            finishedFlow = finishedFlow,
            workoutActions = actions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Меню"))
            h.waitUntil { h.state.menu == ProgramMenu.MAIN }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить тренировку"))
            h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("Удалить"))
            h.waitUntil { h.state.screen == AppScreen.History }
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertNull(h.state.historyMonth)
            val allText = "Здесь появятся завершённые тренировки, а их дни в календаре окрасятся в цвет программы."
            assertTrue(h.scene.nodes().any { it.text() == allText })
            assertFalse(h.scene.nodes().any { it.text() == "Выгрузить" })
        } finally {
            h.close()
        }
    }

    @Test
    fun deletingTheEarliestWorkoutKeepsTheMonthAndTheNextArrowLeadsToTheCurrentMonth() =
        withLocale(ru) {
            val historyFlow = MutableStateFlow(
                listOf(
                    historyWorkout("dec", name = "Спина", date = LocalDate(2026, 12, 24)),
                    historyWorkout(
                        "nov",
                        name = "Ноги",
                        date = LocalDate(2026, 11, 24),
                        minutes = 30,
                    ),
                ),
            )
            val finishedFlow = MutableStateFlow<FinishedWorkout?>(
                finished("nov", "Ноги", LocalDate(2026, 11, 24), 30),
            )
            val actions = RecordingWorkoutActions()
            actions.onDelete = { id ->
                historyFlow.value = historyFlow.value.filterNot { it.id == id }
                finishedFlow.value = null
            }
            val h = Harness(
                state = AppState().apply {
                    openHistory()
                    historyMonth = YearMonth(2026, 11)
                    openPastWorkout("nov")
                },
                history = historyFlow,
                finishedFlow = finishedFlow,
                workoutActions = actions,
            )
            try {
                h.waitForContent()
                h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
                h.clock.settle(h.scene)
                h.clickNode(h.scene.nodeByDescription("Меню"))
                h.waitUntil { h.state.menu == ProgramMenu.MAIN }
                h.clock.settle(h.scene)
                h.clickNode(h.scene.nodeByText("Удалить тренировку"))
                h.waitUntil { h.state.menu == ProgramMenu.ASK_DELETE }
                h.clock.settle(h.scene)
                h.clickNode(h.scene.nodeByText("Удалить"))
                h.waitUntil { h.state.screen == AppScreen.History }
                h.clock.settle(h.scene)
                assertEquals(YearMonth(2026, 11), h.state.historyMonth)
                assertTrue(h.scene.nodes().any { it.text() == "Ноябрь" })
                assertTrue(h.scene.nodes().any { it.text() == "В этом месяце тренировок не было." })
                val next = h.scene.nodeByDescription("Следующий месяц")
                assertFalse(SemanticsProperties.Disabled in next.config)
                h.clickNode(next)
                h.clock.settle(h.scene)
                assertNull(h.state.historyMonth)
                assertTrue(h.scene.nodes().any { it.text() == "Декабрь, 1 тренировка" })
            } finally {
                h.close()
            }
        }

    @Test
    fun restoreKeepsThePastWorkoutMenuOpen() = withLocale(ru) {
        val state = AppState().apply {
            openHistory()
            historyMonth = YearMonth(2025, 11)
            openPastWorkout("w1")
            openMenu()
            askDelete()
        }
        assertEquals(ProgramMenu.ASK_DELETE, state.menu)
        val saved = with(AppState.Saver) {
            with(androidx.compose.runtime.saveable.SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Summary, restored.screen)
        assertTrue(restored.summaryFromHistory)
        assertEquals("w1", restored.summaryWorkoutId)
        assertEquals(YearMonth(2025, 11), restored.historyMonth)
        assertEquals(ProgramMenu.ASK_DELETE, restored.menu)
        assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w1"), restored.screenPaths)

        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val h = Harness(
            state = restored,
            history = MutableStateFlow(listOf(historyWorkout("w1", name = "Спина"))),
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Удалить тренировку?" } }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Она исчезнет из истории и статистики." })
            assertFalse(h.scene.nodes().any { it.text() == "Что сделано" })
        } finally {
            h.close()
        }
    }

    @Test
    fun freshSummaryAfterFinishingHasNoMenu() = withLocale(ru) {
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished("w1", "Спина"))
        val h = Harness(
            state = AppState().apply { openSummary("w1") },
            history = MutableStateFlow(emptyList()),
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            assertFalse(h.state.summaryFromHistory)
            assertTrue(
                h.scene.nodes().none { node ->
                    node.description() == "Меню" && node.boundsInRoot.width > 0f
                },
            )
            h.state.openMenu()
            assertEquals(ProgramMenu.NONE, h.state.menu)
            // The note still opens on a fresh summary.
            h.state.openSummaryNote("Новая")
            assertTrue(h.state.summaryNoteOpen)
        } finally {
            h.close()
        }
    }

    @Test
    fun selectedDayCardOpensWorkoutAndSelectionSurvivesReturn() = withLocale(ru) {
        val history = listOf(
            historyWorkout(
                "late",
                name = "Ноги",
                color = ProgramColor(0xC4232A),
                minutes = 30,
                hour = 18,
            ),
            historyWorkout(
                "early",
                name = "Спина",
                color = ProgramColor(0x1F3FD6),
                minutes = 58,
                hour = 8,
            ),
            historyWorkout(
                "dec20",
                name = "Руки",
                color = ProgramColor(0xFFC61A),
                date = LocalDate(2026, 12, 20),
                minutes = 45,
                hour = 12,
            ),
        )
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(
            finished("dec20", "Руки", LocalDate(2026, 12, 20), 45),
        )
        val h = Harness(
            state = AppState().apply { openHistory() },
            history = MutableStateFlow(history),
            finishedFlow = finishedFlow,
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)

            // Today is selected at the start with every finished workout in its card.
            assertTrue(h.scene.nodes().any { it.text() == "Чт, 24 декабря" })
            val earlyRow = h.scene.nodeByText("Спина 58 минут")
            val lateRow = h.scene.nodeByText("Ноги 30 минут")
            assertTrue(earlyRow.boundsInRoot.top < lateRow.boundsInRoot.top, "Earliest row must be first")
            assertEquals(
                true,
                h.scene.nodeByDescription("24 декабря: Спина, Ноги").config[SemanticsProperties.Selected],
            )

            // Another day selects without opening a workout.
            h.clickNode(h.scene.nodeByDescription("20 декабря, Руки"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(LocalDate(2026, 12, 20), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Вс, 20 декабря" })

            // A row of the card opens the workout.
            h.clickNode(h.scene.nodeByText("Руки 45 минут"))
            h.waitUntil { h.state.screen == AppScreen.Summary }
            h.waitUntil { h.scene.nodes().any { it.text() == "Что сделано" } }
            h.clock.settle(h.scene)
            assertEquals("dec20", h.state.summaryWorkoutId)
            assertTrue(h.state.summaryFromHistory)
            assertNotNull(h.scene.backRow("Календарь"))

            // Back returns to the calendar with the same selection and card.
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(LocalDate(2026, 12, 20), h.state.historyDay)
            assertTrue(h.scene.nodes().any { it.text() == "Вс, 20 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Руки 45 минут" })

            // Leaving the calendar clears the selection.
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
            assertNull(h.state.historyDay)
        } finally {
            h.close()
        }
    }

    @Test
    fun selectedDaySurvivesRestoreAndCardFollowsDeletedWorkout() = withLocale(ru) {
        val state = AppState().apply {
            openHistory()
            selectHistoryDay(LocalDate(2026, 12, 24))
        }
        assertEquals(LocalDate(2026, 12, 24), state.historyDay)
        val saved = with(AppState.Saver) {
            with(androidx.compose.runtime.saveable.SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.History, restored.screen)
        assertEquals(LocalDate(2026, 12, 24), restored.historyDay)

        val historyFlow = MutableStateFlow(
            listOf(
                historyWorkout(
                    "late",
                    name = "Ноги",
                    color = ProgramColor(0xC4232A),
                    minutes = 30,
                    hour = 18,
                ),
                historyWorkout(
                    "early",
                    name = "Спина",
                    color = ProgramColor(0x1F3FD6),
                    minutes = 58,
                    hour = 8,
                ),
            ),
        )
        val h = Harness(state = restored, history = historyFlow)
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Спина 58 минут" } }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Чт, 24 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Ноги 30 минут" })

            // When a workout of the selected day is deleted the card follows.
            historyFlow.value = historyFlow.value.filterNot { it.id == "late" }
            h.waitUntil { h.scene.nodes().none { it.text() == "Ноги 30 минут" } }
            h.clock.settle(h.scene)
            assertEquals(LocalDate(2026, 12, 24), restored.historyDay)
            assertFalse(h.scene.nodes().any { it.text() == "Ноги 30 минут" })
            assertTrue(h.scene.nodes().any { it.text() == "Спина 58 минут" })
            assertEquals(AppScreen.History, restored.screen)
        } finally {
            h.close()
        }
    }

    private fun scheduledProgram(
        id: String,
        name: String,
        schedule: Schedule,
        skippedDays: Set<LocalDate> = emptySet(),
    ) = Program(
        id = id,
        name = name,
        color = ProgramColor(0x1F3FD6),
        schedule = schedule,
        items = emptyList(),
        lastWorkout = null,
        skippedDays = skippedDays,
    )

    private val upperBodySchedule: Schedule = Schedule(
        Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(18, 30))),
    )

    @Test
    fun skipAndRestoreFromCardAndHomeTextFollows() = withLocale(ru) {
        val programsFlow = MutableStateFlow(
            listOf(scheduledProgram("p1", "Верх тела", upperBodySchedule)),
        )
        val programActions = RecordingProgramActions(programsFlow)
        val h = Harness(
            state = AppState().apply { openHistory() },
            history = MutableStateFlow(emptyList()),
            programs = programsFlow,
            programActions = programActions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Верх тела По плану в 18:30" } }
            h.clock.settle(h.scene)
            assertTrue(
                h.scene.nodes().any { it.description() == "Убрать из плана: Верх тела" },
            )
            assertFalse(
                h.scene.nodes().any { it.description() == "Вернуть в план: Верх тела" },
            )

            h.clickNode(h.scene.nodeByDescription("Убрать из плана: Верх тела"))
            h.waitUntil { programActions.skipped.size == 1 }
            assertEquals(Triple("p1", today, today), programActions.skipped.single())
            h.waitUntil { h.scene.nodes().any { it.text() == "Верх тела Убрана из плана" } }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Напоминания не будет." })
            assertTrue(
                h.scene.nodes().any { it.description() == "Вернуть в план: Верх тела" },
            )
            assertFalse(
                h.scene.nodes().any { it.description() == "Убрать из плана: Верх тела" },
            )
            assertTrue(
                h.scene.nodes().any { it.description() == "24 декабря, убрана из плана: Верх тела" },
                "Descriptions: ${h.scene.nodes().map { it.description() }}",
            )

            h.clickNode(h.scene.nodeByDescription("Вернуть в план: Верх тела"))
            h.waitUntil { programActions.restored.isNotEmpty() }
            assertEquals(listOf("p1" to today), programActions.restored)
            h.waitUntil { h.scene.nodes().any { it.text() == "Верх тела По плану в 18:30" } }
            h.clock.settle(h.scene)
            assertFalse(h.scene.nodes().any { it.text() == "Убрана из плана" })
            assertFalse(h.scene.nodes().any { it.text() == "Напоминания не будет." })

            // Remove again and check the Home card text uses the next planned day.
            h.clickNode(h.scene.nodeByDescription("Убрать из плана: Верх тела"))
            h.waitUntil { programActions.skipped.size == 2 }
            h.waitUntil {
                h.scene.nodes().any { it.description() == "Вернуть в план: Верх тела" }
            }
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
            h.waitUntil {
                h.scene.nodes().any { node -> node.text().contains("31 декабря в 18:30") }
            }
        } finally {
            h.close()
        }
    }

    @Test
    fun removedDayCardWorksAfterStateRestore() = withLocale(ru) {
        val state = AppState().apply {
            openHistory()
            selectHistoryDay(today)
        }
        val saved = with(AppState.Saver) {
            with(androidx.compose.runtime.saveable.SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.History, restored.screen)
        assertEquals(today, restored.historyDay)

        val programsFlow = MutableStateFlow(
            listOf(
                scheduledProgram(
                    "p1",
                    "Верх тела",
                    upperBodySchedule,
                    skippedDays = setOf(today),
                ),
            ),
        )
        val programActions = RecordingProgramActions(programsFlow)
        val h = Harness(
            state = restored,
            history = MutableStateFlow(emptyList()),
            programs = programsFlow,
            programActions = programActions,
        )
        try {
            h.waitForContent()
            h.waitUntil { h.scene.nodes().any { it.text() == "Верх тела Убрана из плана" } }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Чт, 24 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Напоминания не будет." })
            h.clickNode(h.scene.nodeByDescription("Вернуть в план: Верх тела"))
            h.waitUntil { programActions.restored.isNotEmpty() }
            assertEquals(listOf("p1" to today), programActions.restored)
            h.waitUntil { h.scene.nodes().any { it.text() == "Верх тела По плану в 18:30" } }
        } finally {
            h.close()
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

private fun ImageComposeScene.tab(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected in node.config &&
            SemanticsProperties.Role in node.config &&
            node.config[SemanticsProperties.Role] == Role.Tab &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Tab '$label' was not found")

private fun ImageComposeScene.backRow(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected !in node.config &&
            SemanticsActions.OnClick in node.config &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Back row '$label' was not found")

private fun ImageComposeScene.nodeByText(text: String, prefix: Boolean = false): SemanticsNode =
    nodes().firstOrNull { node ->
        val value = node.text()
        (if (prefix) value.startsWith(text) else value == text) &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Node '$text' was not found")

private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.description() == description &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Node with description '$description' was not found")

private fun ImageComposeScene.setTextFieldText(description: String, text: String) {
    val node = nodeByDescription(description)
    val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
    assertTrue(result == true, "Could not set the text field $description")
}
