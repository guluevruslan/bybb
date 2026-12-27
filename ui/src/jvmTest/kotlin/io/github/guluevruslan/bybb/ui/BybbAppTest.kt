package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.figure.programFigureGroups
import io.github.guluevruslan.bybb.ui.home.homeState
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.intake.DraftTime
import io.github.guluevruslan.bybb.ui.intake.newIntakeDraft
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.catalogDetails
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.toDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.schedule.ReminderChoice
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.schedule.toDraft
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class BybbAppTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val noOwn = MutableStateFlow(emptyList<CatalogExercise>())
    private val noWorkout = MutableStateFlow<Workout?>(null)
    private val noWorkoutActions = FakeWorkoutActions()
    private val noNow: () -> Instant = { Instant.parse("2026-12-24T18:00:00Z") }
    private val noCreateExercise: suspend (NewExercise) -> String = { error("Not used") }

    private fun program(
        name: String,
        color: ProgramColor = ProgramColor.MAIN.first(),
        items: List<ProgramItem> = emptyList(),
    ) = Program(
        id = "id-$name",
        name = name,
        color = color,
        schedule = null,
        items = items,
        lastWorkout = null,
    )

    private class FakeActions(
        val flow: MutableStateFlow<List<Program>>,
    ) : ProgramActions {
        var stored: List<Program> = flow.value
            private set

        val created = mutableListOf<NewProgram>()
        var createCalls = 0
        var createGate: CompletableDeferred<Unit>? = null
        var createError: Exception? = null
        var deferCreateEmit = false
        var pendingCreateProgram: Program? = null

        var changeCalls = 0
        var changeGate: CompletableDeferred<Unit>? = null
        var changeError: Exception? = null
        val changes = mutableListOf<Pair<String, List<ProgramItem>>>()
        var deferDelivery = false

        data class ProgramChangeCall(
            val name: String,
            val color: ProgramColor,
            val items: List<ProgramItem>,
        )

        var programChangeCalls = 0
        var programChangeGate: CompletableDeferred<Unit>? = null
        var programChangeError: Exception? = null
        val programChanges = mutableListOf<ProgramChangeCall>()

        var copyCalls = 0
        var copyError: Exception? = null
        var deferCopyEmit = false
        var pendingCopyProgram: Program? = null
        var lastCopyName: String? = null

        var deleteCalls = 0
        var deleteError: Exception? = null

        private var nextId = 0

        private fun newId(prefix: String): String = "$prefix-${nextId++}"

        private fun publish() {
            if (!deferDelivery) flow.value = stored
        }

        fun deliverStored() {
            flow.value = stored
        }

        fun replaceStored(programs: List<Program>) {
            stored = programs
            flow.value = stored
        }

        override suspend fun create(new: NewProgram): String {
            createCalls += 1
            val id = newId("new")
            val program = Program(
                id = id,
                name = new.name,
                color = new.color,
                schedule = new.schedule,
                items = new.items,
                lastWorkout = null,
                notifyDuring = new.notifyDuring,
                figure = new.figure,
            )
            createGate?.await()
            createError?.let { throw it }
            created += new
            stored = stored + program
            if (deferCreateEmit) {
                pendingCreateProgram = program
            } else {
                publish()
            }
            return id
        }

        override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) {
            changeCalls += 1
            changeGate?.await()
            changeError?.let { throw it }
            val program = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            val items = change(program.items)
            changes += id to items
            stored = stored.map { if (it.id == id) it.copy(items = items) else it }
            publish()
        }

        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) {
            programChangeCalls += 1
            programChangeGate?.await()
            programChangeError?.let { throw it }
            val program = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            val items = change(program.items)
            programChanges += ProgramChangeCall(name, color, items)
            stored = stored.map {
                if (it.id == id) it.copy(name = name, color = color, items = items) else it
            }
            publish()
        }

        val figures = mutableListOf<Pair<String, String?>>()

        override suspend fun setFigure(id: String, figure: String?) {
            val program = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            figures += id to figure
            stored = stored.map { if (it.id == id) it.copy(figure = figure) else it }
            publish()
        }

        var scheduleCalls = 0
        var scheduleGate: CompletableDeferred<Unit>? = null
        var scheduleError: Exception? = null
        var deferScheduleDelivery = false
        val schedules = mutableListOf<Pair<String, Schedule?>>()

        override suspend fun setSchedule(id: String, schedule: Schedule?) {
            scheduleCalls += 1
            scheduleGate?.await()
            scheduleError?.let { throw it }
            val program = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            schedules += id to schedule
            stored = stored.map { if (it.id == id) it.copy(schedule = schedule) else it }
            if (!deferScheduleDelivery) publish()
        }

        var notifyCalls = 0
        val notifies = mutableListOf<Pair<String, Boolean?>>()

        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) {
            notifyCalls += 1
            val program = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            notifies += id to notifyDuring
            stored = stored.map { if (it.id == id) it.copy(notifyDuring = notifyDuring) else it }
            publish()
        }

        override suspend fun copy(id: String, name: String): String {
            copyCalls += 1
            lastCopyName = name
            copyError?.let { throw it }
            val source = stored.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Program $id does not exist")
            val copyId = newId("copy")
            val copy = source.copy(
                id = copyId,
                name = name,
                items = source.items.mapIndexed { index, item ->
                    item.copy(id = "$copyId-item-$index")
                },
            )
            stored = stored + copy
            if (deferCopyEmit) {
                pendingCopyProgram = copy
            } else {
                publish()
            }
            return copyId
        }

        override suspend fun delete(id: String) {
            deleteCalls += 1
            deleteError?.let { throw it }
            stored = stored.filterNot { it.id == id }
            publish()
        }

        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
            error("Not used")
        }

        override suspend fun restoreDay(programId: String, day: LocalDate) {
            error("Not used")
        }
    }

    private class FakeExercises(
        val flow: MutableStateFlow<List<CatalogExercise>> = MutableStateFlow(emptyList()),
    ) {
        var createCalls = 0
        var createGate: CompletableDeferred<Unit>? = null
        var createError: Exception? = null
        var deferEmit = false
        val created = mutableListOf<NewExercise>()
        var lastId: String? = null
        private var pending: CatalogExercise? = null
        private var next = 0

        suspend fun create(new: NewExercise): String {
            createCalls += 1
            createGate?.await()
            createError?.let { throw it }
            created += new
            val id = "own:new${next++}"
            lastId = id
            val activity = new.section == CatalogSection.ACTIVITY
            val entry = CatalogExercise(
                id = id,
                section = new.section,
                group = if (activity) null else new.group,
                kind = if (activity) SetKind.TIME else new.kind,
                equipment = Equipment.NONE,
                move = new.move ?: "none",
                nameEn = new.name,
                nameRu = new.name,
                synonyms = emptyList(),
                own = true,
                color = new.color,
            )
            if (deferEmit) {
                pending = entry
            } else {
                flow.value = listOf(entry) + flow.value
            }
            return id
        }

        fun deliver() {
            val entry = pending ?: return
            pending = null
            flow.value = listOf(entry) + flow.value
        }
    }

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS): Image {
            time += stepNanos
            return scene.frame(time)
        }

        fun renderSameTime(scene: ImageComposeScene): Image = scene.frame(time)

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }

        // Renders frames for 300 ms so that a layer change settles before the next tap.
        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    @Test
    fun ownExercisesArrivingLateKeepContentHidden() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
        val ownFlow = MutableSharedFlow<List<CatalogExercise>>(replay = 1)
        val actions = FakeActions(flow)
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
                programs = flow,
                ownExercises = ownFlow,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first own exercise list value",
            )

            ownFlow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                if (!isBackgroundOnly(clock.render(scene))) sawContent = true
            }
            assertTrue(sawContent, "Home did not appear after the own exercise list arrived")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun beforeFirstValueOnlyBackgroundIsShown() = withLocale(ru) {
        val flow = MutableSharedFlow<List<Program>>(replay = 1)
        val actions = FakeActions(MutableStateFlow(emptyList()))
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first program list value",
            )

            flow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                val next = clock.render(scene)
                if (!isBackgroundOnly(next)) sawContent = true
            }
            assertTrue(sawContent, "First launch card did not appear after the first value")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun firstLaunchCreateProgramOpensProgramAndBackReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(state.canGoBack)

            state.program.name = "  Ноги  "
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(ProgramColor.MAIN.first(), actions.created.single().color)
            assertNull(actions.created.single().schedule)
            assertTrue(actions.created.single().items.isEmpty())
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(state.canGoBack)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
            assertEquals(flow.value.single().id, state.programId)

            // Back from the program leads to Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)

            val homeImage = clock.render(scene)
            assertTrue(
                homeImage.hasColor(TileBlue, 16..190, 80..420),
                "Created program tile is not visible on the home screen",
            )
            saveStableScreenshot("app-home-after-create-ru.png") { clock.renderSameTime(scene) }

            // The program card opens the program screen.
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals("Ноги", flow.value.single().name)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapCreatesProgramOnlyOnce() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls, "Double tap called create more than once")
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.createCalls)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
            assertEquals(flow.value.single().id, state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun colorSheetOpenedDuringSaveDoesNotKeepTheForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.colorSheet = true
            clock.render(scene)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(state.colorSheet)
            assertTrue(state.canGoBack)
            assertEquals(1, actions.createCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun leavingAndOpeningNewFormDuringSaveKeepsTheNewForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
            state.openNewProgram()
            state.program.name = "Спина"
            clock.render(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("Спина", state.program.name)
            assertTrue(state.canGoBack)
            assertNull(state.programId)
            assertEquals(1, actions.createCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateStaysOnFormWithDraftAndRestartableMessage() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { createError = IllegalStateException("Save failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "  Ноги  "
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }
            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("  Ноги  ", state.program.name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")

            // A new message restarts the three second timer.
            clock.click(scene, 195f, 795f)
            assertEquals(2, actions.createCalls)
            clock.render(scene, 1_000_000_000L)
            assertTrue(
                clock.render(scene, 1_500_000_000L).hasMessageBar(),
                "Message disappeared before three seconds after restart",
            )
            assertFalse(
                clock.render(scene, 2_000_000_000L).hasMessageBar(),
                "Message did not disappear after three seconds",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun messageScreenshot() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            state.openMenu()
            clock.settle(scene)
            val feedback = scene.nodeByText("Обратная связь")
            clock.click(scene, feedback.center().x, feedback.center().y)
            clock.settle(scene)
            val write = scene.nodeByText("Написать письмо", prefix = true)
            clock.click(scene, write.center().x, write.center().y)
            clock.settle(scene)
            assertTrue(clock.renderSameTime(scene).hasMessageBar(), "Message is not shown")
            saveStableScreenshot("app-message-ru.png") { clock.renderSameTime(scene) }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createProgramWithChosenExercise() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)

            // Home -> create.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            // Choose in the empty form.
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            // Plus at the row opens the sheet.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            clock.render(scene)

            // Add to the program.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            // Done returns to the form.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(
                listOf(ProgramItem("", "row", 90, 2500, null, null)),
                actions.created.single().items,
            )
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(flow.value.single().id, state.programId)
            assertTrue(state.program.items.isEmpty())

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun itemOpenedInFormCanBeRemoved() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)

            // Home -> create -> Choose -> plus -> Add -> Done.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            // Open the item in the form.
            clock.render(scene)
            val item = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, item.center().x, item.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            clock.render(scene)

            // Remove it.
            clock.click(scene, 195f, 800f)
            assertNull(state.itemSheet.draft)
            assertTrue(state.program.items.isEmpty())
            assertEquals(AppScreen.NewProgram, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramOrderDragsSavesAndKeepsAfterPickerAndRestore(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            state.program.name = "Ноги"
            clock.render(scene)
            val hint = "Потяните за значок, чтобы сменить порядок. " +
                "Нажмите на упражнение, чтобы настроить его."
            assertTrue(scene.nodes().any { it.text() == hint }, "The reorder hint is missing")
            assertTrue(scene.nodes().none { it.text() == "1" }, "Numbers are shown in the form")
            val beforeFigure = figurePixels(scene, clock)

            val handle = scene.nodes()
                .first { "Приседание со штангой: место 2 из 2" in it.description() }
            val start = handle.center()
            scene.sendPointerEvent(PointerEventType.Press, start)
            clock.render(scene)
            val end = Offset(start.x, start.y - 80f)
            scene.sendPointerEvent(PointerEventType.Move, end)
            clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, end)
            clock.render(scene)
            clock.settle(scene)

            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
            assertNull(state.itemSheet.draft, "Drag opened the item sheet")
            val afterFigure = figurePixels(scene, clock)
            assertTrue(
                beforeFigure != afterFigure,
                "The figure of the name card did not follow the new order",
            )

            state.openPicker()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(listOf("squat", "row"), restored.program.items.map { it.exerciseId })

            val create = scene.nodeByText("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals(
                listOf("squat", "row"),
                actions.created.single().items.map { it.exerciseId },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramScreenReaderActionsMoveExercises(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            val first = scene.nodes()
                .first { "Тяга штанги в наклоне: место 1 из 2" in it.description() }
            first.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val movedDown = scene.nodes()
                .first { "Приседание со штангой: место 1 из 2" in it.description() }
            movedDown.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            val movedUp = scene.nodes()
                .first { "Приседание со штангой: место 2 из 2" in it.description() }
            movedUp.runAction("Переместить выше")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramTapOpensSheetAndHandleDoesNot(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)

            val handle = scene.nodes()
                .first { "Тяга штанги в наклоне: место 1 из 2" in it.description() }
            clock.click(scene, handle.center().x, handle.center().y)
            clock.render(scene)
            assertNull(state.itemSheet.draft, "Tap on the handle opened the item")

            val row = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramOneExerciseHasNoHandleAndNoHint(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.back()
            clock.settle(scene)

            val hint = "Потяните за значок, чтобы сменить порядок. " +
                "Нажмите на упражнение, чтобы настроить его."
            assertTrue(scene.nodes().none { "место" in it.description() }, "A handle is shown")
            assertTrue(scene.nodes().none { it.text() == hint }, "The reorder hint is shown")

            val row = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pickerDoneDoubleTapDoesNotCreateProgram() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.program.name = "Ноги"
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            clock.render(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(actions.created.isEmpty(), "Double tap on Done created a program")

            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addDoubleTapKeepsPickerOpen() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateKeepsItems() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { createError = IllegalStateException("Save failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.openPicker()
            clock.render(scene)
            state.toggle(requireNotNull(Catalog.byId("row")))
            clock.render(scene)
            state.saveSheet()
            clock.render(scene)
            state.back()
            clock.render(scene)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }

            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun openProgramFromHomeAndChangeRest() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals("id-Спина", state.programId)

            // Open the first item sheet.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)

            // Rest 15 seconds more, then Save.
            clock.click(scene, 346f, 570f)
            clock.render(scene)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            clock.click(scene, 195f, 739f)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(100, flow.value.single().items.single().restSeconds)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addItemFromProgramPicker() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Add action on the empty program opens the program picker.
            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)

            // Plus at the row opens a new sheet.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            assertTrue(flow.value.single().items.isEmpty())

            // Add to the program from the picker sheet.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            assertEquals(listOf("row"), flow.value.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)

            // Done returns to the program.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Back in the picker also returns to the program.
            clock.click(scene, 44f, 349f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun removeItemFromPickerAndSheet() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Open the program picker from the add action under one item.
            clock.click(scene, 44f, 349f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            // Tapping the chosen row's button removes it at once.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val removeRow = scene.nodeByDescription("Убрать: Тяга штанги в наклоне")
            clock.click(scene, removeRow.center().x, removeRow.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertTrue(flow.value.single().items.isEmpty())
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Put the item back and remove it from its sheet.
            actions.replaceStored(listOf(program("Спина", items = listOf(item))))
            clock.render(scene)
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            clock.click(scene, 195f, 800f)
            repeat(10) { clock.render(scene) }

            assertEquals(2, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertTrue(flow.value.single().items.isEmpty())
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun twoQuickChangesAreBothKept() = withLocale(ru) {
        val items = listOf(ProgramItem("i-squat", "squat", 90, 2500, null, null))
        val flow = MutableStateFlow(listOf(program("Спина", items = items)))
        val gate = CompletableDeferred<Unit>()
        // The delivered list stays stale while the writes run: a second change
        // must still see the result of the first one.
        val actions = FakeActions(flow).apply {
            changeGate = gate
            deferDelivery = true
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            // First change: add row from the program picker while the writer is slow.
            clock.click(scene, 44f, 349f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            clock.click(scene, 195f, 795f)
            repeat(3) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)

            // Back to the program; the flow still shows the old items.
            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(listOf("squat"), flow.value.single().items.map { it.exerciseId })

            // Second change: remove squat while the first write is still running.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("squat", state.itemSheet.draft?.exerciseId)
            clock.click(scene, 195f, 800f)
            repeat(3) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)

            // Let both writes finish.
            gate.complete(Unit)
            repeat(20) { clock.render(scene) }
            actions.deliverStored()
            repeat(10) { clock.render(scene) }

            assertEquals(2, actions.changeCalls)
            val saved = flow.value.single().items
            assertEquals(listOf("row"), saved.map { it.exerciseId })
            assertEquals(listOf("row"), actions.stored.single().items.map { it.exerciseId })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyOpensTheCopy() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)

            clock.click(scene, 300f, 738f)
            repeat(20) { clock.render(scene) }

            assertEquals(1, actions.copyCalls)
            assertEquals("Спина, копия", actions.lastCopyName)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(ProgramMenu.NONE, state.menu)
            val copy = flow.value.first { it.name == "Спина, копия" }
            assertEquals(copy.id, state.programId)
            assertFalse(isBackgroundOnly(clock.render(scene)))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deleteProgramReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 793f)
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)

            clock.click(scene, 60f, 728f)
            repeat(20) { clock.render(scene) }

            assertEquals(1, actions.deleteCalls)
            assertTrue(flow.value.isEmpty())
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingSaveShowsMessageAndStays() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow).apply { changeError = IllegalStateException("Save failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            clock.click(scene, 346f, 570f)
            clock.render(scene)
            clock.click(scene, 195f, 739f)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.changeCalls)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.itemSheet.draft)
            assertEquals(90, flow.value.single().items.single().restSeconds)
            assertTrue(
                clock.render(scene).hasMessageBar(),
                "Could not save the changes message is not shown",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyWaitsForDelayedFlowAndLeavesWhenSeenGone() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferCopyEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 738f)
            repeat(30) { clock.render(scene) }

            val copyId = state.programId
            assertNotNull(copyId)
            assertTrue(copyId.startsWith("copy-"))
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "The program is not in the flow yet, only the background is expected",
            )

            // Later the flow catches up with the copy.
            assertNotNull(actions.pendingCopyProgram)
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(copyId, state.programId)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // Once seen, another list value without it throws the user out.
            actions.replaceStored(actions.stored.filterNot { it.id == copyId })
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyStaysThroughListsWithoutItBeforeItAppears() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferCopyEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 738f)
            repeat(10) { clock.render(scene) }
            val copyId = assertNotNull(state.programId)
            assertTrue(copyId.startsWith("copy-"))
            assertEquals(AppScreen.Program, state.screen)

            // Two list values without the copy arrive before the flow catches up.
            val original = flow.value
            flow.value = original + program("Другая")
            flow.value = original
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(copyId, state.programId)
            assertTrue(isBackgroundOnly(clock.render(scene)))

            // The copy appears in the flow.
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // After it was seen, a list without it leads to Home.
            actions.replaceStored(actions.stored.filterNot { it.id == copyId })
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createStaysThroughListsWithoutItBeforeItAppears() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { deferCreateEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(10) { clock.render(scene) }
            val created = assertNotNull(actions.pendingCreateProgram)
            assertEquals(created.id, state.programId)
            assertEquals(AppScreen.Program, state.screen)

            // Two list values without the new program arrive before the flow catches up.
            flow.value = listOf(program("Другая"))
            flow.value = emptyList()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(created.id, state.programId)
            assertTrue(isBackgroundOnly(clock.render(scene)))

            // The new program appears in the flow.
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // After it was seen, a list without it leads to Home.
            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createWaitsForDelayedFlow() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { deferCreateEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(30) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals(AppScreen.Program, state.screen)
            val created = assertNotNull(actions.pendingCreateProgram)
            assertEquals(created.id, state.programId)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "The new program is not in the flow yet, only the background is expected",
            )

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appPickerSheetRu() = screenshots("app-picker-sheet-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle(requireNotNull(Catalog.byId("row")))
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appPickerSheetEn() = screenshots(
        name = "app-picker-sheet-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle(requireNotNull(Catalog.byId("row")))
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appFormItemsRu() = screenshots("app-form-items-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                program.name = "Ноги дома"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(requireNotNull(Catalog.byId(id)))
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appFormItemsEn() = screenshots(
        name = "app-form-items-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                program.name = "Legs at home"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(requireNotNull(Catalog.byId(id)))
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun editProgramRenamesMovesRemovesAddsAndSaves() = withLocale(ru) {
        val items = listOf(
            ProgramItem("i-row", "row", 90, 2500, null, null),
            ProgramItem("i-squat", "squat", 90, 2500, null, null),
        )
        val flow = MutableStateFlow(listOf(program("Спина", items = items)))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("Спина", state.program.name)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            state.program.name = "  Ноги  "
            clock.render(scene)

            val handle = scene.nodes().first { "место 1 из 2" in it.description() }
            handle.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val remove = scene.nodes().first { it.description().endsWith(": убрать") }
            clock.click(scene, remove.center().x, remove.center().y)
            clock.render(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            val addMore = scene.nodeByText("Добавить ещё")
            clock.click(scene, addMore.center().x, addMore.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertFalse(state.pickerForProgram)

            val add = scene.nodes().first { it.description().startsWith("Добавить:") }
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            val addedId = assertNotNull(state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            val addToProgram = scene.nodeByText("Добавить в программу")
            clock.click(scene, addToProgram.center().x, addToProgram.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row", addedId), state.program.items.map { it.exerciseId })
            assertEquals(0, actions.programChangeCalls)

            val done = scene.nodeByText("Готово, выбрано:", prefix = true)
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.Program, state.screen)
            val saved = flow.value.single()
            assertEquals("Ноги", saved.name)
            assertEquals(listOf("row", addedId), saved.items.map { it.exerciseId })
            assertEquals("i-row", saved.items[0].id)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editProgramBackDiscardsDraft() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            state.program.name = "Другое"
            clock.render(scene)
            val remove = scene.nodes().first { it.description().endsWith(": убрать") }
            clock.click(scene, remove.center().x, remove.center().y)
            clock.render(scene)
            assertTrue(state.program.items.isEmpty())

            clock.click(scene, 15f, 34f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(0, actions.programChangeCalls)
            assertEquals("Спина", flow.value.single().name)
            assertEquals(listOf("row"), flow.value.single().items.map { it.exerciseId })
            assertTrue(state.program.items.isEmpty())
            assertEquals("", state.program.name)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addingFromEditPickerWritesNothingBeforeSave() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            state.program.name = "Ноги"
            clock.render(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertFalse(state.pickerForProgram)
            assertFalse(state.editsProgramDirectly)
            assertTrue(scene.nodes().any { it.text() == "Изменить программу" })
            assertTrue(scene.nodes().any { it.text() == "Для программы «Ноги»" })

            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            val addToProgram = scene.nodeByText("Добавить в программу")
            clock.click(scene, addToProgram.center().x, addToProgram.center().y)
            clock.settle(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(0, actions.programChangeCalls)
            assertTrue(actions.changes.isEmpty())
            assertTrue(flow.value.single().items.isEmpty())

            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            // With a blank draft name the picker shows the saved program name.
            state.program.name = "   "
            clock.render(scene)
            val addMore = scene.nodeByText("Добавить ещё")
            clock.click(scene, addMore.center().x, addMore.center().y)
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Спина»" })
            assertEquals(0, actions.programChangeCalls)
            assertTrue(actions.changes.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingEditSaveKeepsDraftAndStays() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow).apply {
            programChangeError = IllegalStateException("Save failed")
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("Ноги", state.program.name)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals("Спина", flow.value.single().name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnEditSaveWritesOnce() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { programChangeGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.EditProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.programChangeCalls)
            assertEquals("Ноги", flow.value.single().name)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appEditProgramRu() = screenshots(
        name = "app-edit-program-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Спина", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Спина")
                openEditProgram(
                    "Спина",
                    ProgramColor(0x1F3FD6),
                    screenshotItems.mapNotNull { it.toDraft(ExerciseLibrary(), ',') },
                )
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appEditProgramEn() = screenshots(
        name = "app-edit-program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Back", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Back")
                openEditProgram(
                    "Back",
                    ProgramColor(0x1F3FD6),
                    screenshotItems.mapNotNull { it.toDraft(ExerciseLibrary(), '.') },
                )
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun scheduleFromProgramScreenIsSavedAndShown() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(state.scheduleForProgram)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Спина»" })

            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)

            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            val expected = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
            assertEquals(1, actions.scheduleCalls)
            assertEquals("id-Спина", actions.schedules.single().first)
            assertEquals(expected, actions.schedules.single().second)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Каждые 3 дня" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateProgramListStillShowsSavedSchedule() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferScheduleDelivery = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            val expected = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(expected, actions.stored.single().schedule)
            assertNull(flow.value.single().schedule)

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Каждые 3 дня" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun scheduleBackWithoutSavingChangesNothing() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)

            clock.click(scene, 15f, 34f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(0, actions.scheduleCalls)
            assertNull(flow.value.single().schedule)
            assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
            assertTrue(scene.nodes().any { "Не задано" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noScheduleSavesNull() = withLocale(ru) {
        val current = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
        val flow = MutableStateFlow(listOf(program("Спина").copy(schedule = current)))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Каждые 3 дня")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Каждые 3 дня" })

            val none = scene.nodeContaining("Без расписания")
            clock.click(scene, none.center().x, none.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.scheduleCalls)
            assertNull(actions.schedules.single().second)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Не задано" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun formKeepsScheduleAfterPickerAndPassesItToCreate() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            state.program.name = "Ноги дома"
            clock.render(scene)

            val placeholder = scene.nodeContaining("По желанию: дни, время, напоминания")
            clock.click(scene, placeholder.center().x, placeholder.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Ноги дома»" })
            assertTrue(scene.nodes().any { it.text() == "Новая программа" })

            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            val expected = assertNotNull(ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule())
            assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.program.schedule)
            scene.nodeContaining("Каждые 3 дня")

            val choose = scene.nodeContaining("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.program.schedule)
            scene.nodeContaining("Каждые 3 дня")

            state.program.name = "Ноги"
            clock.render(scene)
            val create = scene.nodeContaining("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(expected, actions.created.single().schedule)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            clock.settle(scene)

            val row = scene.nodeContaining("Каждые 3 дня")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(expected.toDraft(), state.scheduleEdit.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingScheduleSaveShowsMessageAndStays() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply {
            scheduleError = IllegalStateException("Save failed")
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)
            assertNull(flow.value.single().schedule)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnScheduleSaveWritesOnce() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { scheduleGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.scheduleCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun staleScheduleSaveDoesNotCloseAnotherSchedule() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { scheduleGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val reopened = scene.nodeContaining("Не задано")
            clock.click(scene, reopened.center().x, reopened.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            val secondEdit = state.scheduleEdit.draft
            val secondToken = state.scheduleEdit.id

            gate.complete(Unit)
            repeat(20) { clock.render(scene) }

            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(secondToken, state.scheduleEdit.id)
            assertEquals(secondEdit, state.scheduleEdit.draft)
            assertEquals(1, actions.scheduleCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programDeletedWhileScheduleOpenLeadsHome() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)

            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)
            assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardFromFormPickerAddsEditsAndReturns() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)

            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("row", state.card.id)
            assertFalse(state.card.fromSheet)
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })
            assertTrue(scene.nodes().any { it.text() == "Широчайшие, середина спины" })
            assertTrue(scene.nodes().any { it.text() == "Штанга" })
            assertTrue(scene.nodes().any { it.text() == "Наклонитесь, спина прямая, колени чуть согнуты." })

            // Add opens the item sheet.
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(100, state.program.items.single().restSeconds)
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })

            // The Added row opens the sheet of the saved item.
            val added = scene.nodeContaining("Добавлено")
            clock.click(scene, added.center().x, added.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            // Done returns to the picker.
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardFromProgramPickerAddsAndEdits() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)

            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.pickerForProgram)
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            val saved = flow.value.single().items.single()
            assertEquals("row", saved.exerciseId)
            assertEquals(100, saved.restSeconds)
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })

            // Edit from the card.
            val added = scene.nodeContaining("Добавлено")
            clock.click(scene, added.center().x, added.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(2, actions.changeCalls)
            assertEquals(110, flow.value.single().items.single().restSeconds)
            assertTrue(scene.nodes().any { "Отдых 1:50, шаг 2,5 кг" in it.text() })

            // Done returns to the picker.
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editRestWithWheelsAndCancelKeepsOldValue() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Open the item sheet and tap the rest number.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            val restButton = scene.nodes().first { it.description() == "Отдых 1:30, изменить" }
            clock.click(scene, restButton.center().x, restButton.center().y)
            clock.settle(scene)
            assertTrue(state.itemSheet.restOpen)
            // The item sheet is hidden while the wheels are open.
            assertFalse(scene.nodes().any { it.description() == "Отдых 1:30, изменить" })
            assertTrue(scene.nodes().any { it.text() == "Отдых между подходами" })

            // Turn the seconds wheel by one and confirm.
            val seconds = scene.nodes().first { it.description() == "Секунды" }
            seconds.runAction("Больше на один")
            repeat(20) { clock.render(scene) }
            assertEquals("31", scene.nodes().first { it.description() == "Секунды" }
                .config.valueOrNull(SemanticsProperties.StateDescription))
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertFalse(state.itemSheet.restOpen)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            // Cancel after turning keeps the draft as it was.
            val restButtonAgain = scene.nodes().first { it.description() == "Отдых 1:31, изменить" }
            clock.click(scene, restButtonAgain.center().x, restButtonAgain.center().y)
            clock.settle(scene)
            assertTrue(state.itemSheet.restOpen)
            val secondsAgain = scene.nodes().first { it.description() == "Секунды" }
            secondsAgain.runAction("Больше на один")
            repeat(20) { clock.render(scene) }
            val cancel = scene.nodeByText("Отмена")
            clock.click(scene, cancel.center().x, cancel.center().y)
            clock.settle(scene)
            assertFalse(state.itemSheet.restOpen)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            // Save writes the chosen value into the program.
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertEquals(91, flow.value.single().items.single().restSeconds)
            assertNull(state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun howToFromSheetKeepsEnteredRestAndBackReturnsToSheet() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val how = scene.nodeByText("Как делать")
            clock.click(scene, how.center().x, how.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.card.fromSheet)
            assertEquals("row", state.card.id)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            // The sheet is hidden, the card has no bottom action, and the back title is the program.
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
            assertFalse(scene.nodes().any { it.text() == "Отдых между подходами" })
            assertFalse(scene.nodes().any { it.text() == "Добавить в программу" })
            assertFalse(scene.nodes().any { it.text() == "Добавлено" })
            assertTrue(scene.nodes().any { it.text() == "Спина" })

            // Back leaves the card and shows the sheet with the entered values.
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(state.card.fromSheet)
            assertNull(state.card.id)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(scene.nodes().any { it.text() == "Как делать" })
            assertTrue(scene.nodes().any { it.text() == "1:40" })

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertEquals(100, flow.value.single().items.single().restSeconds)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activitySheetHasNoHowTo() = withLocale(ru) {
        val item = ProgramItem("i-yoga", "yoga", null, null, null, 30)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val yoga = scene.nodeContaining("Йога")
            clock.click(scene, yoga.center().x, yoga.center().y)
            clock.settle(scene)
            assertEquals("yoga", state.itemSheet.draft?.exerciseId)
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardFromActivityPickerShowsTimeAndAdds() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val activities = scene.nodeByText("Занятия")
            clock.click(scene, activities.center().x, activities.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Йога")
            clock.settle(scene)
            val yoga = scene.nodeContaining("Йога")
            clock.click(scene, yoga.center().x, yoga.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("yoga", state.card.id)
            assertTrue(scene.nodes().any { it.text() == "Занятие, по времени" })
            assertFalse(scene.nodes().any { it.text() == "1." })
            assertTrue(scene.nodes().any { it.text() == "Занятия" })

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("yoga", state.itemSheet.draft?.exerciseId)
            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertEquals(listOf("yoga"), state.program.items.map { it.exerciseId })
            assertTrue(scene.nodes().any { "30 минут" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateProgramListOnCardReopensSheetWithSavedValues() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferDelivery = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)
            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertEquals(100, actions.stored.single().items.single().restSeconds)
            assertTrue(flow.value.single().items.isEmpty())

            // The button may still say Add; a second tap keeps the saved values.
            val addAgain = scene.nodeByText("Добавить в программу")
            clock.click(scene, addAgain.center().x, addAgain.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.back()
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programDeletedWhileCardOpenLeadsHome() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            val how = scene.nodeByText("Как делать")
            clock.click(scene, how.center().x, how.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.card.fromSheet)

            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertNull(state.card.id)
            assertFalse(state.card.fromSheet)
            assertFalse(state.canGoBack)
            assertNull(state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    private fun appScene(
        state: AppState,
        flow: MutableStateFlow<List<Program>>,
        actions: FakeActions,
        exercises: FakeExercises,
        settings: Flow<AppSettings> = flowOf(AppSettings()),
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = exercises.flow,
            actions = actions,
            createExercise = exercises::create,
            today = today,
            dark = false,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
            settings = settings,
        )
    }

    @Test
    fun createExerciseFromNewProgramIsOfferedAndStoredInProgram() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(), state.own)

            val move = scene.nodeByDescription("Подтягивания")
            clock.click(scene, move.center().x, move.center().y)
            clock.render(scene)
            state.own = state.own.copy(name = "  Тяга гантели  ")
            clock.render(scene)
            val group = scene.nodeByText("Спина")
            clock.click(scene, group.center().x, group.center().y)
            clock.render(scene)
            val kind = scene.nodeByText("Только повторы")
            clock.click(scene, kind.center().x, kind.center().y)
            clock.render(scene)
            assertEquals("pullup", state.own.move)
            assertEquals(MuscleGroup.BACK, state.own.group)
            assertEquals(SetKind.REPS, state.own.kind)

            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Тяга гантели", created.name)
            clock.settle(scene)
            assertEquals(CatalogSection.EXERCISE, created.section)
            assertEquals(MuscleGroup.BACK, created.group)
            assertEquals(SetKind.REPS, created.kind)
            assertEquals("pullup", created.move)
            assertEquals(ProgramColor.MAIN.first(), created.color)
            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals("", state.query)
            assertEquals(PickerGroup.ALL, state.group)
            assertEquals(CatalogSection.EXERCISE, state.section)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertEquals(ItemKind.REPS, state.itemSheet.draft?.kind)
            assertTrue(state.itemSheet.isNew)
            assertEquals(OwnDraft(), state.own)

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf(id), state.program.items.map { it.exerciseId })

            val done = scene.nodeByText("Готово, выбрано:", prefix = true)
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(scene.nodes().any { "Тяга гантели" in it.text() })

            state.program.name = "Ноги"
            clock.render(scene)
            val createProgram = scene.nodeByText("Создать программу")
            clock.click(scene, createProgram.center().x, createProgram.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals(listOf(id), actions.created.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createExerciseFromProgramPickerStoresItemInProgram() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)

            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            state.own = OwnDraft(name = "Тяга гантели", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            clock.settle(scene)

            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            assertEquals(listOf(id), flow.value.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createActivityFromPicker() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            val activities = scene.nodeByText("Занятия")
            clock.click(scene, activities.center().x, activities.center().y)
            clock.settle(scene)

            val createOwn = scene.scrollUntilText(clock, "Создать своё занятие")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertTrue(state.own.activity)
            assertFalse(scene.nodes().any { it.text() == "Группа мышц" })
            assertTrue(scene.nodes().any { it.text() == "Создать занятие" })

            state.own = state.own.copy(name = "Растяжка")
            clock.render(scene)
            val move = scene.nodeByDescription("Эллипс")
            clock.click(scene, move.center().x, move.center().y)
            clock.render(scene)
            val create = scene.nodeByText("Создать занятие")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            clock.settle(scene)

            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Растяжка", created.name)
            assertEquals(CatalogSection.ACTIVITY, created.section)
            assertNull(created.group)
            assertEquals(SetKind.TIME, created.kind)
            assertEquals("elliptical", created.move)
            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(CatalogSection.ACTIVITY, state.section)
            assertEquals(ItemKind.ACTIVITY, state.itemSheet.draft?.kind)
            assertTrue(state.itemSheet.isNew)
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(listOf(id), state.program.items.map { it.exerciseId })
            assertEquals(ItemKind.ACTIVITY, state.program.items.single().kind)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateLibraryShowsTheSheetAndCancelKeepsExerciseListedFirst() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { deferEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            val id = assertNotNull(exercises.lastId)
            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertFalse(
                scene.nodes().any { it.text() == "Добавить в программу" },
                "The sheet was shown before the library had the exercise",
            )

            exercises.deliver()
            var shown = false
            repeat(20) {
                clock.render(scene)
                if (scene.nodes().any { it.text() == "Добавить в программу" }) shown = true
            }
            assertTrue(shown, "The sheet did not appear when the library delivered the exercise")

            val close = scene.nodeByDescription("Закрыть")
            clock.click(scene, close.center().x, close.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.program.items.isEmpty())

            val ownRow = scene.nodeContaining("Тяга Спина, своё")
            val firstBuiltIn = scene.nodeContaining("Подтягивания")
            assertTrue(
                ownRow.center().y < firstBuiltIn.center().y,
                "The own exercise is not first in the list",
            )
            assertTrue(scene.nodes().any { it.description() == "Добавить: Тяга" })
            assertFalse(scene.nodes().any { it.description() == "Убрать: Тяга" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun backWorksWhileTheSheetWaitsForTheLibrary() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { deferEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(5) { clock.render(scene) }
            assertNotNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            state.back()
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            exercises.deliver()
            repeat(10) { clock.render(scene) }
            assertTrue(scene.nodes().any { it.text() == "Тяга Спина, своё" })
            assertTrue(scene.nodes().any { it.description() == "Добавить: Тяга" })
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateExerciseShowsMessageAndKeepsForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { createError = IllegalStateException("Save failed") }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals("Тяга", state.own.name)
            assertNull(state.itemSheet.draft)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
            assertTrue(scene.nodes().any { it.text() == "Не удалось сохранить упражнение" })

            // The activity variant has its own message.
            state.own = OwnDraft(activity = true, name = "Растяжка")
            clock.render(scene)
            val createActivity = scene.nodeByText("Создать занятие")
            clock.click(scene, createActivity.center().x, createActivity.center().y)
            repeat(3) { clock.render(scene) }
            assertEquals(2, exercises.createCalls)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Не удалось сохранить занятие" })

            // The form stays editable and the save can be repeated.
            exercises.createError = null
            clock.render(scene)
            val retry = scene.nodeByText("Создать занятие")
            clock.click(scene, retry.center().x, retry.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(3, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertNotNull(state.itemSheet.draft)
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnCreateExerciseCreatesOne() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val exercises = FakeExercises().apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            clock.click(scene, create.center().x, create.center().y)
            assertEquals(1, exercises.createCalls, "Double tap created more than one exercise")
            assertEquals(AppScreen.OwnExercise, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Picker) break
            }
            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(exercises.lastId, state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownFormIsEmptyAtTheSecondOpening() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            assertEquals(OwnDraft(), state.own)
            state.own = OwnDraft(
                name = "Черновик",
                move = "row",
                group = MuscleGroup.BACK,
                kind = SetKind.TIME,
                color = ProgramColor.MAIN[3],
            )
            clock.render(scene)
            assertFalse(scene.nodes().any { it.text() == "Например, тяга гантели" })

            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(OwnDraft(), state.own)

            state.openOwn()
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(), state.own)
            assertTrue(scene.nodes().any { it.text() == "Например, тяга гантели" })
            assertFalse(scene.nodes().any { it.text() == "Черновик" })
            assertTrue(scene.nodes().any { it.text() == "Создать упражнение" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownExerciseFromChosenMuscleGroupPresetsAndCreatesWithChangedGroup(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            val chest = scene.nodes().first { it.text() == "Грудь" }
            clock.click(scene, chest.center().x, chest.center().y)
            clock.settle(scene)
            assertEquals(PickerGroup.CHEST, state.group)
            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(group = MuscleGroup.CHEST), state.own)
            val selectedChest = scene.nodes().first {
                it.text() == "Грудь" &&
                    it.config.valueOrNull(SemanticsProperties.Selected) == true
            }
            assertTrue(selectedChest.boundsInRoot.width > 0f)
            val legs = scene.nodeByText("Ноги")
            clock.click(scene, legs.center().x, legs.center().y)
            clock.settle(scene)
            assertEquals(MuscleGroup.LEGS, state.own.group)
            scene.setTextFieldText("Название", "Жим ногами")
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Жим ногами", created.name)
            assertEquals(MuscleGroup.LEGS, created.group)
        } finally {
            scene.closeFrames()
        }
    }

    private val screenshotItems = listOf(
        ProgramItem("i-pullup", "pullup", 120, null, null, null),
        ProgramItem("i-row", "row", 120, 2500, null, null),
        ProgramItem("i-plank", "plank", 60, null, 5, null),
        ProgramItem("i-yoga", "yoga", null, null, null, 30),
    )

    @Test
    fun appProgramRu() = screenshots("app-program-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Спина", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Спина")
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appProgramMenuRu() = screenshots("app-program-menu-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Спина", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Спина")
                openProgramMenu()
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appProgramEn() = screenshots(
        name = "app-program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Back", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Back")
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    private fun ownExercise(
        id: String = "own:1",
        name: String = "Своя тяга",
        section: CatalogSection = CatalogSection.EXERCISE,
        group: MuscleGroup? = MuscleGroup.BACK,
        move: String = if (section == CatalogSection.ACTIVITY) "yoga" else "row",
    ) = CatalogExercise(
        id = id,
        section = section,
        group = group,
        kind = if (section == CatalogSection.ACTIVITY) SetKind.TIME else SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = move,
        nameEn = name,
        nameRu = name,
        synonyms = emptyList(),
        own = true,
    )

    private fun ownPickerScene(
        own: List<CatalogExercise>,
        query: String = "",
        section: CatalogSection = CatalogSection.EXERCISE,
    ): Pair<ImageComposeScene, AppState> {
        val state = AppState().apply {
            openNewProgram()
            openPicker()
            this.query = query
            this.section = section
        }
        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(own)
        val actions = FakeActions(flow)
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        waitForContent(scene, clock)
        return scene to state
    }

    @Test
    fun ownExerciseListedSearchedAddedAndShownOnProgramAndCard() = withLocale(ru) {
        val own = ownExercise()
        val activity = ownExercise(id = "own:2", name = "Дыхание", section = CatalogSection.ACTIVITY, group = null)
        val allOwn = listOf(own, activity)

        val (ruScene, _) = ownPickerScene(allOwn)
        try {
            assertTrue(ruScene.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruScene.closeFrames()
        }
        val (ruSearch, _) = ownPickerScene(allOwn, query = "своя")
        try {
            assertTrue(ruSearch.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruSearch.closeFrames()
        }
        val (ruTypoLayout, _) = ownPickerScene(allOwn, query = "тяга")
        try {
            assertTrue(ruTypoLayout.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruTypoLayout.closeFrames()
        }
        val (ruActivity, _) = ownPickerScene(allOwn, section = CatalogSection.ACTIVITY)
        try {
            assertTrue(ruActivity.nodes().any { it.text() == "Дыхание Занятие, своё" })
        } finally {
            ruActivity.closeFrames()
        }

        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(allOwn)
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            state.openCard(own.id)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Своя тяга" })
            assertTrue(scene.nodes().any { it.text() == "Спина" })
            assertFalse(scene.nodes().any { it.text() == "1." })
            assertFalse(scene.nodes().any { it.text() == "Штанга" })
            state.back()
            clock.settle(scene)

            state.toggle(own)
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(listOf(own.id), state.program.items.map { it.exerciseId })
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(scene.nodes().any { "Своя тяга" in it.text() })

            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(own.id), actions.created.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(scene.nodes().any { "Своя тяга" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun unknownCardIdShowsNothingUntilTheLibraryDeliversIt() = withLocale(ru) {
        val own = ownExercise()
        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(emptyList<CatalogExercise>())
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openNewProgram()
            openPicker()
            openCard(own.id)
        }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(scene.nodes().any { "Своя тяга" in it.text() })

            ownFlow.value = listOf(own)
            var shown = false
            repeat(20) {
                clock.render(scene)
                if (scene.nodes().any { it.text() == "Своя тяга" }) shown = true
            }
            assertTrue(shown, "The card did not appear when the own exercise arrived")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownExerciseFoundAndShownInEnglishInterface() = withLocale(Locale.ENGLISH) {
        val own = ownExercise(name = "My cable row")
        val activity = ownExercise(id = "own:2", name = "Breathing", section = CatalogSection.ACTIVITY, group = null)
        val allOwn = listOf(own, activity)

        val (list, _) = ownPickerScene(allOwn)
        try {
            assertTrue(list.nodes().any { it.text() == "My cable row Back, own" })
        } finally {
            list.closeFrames()
        }
        val (search, _) = ownPickerScene(allOwn, query = "cable")
        try {
            assertTrue(search.nodes().any { it.text() == "My cable row Back, own" })
        } finally {
            search.closeFrames()
        }
        val (activitySearch, _) = ownPickerScene(allOwn, query = "breathing")
        try {
            assertTrue(activitySearch.nodes().any { it.text() == "Breathing Activity, own" })
        } finally {
            activitySearch.closeFrames()
        }
        val (activities, _) = ownPickerScene(allOwn, section = CatalogSection.ACTIVITY)
        try {
            assertTrue(activities.nodes().any { it.text() == "Breathing Activity, own" })
        } finally {
            activities.closeFrames()
        }
    }

    @Test
    fun itemTextsFollowLocale() {
        val row = requireNotNull(Catalog.byId("row"))
        val yoga = requireNotNull(Catalog.byId("yoga"))
        withLocale(Locale.ENGLISH) {
            assertEquals(
                "Rest 1:30, step 2.5 kg",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "No rest timer, step 2.5 kg",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 0)) },
            )
            assertEquals(
                "No rest timer",
                collectText { itemDetails(ItemDraft("pullup", ItemKind.REPS, restSeconds = 0)) },
            )
            assertEquals(
                "30 minutes",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Back, barbell", collectText { catalogDetails(row, "", "en") })
            assertEquals("Activity, by time", collectText { catalogDetails(yoga, "", "en") })
            val own = ownExercise()
            val ownActivity = ownExercise(id = "own:2", name = "Breathing", section = CatalogSection.ACTIVITY, group = null)
            assertEquals("Back, own", collectText { catalogDetails(own, "", "en") })
            assertEquals("Activity, own", collectText { catalogDetails(ownActivity, "", "en") })
        }
        withLocale(ru) {
            assertEquals(
                "Отдых 1:30, шаг 2,5 кг",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "Без таймера отдыха, шаг 2,5 кг",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 0)) },
            )
            assertEquals(
                "Без таймера отдыха",
                collectText { itemDetails(ItemDraft("pullup", ItemKind.REPS, restSeconds = 0)) },
            )
            assertEquals(
                "30 минут",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Спина, штанга", collectText { catalogDetails(row, "", "ru") })
            assertEquals("Занятие, по времени", collectText { catalogDetails(yoga, "", "ru") })
            val own = ownExercise()
            val ownActivity = ownExercise(id = "own:2", name = "Дыхание", section = CatalogSection.ACTIVITY, group = null)
            assertEquals("Спина, своё", collectText { catalogDetails(own, "", "ru") })
            assertEquals("Занятие, своё", collectText { catalogDetails(ownActivity, "", "ru") })
            assertEquals(
                "Bent-over barbell row",
                collectText { catalogDetails(row, "row", "ru") },
            )
        }
    }

    private class FakeWorkoutActions(
        val workoutFlow: MutableStateFlow<Workout?> = MutableStateFlow(null),
        val notesFlow: MutableStateFlow<Map<String, String>> = MutableStateFlow(emptyMap()),
    ) : WorkoutActions {
        var startCalls = 0
        var startGate: CompletableDeferred<Unit>? = null
        var startError: Exception? = null
        var startId = "w1"
        var deferStartEmit = false
        var startedProgram: String? = null
        var newWorkout: ((String, String) -> Workout)? = null

        var now: Instant = Instant.parse("2026-12-24T18:24:00Z")
        var deferEmits = false
        private var pending: Workout? = null
        private var nextSet = 0

        private fun current(): Workout? = pending ?: workoutFlow.value

        private fun publish(workout: Workout?) {
            if (deferEmits) {
                pending = workout
            } else {
                pending = null
                workoutFlow.value = workout
            }
        }

        fun deliver() {
            val value = pending ?: return
            pending = null
            workoutFlow.value = value
        }

        override suspend fun start(programId: String): String {
            startCalls += 1
            startGate?.await()
            startError?.let { throw it }
            startedProgram = programId
            if (!deferStartEmit) {
                workoutFlow.value = newWorkout?.invoke(startId, programId) ?: Workout(
                    id = startId,
                    programId = programId,
                    name = "Ноги",
                    color = ProgramColor.MAIN.first(),
                    startedAt = Instant.parse("2026-12-24T18:00:00Z"),
                    note = "",
                    rest = RestTimer(),
                    items = emptyList(),
                )
            }
            return startId
        }

        var finishCalls = 0
        var finishGate: CompletableDeferred<Unit>? = null
        var finishError: Exception? = null
        var finishedWorkout: Workout? = null
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(null)
        val bestFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
        var clearBeforeFinishGate = false
        val callOrder = mutableListOf<String>()

        fun finishedWorkout(id: String): Flow<FinishedWorkout?> =
            finishedFlow.map { finished -> finished?.takeIf { it.id == id } }

        fun bestBefore(id: String): Flow<Map<String, Int>> = bestFlow

        override suspend fun finish(id: String) {
            finishCalls += 1
            val running = current()?.takeIf { it.id == id }
            if (clearBeforeFinishGate && running != null) {
                pending = null
                workoutFlow.value = null
            }
            finishGate?.await()
            finishError?.let { throw it }
            if (running != null) {
                val items = running.items.map { item ->
                    val timer = item.timer
                    if (timer != null) {
                        val values = timer.values(now)
                        val updatedTimer = item.copy(timer = null)
                        if (values != null) {
                            val set = WorkoutSet("set-${nextSet++}", normalized(timer.kind, values), timer.warmUp)
                            updatedTimer.copy(sets = item.sets + set, done = false)
                        } else {
                            updatedTimer
                        }
                    } else {
                        val paused = item.activity.pause(now)
                        val seconds = paused.accumulatedSeconds.coerceIn(0, SetValues.MAX_SECONDS)
                        if (seconds >= 1) {
                            val existing = item.sets.firstOrNull()
                            val setId = existing?.id ?: "set-${nextSet++}"
                            val set = WorkoutSet(setId, SetValues(seconds = seconds), warmUp = false)
                            val sets = if (existing != null) {
                                item.sets.map { if (it.id == existing.id) set else it }
                            } else {
                                item.sets + set
                            }
                            item.copy(sets = sets, done = true, activity = ActivityTimer(seconds, null))
                        } else {
                            item
                        }
                    }
                }
                finishedWorkout = running.copy(items = items)
                finishedFlow.value = FinishedWorkout(
                    id = running.id,
                    programId = running.programId,
                    name = running.name,
                    color = running.color,
                    startedAt = running.startedAt,
                    finishedAt = maxOf(now, running.startedAt),
                    offset = UtcOffset(seconds = 10_800),
                    note = running.note,
                    items = items,
                )
                pending = null
                workoutFlow.value = null
            }
            callOrder += "finish"
        }

        var cancelCalls = 0
        var cancelGate: CompletableDeferred<Unit>? = null
        var cancelError: Exception? = null

        override suspend fun cancel(id: String) {
            cancelCalls += 1
            cancelGate?.await()
            cancelError?.let { throw it }
            if (workoutFlow.value?.id == id) {
                pending = null
                workoutFlow.value = null
            }
        }

        var logCalls = 0
        var logGate: CompletableDeferred<Unit>? = null
        var logError: Exception? = null

        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String {
            logCalls += 1
            logGate?.await()
            logError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            val setId = "set-${nextSet++}"
            val set = WorkoutSet(id = setId, values = normalized(kind, values), warmUp = warmUp)
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(sets = it.sets + set, done = false) else it
                    },
                    rest = RestTimer().start(now, item.restSeconds ?: 0),
                ),
            )
            return setId
        }

        var correctCalls = 0
        var correctGate: CompletableDeferred<Unit>? = null
        var correctError: Exception? = null

        override suspend fun correctSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) {
            correctCalls += 1
            correctGate?.await()
            correctError?.let { throw it }
            callOrder += "correct"
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            var found = false
            val items = workout.items.map { item ->
                val sets = item.sets.map { set ->
                    if (set.id == setId) {
                        found = true
                        set.copy(values = normalized(kind, values), warmUp = warmUp)
                    } else {
                        set
                    }
                }
                if (sets != item.sets) {
                    item.copy(
                        sets = sets,
                        done = if (sets.any { !it.warmUp }) item.done else false,
                    )
                } else {
                    item
                }
            }
            if (!found) throw IllegalArgumentException("No set $setId")
            publish(workout.copy(items = items))
        }

        var doneCalls = 0
        var doneGate: CompletableDeferred<Unit>? = null
        var doneError: Exception? = null

        override suspend fun setDone(itemId: String, done: Boolean) {
            doneCalls += 1
            doneGate?.await()
            doneError?.let { throw it }
            callOrder += "done"
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (done && item.sets.none { !it.warmUp }) {
                throw IllegalArgumentException("No working sets")
            }
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(done = done) else it
                    },
                ),
            )
        }

        var extendCalls = 0
        var extendError: Exception? = null
        var extendSeconds: Int = RestTimer.DEFAULT_EXTEND_SECONDS

        override suspend fun extendRest(workoutId: String) {
            extendCalls += 1
            extendError?.let { throw it }
            val workout = current()?.takeIf { it.id == workoutId }
                ?: throw IllegalArgumentException("No running workout $workoutId")
            val rest = workout.rest
            val endsAt = rest.endsAt
            if (endsAt != null && rest.isRunning(now)) {
                publish(workout.copy(rest = rest.extend(extendSeconds)))
            }
        }

        var skipCalls = 0
        var skipError: Exception? = null

        override suspend fun skipRest(workoutId: String) {
            skipCalls += 1
            skipError?.let { throw it }
            callOrder += "skipRest"
            val workout = current()?.takeIf { it.id == workoutId }
                ?: throw IllegalArgumentException("No running workout $workoutId")
            publish(workout.copy(rest = RestTimer(null)))
        }

        var deleteCalls = 0
        var deleteGate: CompletableDeferred<Unit>? = null
        var deleteError: Exception? = null

        override suspend fun deleteSet(setId: String) {
            deleteCalls += 1
            deleteGate?.await()
            deleteError?.let { throw it }
            callOrder += "delete"
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            var found = false
            val items = workout.items.map { item ->
                val sets = item.sets.filterNot { it.id == setId }
                if (sets.size != item.sets.size) found = true
                if (sets != item.sets) {
                    item.copy(sets = sets, done = if (sets.any { !it.warmUp }) item.done else false)
                } else {
                    item
                }
            }
            if (!found) throw IllegalArgumentException("No set $setId")
            publish(workout.copy(items = items))
        }

        var startTimerCalls = 0
        var startTimerGate: CompletableDeferred<Unit>? = null
        var startTimerError: Exception? = null

        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) {
            startTimerCalls += 1
            startTimerGate?.await()
            startTimerError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer != null) return
            val timer = SetTimer.start(
                now = now,
                prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
                goalSeconds = goalSeconds,
                meters = meters,
                warmUp = warmUp,
            )
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(timer = timer) else it
                    },
                    rest = RestTimer(null),
                ),
            )
        }

        var skipPrepCalls = 0
        var skipPrepGate: CompletableDeferred<Unit>? = null
        var skipPrepError: Exception? = null

        override suspend fun skipTimerPrep(itemId: String) {
            skipPrepCalls += 1
            skipPrepGate?.await()
            skipPrepError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            val timer = item.timer ?: return
            val skipped = timer.skipPrep(now)
            if (skipped != timer) {
                publish(
                    workout.copy(
                        items = workout.items.map {
                            if (it.id == itemId) it.copy(timer = skipped) else it
                        },
                    ),
                )
            }
        }

        var cancelTimerCalls = 0
        var cancelTimerGate: CompletableDeferred<Unit>? = null
        var cancelTimerError: Exception? = null

        override suspend fun cancelTimer(itemId: String) {
            cancelTimerCalls += 1
            cancelTimerGate?.await()
            cancelTimerError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer == null) return
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(timer = null) else it
                    },
                ),
            )
        }

        var stopTimerCalls = 0
        var stopTimerGate: CompletableDeferred<Unit>? = null
        var stopTimerError: Exception? = null

        override suspend fun stopTimer(itemId: String): WorkoutSet? {
            stopTimerCalls += 1
            stopTimerGate?.await()
            stopTimerError?.let { throw it }
            callOrder += "stop"
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            val timer = item.timer ?: return null
            val values = timer.values(now) ?: return null
            val setId = "set-${nextSet++}"
            val set = WorkoutSet(
                id = setId,
                values = normalized(timer.kind, values),
                warmUp = timer.warmUp,
            )
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) {
                            it.copy(sets = it.sets + set, done = false, timer = null)
                        } else {
                            it
                        }
                    },
                    rest = RestTimer().start(now, item.restSeconds ?: 0),
                ),
            )
            return set
        }

        var setPrepCalls = 0
        var setPrepGate: CompletableDeferred<Unit>? = null
        var setPrepError: Exception? = null
        val savedPreps = mutableListOf<Pair<String, Int>>()

        override suspend fun setPrep(itemId: String, seconds: Int) {
            setPrepCalls += 1
            setPrepGate?.await()
            setPrepError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            savedPreps += itemId to seconds
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(prepSeconds = seconds) else it
                    },
                ),
            )
        }

        var noteCalls = 0
        var noteGate: CompletableDeferred<Unit>? = null
        var noteError: Exception? = null
        val savedNotes = mutableListOf<Pair<String, String>>()

        override suspend fun setExerciseNote(exerciseId: String, note: String) {
            noteCalls += 1
            noteGate?.await()
            noteError?.let { throw it }
            savedNotes += exerciseId to note
            val map = notesFlow.value.toMutableMap()
            if (note.isBlank()) map.remove(exerciseId) else map[exerciseId] = note
            notesFlow.value = map
        }

        var startActivityCalls = 0
        var startActivityGate: CompletableDeferred<Unit>? = null
        var startActivityError: Exception? = null

        override suspend fun startActivity(itemId: String) {
            startActivityCalls += 1
            startActivityGate?.await()
            startActivityError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
            if (item.activity.isRunning) return
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) {
                            it.copy(activity = it.activity.start(now), done = false)
                        } else {
                            it
                        }
                    },
                    rest = RestTimer(null),
                ),
            )
        }

        var pauseActivityCalls = 0
        var pauseActivityGate: CompletableDeferred<Unit>? = null
        var pauseActivityError: Exception? = null

        override suspend fun pauseActivity(itemId: String) {
            pauseActivityCalls += 1
            pauseActivityGate?.await()
            pauseActivityError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) {
                            it.copy(activity = it.activity.pause(now))
                        } else {
                            it
                        }
                    },
                ),
            )
        }

        var addActivityCalls = 0
        var addActivityGate: CompletableDeferred<Unit>? = null
        var addActivityError: Exception? = null
        val addedMinutes = mutableListOf<Pair<String, Int>>()

        override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
            addActivityCalls += 1
            addActivityGate?.await()
            addActivityError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
            addedMinutes += itemId to minutes
            val added = item.activity.addMinutes(minutes, now).let { timer ->
                timer.copy(accumulatedSeconds = minOf(timer.accumulatedSeconds, SetValues.MAX_SECONDS))
            }
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(activity = added, done = false) else it
                    },
                ),
            )
        }

        var logActivityCalls = 0
        var logActivityGate: CompletableDeferred<Unit>? = null
        var logActivityError: Exception? = null

        override suspend fun logActivity(itemId: String): WorkoutSet? {
            logActivityCalls += 1
            logActivityGate?.await()
            logActivityError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
            val paused = item.activity.pause(now)
            val seconds = paused.accumulatedSeconds.coerceIn(0, SetValues.MAX_SECONDS)
            if (seconds < 1) return null
            val existing = item.sets.firstOrNull()
            val setId = existing?.id ?: "set-${nextSet++}"
            val set = WorkoutSet(
                id = setId,
                values = SetValues(seconds = seconds),
                warmUp = false,
            )
            val sets = if (existing != null) {
                item.sets.map { if (it.id == existing.id) set else it }
            } else {
                item.sets + set
            }
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) {
                            it.copy(
                                activity = ActivityTimer(seconds, null),
                                sets = sets,
                                done = true,
                            )
                        } else {
                            it
                        }
                    },
                ),
            )
            return set
        }

        private fun normalized(kind: SetKind, values: SetValues): SetValues = when (kind) {
            SetKind.WEIGHT_REPS -> SetValues(weightGrams = values.weightGrams, reps = values.reps)
            SetKind.REPS -> SetValues(reps = values.reps)
            SetKind.TIME -> SetValues(seconds = values.seconds)
            SetKind.DISTANCE_TIME -> SetValues(seconds = values.seconds, meters = values.meters)
        }

        override suspend fun setStart(workoutId: String, at: Instant) {
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            if (workout.id != workoutId) throw IllegalArgumentException("No running workout $workoutId")
            if (at > now) throw IllegalArgumentException("The start cannot be in the future")
            publish(workout.copy(startedAt = at))
        }

        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String = error("Not used")

        override suspend fun removeItem(itemId: String) {
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            if (item.sets.isNotEmpty()) throw IllegalStateException("Item has sets")
            publish(workout.copy(items = workout.items.filterNot { it.id == itemId }))
        }

        override suspend fun moveItem(itemId: String, toIndex: Int) {
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val items = workout.items.toMutableList()
            val from = items.indexOfFirst { it.id == itemId }
            if (from < 0) throw IllegalArgumentException("No item $itemId")
            val item = items.removeAt(from)
            items.add(toIndex.coerceIn(0, items.size), item)
            publish(workout.copy(items = items))
        }

        val savedWorkoutNotes = mutableListOf<Pair<String, String>>()

        override suspend fun setNote(workoutId: String, note: String) {
            savedWorkoutNotes += workoutId to note
            val finished = finishedFlow.value
            if (finished?.id == workoutId) {
                finishedFlow.value = finished.copy(note = note.trim())
                return
            }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            if (workout.id != workoutId) throw IllegalArgumentException("No running workout $workoutId")
            publish(workout.copy(note = note.trim()))
        }

        var deleteFinishedCalls = 0
        var deleteFinishedGate: CompletableDeferred<Unit>? = null

        override suspend fun deleteFinished(id: String) {
            deleteFinishedCalls += 1
            deleteFinishedGate?.await()
            val finished = finishedFlow.value
            if (finished?.id == id) {
                finishedFlow.value = null
            }
        }

        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) =
            error("Not used")

        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
            error("Not used")

        override suspend fun addFinishedSet(
            itemId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ): String = error("Not used")

        override suspend fun correctFinishedSet(
            setId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ) = error("Not used")

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) =
            error("Not used")

        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }

    private val workoutNow = Instant.parse("2026-12-24T18:24:00Z")

    private fun fakeWorkout(
        id: String = "w1",
        programId: String? = null,
        name: String = "Ноги",
        items: List<WorkoutItem> = emptyList(),
        notifyDuring: Boolean? = null,
    ) = Workout(
        id = id,
        programId = programId,
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = Instant.parse("2026-12-24T18:00:00Z"),
        note = "",
        rest = RestTimer(),
        items = items,
        notifyDuring = notifyDuring,
    )

    private fun fakeFinished(
        id: String = "w1",
        programId: String? = null,
        name: String = "Ноги",
        note: String = "",
        items: List<WorkoutItem> = emptyList(),
        finishedAt: Instant = workoutNow,
    ) = FinishedWorkout(
        id = id,
        programId = programId,
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = Instant.parse("2026-12-24T18:00:00Z"),
        finishedAt = finishedAt,
        offset = UtcOffset(seconds = 10_800),
        note = note,
        items = items,
    )

    private fun fakeWorkoutItem(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
        done: Boolean = false,
        restSeconds: Int? = null,
        weightStepGrams: Int? = null,
        last: LastResult? = null,
        prepSeconds: Int? = null,
        timer: SetTimer? = null,
        plannedMinutes: Int? = null,
        activity: ActivityTimer = ActivityTimer(),
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = restSeconds,
        weightStepGrams = weightStepGrams,
        prepSeconds = prepSeconds,
        plannedMinutes = plannedMinutes,
        done = done,
        sets = sets,
        last = last,
        timer = timer,
        activity = activity,
    )

    private fun fakeWeightSet(id: String, grams: Int, reps: Int) = WorkoutSet(
        id = id,
        values = SetValues(weightGrams = grams, reps = reps),
        warmUp = false,
    )

    private fun clickNode(scene: ImageComposeScene, clock: Clock, node: SemanticsNode) {
        val center = node.center()
        clock.click(scene, center.x, center.y)
    }

    private fun scrollSlotsLeft(scene: ImageComposeScene, clock: Clock, anchor: Offset) {
        repeat(30) {
            scene.sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = anchor,
                scrollDelta = Offset(-40f, 0f),
            )
            clock.render(scene)
        }
    }

    private fun waitUntil(clock: Clock, scene: ImageComposeScene, condition: () -> Boolean) {
        repeat(30) {
            if (condition()) return
            clock.render(scene)
        }
        assertTrue(condition(), "Condition did not become true")
    }

    @Test
    fun startFromProgramOpensWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value.single().id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку" })
            assertFalse(scene.nodes().any { it.text() == "Завершить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Ноги" })
            assertTrue(
                scene.nodes().any { it.text() == "Тренировки" },
                "Workout header must name the screen that back opens",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnStartStartsOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val startNode = scene.nodeByText("Начать тренировку")

            clickNode(scene, clock, startNode)
            clickNode(scene, clock, startNode)
            assertEquals(1, workoutActions.startCalls, "Double tap started more than one workout")
            assertEquals(AppScreen.Program, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startErrorShowsMessageAndStaysOnProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startError = IllegalStateException("Start failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Start error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun homePlayButtonStartsWorkoutWithoutOpeningProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value.single().id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
            assertNull(state.programId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnHomePlayStartsOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            val play = scene.nodeByDescription("Ноги: начать тренировку")
            clickNode(scene, clock, play)
            clickNode(scene, clock, play)
            assertEquals(1, workoutActions.startCalls, "Double tap started more than one workout")
            assertEquals(AppScreen.Home, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapsOnTwoHomeCardsStartOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null))),
                program("Спина", items = listOf(ProgramItem("i-squat", "squat", null, null, null, null))),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            assertEquals(1, workoutActions.startCalls, "Two cards started more than one workout")
            assertEquals(AppScreen.Home, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value[0].id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingHomeStartShowsMessageAndStaysOnHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startError = IllegalStateException("Start failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Start error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapOnHomeCardStillOpensProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(flow.value.single().id, state.programId)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noPlayButtonWhileWorkoutRuns() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)

            assertTrue(scene.nodes().any { it.description() == "Ноги: начать тренировку" }.not(), "Play button shown while a workout runs")
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateWorkoutFlowShowsNothingUntilItArrives() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { deferStartEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }

            assertEquals("w1", state.workoutId)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "Workout screen must show nothing while the workout flow is late",
            )

            val programId = flow.value.single().id
            workoutActions.workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = programId,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Workout, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun backToHomeAndResumeWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null))),
                program("Спина"),
            ),
        )
        val actions = FakeActions(flow)
        val legsId = flow.value[0].id
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(
                        fakeWorkoutItem(
                            "i-row",
                            "row",
                            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                            done = true,
                        ),
                    ),
                )
            }
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }

            state.back()
            clock.settle(scene)

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertFalse(state.canGoBack)
            val homeTexts = scene.nodes().map { it.text() }.filter { it.isNotEmpty() }
            assertTrue(
                homeTexts.any { it.startsWith("Идёт") },
                "Running minutes are missing: $homeTexts",
            )
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт" }, "Running program card status is missing")
            assertNotNull(flow.value.firstOrNull { it.id == legsId })

            clickNode(scene, clock, scene.nodeContaining("Продолжить тренировку"))
            clock.settle(scene)

            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishOnceLeadsToSummaryAndDoneGoesHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            finishGate = gate
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            val finishNode = scene.nodeByText("Завершить тренировку")

            clickNode(scene, clock, finishNode)
            clickNode(scene, clock, finishNode)
            assertEquals(1, workoutActions.finishCalls, "Double tap finished more than once")
            assertEquals(AppScreen.Workout, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Что сделано" } &&
                    scene.nodes().any { it.text() == "Готово" }
            }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.finishCalls)
            assertNull(state.workoutId)
            assertEquals("w1", state.summaryWorkoutId)
            val texts = scene.nodes().map { it.text() }
            assertTrue("24 декабря, тренировка завершена" in texts)
            assertTrue("Ноги" in texts)
            assertTrue("1" in texts)
            assertTrue("подход" in texts)
            assertTrue("480" in texts)
            assertTrue("кг поднято" in texts)
            assertTrue("24" in texts)
            assertTrue("минуты" in texts)
            assertTrue("Тяга штанги в наклоне" in texts)
            assertTrue("60×8" in texts)
            assertTrue("Тренировка сохранена" !in texts, "Saved message is no longer shown")

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertNull(state.summaryWorkoutId)
            assertFalse(scene.nodes().any { it.text() == "Завершить тренировку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutGoneDuringFinishKeepsScreenUntilSummary() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            finishGate = gate
            clearBeforeFinishGate = true
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertTrue(
                scene.nodes().any { it.text().contains("Тяга штанги в наклоне") },
                "The workout content is missing before finishing",
            )
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))

            // The workout flow delivers null while finish() is still suspended.
            assertNull(workoutActions.workoutFlow.value)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                scene.nodes().any { it.text().contains("Тяга штанги в наклоне") },
                "The workout content disappeared while finishing",
            )
            assertNull(state.summaryWorkoutId)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(AppScreen.Summary, state.screen)
            assertEquals("w1", state.summaryWorkoutId)

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryBackAndDoneLeadHome() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(listOf("Home", "Home/Summary:w1"), state.screenPaths)

            // Back leaves the summary for Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.summaryWorkoutId)
            assertFalse(state.canGoBack)

            // Done does the same.
            state.openSummary("w1")
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertNull(state.summaryWorkoutId)
            assertFalse(scene.nodes().any { it.text() == "Завершить тренировку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryRestoresWithNoteSheet() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(note = "Старое", items = listOf(item))
        }
        val state = AppState().apply {
            openSummary("w1")
            openSummaryNote("Старое")
            summaryNoteDraft = "Черновик"
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Summary, restored.screen)
        assertEquals("w1", restored.summaryWorkoutId)
        assertTrue(restored.summaryNoteOpen)
        assertEquals("Черновик", restored.summaryNoteDraft)
        assertEquals("Home/Summary:w1", restored.screenPaths.last())

        val (scene, clock) = openLogScene(restored, workoutActions)
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Summary, restored.screen)
            assertTrue(scene.nodes().any { it.text() == "Заметка к тренировке" })
            assertEquals("Черновик", scene.textFieldText("Заметка к тренировке"))

            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.isNotEmpty() }
            clock.settle(scene)
            assertEquals("w1" to "Черновик", workoutActions.savedWorkoutNotes.single())
            assertFalse(restored.summaryNoteOpen)
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Черновик" && it.boundsInRoot.height > 0f }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryShowsNothingWhileLoadingAndGoesHomeWhenMissing() = withLocale(ru) {
        val finishedFlow = MutableSharedFlow<FinishedWorkout?>(replay = 1)
        val bestFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
        val programsFlow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(programsFlow)
        val state = AppState().apply { openSummary("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programsFlow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = { workoutNow },
                finishedWorkout = { finishedFlow },
                bestBefore = { bestFlow },
            )
        }
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "Summary must show nothing while it loads",
            )

            val finished = fakeFinished(
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
            finishedFlow.tryEmit(finished)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })

            finishedFlow.tryEmit(null)
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertNull(state.summaryWorkoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryNoteEditsSaveOnSaveAndBack() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(note = "Старое", items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка Старое" } }
            clickNode(scene, clock, scene.nodeByText("Заметка Старое"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            assertEquals("Старое", scene.textFieldText("Заметка к тренировке"))

            scene.setTextFieldText("Заметка к тренировке", "  Новая заметка  ")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.size == 1 }
            assertEquals("w1" to "Новая заметка", workoutActions.savedWorkoutNotes[0])
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Новая заметка" && it.boundsInRoot.height > 0f }
            }
            assertFalse(state.summaryNoteOpen)
            clock.settle(scene)

            // Back closes the sheet and saves the edit too.
            clickNode(scene, clock, scene.nodeByText("Заметка Новая заметка"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            scene.setTextFieldText("Заметка к тренировке", "Через назад")
            clock.render(scene)
            state.back()
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.size == 2 }
            assertEquals("w1" to "Через назад", workoutActions.savedWorkoutNotes[1])
            assertEquals(AppScreen.Summary, state.screen)
            assertFalse(state.summaryNoteOpen)
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Через назад" && it.boundsInRoot.height > 0f }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryEmptyNoteShowsPlaceholder() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка Нет" } }
            clickNode(scene, clock, scene.nodeByText("Заметка Нет"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == "Как прошла тренировка" })
            assertEquals("", scene.textFieldText("Заметка к тренировке"))
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(workoutActions.savedWorkoutNotes.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryShowsRecordsFromEarlierBest() = withLocale(ru) {
        val items = listOf(
            fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 62_500, 5))),
            fakeWorkoutItem(
                "i-plank",
                "plank",
                sets = listOf(WorkoutSet("s2", SetValues(seconds = 80), warmUp = false)),
            ),
        )
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = items)
            bestFlow.value = mapOf("row" to 60_000, "plank" to 75)
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Новые рекорды" } }
            val texts = scene.nodes().map { it.text() }
            val rowRecord = texts.indexOf("Тяга штанги в наклоне: 62,5\u00A0кг, было 60")
            val plankRecord = texts.indexOf("Планка: 1:20, было 1:15")
            assertTrue(rowRecord >= 0, "Row record is missing: $texts")
            assertTrue(plankRecord > rowRecord, "Records are missing or out of order: $texts")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishErrorShowsMessageAndStays() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            finishError = IllegalStateException("Finish failed")
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.finishCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Save changes error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutThroughMenu() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка «Ноги»" })
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку?" })
            assertTrue(scene.nodes().any { it.text() == "Удалить подходы и выйти" })

            clickNode(scene, clock, scene.nodeByText("Удалить подходы и выйти"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutWithoutSetsCancelsAtOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapCancelWorkoutWithoutSetsCancelsOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            cancelGate = gate
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            val cancel = scene.nodeByText("Отменить тренировку")
            clickNode(scene, clock, cancel)
            clickNode(scene, clock, cancel)
            assertEquals(1, workoutActions.cancelCalls, "Double tap cancelled more than once")
            assertEquals(AppScreen.Workout, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutErrorKeepsWorkoutAndShowsMessage() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            cancelError = IllegalStateException("Cancel failed")
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Cancel error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pendingSetLateDeliveryShowsFinishAndMenuAsks() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, 2500, null, null)))),
        )
        val actions = FakeActions(flow)
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(item),
            )
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(3) { clock.render(scene) }
            assertEquals(emptyList(), workoutActions.workoutFlow.value?.items?.single()?.sets)

            // Back to the workout: the pending set shows as a set, not as an empty workout.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Завершить тренировку" })
            assertFalse(scene.nodes().any { it.text() == "Отменить тренировку" })

            // Cancelling through the menu asks instead of cancelling at once.
            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку?" })
            assertEquals(0, workoutActions.cancelCalls)

            // Even if it is confirmed, nothing is lost while the set is pending.
            workoutActions.deferEmits = false
            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutDisappearingReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)

            workoutActions.workoutFlow.value = null
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningOtherProgramShowsHintAndContinuesItsWorkout() = withLocale(ru) {
        val legs = program("Ноги", items = listOf(ProgramItem("i1", "row", null, null, null, null)))
        val back = program("Спина", items = listOf(ProgramItem("i2", "row", null, null, null, null)))
        val flow = MutableStateFlow(listOf(legs, back))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = back.id,
                name = "Спина",
                items = listOf(fakeWorkoutItem("i2", "row")),
            )
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.openProgram(legs.id)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(
                scene.nodes().any { it.text() == "Сейчас идёт «Спина», сначала завершите её" },
                "Running other hint is missing",
            )
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun emptyProgramStillContinuesRunningWorkout() = withLocale(ru) {
        val legs = program("Ноги", items = listOf(ProgramItem("i1", "row", null, null, null, null)))
        val empty = program("Спина")
        val flow = MutableStateFlow(listOf(legs, empty))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = legs.id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i1", "row")),
            )
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.openProgram(legs.id)
            clock.settle(scene)

            actions.replaceStored(listOf(legs.copy(items = emptyList()), empty))
            repeat(5) { clock.render(scene) }

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Тренировка по этой программе уже идёт" })
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals("w1", state.workoutId)

            state.back()
            clock.settle(scene)
            state.openProgram(empty.id)
            clock.settle(scene)

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт «Ноги», сначала завершите её" })
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals("w1", state.workoutId)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    private fun openCardNoteSheet(scene: ImageComposeScene, clock: Clock) {
        val node = scene.nodes().firstOrNull { it.text().contains("Моя заметка") }
            ?: scene.nodeByText("Добавить заметку")
        clickNode(scene, clock, node)
        waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка к упражнению" } }
        clock.settle(scene)
    }

    private fun saveCardNote(scene: ImageComposeScene, clock: Clock, text: String) {
        scene.setTextFieldText("Заметка к упражнению", text)
        clock.render(scene)
        clickNode(scene, clock, scene.nodeByText("Сохранить"))
        clock.settle(scene)
    }

    private fun hasCardNote(scene: ImageComposeScene, note: String): Boolean =
        scene.nodes().any { node ->
            node.text().contains("Моя заметка") && node.text().contains(note)
        }

    @Test
    fun cardNoteAddedChangedDeletedUnchangedBackOutsideAndError(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            waitForContent(scene, clock)
            state.openProgram(flow.value.single().id)
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openCard("row")
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            // No note: the add action is shown.
            scene.nodeByText("Добавить заметку")
            assertFalse(scene.nodes().any { it.text().contains("Моя заметка") })

            // A new note is trimmed and shown on the card.
            openCardNoteSheet(scene, clock)
            assertTrue(state.card.noteOpen)
            assertEquals("Заметка к упражнению", scene.nodeByText("Заметка к упражнению").text())
            // The card behind the sheet is hidden from semantics.
            assertFalse(scene.nodes().any { it.text() == "Добавить заметку" })
            assertFalse(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            saveCardNote(scene, clock, "  Локти ближе\nк корпусу  ")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals(listOf("row" to "Локти ближе\nк корпусу"), workoutActions.savedNotes)
            assertFalse(state.card.noteOpen)
            assertTrue(hasCardNote(scene, "Локти ближе\nк корпусу"))
            assertFalse(scene.nodes().any { it.text() == "Добавить заметку" })

            // Changing the note keeps one write per closing.
            openCardNoteSheet(scene, clock)
            assertEquals("Локти ближе\nк корпусу", scene.textFieldText("Заметка к упражнению"))
            saveCardNote(scene, clock, "Спина прямо")
            waitUntil(clock, scene) { workoutActions.noteCalls == 2 }
            clock.settle(scene)
            assertEquals("row" to "Спина прямо", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Спина прямо"))

            // Back closes only the sheet and saves the draft.
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Через назад")
            clock.render(scene)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            waitUntil(clock, scene) { workoutActions.noteCalls == 3 }
            clock.settle(scene)
            assertEquals("row" to "Через назад", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Через назад"))

            // A tap outside the sheet saves too.
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Снаружи")
            clock.render(scene)
            clock.click(scene, 195f, 60f)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            waitUntil(clock, scene) { workoutActions.noteCalls == 4 }
            clock.settle(scene)
            assertEquals("row" to "Снаружи", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Снаружи"))

            // An unchanged text writes nothing.
            openCardNoteSheet(scene, clock)
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            clock.settle(scene)
            repeat(35) { clock.render(scene) }
            assertEquals(4, workoutActions.noteCalls)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)

            // An empty text deletes the note.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "   ")
            waitUntil(clock, scene) { workoutActions.noteCalls == 5 }
            clock.settle(scene)
            assertEquals("row" to "", workoutActions.savedNotes.last())
            assertNull(workoutActions.notesFlow.value["row"])
            assertFalse(scene.nodes().any { it.text().contains("Моя заметка") })
            scene.nodeByText("Добавить заметку")

            // A failed save is reported and does not repeat.
            workoutActions.noteError = IllegalStateException("Note failed")
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Не сохранится")
            waitUntil(clock, scene) { workoutActions.noteCalls == 6 }
            repeat(5) { clock.render(scene) }
            assertEquals(6, workoutActions.noteCalls)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            scene.nodeByText("Добавить заметку")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteOnRunningWorkoutActivityPastAndItemSheet(): Unit = withLocale(ru) {
        val row = fakeWorkoutItem("i-row", "row")
        val yoga = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(),
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(row, yoga))
            notesFlow.value = mapOf("yoga" to "Дышать ровно")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            state.openCard("row")
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("Home/Workout:w1/Picker/Card:row", state.screenPaths.last())

            // The card from the picker of a running workout edits the note.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Для тренировки")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals("row" to "Для тренировки", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Для тренировки"))

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)

            // The activity card shows the same note and edits it too.
            state.openActivity(yoga.id)
            waitUntil(clock, scene) { state.screen == AppScreen.Activity }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            waitUntil(clock, scene) { state.screen == AppScreen.Card }
            clock.settle(scene)
            assertEquals("yoga", state.card.id)
            assertTrue(hasCardNote(scene, "Дышать ровно"))
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Ровный темп")
            waitUntil(clock, scene) { workoutActions.noteCalls == 2 }
            clock.settle(scene)
            assertEquals("yoga" to "Ровный темп", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Ровный темп"))
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Activity, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteFromPastPickerAndItemSheet(): Unit = withLocale(ru) {
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(
                "w1",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w1")
            openEditPast()
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.pickerForPast)
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Из прошлой")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals("row" to "Из прошлой", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Из прошлой"))
        } finally {
            scene.closeFrames()
        }

        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val sheetNotes = FakeWorkoutActions()
        val sheetState = AppState().apply {
            openProgram(flow.value.single().id)
            itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = true)
            openCardFromSheet()
        }
        val (sheetScene, sheetClock) = openLogScene(sheetState, sheetNotes, actions)
        try {
            waitUntil(sheetClock, sheetScene) { sheetScene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            sheetClock.settle(sheetScene)
            assertEquals(AppScreen.Card, sheetState.screen)
            assertTrue(sheetState.card.fromSheet)
            sheetScene.nodeByText("Добавить заметку")
            openCardNoteSheet(sheetScene, sheetClock)
            saveCardNote(sheetScene, sheetClock, "Из листа")
            waitUntil(sheetClock, sheetScene) { sheetNotes.noteCalls == 1 }
            sheetClock.settle(sheetScene)
            assertEquals("row" to "Из листа", sheetNotes.savedNotes.last())
            assertTrue(hasCardNote(sheetScene, "Из листа"))
            sheetState.back()
            sheetClock.settle(sheetScene)
            assertEquals(AppScreen.Program, sheetState.screen)
            assertNotNull(sheetState.itemSheet.draft)
        } finally {
            sheetScene.closeFrames()
        }
    }

    @Test
    fun cardNoteSavedOnceWhenTheCardDisappears(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row")
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Пропажа")
            clock.render(scene)
            assertTrue(state.card.noteOpen)

            // The running workout is deleted while the note sheet is open.
            workoutActions.workoutFlow.value = null
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            repeat(30) { clock.render(scene) }
            assertEquals(listOf("row" to "Пропажа"), workoutActions.savedNotes)
            assertEquals(1, workoutActions.noteCalls)
            assertFalse(state.card.noteOpen)
            assertNull(state.card.id)
            assertEquals("Пропажа", workoutActions.notesFlow.value["row"])
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteSavedOnceWhenThePastWorkoutDisappears(): Unit = withLocale(ru) {
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(
                "w1",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w1")
            openEditPast()
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Удалённая тренировка")
            clock.render(scene)
            assertTrue(state.card.noteOpen)

            workoutActions.finishedFlow.value = null
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            repeat(30) { clock.render(scene) }
            assertEquals(listOf("row" to "Удалённая тренировка"), workoutActions.savedNotes)
            assertEquals(1, workoutActions.noteCalls)
            assertFalse(state.card.noteOpen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteRestoredWithOpenSheetSavesOnce(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openProgram("id-Спина")
            openPicker()
            openCard("row")
            openCardNote("Old")
            card.changeNote("Черновик")
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        val workoutActions = FakeWorkoutActions().apply {
            notesFlow.value = mapOf("row" to "Old")
        }
        val (scene, clock) = openLogScene(restored, workoutActions, actions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка к упражнению" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, restored.screen)
            assertTrue(restored.card.noteOpen)
            assertEquals("Черновик", scene.textFieldText("Заметка к упражнению"))
            assertFalse(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals(listOf("row" to "Черновик"), workoutActions.savedNotes)
            assertFalse(restored.card.noteOpen)
            assertTrue(hasCardNote(scene, "Черновик"))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteSharedWithLogScreenInBothDirections(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            notesFlow.value = mapOf("row" to "Старое")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals("Старое", scene.noteFieldText())

            // A note typed less than half a second before opening the card is
            // saved first and shown on the card.
            scene.setNoteText("С экрана")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            waitUntil(clock, scene) { workoutActions.savedNotes.contains("row" to "С экрана") }
            waitUntil(clock, scene) { hasCardNote(scene, "С экрана") }
            assertEquals(1, workoutActions.noteCalls)

            // The note changed on the card is shown on the set screen, and the
            // old text from the set screen is not written over it.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "С карточки")
            waitUntil(clock, scene) { workoutActions.savedNotes.lastOrNull() == ("row" to "С карточки") }
            clock.settle(scene)
            assertTrue(hasCardNote(scene, "С карточки"))
            val calls = workoutActions.noteCalls
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals("С карточки", scene.noteFieldText())
            repeat(45) { clock.render(scene) }
            assertEquals(calls, workoutActions.noteCalls)
            assertEquals("С карточки", scene.noteFieldText())
            assertEquals("С карточки", workoutActions.notesFlow.value["row"])
        } finally {
            scene.closeFrames()
        }
    }

    private fun openLogScene(
        state: AppState,
        workoutActions: FakeWorkoutActions,
        actions: FakeActions = FakeActions(MutableStateFlow(emptyList())),
        now: () -> Instant = { workoutNow },
        onTimerGoal: () -> Unit = {},
        onKeepScreenOn: (Boolean) -> Unit = {},
        settings: Flow<AppSettings> = flowOf(AppSettings()),
    ): Pair<ImageComposeScene, Clock> {
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = actions.flow,
                ownExercises = noOwn,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                actions = actions,
                createExercise = noCreateExercise,
                workoutActions = workoutActions,
                today = today,
                dark = false,
                now = now,
                onTimerGoal = onTimerGoal,
                onKeepScreenOn = onKeepScreenOn,
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
                settings = settings,
            )
        }
        return scene to clock
    }

    private class NotificationSettingActions(
        val flow: MutableStateFlow<NotificationSettings>,
    ) : SettingActions {
        val calls = mutableListOf<String>()

        override suspend fun setRestSeconds(seconds: Int) = Unit
        override suspend fun setExtendSeconds(seconds: Int) = Unit
        override suspend fun setWeightStepGrams(grams: Int) = Unit
        override suspend fun setPrepSeconds(seconds: Int) = Unit
        override suspend fun setTheme(theme: ThemeChoice) = Unit
        override suspend fun setLanguage(language: LanguageChoice) = Unit
        override suspend fun setWeightUnit(unit: WeightUnit) = Unit

        override suspend fun setNotifyWorkouts(on: Boolean) {
            calls += "notify_workouts:$on"
            flow.value = flow.value.copy(workouts = on)
        }

        override suspend fun setNotifyWorkoutReminders(on: Boolean) {
            calls += "notify_workout_reminders:$on"
            flow.value = flow.value.copy(workoutReminders = on)
        }

        override suspend fun setNotifyDuringWorkout(on: Boolean) {
            calls += "notify_during_workout:$on"
            flow.value = flow.value.copy(duringWorkout = on)
        }

        override suspend fun setNotifyIntakes(on: Boolean) {
            calls += "notify_intakes:$on"
            flow.value = flow.value.copy(intakes = on)
        }

        override suspend fun setIntakeRemindersOn(on: Boolean) {
            calls += "intake_reminders:$on"
            flow.value = flow.value.copy(takeOn = on)
        }

        override suspend fun setIntakeReminderMode(mode: ReminderMode) {
            calls += "intake_reminder_mode:$mode"
            flow.value = flow.value.copy(mode = mode)
        }

        override suspend fun setCourseNoticesOn(on: Boolean) {
            calls += "intake_course:$on"
            flow.value = flow.value.copy(course = on)
        }
    }

    private fun openAskScene(
        state: AppState,
        workoutActions: FakeWorkoutActions,
        actions: FakeActions = FakeActions(MutableStateFlow(emptyList())),
        now: () -> Instant = { workoutNow },
        askNotifications: () -> Boolean = { false },
        onNotificationsAnswer: (Boolean) -> Unit = {},
        onEnableNotifications: () -> Unit = {},
        notifications: Flow<NotificationSettings> = flowOf(NotificationSettings()),
        notificationsEnabled: () -> Boolean = { false },
        settingActions: SettingActions = NoSettingActions,
        startProgramId: () -> String? = { null },
        onStartProgramHandled: () -> Unit = {},
    ): Pair<ImageComposeScene, Clock> {
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = actions.flow,
                ownExercises = noOwn,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                actions = actions,
                createExercise = noCreateExercise,
                workoutActions = workoutActions,
                today = today,
                dark = false,
                now = now,
                askNotifications = askNotifications(),
                onNotificationsAnswer = onNotificationsAnswer,
                onEnableNotifications = onEnableNotifications,
                notifications = notifications,
                notificationsEnabled = notificationsEnabled(),
                settingActions = settingActions,
                startProgramId = startProgramId(),
                onStartProgramHandled = onStartProgramHandled,
            )
        }
        return scene to clock
    }

    private fun ImageComposeScene.noteFieldText(): String {
        val node = nodeByDescription("Заметка к упражнению")
        return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
    }

    private fun ImageComposeScene.setNoteText(text: String) {
        val node = nodeByDescription("Заметка к упражнению")
        val action = node.config[SemanticsActions.SetText]
        val result = action.action?.invoke(AnnotatedString(text))
        assertTrue(result == true, "Could not set the note text")
    }

    private fun ImageComposeScene.textFieldText(description: String): String {
        val node = nodeByDescription(description)
        return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
    }

    private fun ImageComposeScene.setTextFieldText(description: String, text: String) {
        val node = nodeByDescription(description)
        val action = node.config[SemanticsActions.SetText]
        val result = action.action?.invoke(AnnotatedString(text))
        assertTrue(result == true, "Could not set the text field $description")
    }

    @Test
    fun logFullWorkoutPath() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program(
                    "Ноги",
                    items = listOf(ProgramItem("i-row", "row", null, 2500, null, null)),
                ),
            ),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(
                        fakeWorkoutItem(
                            id = "i-row",
                            exerciseId = "row",
                            restSeconds = null,
                            weightStepGrams = 2500,
                        ),
                    ),
                )
            }
        }
        val state = AppState()
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            scene.nodeByText("Записать подход 1")

            // Warm-up set.
            clock.click(scene, scene.nodeByText("Разминка").center().x, scene.nodeByText("Разминка").center().y)
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Записать разминку"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1 }
            repeat(5) { clock.render(scene) }

            // First working set: 60 kg x 8.
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            scene.nodeByText("Записать подход 1")
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(5) { clock.render(scene) }
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // Second working set: step the weight up by 2.5 kg.
            clickNode(scene, clock, scene.nodeByDescription("Вес, кг: Больше"))
            clock.render(scene)
            assertEquals(62_500, state.log?.values?.weightGrams)
            scene.nodeByText("Записать подход 2")
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 3 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 3 }
            repeat(5) { clock.render(scene) }

            // Third working set, then correct it.
            clickNode(scene, clock, scene.nodeByText("Записать подход 3"))
            waitUntil(clock, scene) { workoutActions.logCalls == 4 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 4 }
            repeat(5) { clock.render(scene) }
            val restBefore = workoutActions.workoutFlow.value?.rest

            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Меньше"))
            clock.render(scene)
            assertEquals(7, state.log?.values?.reps)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(restBefore, workoutActions.workoutFlow.value?.rest)
            val corrected = workoutActions.workoutFlow.value?.items?.single()?.sets?.last()
            assertEquals(SetValues(weightGrams = 62_500, reps = 7), corrected?.values)

            // Finish the exercise and return to the workout.
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.doneCalls)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.done == true)

            // Finish the workout; the stored sets are kept without loss or doubling.
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.finishCalls)
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertEquals(4, workoutActions.logCalls)
            val stored = workoutActions.finishedWorkout
            assertNotNull(stored)
            val sets = stored.items.single().sets
            assertEquals(4, sets.size)
            assertEquals(
                listOf(
                    Triple(SetValues(weightGrams = 20_000, reps = 10), true, "set-0"),
                    Triple(SetValues(weightGrams = 60_000, reps = 8), false, "set-1"),
                    Triple(SetValues(weightGrams = 62_500, reps = 8), false, "set-2"),
                    Triple(SetValues(weightGrams = 62_500, reps = 7), false, "set-3"),
                ),
                sets.map { Triple(it.values, it.warmUp, it.id) },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpButtonHidesAfterWorkingSetAndReturnsDuringCorrection(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }

            // Before any working set the button is there.
            scene.nodeByText("Разминка")

            // A warm-up alone never hides it.
            clickNode(scene, clock, scene.nodeByText("Разминка"))
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Записать разминку"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1
            }
            repeat(5) { clock.render(scene) }
            scene.nodeByText("Разминка")

            // The first working set hides it and the correction button takes the whole width.
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2
            }
            repeat(5) { clock.render(scene) }
            assertFalse(scene.nodes().any { it.text() == "Разминка" })
            val correctRect = scene.nodeByText("Исправить прошлый").boundsInRoot
            assertEquals(16f, correctRect.left, 1f)
            assertEquals(374f, correctRect.right, 1f)

            // A correction brings the warm-up button back; cancelling hides it again.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            scene.nodeByText("Разминка")
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertFalse(scene.nodes().any { it.text() == "Разминка" })

            // A wrongly logged working set can be changed to a warm-up.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Разминка"))
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertTrue(
                workoutActions.workoutFlow.value?.items?.single()?.sets?.all { it.warmUp } == true,
            )
            scene.nodeByText("Разминка")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapOnFirstLoggedSetCorrectsItInPlaceAndKeepsPreparedValues(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Меньше"))
            clock.render(scene)
            assertEquals(7, state.log?.values?.reps)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            val corrected = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(listOf("set-1", "set-2", "set-3"), corrected.map { it.id })
            assertEquals(
                listOf(
                    SetValues(weightGrams = 60_000, reps = 7),
                    SetValues(weightGrams = 62_500, reps = 8),
                    SetValues(weightGrams = 65_000, reps = 8),
                ),
                corrected.map { it.values },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tappingSameSlotCancelsAndAnotherSlotSwitchesWithoutSaving(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // The same slot cancels the correction and restores the prepared values.
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)

            // Another slot replaces the open correction without saving it.
            clickNode(scene, clock, scene.nodeByDescription("62,5×8: исправить"))
            clock.render(scene)
            assertEquals("set-2", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 62_500, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByDescription("65×8: исправить"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 65_000, reps = 8), state.log?.values)

            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            assertEquals(0, workoutActions.correctCalls)
            val unchanged = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(sets, unchanged)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpSlotCanBeCorrectedByTap(): Unit = withLocale(ru) {
        val sets = listOf(
            WorkoutSet("set-1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true),
            fakeWeightSet("set-2", 60_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("20×10, разминка: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Больше"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            val corrected = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(listOf("set-1", "set-2"), corrected.map { it.id })
            assertEquals(SetValues(weightGrams = 20_000, reps = 11), corrected[0].values)
            assertTrue(corrected[0].warmUp)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun slotsAreNotClickableWithRunningTimerOrAfterStopInTheApp(): Unit = withLocale(ru) {
        val timerItem = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = listOf(fakeWeightSet("set-1", 60_000, 8)),
            timer = SetTimer(
                goalSeconds = 75,
                meters = null,
                warmUp = false,
                countsFrom = workoutNow - 10.seconds,
            ),
        )
        val timerActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(timerItem))
        }
        val timerState = AppState().apply {
            openWorkout("w1")
            openLog(timerItem, SetKind.WEIGHT_REPS)
        }
        val (timerScene, timerClock) = openLogScene(timerState, timerActions)
        try {
            repeat(5) { timerClock.render(timerScene) }
            timerScene.nodeByText("Стоп и записать")
            assertFalse(timerScene.nodes().any { it.description() == "60×8: исправить" })
            val slot = timerScene.nodeByText("60×8")
            clickNode(timerScene, timerClock, slot)
            timerClock.render(timerScene)
            assertNull(timerState.log?.correction)
        } finally {
            timerScene.closeFrames()
        }

        val timeSets = listOf(
            WorkoutSet("s1", SetValues(seconds = 75), warmUp = false),
            WorkoutSet("s2", SetValues(seconds = 76), warmUp = false),
            WorkoutSet("s3", SetValues(seconds = 77), warmUp = false),
        )
        val plank = fakeWorkoutItem(id = "i-plank", exerciseId = "plank", sets = timeSets)
        val stoppedActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(plank))
        }
        val stoppedState = AppState().apply {
            openWorkout("w1")
            openLog(plank, SetKind.TIME)
            log = log!!.afterStop(timeSets.last(), timeSets, emptyList())
        }
        val (stoppedScene, stoppedClock) = openLogScene(stoppedState, stoppedActions)
        try {
            repeat(5) { stoppedClock.render(stoppedScene) }
            stoppedScene.nodeByText("Удалить подход")
            assertFalse(stoppedScene.nodes().any { it.description() == "1:17: исправить" })
            val slot = stoppedScene.nodeByText("1:16")
            clickNode(stoppedScene, stoppedClock, slot)
            stoppedClock.render(stoppedScene)
            assertEquals("s3", stoppedState.log?.correction?.setId)
        } finally {
            stoppedScene.closeFrames()
        }
    }

    @Test
    fun correctPreviousButtonStillCorrectsTheLastSet(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 65_000, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun sixSetsScrollToCurrentAndFirstSetIsCorrectable(): Unit = withLocale(ru) {
        val sets = (1..6).map { index ->
            fakeWeightSet("set-$index", 57_500 + index * 2500, 8)
        }
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val current = scene.nodeByText("7")
            assertTrue(current.boundsInRoot.width > 0f, "CURRENT is not visible at first")
            assertFalse(
                scene.nodes().any {
                    it.description() == "60×8: исправить" && it.boundsInRoot.width > 0f
                },
                "The first set is visible before scrolling",
            )
            val anchor = current.center()
            scrollSlotsLeft(scene, clock, anchor)
            val first = scene.nodes().firstOrNull {
                it.description() == "60×8: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The first set did not become visible after scrolling")
            clickNode(scene, clock, first)
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)

            // The button scrolls its slot into view after the row was scrolled away.
            scrollSlotsLeft(scene, clock, anchor)
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            repeat(8) { clock.render(scene) }
            assertEquals("set-6", state.log?.correction?.setId)
            val last = scene.nodes().firstOrNull {
                it.description() == "72,5×8: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The corrected slot was not scrolled into view")
            assertTrue(last.boundsInRoot.right <= 374f + 1f)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun loggingInDoneExerciseMakesItNotDone() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            done = true,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(true, workoutActions.workoutFlow.value?.items?.single()?.done)
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(3) { clock.render(scene) }
            assertEquals(false, workoutActions.workoutFlow.value?.items?.single()?.done)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapLogsOneSetWithLateFlow() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", restSeconds = 90, weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            logGate = CompletableDeferred()
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val logButton = scene.nodeByText("Записать подход 1")
            clickNode(scene, clock, logButton)
            clickNode(scene, clock, logButton)
            assertEquals(1, workoutActions.logCalls, "Double tap logged more than one set")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.logGate?.complete(Unit)
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.logCalls)
            // The flow is still late, but the prepared number is already the next one.
            scene.nodeByText("Записать подход 2")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            scene.nodeByText("Записать подход 2")
            assertEquals(1, workoutActions.logCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failedLogAndCorrectionShowMessageAndKeepDraft() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            logError = IllegalStateException("Write failed")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val before = state.log
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.logCalls)
            assertEquals(before, state.log)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Log error message is not shown")

            workoutActions.logError = null
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(5) { clock.render(scene) }

            // A failed correction keeps the correction draft open.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-0", state.log?.correction?.setId)
            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertEquals("set-0", state.log?.correction?.setId)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Correction error message is not shown")

            workoutActions.correctError = null
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateFlowDoesNotJumpAndKeepsTypedValues() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            scene.nodeByText("Записать подход 2")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            // Type a new weight before the flow delivers the logged set.
            clickNode(scene, clock, scene.nodeByText("60"))
            clock.render(scene)
            assertEquals(LogField.FIRST, state.log?.field)
            clickNode(scene, clock, scene.nodeByText("7"))
            clickNode(scene, clock, scene.nodeByText("0"))
            clock.render(scene)
            assertEquals(70_000, state.log?.values?.weightGrams)
            scene.nodeByText("70")

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertEquals(70_000, state.log?.values?.weightGrams)
            assertEquals(LogField.FIRST, state.log?.field)
            assertNotNull(state.log?.input)
            scene.nodeByText("70")
            scene.nodeByText("Записать подход 2")
            assertEquals(
                1,
                scene.nodes().count { node ->
                    node.text() == "60×8" && node.boundsInRoot.width > 0f
                },
                "The delivered set is shown twice",
            )

            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
            val sets = workoutActions.workoutFlow.value?.items?.single()?.sets.orEmpty()
            assertEquals(2, sets.size)
            assertEquals(
                listOf(
                    SetValues(weightGrams = 60_000, reps = 8),
                    SetValues(weightGrams = 70_000, reps = 8),
                ),
                sets.map { it.values },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun keypadAndSystemBackOrderOnLog() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("60"))
            clock.render(scene)
            assertEquals(LogField.FIRST, state.log?.field)

            // System back closes the keypad first.
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.field)
            assertNull(state.log?.input)

            // Then back cancels the correction.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertNotNull(state.log?.correction)
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // And only then leaves the screen.
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun draftSurvivesCardFromLog() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", "p1", "Ноги", listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val draft = state.log!!.copy(
                values = SetValues(weightGrams = 62_500, reps = 8),
                warmUp = true,
            )
            state.log = draft
            clock.render(scene)

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("row", state.card.id)
            assertTrue(state.card.fromSheet)
            assertEquals(draft, state.log)
            assertTrue(
                scene.nodes().none { it.text() == "Добавить в программу" },
                "The card opened from the log must not offer Add",
            )
            assertTrue(
                scene.nodes().any { it.text() == "Тяга штанги в наклоне" },
                "The card back title must name the exercise",
            )
            assertTrue(scene.nodes().none { it.text() == "Упражнения" })

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.card.id)
            assertFalse(state.card.fromSheet)
            assertEquals(draft, state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarFollowsWorkoutAndSurvivesLeavingAndRestart() = withLocale(ru) {
        var currentTime = Instant.parse("2026-12-24T18:24:00Z")
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            restSeconds = 90,
            weightStepGrams = 2500,
        )
        val workoutFlow = MutableStateFlow<Workout?>(
            fakeWorkout("w1", items = listOf(item)),
        )
        val workoutActions = FakeWorkoutActions(workoutFlow).apply { now = currentTime }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            scene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")

            // Leaving the log screen and coming back keeps the rest.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                scene.nodes().none { it.description().startsWith("Отдых ") },
                "Workout has a rest bar",
            )
            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            repeat(5) { clock.render(scene) }
            scene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")
        } finally {
            scene.closeFrames()
        }

        // A fresh AppState and scene see the same rest from the workout flow.
        val restarted = AppState().apply { openWorkout("w1") }
        val (secondScene, secondClock) = openLogScene(restarted, workoutActions, now = { currentTime })
        try {
            repeat(5) { secondClock.render(secondScene) }
            clickNode(secondScene, secondClock, secondScene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(secondClock, secondScene) { restarted.screen == AppScreen.Log }
            secondClock.settle(secondScene)
            secondScene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")

            // The clock ticks with a changing now.
            currentTime = Instant.parse("2026-12-24T18:24:30Z")
            workoutActions.now = currentTime
            repeat(5) { secondClock.render(secondScene) }
            secondScene.nodeByDescription("Отдых 1:00, прибавить 10 секунд")

            clickNode(
                secondScene,
                secondClock,
                secondScene.nodeByDescription("Отдых 1:00, прибавить 10 секунд"),
            )
            waitUntil(secondClock, secondScene) { workoutActions.extendCalls == 1 }
            repeat(5) { secondClock.render(secondScene) }
            assertEquals(
                RestTimer(Instant.parse("2026-12-24T18:25:40Z")),
                workoutActions.workoutFlow.value?.rest,
            )
            secondScene.nodeByDescription("Отдых 1:10, прибавить 10 секунд")

            clickNode(secondScene, secondClock, secondScene.nodeByText("Продолжить"))
            waitUntil(secondClock, secondScene) { workoutActions.skipCalls == 1 }
            repeat(5) { secondClock.render(secondScene) }
            assertTrue(secondScene.nodes().none { it.description().startsWith("Отдых ") })
            assertTrue(secondScene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            secondScene.closeFrames()
        }
    }

    @Test
    fun loggingASetWithRestZeroStartsNoRestBar() = withLocale(ru) {
        var currentTime = Instant.parse("2026-12-24T18:24:00Z")
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            restSeconds = 0,
            weightStepGrams = 2500,
        )
        val workoutFlow = MutableStateFlow<Workout?>(
            fakeWorkout("w1", items = listOf(item)),
        )
        val workoutActions = FakeWorkoutActions(workoutFlow).apply { now = currentTime }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(workoutActions.workoutFlow.value?.rest?.endsAt)
            assertTrue(
                scene.nodes().none { it.description().startsWith("Отдых ") } &&
                    scene.nodes().none { "+10" in it.text() },
                "Rest bar appeared for an exercise without a rest timer",
            )
            assertTrue(scene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun sheetRestTimerSwitchHidesShowsRestRowAndSavesZero() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 91, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })
            val toggle = scene.nodeContaining("Таймер отдыха")
            assertTrue(toggle.text().contains("Запускается после каждого подхода"))
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertEquals(91, state.itemSheet.draft?.restBeforeOff)
            assertFalse(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })
            assertTrue(
                scene.nodeContaining("Таймер отдыха").text()
                    .contains("Можно отдыхать сколько угодно"),
            )

            val toggleOn = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggleOn.center().x, toggleOn.center().y)
            clock.settle(scene)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            val toggleOff = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggleOff.center().x, toggleOff.center().y)
            clock.settle(scene)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(0, flow.value.single().items.single().restSeconds)
            assertNull(state.itemSheet.draft)
            assertTrue(scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun storedZeroRestOpensSheetWithTimerOffAndRestoresNinety() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 0, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() })

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertNull(state.itemSheet.draft?.restBeforeOff)
            assertFalse(scene.nodes().any { it.text() == "Отдых между подходами" })
            val toggle = scene.nodeContaining("Таймер отдыха")
            assertTrue(toggle.text().contains("Можно отдыхать сколько угодно"))
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(90, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:30, изменить" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromNewProgramPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settings = AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8)
        val settingsFlow = MutableStateFlow(settings)
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openNewProgram()
            openPicker()
        }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
                settings = settingsFlow,
            )
        }
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromProgramPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
                settings = settingsFlow,
            )
        }
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)

            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromWorkoutPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
        }
        val (scene, clock) = openLogScene(state, workoutActions, settings = settingsFlow)
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForWorkout)

            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в тренировку")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newOwnExerciseUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises, settingsFlow)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clock.click(scene, 44f, 274f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            state.own = OwnDraft(name = "Тяга гантели", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            clock.settle(scene)

            val id = assertNotNull(exercises.lastId)
            assertEquals(
                ItemDraft(
                    exerciseId = id,
                    kind = ItemKind.WEIGHT,
                    restSeconds = 120,
                    stepGrams = 2500,
                    ownStep = "3",
                    prepSeconds = 8,
                ),
                state.itemSheet.draft,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun existingExerciseKeepsStoredValuesAndSwitchUsesSettingsRest(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val item = ProgramItem("i-row", "row", 0, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
                settings = settingsFlow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertTrue(
                scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() },
                "Existing exercise changed with the settings",
            )

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertEquals(2500, state.itemSheet.draft?.stepGrams)
            assertNull(state.itemSheet.draft?.ownStep)
            assertEquals(5, state.itemSheet.draft?.prepSeconds)

            val toggle = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(120, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 2:00, изменить" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarInBybbAppUsesSettingsExtendSeconds(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(AppSettings(extendSeconds = 15))
        val item = fakeWorkoutItem("i-row", "row", restSeconds = 60, weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item)).let { workout ->
                workout.copy(rest = RestTimer(workoutNow + 72.seconds))
            }
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { workoutNow },
            settings = settingsFlow,
        )
        try {
            repeat(5) { clock.render(scene) }
            val button = scene.nodeByDescription("Отдых 1:12, прибавить 15 секунд")
            assertTrue("+15" in button.text())
            assertTrue(scene.nodes().none { "+10" in it.text() })
            clickNode(scene, clock, button)
            waitUntil(clock, scene) { workoutActions.extendCalls == 1 }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noteIsTypedDelayedSavedOnLeavingAndIgnoresLateFlow() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals("", scene.noteFieldText())

            // A late note from the flow fills the empty field.
            workoutActions.notesFlow.value = mapOf("row" to "Из базы")
            repeat(3) { clock.render(scene) }
            assertEquals("Из базы", scene.noteFieldText())

            // Typing is kept when the flow arrives late again.
            scene.setNoteText("Локти")
            clock.render(scene)
            workoutActions.notesFlow.value = mapOf("row" to "Другое")
            repeat(3) { clock.render(scene) }
            assertEquals("Локти", scene.noteFieldText())
            assertEquals(0, workoutActions.noteCalls)

            // It is saved about 500 ms after the last change.
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.noteCalls, "Note was saved too early")
            repeat(40) { clock.render(scene) }
            assertEquals(1, workoutActions.noteCalls)
            assertEquals("row" to "Локти", workoutActions.savedNotes.last())

            // Leaving the screen saves at once without waiting for the delay.
            scene.setNoteText("Спина")
            clock.render(scene)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(2, workoutActions.noteCalls)
            assertEquals("row" to "Спина", workoutActions.savedNotes.last())

            // Opening the card from the log also saves the typed note and keeps it.
            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals("Спина", scene.noteFieldText())
            scene.setNoteText("Ноги")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals(3, workoutActions.noteCalls)
            assertEquals("row" to "Ноги", workoutActions.savedNotes.last())

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals("Ноги", scene.noteFieldText())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateCorrectionShowsCorrectedSlotAndPreparesFromCorrectedSet() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 600_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            scene.nodeByText("600×8")

            // Correct 600 kg into 60 kg while the workout flow is still late.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-0", state.log?.correction?.setId)
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            scene.nodeByText("60×8")
            assertTrue(scene.nodes().none { it.text() == "600×8" })
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            val sets = workoutActions.workoutFlow.value?.items?.single()?.sets.orEmpty()
            assertEquals(1, sets.size)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), sets.single().values)
            assertEquals(
                1,
                scene.nodes().count { node -> node.text() == "60×8" && node.boundsInRoot.width > 0f },
                "The corrected set is shown twice",
            )
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noteTypedAndSceneClosedBeforeDelayIsSavedOnce() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            scene.setNoteText("Локти")
            clock.render(scene)
            assertEquals(0, workoutActions.noteCalls)
            scene.closeFrames()
            closed = true
            assertEquals(1, workoutActions.noteCalls, "The note was not saved on dispose")
            assertEquals("row" to "Локти", workoutActions.savedNotes.last())
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun suspendedLogSetCompletesAfterSceneIsClosed() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            logGate = gate
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            assertEquals(1, workoutActions.logCalls)
            scene.closeFrames()
            closed = true
            gate.complete(Unit)

            var completed = false
            repeat(100) {
                if (workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1) {
                    completed = true
                    return@repeat
                }
                Thread.sleep(5)
            }
            assertTrue(completed, "logSet did not complete after the scene was closed")
            assertEquals(1, workoutActions.logCalls)
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun activityRowOpensActivityScreenAndBackKeepsTimerRunning() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(runningSince = currentTime - 30.seconds),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            clickNode(scene, clock, scene.nodeContaining("Йога"))
            waitUntil(clock, scene) { state.screen == AppScreen.Activity }
            assertEquals("i-yoga", state.activityItemId)
            repeat(5) { clock.render(scene) }
            clock.settle(scene)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:30" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Пауза" })

            clickNode(scene, clock, scene.nodeByText("Ноги"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
            assertEquals(0, workoutActions.pauseActivityCalls)
            clock.settle(scene)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun removedItemReturnsFromLogToWorkout() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Log, state.screen)
            workoutActions.workoutFlow.value = fakeWorkout("w1", items = emptyList())
            repeat(8) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerStartPrepSkipStopAndDone() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = 60, prepSeconds = 5)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.startTimerCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            val timer = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(75, timer.goalSeconds)
            assertNull(timer.meters)
            assertFalse(timer.warmUp)
            assertEquals(currentTime + 5.seconds, timer.countsFrom)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Приготовьтесь" })

            currentTime = currentTime + 2.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            waitUntil(clock, scene) { workoutActions.skipPrepCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.timer?.countsFrom == currentTime
            }
            repeat(5) { clock.render(scene) }
            val counting = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(currentTime, counting.countsFrom)

            currentTime = counting.countsFrom + 10.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { workoutActions.stopTimerCalls == 1 }
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            val set = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.sets?.single())
            assertEquals(SetValues(seconds = 10), set.values)
            assertFalse(set.warmUp)
            assertEquals(set.id, state.log?.correction?.setId)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Получилось" })

            // Done without a change writes nothing and prepares the next set.
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(5) { clock.render(scene) }
            assertEquals(0, workoutActions.correctCalls)
            assertNull(state.log?.correction)
            assertEquals(SetValues(seconds = 10), state.log?.values)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun stopThenDoneWithChangeCorrectsTheStoredSet() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertEquals(10, state.log?.values?.seconds)

            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            assertEquals(11, state.log?.values?.seconds)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(
                SetValues(seconds = 11),
                workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values,
            )
            assertEquals(1, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleStartAndDoubleStopWriteOnlyOnce() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, restSeconds = null)
        val startGate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            startTimerGate = startGate
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            val start = scene.nodeByText("Запустить таймер")
            clickNode(scene, clock, start)
            clickNode(scene, clock, start)
            assertEquals(1, workoutActions.startTimerCalls, "Double start called startTimer twice")
            assertNull(workoutActions.workoutFlow.value?.items?.single()?.timer)

            startGate.complete(Unit)
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.startTimerCalls)

            currentTime = currentTime + 5.seconds
            workoutActions.now = currentTime
            workoutActions.deferEmits = true
            val stopGate = CompletableDeferred<Unit>()
            workoutActions.stopTimerGate = stopGate
            repeat(5) { clock.render(scene) }
            val stop = scene.nodeByText("Стоп и записать")
            clickNode(scene, clock, stop)
            clickNode(scene, clock, stop)
            assertEquals(1, workoutActions.stopTimerCalls, "Double tap on stop called stopTimer twice")
            stopGate.complete(Unit)
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            val firstCorrection = assertNotNull(state.log?.correction)
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            // The flow still shows the old timer; a second stop does nothing.
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.stopTimerCalls)
            assertEquals(firstCorrection, state.log?.correction)
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertEquals(firstCorrection, state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun correctionByOneSecondIsSavedByBackArrowSystemBackAndFinish() = withLocale(ru) {
        for (mode in listOf("arrow", "system", "finish")) {
            var currentTime = workoutNow
            val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
            val item = fakeWorkoutItem("i-plank", "plank", restSeconds = null, prepSeconds = 0, timer = timer)
            val workoutActions = FakeWorkoutActions().apply {
                now = currentTime
                workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            }
            val state = AppState().apply {
                openWorkout("w1")
                openLog(item, SetKind.TIME)
            }
            val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
            try {
                repeat(5) { clock.render(scene) }
                clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
                waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
                waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
                repeat(5) { clock.render(scene) }
                clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
                clock.render(scene)
                assertEquals(11, state.log?.values?.seconds)

                when (mode) {
                    "arrow" -> clickNode(scene, clock, scene.nodeByText("Ноги"))
                    "system" -> state.back()
                    "finish" -> clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
                }
                waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
                repeat(5) { clock.render(scene) }
                assertEquals(AppScreen.Workout, state.screen)
                assertNull(state.log)
                assertEquals(1, workoutActions.correctCalls)
                if (mode == "finish") {
                    assertEquals(1, workoutActions.doneCalls)
                    val order = workoutActions.callOrder
                    assertTrue(
                        order.indexOf("correct") in 0 until order.indexOf("done"),
                        "Correction was not saved before setDone: $order",
                    )
                } else {
                    assertEquals(0, workoutActions.doneCalls)
                }
                assertEquals(
                    SetValues(seconds = 11),
                    workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values,
                )

                clock.settle(scene)
                clickNode(scene, clock, scene.nodeContaining("Планка"))
                waitUntil(clock, scene) { state.screen == AppScreen.Log }
                repeat(5) { clock.render(scene) }
                assertNull(state.log?.correction)
                assertEquals(SetValues(seconds = 11), state.log?.values)
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun leavingWithoutAChangeWritesNothing() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(0, workoutActions.correctCalls)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardAndSaverKeepStoppedDraftWithoutSaving() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            val draft = assertNotNull(state.log)

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals(draft, state.log)
            assertEquals(0, workoutActions.correctCalls)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals(draft, state.log)
            assertEquals(0, workoutActions.correctCalls)

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(draft, restored.log)
            assertTrue(restored.log?.correction?.afterStop == true)
            assertEquals(11, restored.log?.values?.seconds)
            assertEquals(0, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deleteWithLateFlowHidesSetAndPreparesNext() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = 60, prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deferEmits = true
            workoutActions.deleteError = IllegalStateException("Delete failed")
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.deleteCalls)
            assertNotNull(state.log?.correction)
            assertTrue(clock.render(scene).hasMessageBar(), "Delete error message is not shown")

            workoutActions.deleteError = null
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            waitUntil(clock, scene) { workoutActions.deleteCalls == 2 && workoutActions.skipCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(seconds = 60), state.log?.values)
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            val order = workoutActions.callOrder
            assertTrue(order.indexOf("delete") in 0 until order.indexOf("skipRest"))

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNull(state.log?.correction)
            assertNull(scene.nodes().firstOrNull { it.text() == "0:10" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun preparationSheetSavesChangesOnDoneAndBackClosesIt() = withLocale(ru) {
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = null)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 5 с: изменить"))
            clock.settle(scene)
            assertEquals(5, state.prepDraft)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Подготовка" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Планка" })
            assertNull(scene.nodes().firstOrNull { it.text() == "Запустить таймер" })

            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            assertEquals(6, state.prepDraft)

            workoutActions.setPrepError = IllegalStateException("Prep failed")
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.setPrepCalls)
            assertEquals(6, state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Prep error message is not shown")

            workoutActions.setPrepError = null
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.setPrepCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.prepSeconds == 6 }
            clock.settle(scene)
            assertNull(state.prepDraft)
            assertEquals("i-plank" to 6, workoutActions.savedPreps.last())
            assertNotNull(scene.nodes().firstOrNull { it.description() == "Подготовка 6 с: изменить" })

            // Closing without Done changes nothing.
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 6 с: изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            assertEquals(7, state.prepDraft)
            state.back()
            clock.settle(scene)
            assertNull(state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals(2, workoutActions.setPrepCalls)
            assertEquals(6, workoutActions.workoutFlow.value?.items?.single()?.prepSeconds)

            // The Saver keeps the open sheet, and system back closes it.
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 6 с: изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(7, restored.prepDraft)
            assertEquals(AppScreen.Log, restored.screen)
            state.back()
            clock.render(scene)
            assertNull(state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerWriteErrorsShowMessageAndChangeNothing() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 5)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)

            workoutActions.startTimerError = IllegalStateException("Start failed")
            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.startTimerCalls)
            assertNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Start timer error message is not shown")
            workoutActions.startTimerError = null

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            val started = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            currentTime = currentTime + 2.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }

            workoutActions.skipPrepError = IllegalStateException("Skip failed")
            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.skipPrepCalls)
            assertEquals(started, workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Skip prep error message is not shown")
            workoutActions.skipPrepError = null

            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.timer?.countsFrom == currentTime
            }
            repeat(5) { clock.render(scene) }

            workoutActions.cancelTimerError = IllegalStateException("Cancel failed")
            clickNode(scene, clock, scene.nodeByText("Отменить"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.cancelTimerCalls)
            assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Cancel timer error message is not shown")
            workoutActions.cancelTimerError = null

            clickNode(scene, clock, scene.nodeByText("Отменить"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            currentTime = currentTime + 6.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }

            workoutActions.stopTimerError = IllegalStateException("Stop failed")
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.stopTimerCalls)
            assertNull(state.log?.correction)
            assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Stop timer error message is not shown")
            workoutActions.stopTimerError = null

            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertTrue(state.log?.correction?.afterStop == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Stop correction error message is not shown")
            workoutActions.correctError = null

            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishAndLeavingWriteErrorsShowMessage() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)

            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertEquals(0, workoutActions.doneCalls)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(state.log?.correction?.afterStop == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Finish correction error message is not shown")
            workoutActions.correctError = null

            workoutActions.doneError = IllegalStateException("Done failed")
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            repeat(3) { clock.render(scene) }
            assertEquals(2, workoutActions.correctCalls)
            assertEquals(1, workoutActions.doneCalls)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Finish done error message is not shown")
            workoutActions.doneError = null

            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            waitUntil(clock, scene) { workoutActions.doneCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.done == true)
        } finally {
            scene.closeFrames()
        }

        var lateTime = workoutNow
        val lateTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = lateTime - 10.seconds)
        val lateItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = lateTimer)
        val lateActions = FakeWorkoutActions().apply {
            now = lateTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(lateItem))
        }
        val lateState = AppState().apply {
            openWorkout("w1")
            openLog(lateItem, SetKind.TIME)
        }
        val (lateScene, lateClock) = openLogScene(lateState, lateActions, now = { lateTime })
        try {
            repeat(5) { lateClock.render(lateScene) }
            clickNode(lateScene, lateClock, lateScene.nodeByText("Стоп и записать"))
            waitUntil(lateClock, lateScene) { lateState.log?.correction?.afterStop == true }
            waitUntil(lateClock, lateScene) { lateActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { lateClock.render(lateScene) }
            clickNode(lateScene, lateClock, lateScene.nodeByDescription("Получилось: Больше"))
            lateClock.render(lateScene)
            lateActions.correctError = IllegalStateException("Correct failed")
            lateState.back()
            repeat(5) { lateClock.render(lateScene) }
            assertEquals(1, lateActions.correctCalls)
            assertEquals(AppScreen.Workout, lateState.screen)
            assertTrue(lateClock.render(lateScene).hasMessageBar(), "Leaving correction error is not shown")
        } finally {
            lateScene.closeFrames()
        }
    }

    @Test
    fun leavingWhileTimerRunsAndComingBackKeepsMeasuredTime() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-plank",
            "plank",
            restSeconds = null,
            prepSeconds = 0,
            weightStepGrams = null,
        )
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true), keep)

            currentTime = currentTime + 30.seconds
            workoutActions.now = currentTime
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            assertEquals(listOf(true, false), keep)

            clickNode(scene, clock, scene.nodeContaining("Планка"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals(listOf(true, false, true), keep)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:30" })

            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            val set = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.sets?.single())
            assertEquals(SetValues(seconds = 30), set.values)
            assertEquals(listOf(true, false, true, false), keep)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutTimerInPreparationCancelsAndCountedTimerFinishes() = withLocale(ru) {
        var currentTime = workoutNow
        val prepTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime + 5.seconds)
        val prepItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 5, timer = prepTimer)
        val prepActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(prepItem))
        }
        val prepState = AppState().apply { openWorkout("w1") }
        val (prepScene, prepClock) = openLogScene(prepState, prepActions, now = { currentTime })
        try {
            repeat(5) { prepClock.render(prepScene) }
            assertNotNull(prepScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })
            assertNull(prepScene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNotNull(prepScene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            clickNode(prepScene, prepClock, prepScene.nodeByText("Отменить тренировку"))
            waitUntil(prepClock, prepScene) { prepActions.cancelCalls == 1 }
            repeat(5) { prepClock.render(prepScene) }
            assertEquals(AppScreen.Home, prepState.screen)
        } finally {
            prepScene.closeFrames()
        }

        var runningTime = workoutNow
        val runningTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = runningTime)
        val runningItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = runningTimer)
        val runningActions = FakeWorkoutActions().apply {
            now = runningTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(runningItem))
        }
        val runningState = AppState().apply { openWorkout("w1") }
        val (runningScene, runningClock) = openLogScene(runningState, runningActions, now = { runningTime })
        try {
            repeat(5) { runningClock.render(runningScene) }
            assertNotNull(runningScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            runningTime = runningTime + 1.seconds
            runningActions.now = runningTime
            repeat(5) { runningClock.render(runningScene) }
            assertNotNull(runningScene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNull(runningScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            clickNode(runningScene, runningClock, runningScene.nodeByText("Завершить тренировку"))
            waitUntil(runningClock, runningScene) { runningActions.finishCalls == 1 }
            waitUntil(runningClock, runningScene) { runningState.screen == AppScreen.Summary }
            waitUntil(runningClock, runningScene) {
                runningScene.nodes().any { it.text() == "Готово" }
            }
            runningClock.settle(runningScene)
            clickNode(runningScene, runningClock, runningScene.nodeByText("Готово"))
            waitUntil(runningClock, runningScene) { runningState.screen == AppScreen.Home }
            val finished = assertNotNull(runningActions.finishedWorkout)
            val set = assertNotNull(finished.items.single().sets.single())
            assertEquals(SetValues(seconds = 1), set.values)
        } finally {
            runningScene.closeFrames()
        }
    }

    @Test
    fun cancellingWorkoutAfterTimerCountedAsksAndDeletesSets() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 5.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            state.openProgramMenu()
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertEquals(0, workoutActions.cancelCalls)
            clickNode(scene, clock, scene.nodeByText("Удалить подходы и выйти"))
            waitUntil(clock, scene) { workoutActions.cancelCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishingWithTimerInPreparationKeepsExistingSetsAndClearsTimer() = withLocale(ru) {
        var currentTime = workoutNow
        val set = WorkoutSet("s1", SetValues(seconds = 30), warmUp = false)
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime + 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", sets = listOf(set), prepSeconds = 10, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { workoutActions.finishCalls == 1 }
            repeat(5) { clock.render(scene) }
            val finished = assertNotNull(workoutActions.finishedWorkout)
            assertEquals(1, finished.items.single().sets.size)
            assertNull(finished.items.single().timer)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerGoalSignalsOncePerTimerOnAnyScreen() = withLocale(ru) {
        var currentTime = workoutNow
        val first = fakeWorkoutItem(
            "i-plank-a",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = currentTime),
        )
        val second = fakeWorkoutItem(
            "i-plank-b",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 20, meters = null, warmUp = false, countsFrom = currentTime),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(first, second))
        }
        val state = AppState()
        var goals = 0
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onTimerGoal = { goals += 1 },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(0, goals)

            currentTime = workoutNow + 9.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)

            currentTime = workoutNow + 10.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)

            currentTime = workoutNow + 15.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)

            currentTime = workoutNow + 20.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(2, goals)

            currentTime = workoutNow + 30.seconds
            repeat(10) { clock.render(scene) }
            assertEquals(2, goals)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerGoalSignalIsNotCalledAfterRestartPastGoalOrLateNotice() = withLocale(ru) {
        var pastTime = workoutNow
        val pastItem = fakeWorkoutItem(
            "i-plank",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = pastTime - 20.seconds),
        )
        val pastActions = FakeWorkoutActions().apply {
            now = pastTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(pastItem))
        }
        var pastGoals = 0
        val (pastScene, pastClock) = openLogScene(
            AppState(),
            pastActions,
            now = { pastTime },
            onTimerGoal = { pastGoals += 1 },
        )
        try {
            repeat(20) { pastClock.render(pastScene) }
            assertEquals(0, pastGoals)
        } finally {
            pastScene.closeFrames()
        }

        var lateTime = workoutNow
        val lateItem = fakeWorkoutItem(
            "i-plank",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = lateTime),
        )
        val lateActions = FakeWorkoutActions().apply {
            now = lateTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(lateItem))
        }
        var lateGoals = 0
        val (lateScene, lateClock) = openLogScene(
            AppState(),
            lateActions,
            now = { lateTime },
            onTimerGoal = { lateGoals += 1 },
        )
        try {
            repeat(5) { lateClock.render(lateScene) }
            lateTime = workoutNow + 14.seconds
            repeat(10) { lateClock.render(lateScene) }
            assertEquals(0, lateGoals, "A crossing noticed more than 3 seconds late must be silent")
        } finally {
            lateScene.closeFrames()
        }
    }

    @Test
    fun keepScreenOnOnlyWhileLogShowsRunningTimer() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = null, prepSeconds = 5)
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            assertTrue(keep.isEmpty(), "Keep screen on was called without a timer: $keep")

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true), keep)

            clickNode(scene, clock, scene.nodeByText("Отменить"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false), keep)

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false, true), keep)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(listOf(true, false, true, false), keep)

            clickNode(scene, clock, scene.nodeContaining("Планка"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false, true, false, true), keep)

            scene.closeFrames()
            closed = true
            assertEquals(listOf(true, false, true, false, true, false), keep)
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun systemBackClosesKeypadBeforeLeavingAndSavingStoppedSet() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("0:11"))
            clock.render(scene)
            assertEquals(LogField.SECOND, state.log?.field)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.field)
            assertEquals(0, workoutActions.correctCalls)

            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(1, workoutActions.correctCalls)
            assertEquals(11, workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values?.seconds)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun invalidStoppedValueWritesNothingOnLeaving() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = null))
            clock.render(scene)
            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(0, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityStartPauseContinueAndErrors() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-yoga", "yoga", plannedMinutes = 30)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            workoutActions.startActivityError = IllegalStateException("Start failed")
            clickNode(scene, clock, scene.nodeByText("Начать"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.startActivityCalls)
            assertFalse(workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning ?: true)
            assertTrue(clock.render(scene).hasMessageBar(), "Start activity error is not shown")
            workoutActions.startActivityError = null

            clickNode(scene, clock, scene.nodeByText("Начать"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true
            }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.startActivityCalls)
            val started = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.activity)
            assertEquals(currentTime, started.runningSince)
            assertFalse(workoutActions.workoutFlow.value?.items?.single()?.done ?: true)

            currentTime = currentTime + 10.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            workoutActions.pauseActivityError = IllegalStateException("Pause failed")
            clickNode(scene, clock, scene.nodeByText("Пауза"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.pauseActivityCalls)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Pause activity error is not shown")
            workoutActions.pauseActivityError = null

            clickNode(scene, clock, scene.nodeByText("Пауза"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == false
            }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.pauseActivityCalls)
            assertEquals(10, workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds)

            clickNode(scene, clock, scene.nodeByText("Продолжить"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true
            }
            repeat(5) { clock.render(scene) }
            assertEquals(3, workoutActions.startActivityCalls)
            val continued = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.activity)
            assertEquals(10, continued.accumulatedSeconds)
            assertEquals(currentTime, continued.runningSince)

            // Three fast taps on +5 are queued and all count.
            val addGate = CompletableDeferred<Unit>()
            workoutActions.addActivityGate = addGate
            val plus = scene.nodeByDescription("Больше на 5 минут")
            clickNode(scene, clock, plus)
            clickNode(scene, clock, plus)
            clickNode(scene, clock, plus)
            assertEquals(1, workoutActions.addActivityCalls)
            addGate.complete(Unit)
            waitUntil(clock, scene) { workoutActions.addActivityCalls == 3 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds == 910
            }
            clock.settle(scene)
            assertEquals(
                listOf("i-yoga" to 5, "i-yoga" to 5, "i-yoga" to 5),
                workoutActions.addedMinutes,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityMinusFiveBelowZeroStaysAtZero() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 120),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "2:00" })
            clickNode(scene, clock, scene.nodeByDescription("Меньше на 5 минут"))
            waitUntil(clock, scene) { workoutActions.addActivityCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds == 0
            }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf("i-yoga" to -5), workoutActions.addedMinutes)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:00" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Записать" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Запустите таймер или прибавьте минуты" })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityLogWithLateFlowReturnsToWorkoutWithRowDone() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 720),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Записать 12 минут" })
            workoutActions.deferEmits = true
            clickNode(scene, clock, scene.nodeByText("Записать 12 минут"))
            waitUntil(clock, scene) { workoutActions.logActivityCalls == 1 }
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
            repeat(5) { clock.render(scene) }
            // The flow still has the old item, but the pending set shows the row as done.
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("12 минут") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово 1 из 1" })
            assertEquals(1, workoutActions.logActivityCalls)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("12 минут") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово 1 из 1" })
            val delivered = assertNotNull(workoutActions.workoutFlow.value?.items?.single())
            assertEquals(1, delivered.sets.size)
            assertEquals(SetValues(seconds = 720), delivered.sets.single().values)
            assertTrue(delivered.done)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityLogDoubleTapWritesOnceAndErrorStays() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 60),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            val label = scene.nodes().map { it.text() }.firstOrNull { it.startsWith("Записать 1 ") }
                ?: error("No one-minute log button: " + scene.nodes().map { it.text() })
            assertEquals("Записать 1 минута", label)
            workoutActions.logActivityError = IllegalStateException("Log failed")
            clickNode(scene, clock, scene.nodeByText(label))
            waitUntil(clock, scene) { workoutActions.logActivityCalls == 1 }
            repeat(3) { clock.render(scene) }
            assertEquals(AppScreen.Activity, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Log activity error is not shown")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size ?: 0)
            workoutActions.logActivityError = null

            val gate = CompletableDeferred<Unit>()
            workoutActions.logActivityGate = gate
            val log = scene.nodeByText(label)
            clickNode(scene, clock, log)
            clickNode(scene, clock, log)
            assertEquals(2, workoutActions.logActivityCalls)
            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.logActivityCalls)
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("1 минута") })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityCardSaverAndDisappearingItem() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(runningSince = currentTime - 30.seconds),
        )
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertTrue(keep.isEmpty(), "Activity screen must not keep the screen on: $keep")
            val token = state.activityId

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("yoga", state.card.id)
            assertTrue(state.card.fromSheet)
            assertEquals("Home/Workout:w1/Activity:$token/Card:yoga", state.screenPaths.last())

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Activity, state.screen)
            assertEquals("i-yoga", state.activityItemId)

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(AppScreen.Activity, restored.screen)
            assertEquals("i-yoga", restored.activityItemId)
            assertEquals(token, restored.activityId)
            assertEquals("Home/Workout:w1/Activity:$token", restored.screenPaths.last())
            restored.back()
            assertEquals(AppScreen.Workout, restored.screen)
            assertNull(restored.activityItemId)

            // Removing the item from the running workout answers back from the activity.
            workoutActions.workoutFlow.value = fakeWorkout("w1", items = emptyList())
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityUnloggedTimeCountsForFinishAndCancel() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 30),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("На паузе, 0:30") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNull(scene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { workoutActions.finishCalls == 1 && state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "занятие" } }
            assertTrue(scene.nodes().any { it.text() == "Готово" })
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
        } finally {
            scene.closeFrames()
        }

        var cancelTime = workoutNow
        val cancelItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 30),
        )
        val cancelActions = FakeWorkoutActions().apply {
            now = cancelTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(cancelItem))
        }
        val cancelState = AppState().apply { openWorkout("w1") }
        val (cancelScene, cancelClock) = openLogScene(
            cancelState,
            cancelActions,
            now = { cancelTime },
        )
        try {
            repeat(5) { cancelClock.render(cancelScene) }
            cancelState.openProgramMenu()
            cancelClock.settle(cancelScene)
            clickNode(cancelScene, cancelClock, cancelScene.nodeByText("Отменить тренировку"))
            cancelClock.settle(cancelScene)
            assertEquals(ProgramMenu.ASK_DELETE, cancelState.menu)
            assertEquals(0, cancelActions.cancelCalls)
            clickNode(cancelScene, cancelClock, cancelScene.nodeByText("Удалить подходы и выйти"))
            waitUntil(cancelClock, cancelScene) {
                cancelActions.cancelCalls == 1 && cancelState.screen == AppScreen.Home
            }
        } finally {
            cancelScene.closeFrames()
        }
    }

    @Test
    fun activityGoalSignalsOnceWhenRunningReachesPlan() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = currentTime),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        var goals = 0
        val (scene, clock) = openLogScene(
            AppState(),
            workoutActions,
            now = { currentTime },
            onTimerGoal = { goals += 1 },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)
            currentTime = workoutNow + 59.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)
            currentTime = workoutNow + 60.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)
            currentTime = workoutNow + 70.seconds
            repeat(10) { clock.render(scene) }
            assertEquals(1, goals)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityGoalIsSilentWhenPassedBeforeStartLateOrJumpedOver() = withLocale(ru) {
        // Already passed before the timer is observed.
        val passedActions = FakeWorkoutActions().apply {
            now = workoutNow
            workoutFlow.value = fakeWorkout("w1", items = listOf(
                fakeWorkoutItem(
                    "i-yoga",
                    "yoga",
                    plannedMinutes = 1,
                    activity = ActivityTimer(accumulatedSeconds = 120, runningSince = workoutNow),
                ),
            ))
        }
        var passedGoals = 0
        val (passedScene, passedClock) = openLogScene(
            AppState(),
            passedActions,
            now = { workoutNow },
            onTimerGoal = { passedGoals += 1 },
        )
        try {
            repeat(20) { passedClock.render(passedScene) }
            assertEquals(0, passedGoals)
        } finally {
            passedScene.closeFrames()
        }

        // Jumped over the plan with +5 minutes.
        var jumpTime = workoutNow
        val jumpItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = jumpTime),
        )
        val jumpActions = FakeWorkoutActions().apply {
            now = jumpTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(jumpItem))
        }
        var jumpGoals = 0
        val (jumpScene, jumpClock) = openLogScene(
            AppState(),
            jumpActions,
            now = { jumpTime },
            onTimerGoal = { jumpGoals += 1 },
        )
        try {
            repeat(5) { jumpClock.render(jumpScene) }
            jumpTime = workoutNow + 10.seconds
            jumpActions.now = jumpTime
            jumpActions.workoutFlow.value = fakeWorkout("w1", items = listOf(
                jumpItem.copy(activity = ActivityTimer(accumulatedSeconds = 70, runningSince = jumpTime)),
            ))
            repeat(10) { jumpClock.render(jumpScene) }
            assertEquals(0, jumpGoals)
        } finally {
            jumpScene.closeFrames()
        }

        // Noticed more than three seconds after the goal.
        var lateTime = workoutNow
        val lateItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = lateTime),
        )
        val lateActions = FakeWorkoutActions().apply {
            now = lateTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(lateItem))
        }
        var lateGoals = 0
        val (lateScene, lateClock) = openLogScene(
            AppState(),
            lateActions,
            now = { lateTime },
            onTimerGoal = { lateGoals += 1 },
        )
        try {
            repeat(5) { lateClock.render(lateScene) }
            lateTime = workoutNow + 64.seconds
            repeat(10) { lateClock.render(lateScene) }
            assertEquals(0, lateGoals, "A crossing noticed more than 3 seconds late must be silent")
        } finally {
            lateScene.closeFrames()
        }
    }

    @Test
    fun askNotificationsAppearsAfterStartFromHomeAndProgram() = withLocale(ru) {
        val question = "Включить уведомления?"
        val body = "Сигнал об окончании отдыха придёт, даже если экран выключен."

        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val ask = mutableStateOf(true)
        val answers = mutableListOf<Boolean>()
        val (homeScene, homeClock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            askNotifications = { ask.value },
            onNotificationsAnswer = { answers += it },
        )
        try {
            waitForContent(homeScene, homeClock)
            assertFalse(homeScene.nodes().any { it.text() == question })
            clockClickStartFromHome(homeScene, homeClock)
            waitUntil(homeClock, homeScene) { state.screen == AppScreen.Workout }
            waitUntil(homeClock, homeScene) {
                state.notificationsSheet && homeScene.nodes().any { it.text() == question }
            }
            homeClock.settle(homeScene)
            assertTrue(homeScene.nodes().any { it.text() == body })
            assertTrue(homeScene.nodes().any { it.text() == "Включить" })
            assertTrue(homeScene.nodes().any { it.text() == "Не сейчас" })
            assertFalse(
                homeScene.nodes().any { it.text() == "Завершить тренировку" },
                "The workout screen behind the sheet must be blocked",
            )
            assertTrue(answers.isEmpty())
        } finally {
            homeScene.closeFrames()
        }

        val programFlow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val programActions = FakeActions(programFlow)
        val programWorkoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val programState = AppState()
        val (programScene, programClock) = openAskScene(
            state = programState,
            workoutActions = programWorkoutActions,
            actions = programActions,
            askNotifications = { true },
            onNotificationsAnswer = {},
        )
        try {
            waitForContent(programScene, programClock)
            programClock.click(programScene, 100f, 250f)
            programClock.settle(programScene)
            assertEquals(AppScreen.Program, programState.screen)
            assertFalse(programScene.nodes().any { it.text() == question })
            clickNode(programScene, programClock, programScene.nodeByText("Начать тренировку"))
            waitUntil(programClock, programScene) { programState.screen == AppScreen.Workout }
            waitUntil(programClock, programScene) {
                programState.notificationsSheet && programScene.nodes().any { it.text() == question }
            }
        } finally {
            programScene.closeFrames()
        }
    }

    private fun clockClickStartFromHome(
        scene: ImageComposeScene,
        clock: Clock,
    ) {
        clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
    }

    @Test
    fun workoutQuestionDependsOnGroupAndPermission() = withLocale(ru) {
        data class Case(val workouts: Boolean, val enabled: Boolean, val ask: Boolean)

        val cases = listOf(
            Case(workouts = false, enabled = true, ask = true),
            Case(workouts = true, enabled = false, ask = true),
            Case(workouts = true, enabled = true, ask = false),
        )
        for (case in cases) {
            val workoutActions = FakeWorkoutActions().apply {
                workoutFlow.value = fakeWorkout(
                    "w1",
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
            val state = AppState().apply { openWorkout("w1") }
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = workoutActions,
                askNotifications = { true },
                notifications = MutableStateFlow(
                    NotificationSettings(workouts = case.workouts, intakes = true),
                ),
                notificationsEnabled = { case.enabled },
            )
            try {
                repeat(10) { clock.render(scene) }
                if (case.ask) {
                    waitUntil(clock, scene) {
                        state.notificationsSheet &&
                            scene.nodes().any { it.text() == "Включить уведомления?" }
                    }
                    clock.settle(scene)
                    assertTrue(
                        scene.nodes().any {
                            it.text() ==
                                "Сигнал об окончании отдыха придёт, даже если экран выключен."
                        },
                    )
                } else {
                    repeat(20) { clock.render(scene) }
                    assertFalse(state.notificationsSheet, "No question for $case")
                    assertFalse(scene.nodes().any { it.text() == "Включить уведомления?" })
                }
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun askNotificationsNotShownOnOtherScreensOrMenu() = withLocale(ru) {
        val question = "Включить уведомления?"
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val rowItem = fakeWorkoutItem("i-row", "row")
        val activityItem = fakeWorkoutItem("i-yoga", "yoga", plannedMinutes = 30)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", name = "Ноги", items = listOf(rowItem, activityItem))
        }
        val state = AppState()
        val ask = mutableStateOf(true)
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            askNotifications = { ask.value },
            onNotificationsAnswer = {},
        )
        try {
            waitForContent(scene, clock)
            assertFalse(scene.nodes().any { it.text() == question }, "Sheet on Home")
            state.openProgram(flow.value.single().id)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(scene.nodes().any { it.text() == question }, "Sheet on Program")

            state.openWorkout("w1")
            waitUntil(clock, scene) {
                state.notificationsSheet && scene.nodes().any { it.text() == question }
            }

            state.openLog(rowItem, SetKind.WEIGHT_REPS)
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == question }, "Sheet on Log")
            assertFalse(state.notificationsSheet)
            state.back()
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            waitUntil(clock, scene) {
                state.notificationsSheet && scene.nodes().any { it.text() == question }
            }

            state.openActivity(activityItem.id)
            waitUntil(clock, scene) { state.screen == AppScreen.Activity }
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == question }, "Sheet on Activity")
            assertFalse(state.notificationsSheet)
            state.back()
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            waitUntil(clock, scene) {
                state.notificationsSheet && scene.nodes().any { it.text() == question }
            }

            ask.value = false
            clock.settle(scene)
            assertFalse(state.notificationsSheet)
            state.openProgramMenu()
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)
            ask.value = true
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == question }, "Sheet over the menu")
            assertTrue(scene.nodes().any { it.text() == "Тренировка «Ноги»" })
            state.closeMenu()
            waitUntil(clock, scene) {
                state.notificationsSheet && scene.nodes().any { it.text() == question }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun askNotificationsAnswersOnceByButtonOutsideAndBack() = withLocale(ru) {
        val question = "Включить уведомления?"

        fun runCase(
            expected: Boolean,
            answer: (ImageComposeScene, Clock, AppState) -> Unit,
        ) {
            val workoutActions = FakeWorkoutActions().apply {
                workoutFlow.value = fakeWorkout(
                    "w1",
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
            val state = AppState().apply { openWorkout("w1") }
            val ask = mutableStateOf(true)
            val answers = mutableListOf<Boolean>()
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = workoutActions,
                askNotifications = { ask.value },
                onNotificationsAnswer = { answers += it },
            )
            try {
                repeat(10) { clock.render(scene) }
                waitUntil(clock, scene) {
                    state.notificationsSheet && scene.nodes().any { it.text() == question }
                }
                clock.settle(scene)
                answer(scene, clock, state)
                waitUntil(clock, scene) { answers.size == 1 }
                clock.settle(scene)
                assertEquals(listOf(expected), answers)
                assertEquals(AppScreen.Workout, state.screen)
                assertEquals("w1", state.workoutId)
                assertFalse(state.notificationsSheet)
                assertTrue(state.notificationsAnswered)
                assertFalse(scene.nodes().any { it.text() == question })
                // Later changes of askNotifications never show it again and never answer again.
                ask.value = false
                clock.settle(scene)
                ask.value = true
                clock.settle(scene)
                assertFalse(scene.nodes().any { it.text() == question })
                state.answerNotifications(true)
                repeat(5) { clock.render(scene) }
                assertEquals(listOf(expected), answers)
            } finally {
                scene.closeFrames()
            }
        }

        runCase(true) { scene, clock, _ ->
            clickNode(scene, clock, scene.nodeByText("Включить"))
        }
        runCase(false) { scene, clock, _ ->
            clickNode(scene, clock, scene.nodeByText("Не сейчас"))
        }
        runCase(false) { scene, clock, _ ->
            clickNode(scene, clock, scene.nodeByDescription("Закрыть"))
        }
        runCase(false) { scene, clock, state ->
            state.back()
            repeat(5) { clock.render(scene) }
        }

        // Back while the sheet is shown closes only the sheet; the next back leaves the workout.
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                "w1",
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val answers = mutableListOf<Boolean>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            askNotifications = { true },
            onNotificationsAnswer = { answers += it },
        )
        try {
            repeat(10) { clock.render(scene) }
            waitUntil(clock, scene) { state.notificationsSheet }
            state.back()
            waitUntil(clock, scene) { answers == listOf(false) }
            assertEquals(AppScreen.Workout, state.screen)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(listOf(false), answers)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun askNotificationsLateChangeAndRotationKeepOneAnswer() = withLocale(ru) {
        val question = "Включить уведомления?"
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                "w1",
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val ask = mutableStateOf(false)
        val answers = mutableListOf<Boolean>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            askNotifications = { ask.value },
            onNotificationsAnswer = { answers += it },
        )
        try {
            repeat(10) { clock.render(scene) }
            assertFalse(scene.nodes().any { it.text() == question })
            ask.value = true
            waitUntil(clock, scene) { state.notificationsSheet }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Не сейчас"))
            waitUntil(clock, scene) { answers == listOf(false) }
            assertTrue(ask.value)
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == question })
        } finally {
            scene.closeFrames()
        }

        // Rotation before the answer keeps the sheet shown.
        val before = AppState().apply { openWorkout("w1") }
        var beforeAnswers = mutableListOf<Boolean>()
        val (firstScene, firstClock) = openAskScene(
            state = before,
            workoutActions = workoutActions,
            askNotifications = { true },
            onNotificationsAnswer = { beforeAnswers += it },
        )
        var saved: Any? = null
        try {
            repeat(10) { firstClock.render(firstScene) }
            waitUntil(firstClock, firstScene) { before.notificationsSheet }
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(before) }
            }
        } finally {
            firstScene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertTrue(restored.notificationsSheet)
        assertFalse(restored.notificationsAnswered)
        beforeAnswers = mutableListOf()
        val (secondScene, secondClock) = openAskScene(
            state = restored,
            workoutActions = workoutActions,
            askNotifications = { true },
            onNotificationsAnswer = { beforeAnswers += it },
        )
        try {
            repeat(10) { secondClock.render(secondScene) }
            assertTrue(secondScene.nodes().any { it.text() == question })
            clickNode(secondScene, secondClock, secondScene.nodeByText("Включить"))
            waitUntil(secondClock, secondScene) { beforeAnswers == listOf(true) }
            assertEquals(AppScreen.Workout, restored.screen)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(restored) }
            }
        } finally {
            secondScene.closeFrames()
        }

        // Rotation after the answer does not show the sheet again in this process.
        val answered = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertTrue(answered.notificationsAnswered)
        assertFalse(answered.notificationsSheet)
        val (thirdScene, thirdClock) = openAskScene(
            state = answered,
            workoutActions = workoutActions,
            askNotifications = { true },
            onNotificationsAnswer = {},
        )
        try {
            repeat(20) { thirdClock.render(thirdScene) }
            assertFalse(thirdScene.nodes().any { it.text() == question })
            assertEquals(AppScreen.Workout, answered.screen)
        } finally {
            thirdScene.closeFrames()
        }
    }

    @Test
    fun startRequestStartsAWorkoutOnceAndRepeatsAfterNull() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-Ноги")
        val handled = mutableListOf<String>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { request.value?.let { handled += it } },
        )
        try {
            waitUntil(clock, scene) {
                state.screen == AppScreen.Workout && handled.size == 1
            }
            clock.settle(scene)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
            assertEquals("id-Ноги", workoutActions.startedProgram)
            assertEquals(listOf("id-Ноги"), handled)

            // Back from the workout leads to Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(1, handled.size)

            // The same id comes again after null: it is a new request.
            request.value = null
            repeat(5) { clock.render(scene) }
            assertEquals(1, handled.size)
            request.value = "id-Ноги"
            waitUntil(clock, scene) { handled.size == 2 }
            clock.settle(scene)
            // A workout is running, so its screen is opened and no second one starts.
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestOverAMenuClosesIt() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>(null)
        val handled = mutableListOf<String?>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += request.value },
        )
        try {
            waitForContent(scene, clock)
            state.openProgram("id-Ноги")
            clock.settle(scene)
            state.openProgramMenu()
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)

            request.value = "id-Ноги"
            waitUntil(clock, scene) { state.screen == AppScreen.Workout && handled.size == 1 }
            clock.settle(scene)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(1, workoutActions.startCalls)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestInAnyFormLeavesItLikeHome() = withLocale(ru) {
        fun case(open: (AppState) -> Unit) {
            val flow = MutableStateFlow(
                listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
            )
            val actions = FakeActions(flow)
            val workoutActions = FakeWorkoutActions().apply {
                newWorkout = { id, programId ->
                    fakeWorkout(
                        id = id,
                        programId = programId,
                        name = "Ноги",
                        items = listOf(fakeWorkoutItem("i-row", "row")),
                    )
                }
            }
            val state = AppState()
            val request = mutableStateOf<String?>(null)
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = workoutActions,
                actions = actions,
                startProgramId = { request.value },
            )
            try {
                waitForContent(scene, clock)
                open(state)
                repeat(5) { clock.render(scene) }
                request.value = "id-Ноги"
                waitUntil(clock, scene) {
                    state.screen == AppScreen.Workout && workoutActions.startCalls == 1
                }
                clock.settle(scene)
                assertEquals("", state.program.name)
                assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
                assertEquals(OwnDraft(), state.own)
                state.back()
                clock.settle(scene)
                assertEquals(AppScreen.Home, state.screen)
                assertFalse(state.canGoBack)
            } finally {
                scene.closeFrames()
            }
        }

        case { it.openNewProgram(); it.program.name = "Черновик" }
        case {
            it.openNewProgram()
            it.program.name = "Черновик"
            it.openSchedule(it.program.schedule)
            it.scheduleEdit.draft = ScheduleDraft(mode = ScheduleMode.EVERY)
        }
        case {
            it.openProgram("id-Ноги")
            it.openEditProgram("Ноги", ProgramColor.MAIN.first(), emptyList())
            it.program.name = "Другое"
        }
        case {
            it.openNewProgram()
            it.openPicker()
            it.openOwn()
            it.own = it.own.copy(name = "Моё")
        }
    }

    @Test
    fun startRequestWithRunningWorkoutOpensIt() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                "w1",
                programId = "id-Ноги",
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState()
        val request = mutableStateOf<String?>(null)
        val handled = mutableListOf<String?>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += request.value },
        )
        try {
            waitForContent(scene, clock)
            state.openProgram("id-Ноги")
            clock.settle(scene)
            state.openProgramMenu()
            clock.settle(scene)

            request.value = "id-Ноги"
            waitUntil(clock, scene) { state.screen == AppScreen.Workout && handled.size == 1 }
            clock.settle(scene)
            assertEquals("w1", state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(0, workoutActions.startCalls)

            // Over the workout menu of the same workout the menu is closed too.
            request.value = null
            repeat(5) { clock.render(scene) }
            state.openProgramMenu()
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)
            request.value = "id-Ноги"
            waitUntil(clock, scene) { handled.size == 2 }
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestOverRotationIsHandledOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-Ноги")
        var handled = 0
        val (firstScene, firstClock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        var saved: Any? = null
        try {
            waitUntil(firstClock, firstScene) {
                state.screen == AppScreen.Workout && handled == 1
            }
            firstClock.settle(firstScene)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
        } finally {
            firstScene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals("id-Ноги", restored.handledStartId)
        assertEquals("w1", restored.workoutId)
        var restoredHandled = 0
        val (secondScene, secondClock) = openAskScene(
            state = restored,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { "id-Ноги" },
            onStartProgramHandled = { restoredHandled += 1 },
        )
        try {
            repeat(20) { secondClock.render(secondScene) }
            assertEquals(0, restoredHandled)
            assertEquals(1, handled)
            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Workout, restored.screen)
            assertEquals("w1", restored.workoutId)
        } finally {
            secondScene.closeFrames()
        }
    }

    @Test
    fun startRequestForDeletedProgramShowsFailure() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            startError = IllegalArgumentException("Program id-deleted does not exist")
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-deleted")
        var handled = 0
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) {
                handled == 1 && scene.nodes().any { it.text() == "Не удалось начать тренировку" }
            }
            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun reminderOnHomeDoesNotAskOnStart() = withLocale(ru) {
        val question = "Включить уведомления?"
        val flow = MutableStateFlow(
            listOf(
                program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null))).copy(
                    schedule = Schedule(
                        Repeat.EveryDays(3, LocalTime(10, 0)),
                        Reminder.Before(30),
                    ),
                ),
            ),
        )
        val actions = FakeActions(flow)
        val state = AppState()
        val answers = mutableListOf<Boolean>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            actions = actions,
            askNotifications = { true },
            onNotificationsAnswer = { answers += it },
        )
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(state.notificationsSheet)
            assertFalse(scene.nodes().any { it.text() == question })
            assertFalse(state.canGoBack)
            assertTrue(answers.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun choosingReminderInScheduleAsksAtOnceAndKeepsTheChoice() = withLocale(ru) {
        val question = "Включить уведомления?"
        val body = "Напомним о тренировке по расписанию."
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val answers = mutableListOf<Boolean>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            actions = actions,
            askNotifications = { true },
            onNotificationsAnswer = { answers += it },
        )
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(scene.nodes().any { it.text() == question })

            val scheduleRow = scene.nodeContaining("Не задано")
            clock.click(scene, scheduleRow.center().x, scheduleRow.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val reminder = scene.nodeContaining("Напоминание")
            clock.click(scene, reminder.center().x, reminder.center().y)
            clock.settle(scene)
            val done = scene.nodeByText("Готово")
            clickNode(scene, clock, done)
            waitUntil(clock, scene) {
                state.screen == AppScreen.Schedule &&
                    state.notificationsSheet &&
                    scene.nodes().any { it.text() == question }
            }
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == body })
            assertEquals(ReminderChoice.AT, state.scheduleEdit.draft.reminder)
            assertFalse(
                scene.nodes().any { it.text() == "Спина" },
                "The screen behind the sheet must have no semantics",
            )
            assertTrue(answers.isEmpty())
            // Back closes the sheet, the reminder stays chosen and the note shows.
            state.back()
            waitUntil(clock, scene) { !state.notificationsSheet }
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(ReminderChoice.AT, state.scheduleEdit.draft.reminder)
            assertTrue(scene.nodes().any { it.text() == "Уведомления о тренировках выключены в настройках" })
            assertTrue(scene.nodes().any { it.text() == "Открыть настройки" })
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            waitUntil(clock, scene) { state.screen == AppScreen.Program }
            clock.settle(scene)
            assertNotNull(flow.value.single().schedule?.reminder?.takeIf { it != Reminder.None })
            assertFalse(state.notificationsSheet)
            assertTrue(answers.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun enablingFromScheduleSwitchesGroupAndKindAndAsksTheSystem() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val notificationsFlow = MutableStateFlow(NotificationSettings())
        val settingActions = NotificationSettingActions(notificationsFlow)
        val state = AppState()
        var enables = 0
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            actions = actions,
            askNotifications = { true },
            notifications = notificationsFlow,
            notificationsEnabled = { false },
            settingActions = settingActions,
            onEnableNotifications = { enables += 1 },
        )
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val scheduleRow = scene.nodeContaining("Не задано")
            clock.click(scene, scheduleRow.center().x, scheduleRow.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val reminder = scene.nodeContaining("Напоминание")
            clock.click(scene, reminder.center().x, reminder.center().y)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.notificationsSheet }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Включить"))
            waitUntil(clock, scene) { enables == 1 }
            clock.settle(scene)
            assertTrue(notificationsFlow.value.workouts)
            assertTrue(notificationsFlow.value.workoutReminders)
            assertTrue(settingActions.calls.contains("notify_workouts:true"))
            assertFalse(state.notificationsSheet)
            assertEquals(ReminderChoice.AT, state.scheduleEdit.draft.reminder)
            // The permission is still missing, so the note stays.
            assertTrue(scene.nodes().any { it.text() == "Уведомления о тренировках выключены в настройках" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun scheduleReminderQuestionDependsOnGroupKindAndPermission() = withLocale(ru) {
        data class Case(val notifications: NotificationSettings, val enabled: Boolean, val ask: Boolean)

        val cases = listOf(
            Case(NotificationSettings(workouts = false), enabled = true, ask = true),
            Case(
                NotificationSettings(workouts = true, workoutReminders = false),
                enabled = true,
                ask = true,
            ),
            Case(
                NotificationSettings(workouts = true, workoutReminders = true),
                enabled = false,
                ask = true,
            ),
            Case(
                NotificationSettings(workouts = true, workoutReminders = true),
                enabled = true,
                ask = false,
            ),
        )
        for (case in cases) {
            val flow = MutableStateFlow(listOf(program("Спина")))
            val actions = FakeActions(flow)
            val state = AppState()
            val notificationsFlow = MutableStateFlow(case.notifications)
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = FakeWorkoutActions(),
                actions = actions,
                askNotifications = { true },
                notifications = notificationsFlow,
                notificationsEnabled = { case.enabled },
            )
            try {
                waitForContent(scene, clock)
                clock.click(scene, 100f, 250f)
                clock.settle(scene)
                val scheduleRow = scene.nodeContaining("Не задано")
                clock.click(scene, scheduleRow.center().x, scheduleRow.center().y)
                clock.settle(scene)
                val every = scene.nodeContaining("Раз в несколько дней")
                clock.click(scene, every.center().x, every.center().y)
                clock.render(scene)
                val reminder = scene.nodeContaining("Напоминание")
                clock.click(scene, reminder.center().x, reminder.center().y)
                clock.settle(scene)
                clickNode(scene, clock, scene.nodeByText("Готово"))
                if (case.ask) {
                    waitUntil(clock, scene) { state.notificationsSheet }
                } else {
                    repeat(20) { clock.render(scene) }
                    assertFalse(state.notificationsSheet, "No question with $case")
                }
                assertEquals(ReminderChoice.AT, state.scheduleEdit.draft.reminder)
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun savingScheduleWithoutReminderDoesNotAskNotifications() = withLocale(ru) {
        val question = "Включить уведомления?"
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            actions = actions,
            askNotifications = { true },
        )
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val scheduleRow = scene.nodeContaining("Не задано")
            clock.click(scene, scheduleRow.center().x, scheduleRow.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(30) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(Reminder.None, flow.value.single().schedule?.reminder)
            assertFalse(state.notificationsSheet)
            assertFalse(scene.nodes().any { it.text() == question })
            assertFalse(
                scene.nodes().any {
                    it.text() == "Уведомления о тренировках выключены в настройках"
                },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramReminderAsksWhileChoosingInSchedule() = withLocale(ru) {
        val question = "Включить уведомления?"
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val notificationsFlow = MutableStateFlow(NotificationSettings())
        val settingActions = NotificationSettingActions(notificationsFlow)
        val state = AppState()
        var enables = 0
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            actions = actions,
            askNotifications = { true },
            notifications = notificationsFlow,
            notificationsEnabled = { false },
            settingActions = settingActions,
            onEnableNotifications = { enables += 1 },
        )
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            state.program.name = "Ноги дома"
            clock.render(scene)

            val placeholder = scene.nodeContaining("По желанию: дни, время, напоминания")
            clock.click(scene, placeholder.center().x, placeholder.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val reminder = scene.nodeContaining("Напоминание")
            clock.click(scene, reminder.center().x, reminder.center().y)
            clock.settle(scene)
            val done = scene.nodeByText("Готово")
            clickNode(scene, clock, done)
            waitUntil(clock, scene) {
                state.screen == AppScreen.Schedule &&
                    state.notificationsSheet &&
                    scene.nodes().any { it.text() == question }
            }
            clock.settle(scene)
            val enable = scene.nodeByText("Включить")
            clickNode(scene, clock, enable)
            waitUntil(clock, scene) { enables == 1 }
            clock.settle(scene)
            assertTrue(notificationsFlow.value.workouts)
            assertFalse(state.notificationsSheet)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertFalse(scene.nodes().any { it.text() == question })

            val create = scene.nodeContaining("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            waitUntil(clock, scene) { state.screen == AppScreen.Program }
            repeat(20) { clock.render(scene) }
            assertNotNull(flow.value.single().schedule?.reminder?.takeIf { it != Reminder.None })
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(state.notificationsSheet)
            assertFalse(scene.nodes().any { it.text() == question })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appAskNotifyRu() = screenshots("ask-notify-ru") {
        AskNotifyContent()
    }

    @Test
    fun appAskNotifyEn() = screenshots(
        name = "ask-notify-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        AskNotifyContent()
    }

    @Composable
    private fun AskNotifyContent() {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember {
            FakeWorkoutActions().apply {
                workoutFlow.value = fakeWorkout(
                    "w1",
                    name = "Ноги",
                    items = listOf(
                        fakeWorkoutItem(
                            "i-row",
                            "row",
                            restSeconds = 90,
                            weightStepGrams = 2500,
                            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                        ),
                    ),
                )
            }
        }
        val state = remember { AppState().apply { openWorkout("w1") } }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            workoutActions = workoutActions,
            now = { Instant.parse("2026-12-24T18:24:00Z") },
            askNotifications = true,
        )
    }

    @Test
    fun appAskNotifyScheduleRu() = screenshots(
        name = "ask-notify-schedule",
        screens = listOf(TestScreen.PHONE360, TestScreen.NARROW),
    ) {
        AskNotifyScheduleContent(ask = true)
    }

    @Test
    fun appAskNotifyScheduleNoteRu() = screenshots(
        name = "ask-notify-schedule-note",
        screens = listOf(TestScreen.PHONE360, TestScreen.NARROW),
    ) {
        AskNotifyScheduleContent(ask = false)
    }

    @Composable
    private fun AskNotifyScheduleContent(ask: Boolean) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember { MutableStateFlow(listOf(program("Ноги"))) }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember { FakeWorkoutActions() }
        val state = remember(ask) {
            AppState().apply {
                openNewProgram()
                program.name = "Ноги"
                openSchedule(
                    ScheduleDraft(
                        mode = ScheduleMode.EVERY,
                        everyDays = 3,
                        timed = true,
                        reminder = ReminderChoice.AT,
                    ),
                )
                if (ask) showNotifications(NotificationAsk.PROGRAM)
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            workoutActions = workoutActions,
            now = { Instant.parse("2026-12-24T18:24:00Z") },
            notificationsEnabled = false,
        )
    }

    @Test
    fun appAskNotifyIntakeRu() = screenshots(
        name = "ask-notify-intake",
        screens = listOf(TestScreen.PHONE360, TestScreen.NARROW),
    ) {
        AskNotifyIntakeContent(ask = true)
    }

    @Test
    fun appAskNotifyIntakeNoteRu() = screenshots(
        name = "ask-notify-intake-note",
        screens = listOf(TestScreen.PHONE360, TestScreen.NARROW),
    ) {
        AskNotifyIntakeContent(ask = false)
    }

    @Composable
    private fun AskNotifyIntakeContent(ask: Boolean) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember { FakeWorkoutActions() }
        val state = remember(ask) {
            AppState().apply {
                openIntakes()
                intake.openAdd()
                val fresh = newIntakeDraft("Омега-3", today)
                val base = fresh.copy(
                    times = listOf(
                        DraftTime(1, LocalTime(8, 0), "1"),
                        DraftTime(2, LocalTime(20, 0), "1"),
                    ),
                    reminder = IntakeReminder(on = true),
                    initial = null,
                )
                intake.openEditor(base.copy(initial = base))
                intake.openEditorReminders()
                if (ask) showNotifications(NotificationAsk.INTAKE)
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            workoutActions = workoutActions,
            now = { Instant.parse("2026-12-24T18:24:00Z") },
            notificationsEnabled = false,
        )
    }

    @Test
    fun appLogRu() = screenshots("app-log-ru", screens = listOf(TestScreen.NORMAL)) {
        val dark = BybbTheme.colors == DarkBybbColors
        val item = WorkoutItem(
            id = "i-row",
            exerciseId = "row",
            restSeconds = 90,
            weightStepGrams = 2500,
            prepSeconds = null,
            plannedMinutes = null,
            done = false,
            sets = listOf(
                WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                WorkoutSet("s2", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
            ),
            last = LastResult(
                date = LocalDate(2026, 12, 21),
                sets = listOf(
                    WorkoutSet("l1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                ),
            ),
        )
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember {
            FakeWorkoutActions().apply {
                now = Instant.parse("2026-12-24T18:34:00Z")
                workoutFlow.value = fakeWorkout("w1", name = "Спина и ноги", items = listOf(item))
            }
        }
        val state = remember {
            AppState().apply {
                openWorkout("w1")
                openLog(item, SetKind.WEIGHT_REPS)
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            workoutActions = workoutActions,
            now = { Instant.parse("2026-12-24T18:34:00Z") },
        )
    }

    private fun collectText(content: @Composable () -> String): String {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = content()
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        return requireNotNull(result) { "Text was not composed" }
    }

    private fun historyAt(
        id: String,
        programId: String? = null,
        name: String = "Спина",
        date: LocalDate = today,
        hour: Int = 18,
    ): HistoryWorkout {
        val hourText = hour.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date}T$hourText:00:00Z")
        return HistoryWorkout(
            id = id,
            programId = programId,
            name = name,
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 40.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    private fun repeatScene(
        flow: MutableStateFlow<List<Program>>,
        actions: FakeActions,
        workoutActions: FakeWorkoutActions,
        history: Flow<List<HistoryWorkout>>,
        state: AppState = AppState(),
        startProgramId: () -> String? = { null },
        onStartProgramHandled: () -> Unit = {},
        todayValue: () -> LocalDate = { today },
    ): Pair<ImageComposeScene, Clock> {
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = todayValue(),
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
                history = history,
                startProgramId = startProgramId(),
                onStartProgramHandled = onStartProgramHandled,
            )
        }
        return scene to clock
    }

    private fun repeatProgram(name: String): Program =
        program(name, items = listOf(ProgramItem("i-row", "row", null, null, null, null)))

    private fun checkRepeatSheet(
        programName: String,
        play: String,
        title: String,
        edit: String,
        another: String,
    ) {
        val flow = MutableStateFlow(listOf(repeatProgram(programName)))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-$programName")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription(play))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == title } }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals("id-$programName", state.repeatProgramId)
            assertTrue(scene.nodes().any { it.text() == edit })
            val again = scene.nodeByText(another)

            clickNode(scene, clock, again)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text() == title })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatWorkoutSheetRu(): Unit = withLocale(ru) {
        checkRepeatSheet(
            programName = "Спина",
            play = "Спина: начать тренировку",
            title = "«Спина» сегодня уже сделана",
            edit = "Изменить сделанную",
            another = "Начать ещё одну",
        )
    }

    @Test
    fun repeatWorkoutSheetEn(): Unit = withLocale(Locale.ENGLISH) {
        checkRepeatSheet(
            programName = "Back",
            play = "Back: start the workout",
            title = "\"Back\" is already done today",
            edit = "Edit the finished one",
            another = "Start another one",
        )
    }

    @Test
    fun repeatSheetEditOpensLatestFinishedWorkoutOfProgramToday(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        workoutActions.finishedFlow.value = fakeFinished(
            id = "w-new",
            programId = "id-Спина",
            name = "Спина",
            items = listOf(
                fakeWorkoutItem(
                    "i-row",
                    "row",
                    sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    done = true,
                ),
            ),
        )
        val history = MutableStateFlow(
            listOf(
                historyAt("w-old", programId = "id-Спина", hour = 8),
                historyAt("w-new", programId = "id-Спина", hour = 18),
                historyAt("w-other", programId = "id-p2", hour = 20),
            ),
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Изменить сделанную"))
            waitUntil(clock, scene) { state.screen == AppScreen.EditPast }
            clock.settle(scene)

            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertEquals("w-new", state.summaryWorkoutId)
            assertEquals(
                listOf(
                    "Home",
                    "Home/History",
                    "Home/History/Summary:w-new",
                    "Home/History/Summary:w-new/EditPast:w-new",
                ),
                state.screenPaths,
            )

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Summary, state.screen)
            assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w-new"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.History, state.screen)
            assertEquals(listOf("Home", "Home/History"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(listOf("Home"), state.screenPaths)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatSheetBackAndOutsideTapCloseWithoutStarting(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            state.back()
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertEquals(0, workoutActions.startCalls)
            assertFalse(scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" })

            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            clock.click(scene, 20f, 20f)
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programStartAndReminderUseTheRepeatSheet(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals("id-Спина", state.repeatProgramId)

            clickNode(scene, clock, scene.nodeByText("Начать ещё одну"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val workoutActions2 = FakeWorkoutActions()
        val history2 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state2 = AppState()
        val request = mutableStateOf<String?>("id-Спина")
        val handled = mutableListOf<String>()
        val (scene2, clock2) = repeatScene(
            flow2,
            actions2,
            workoutActions2,
            history2,
            state2,
            startProgramId = { request.value },
            onStartProgramHandled = { request.value?.let { handled += it } },
        )
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) {
                handled == listOf("id-Спина") &&
                    scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock2.settle(scene2)
            assertEquals(AppScreen.Home, state2.screen)
            assertEquals("id-Спина", state2.repeatProgramId)
            assertEquals(0, workoutActions2.startCalls)
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun fourWorkoutsTodayStartAndFiveShowTheLimit(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") },
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val workoutActions2 = FakeWorkoutActions()
        val history2 = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state2 = AppState()
        val (scene2, clock2) = repeatScene(flow2, actions2, workoutActions2, history2, state2)
        try {
            waitForContent(scene2, clock2)
            clock2.settle(scene2)
            clickNode(scene2, clock2, scene2.nodeByDescription("Спина: начать тренировку"))
            val limit = "Сегодня уже 5 тренировок. Больше за день добавить нельзя."
            waitUntil(clock2, scene2) { scene2.nodes().any { it.text() == limit } }
            clock2.settle(scene2)
            assertEquals(0, workoutActions2.startCalls)
            assertEquals(AppScreen.Home, state2.screen)
            assertNull(state2.repeatProgramId)
            assertFalse(scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" })
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun dailyLimitMessageInEnglish(): Unit = withLocale(Locale.ENGLISH) {
        val flow = MutableStateFlow(listOf(repeatProgram("Back")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4", "w5").map { historyAt(it, programId = "id-other") },
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Back: start the workout"))
            val limit = "You already have 5 workouts today. No more can be added."
            waitUntil(clock, scene) { scene.nodes().any { it.text() == limit } }
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun yesterdayWorkoutsDoNotCount(): Unit = withLocale(ru) {
        val yesterday = LocalDate(2026, 12, 23)
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, date = yesterday) } +
                historyAt("w5", programId = "id-Спина", date = yesterday),
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text().contains("Больше за день") })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deletedWorkoutDoesNotCount(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        workoutActions.finishedFlow.value = fakeFinished(
            id = "w5",
            programId = "id-Спина",
            name = "Спина",
            items = listOf(
                fakeWorkoutItem(
                    "i-row",
                    "row",
                    sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    done = true,
                ),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        workoutActions.deleteFinishedGate = gate
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w5")
        }
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Что сделано" } }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            waitUntil(clock, scene) { state.menu == ProgramMenu.MAIN }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить тренировку"))
            waitUntil(clock, scene) { state.menu == ProgramMenu.ASK_DELETE }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить"))
            clock.render(scene)
            assertEquals(1, workoutActions.deleteFinishedCalls)
            assertTrue(history.value.any { it.id == "w5" }, "History still has the workout")

            state.goHome()
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)

            gate.complete(Unit)
            clock.settle(scene)
            assertEquals(1, workoutActions.deleteFinishedCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningWorkoutOpensWithoutQuestionFromReminder(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w-run",
                programId = "id-Спина",
                name = "Спина",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state = AppState()
        val request = mutableStateOf<String?>("id-Спина")
        var handled = 0
        val (scene, clock) = repeatScene(
            flow,
            actions,
            workoutActions,
            history,
            state,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { handled == 1 && state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals("w-run", state.workoutId)
            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(
                scene.nodes().any { it.text() == "Сегодня уже 5 тренировок. Больше за день добавить нельзя." },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateHistoryKeepsTapAndStartsOnce(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableSharedFlow<List<HistoryWorkout>>(replay = 1)
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            val play = scene.nodeByDescription("Спина: начать тренировку")
            clickNode(scene, clock, play)
            clickNode(scene, clock, play)
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls, "Started before the history arrived")
            assertEquals(AppScreen.Home, state.screen)

            history.tryEmit(emptyList())
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateHistoryShowsTheRepeatSheetAfterArrival(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableSharedFlow<List<HistoryWorkout>>(replay = 1)
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)

            history.tryEmit(listOf(historyAt("w1", programId = "id-Спина")))
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals("id-Спина", state.repeatProgramId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatSheetSurvivesRestore(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val historyList = listOf(historyAt("w1", programId = "id-Спина"))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, flowOf(historyList), state)
        var saved: Any? = null
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
        } finally {
            scene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals("id-Спина", restored.repeatProgramId)
        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val (scene2, clock2) = repeatScene(
            flow2,
            actions2,
            workoutActions,
            flowOf(historyList),
            restored,
        )
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) {
                scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock2.settle(scene2)
            clickNode(scene2, clock2, scene2.nodeByText("Начать ещё одну"))
            waitUntil(clock2, scene2) { restored.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun repeatSheetClosesWhenProgramWorkoutOrDayDisappears(): Unit = withLocale(ru) {
        val title = "«Спина» сегодня уже сделана"
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState().apply { showRepeatWorkout("id-Спина") }
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == title } }
            clock.settle(scene)

            flow.value = emptyList()
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text() == title })
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val history2 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state2 = AppState().apply { showRepeatWorkout("id-Спина") }
        val (scene2, clock2) = repeatScene(flow2, actions2, workoutActions, history2, state2)
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) { scene2.nodes().any { it.text() == title } }
            clock2.settle(scene2)

            history2.value = emptyList()
            clock2.settle(scene2)
            assertNull(state2.repeatProgramId)
            assertFalse(scene2.nodes().any { it.text() == title })
        } finally {
            scene2.closeFrames()
        }

        val flow3 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions3 = FakeActions(flow3)
        val history3 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state3 = AppState().apply { showRepeatWorkout("id-Спина") }
        val currentToday = mutableStateOf(today)
        val (scene3, clock3) = repeatScene(
            flow3,
            actions3,
            workoutActions,
            history3,
            state3,
            todayValue = { currentToday.value },
        )
        try {
            waitForContent(scene3, clock3)
            waitUntil(clock3, scene3) { scene3.nodes().any { it.text() == title } }
            clock3.settle(scene3)

            currentToday.value = LocalDate(2026, 12, 25)
            clock3.settle(scene3)
            assertNull(state3.repeatProgramId)
            assertFalse(scene3.nodes().any { it.text() == title })
        } finally {
            scene3.closeFrames()
        }
    }

    @Test
    fun repeatWorkoutRu() = screenshots("repeat-workout-ru") {
        RepeatWorkoutContent("Спина")
    }

    @Test
    fun repeatWorkoutEn() = screenshots(
        name = "repeat-workout-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        RepeatWorkoutContent("Back")
    }

    @Test
    fun repeatWorkoutLongRu() = screenshots(
        name = "repeat-workout-long-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.NORMAL),
    ) {
        RepeatWorkoutContent("Спина, ноги и пресс: длинная тренировка на всю неделю")
    }

    @Composable
    private fun RepeatWorkoutContent(programName: String) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(listOf(repeatProgram(programName)))
        }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember { FakeWorkoutActions() }
        val history = remember {
            flowOf(listOf(historyAt("w1", programId = "id-$programName", name = programName)))
        }
        val state = remember { AppState().apply { showRepeatWorkout("id-$programName") } }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            exerciseNotes = workoutActions.notesFlow,
            workoutActions = workoutActions,
            now = { workoutNow },
            history = history,
        )
    }

    private fun waitForContent(scene: ImageComposeScene, clock: Clock) {
        var content = false
        repeat(20) {
            val image = clock.render(scene)
            if (!isBackgroundOnly(image)) content = true
            if (content) return
        }
        assertTrue(content, "Content did not appear")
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

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
    }

    private fun figurePixels(scene: ImageComposeScene, clock: Clock): List<Int> {
        val bounds = scene.nodeByDescription("Название программы").boundsInRoot
        val image = clock.render(scene)
        val x0 = (bounds.right + 10f).toInt().coerceIn(0, image.width - 1)
        val x1 = (bounds.right + 120f).toInt().coerceIn(0, image.width - 1)
        val y0 = (bounds.center.y - 40f).toInt().coerceIn(0, image.height - 1)
        val y1 = (bounds.center.y + 40f).toInt().coerceIn(0, image.height - 1)
        return Bitmap.makeFromImage(image).use { bitmap ->
            buildList {
                for (y in y0..y1) {
                    for (x in x0..x1) {
                        add(bitmap.getColor(x, y))
                    }
                }
            }
        }
    }

    private fun ImageComposeScene.nodeContaining(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            text in node.text() && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node containing '$text' was not found")

    private fun ImageComposeScene.nodeByText(text: String, prefix: Boolean = false): SemanticsNode =
        nodes().firstOrNull { node ->
            val value = node.text()
            val matches = if (prefix) value.startsWith(text) else value == text
            matches && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.scrollUntilText(clock: Clock, text: String): SemanticsNode {
        repeat(60) {
            nodes().firstOrNull { node ->
                node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
            }?.let { return it }
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(195f, 500f),
                scrollDelta = Offset(0f, 10f),
            )
            clock.render(this)
        }
        return nodeByText(text)
    }

    private fun SemanticsNode.runAction(label: String) {
        val action = config[SemanticsActions.CustomActions].first { it.label == label }
        assertTrue(action.action())
    }

    private fun Image.hasMessageBar(): Boolean =
        hasColor(MessageBarColor, 0..width, (height - 145)..(height - 90), step = 1)

    private fun Image.hasColor(
        color: Int,
        xRange: IntRange,
        yRange: IntRange,
        step: Int = 2,
    ): Boolean = Bitmap.makeFromImage(this).use { bitmap ->
        var y = yRange.first
        while (y <= yRange.last) {
            var x = xRange.first
            while (x <= xRange.last) {
                if (bitmap.getColor(x, y) == color) return@use true
                x += step
            }
            y += step
        }
        false
    }

    private fun isBackgroundOnly(image: Image): Boolean {
        val colors = sampledColors(image)
        return colors.size == 1 && BackgroundColor in colors
    }

    private fun sampledColors(image: Image): Set<Int> =
        Bitmap.makeFromImage(image).use { bitmap ->
            val colors = mutableSetOf<Int>()
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    colors += bitmap.getColor(x, y)
                    x += 2
                }
                y += 2
            }
            colors
        }

    private fun ImageComposeScene.notifySwitchNode(): SemanticsNode =
        nodes().firstOrNull { node ->
            val title = "Уведомления во время тренировки"
            val texts = node.config.valueOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text } ?: ""
            title in texts &&
                node.config.valueOrNull(SemanticsProperties.ToggleableState) != null &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("The workout notifications switch was not found")

    private fun ImageComposeScene.notifySwitchState(): ToggleableState =
        notifySwitchNode().config[SemanticsProperties.ToggleableState]

    @Test
    fun programNotifyDuringShownValueInThreeStates() = withLocale(ru) {
        data class Case(
            val name: String,
            val choice: Boolean?,
            val settings: NotificationSettings,
            val expected: ToggleableState,
            val note: Boolean,
        )
        val cases = listOf(
            Case("no choice, kind off", null, NotificationSettings(), ToggleableState.Off, false),
            Case(
                "no choice, kind on",
                null,
                NotificationSettings(workouts = true),
                ToggleableState.On,
                false,
            ),
            Case(
                "explicit off, kind on",
                false,
                NotificationSettings(workouts = true),
                ToggleableState.Off,
                false,
            ),
            Case("explicit on, kind off", true, NotificationSettings(), ToggleableState.On, true),
        )
        for (case in cases) {
            val state = AppState().apply {
                openNewProgram()
                program.notifyDuring = case.choice
            }
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = FakeWorkoutActions(),
                notifications = flowOf(case.settings),
                notificationsEnabled = { true },
            )
            try {
                waitForContent(scene, clock)
                clock.render(scene)
                assertEquals(case.expected, scene.notifySwitchState(), case.name)
                val texts = scene.nodes().map { it.text() }
                assertEquals(
                    case.note,
                    texts.any { "Уведомления о тренировках выключены в настройках" in it },
                    case.name,
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun programNotifyDuringTapAsksOnceAndKeepsChoiceWithNote() = withLocale(ru) {
        val notifications = MutableStateFlow(NotificationSettings(workouts = false))
        val settingActions = NotificationSettingActions(notifications)
        val state = AppState().apply {
            openNewProgram()
            program.name = "Ноги"
        }
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            notifications = notifications,
            notificationsEnabled = { false },
            settingActions = settingActions,
        )
        try {
            waitForContent(scene, clock)
            clock.render(scene)
            assertEquals(ToggleableState.Off, scene.notifySwitchState())
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(10) { clock.render(scene) }
            assertEquals(true, state.program.notifyDuring)
            assertTrue(state.notificationsSheet)
            assertTrue(scene.nodes().any { it.text() == "Включить уведомления?" })
            assertTrue(
                scene.nodes().any {
                    it.text() == "Сигнал об окончании отдыха придёт, даже если экран выключен."
                },
            )

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Не сейчас"))
            clock.settle(scene)
            assertFalse(state.notificationsSheet)
            assertEquals(true, state.program.notifyDuring)
            assertEquals(ToggleableState.On, scene.notifySwitchState())
            assertTrue(
                scene.nodes().any {
                    "Уведомления о тренировках выключены в настройках" in it.text()
                },
            )
            val openSettings = scene.nodeByText("Открыть настройки")
            clickNode(scene, clock, openSettings)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.SettingsNotifications, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringEnableTurnsTheKindOn() = withLocale(ru) {
        val notifications = MutableStateFlow(NotificationSettings(workouts = false))
        val settingActions = NotificationSettingActions(notifications)
        val state = AppState().apply { openNewProgram() }
        var enabledAsked = false
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            notifications = notifications,
            notificationsEnabled = { false },
            settingActions = settingActions,
            onEnableNotifications = { enabledAsked = true },
        )
        try {
            waitForContent(scene, clock)
            clock.render(scene)
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(10) { clock.render(scene) }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Включить"))
            clock.settle(scene)
            waitUntil(clock, scene) {
                "notify_workouts:true" in settingActions.calls && enabledAsked
            }
            assertEquals(true, notifications.value.duringWorkoutOn)
            assertEquals(true, state.program.notifyDuring)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringEditIsSavedAndBackDiscardsDraft() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(
            listOf(
                Program(
                    id = "id-Спина",
                    name = "Спина",
                    color = ProgramColor.MAIN.first(),
                    schedule = null,
                    items = listOf(item),
                    lastWorkout = null,
                    notifyDuring = true,
                ),
            ),
        )
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
                notifications = flowOf(NotificationSettings(workouts = true)),
                notificationsEnabled = true,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Изменить"))
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals(true, state.program.notifyDuring)
            clock.render(scene)
            assertEquals(ToggleableState.On, scene.notifySwitchState())

            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(5) { clock.render(scene) }
            assertEquals(false, state.program.notifyDuring)
            assertEquals(0, actions.notifyCalls)
            assertEquals(true, flow.value.single().notifyDuring)

            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            clock.settle(scene)
            assertEquals(1, actions.notifyCalls)
            assertEquals("id-Спина" to false, actions.notifies.single())
            assertEquals(false, flow.value.single().notifyDuring)
            assertEquals(AppScreen.Program, state.screen)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(5) { clock.render(scene) }
            assertEquals(true, state.program.notifyDuring)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.program.notifyDuring)
            assertEquals(1, actions.notifyCalls)
            assertEquals(false, flow.value.single().notifyDuring)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringDraftSurvivesSavedState() = withLocale(ru) {
        val state = AppState().apply {
            openNewProgram()
            program.notifyDuring = true
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(true, restored.program.notifyDuring)

        val unset = AppState().apply { openNewProgram() }
        assertEquals(null, unset.program.notifyDuring)
        val savedUnset = with(AppState.Saver) {
            with(SaverScope { true }) { save(unset) }
        }
        val restoredUnset = assertNotNull(AppState.Saver.restore(assertNotNull(savedUnset)))
        assertEquals(null, restoredUnset.program.notifyDuring)
    }

    @Test
    fun firstWorkoutQuestionNotShownForProgramWithNotificationsOff() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                    notifyDuring = false,
                )
            }
        }
        val state = AppState()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            askNotifications = { true },
            onNotificationsAnswer = {},
        )
        try {
            waitForContent(scene, clock)
            clockClickStartFromHome(scene, clock)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(10) { clock.render(scene) }
            assertFalse(state.notificationsSheet)
            assertFalse(scene.nodes().any { it.text() == "Включить уведомления?" })
            assertFalse(state.notificationsAnswered)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramPictureIsUnsavedThenSavedAndShownOnHomeCard() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            val option = programFigureGroups().first().options.first()
            val figureName = option.exercise.nameRu

            val createCard = scene.nodeByText("Создать программу")
            clock.click(scene, createCard.center().x, createCard.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            // Choose a picture, then leave the form: the choice is only a draft.
            val picture = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, picture.center().x, picture.center().y)
            clock.settle(scene)
            assertTrue(state.program.pictureOpen)
            val tile = scene.nodeByDescription(figureName)
            clock.click(scene, tile.center().x, tile.center().y)
            clock.settle(scene)
            assertFalse(state.program.pictureOpen)
            assertEquals(option.move.key, state.program.figure)
            assertTrue(scene.nodes().all { it.description() != figureName }, "Grid did not close")

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.program.figure)

            val createAgain = scene.nodeByText("Создать программу")
            clock.click(scene, createAgain.center().x, createAgain.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertNull(state.program.figure)
            state.program.name = "Ноги"
            clock.render(scene)

            val pictureAgain = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, pictureAgain.center().x, pictureAgain.center().y)
            clock.settle(scene)
            val tileAgain = scene.nodeByDescription(figureName)
            clock.click(scene, tileAgain.center().x, tileAgain.center().y)
            clock.settle(scene)
            val create = scene.nodeByText("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals(option.move.key, actions.created.single().figure)
            assertEquals(AppScreen.Program, state.screen)
            val saved = flow.value.single()
            assertEquals(option.move.key, saved.figure)
            assertEquals(option.move, homeState(flow.value, today, ExerciseLibrary()).programs.single().move)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editProgramPictureCanBeChosenAndSetBackToAutomatic() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(
            listOf(program("Спина", items = listOf(item)).copy(figure = "curl")),
        )
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("curl", state.program.figure)

            val picture = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, picture.center().x, picture.center().y)
            clock.settle(scene)
            // Leaving the grid with back keeps the old choice.
            val title = scene.nodeByText("Картинка")
            clock.click(scene, title.boundsInRoot.left + 20f, title.center().y)
            clock.settle(scene)
            assertEquals("curl", state.program.figure)
            assertFalse(state.program.pictureOpen)

            val pictureAgain = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, pictureAgain.center().x, pictureAgain.center().y)
            clock.settle(scene)
            val automatic = scene.nodeByDescription("Автоматически. По первому упражнению")
            clock.click(scene, automatic.center().x, automatic.center().y)
            clock.settle(scene)
            assertNull(state.program.figure)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(actions.figures.isNotEmpty())
            assertNull(actions.figures.last().second)
            assertNull(flow.value.single().figure)
        } finally {
            scene.closeFrames()
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
        val BackgroundColor = LightBybbColors.background.toArgb()
        val MessageBarColor = LightBybbColors.text.toArgb()
        val TileBlue = 0xFF1F3FD6.toInt()
    }
}
