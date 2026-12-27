package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.intake.IntakePage
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.intake.newIntakeDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlin.math.abs

class LockAppTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val now = Instant.parse("2026-12-24T18:24:00Z")
    private val lockMessage =
        "Дневник закрыт. Откройте его отпечатком, лицом или кодом телефона."
    private val noScreenLockMessage =
        "Сначала включите блокировку экрана в настройках телефона"

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS) {
            time += stepNanos
            scene.frame(time)
        }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }

        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    private class FakeLockActions(
        initialChoice: AppLockChoice = AppLockChoice.OFF,
        initialLocked: Boolean = false,
        initialSecure: Boolean = true,
    ) : LockActions {
        override var choice: AppLockChoice by mutableStateOf(initialChoice)
        override var locked: Boolean by mutableStateOf(initialLocked)
        override var deviceSecure: Boolean by mutableStateOf(initialSecure)

        val changes = mutableListOf<AppLockChoice>()
        var openCalls = 0
        var refuse = false
        var unlockOnOpen = false

        override suspend fun change(choice: AppLockChoice): Boolean {
            changes += choice
            if (refuse) return false
            this.choice = choice
            return true
        }

        override fun open() {
            openCalls += 1
            if (unlockOnOpen) locked = false
        }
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
        override suspend fun setFigure(id: String, figure: String?) = Unit
        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
        override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")
        override suspend fun copy(id: String, name: String): String = error("Not used")
        override suspend fun delete(id: String) = error("Not used")
        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) =
            error("Not used")
        override suspend fun restoreDay(programId: String, day: LocalDate) = error("Not used")
    }

    private object NoWorkoutActions : WorkoutActions {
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
        override suspend fun setNote(workoutId: String, note: String) = error("Not used")
        override suspend fun deleteFinished(id: String) = error("Not used")
        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) = error("Not used")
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
        override suspend fun setFinishedActivity(itemId: String, seconds: Int) = error("Not used")
        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }

    private inner class Harness(
        val state: AppState,
        val lock: FakeLockActions,
        val clock: Clock,
        val scene: ImageComposeScene,
        val handled: () -> Int,
    ) {
        fun settle() = clock.settle(scene)

        fun clickNode(node: SemanticsNode) {
            val center = node.center()
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(title: String) = clickNode(scene.nodeByClickableTextPrefix(title))

        fun waitUntil(condition: () -> Boolean) {
            repeat(60) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }
    }

    private fun openHarness(
        state: AppState = AppState(),
        lock: FakeLockActions = FakeLockActions(),
        openIntakesDay: LocalDate? = null,
        onOpenIntakesHandled: () -> Unit = {},
        programs: Flow<List<Program>> = flowOf(emptyList()),
        intakeSource: IntakeSource = IntakeSource(),
    ): Harness {
        val clock = Clock()
        var handledCount = 0
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = MutableStateFlow(emptyList()),
                workout = MutableStateFlow<Workout?>(null),
                exerciseNotes = flowOf(emptyMap()),
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                intakeSource = intakeSource,
                today = today,
                dark = false,
                now = { now },
                settings = MutableStateFlow(AppSettings()),
                openIntakesDay = openIntakesDay,
                onOpenIntakesHandled = {
                    handledCount += 1
                    onOpenIntakesHandled()
                },
                lock = lock,
            )
        }
        return Harness(state, lock, clock, scene) { handledCount }
    }

    private fun openApp(h: Harness) {
        h.state.openMenu()
        h.state.openSettings()
        h.state.openSettingsApp()
        h.settle()
        assertEquals(AppScreen.SettingsApp, h.state.screen)
    }

    @Test
    fun settingRowAndSheet(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions()
        val h = openHarness(state = state, lock = lock)
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            openApp(h)
            h.waitUntil { h.scene.hasText("Блокировка Выключена") }
            assertTrue(h.scene.hasText("Блокировка Выключена"))

            h.clickRow("Блокировка")
            h.settle()
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)
            assertTrue(h.scene.hasText("Выключена"))
            assertTrue(h.scene.hasText("При каждом входе"))
            assertTrue(h.scene.hasText("Через 5 минут после выхода"))
            assertTrue(
                h.scene.hasText("Откроется отпечатком, лицом или кодом телефона."),
            )
            val off = h.scene.nodes().single {
                it.text() == "Выключена" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(true, off.config.valueOrNull(SemanticsProperties.Selected))
            val every = h.scene.nodes().single {
                it.text() == "При каждом входе" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(false, every.config.valueOrNull(SemanticsProperties.Selected))

            h.clickText("При каждом входе")
            h.waitUntil { lock.choice == AppLockChoice.EVERY }
            h.settle()
            assertEquals(listOf(AppLockChoice.EVERY), lock.changes)
            assertEquals(SettingsAppSheet.NONE, state.settingsAppSheet)
            assertTrue(h.scene.hasText("Блокировка При каждом входе"))

            h.clickRow("Блокировка")
            h.settle()
            h.clickText("Через 5 минут после выхода")
            h.waitUntil { lock.choice == AppLockChoice.AFTER_5 }
            h.settle()
            assertEquals(
                listOf(AppLockChoice.EVERY, AppLockChoice.AFTER_5),
                lock.changes,
            )
            assertTrue(h.scene.hasText("Блокировка Через 5 минут после выхода"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun refusedChangeChangesNothing(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions(initialChoice = AppLockChoice.EVERY)
        lock.refuse = true
        val h = openHarness(state = state, lock = lock)
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            openApp(h)
            h.waitUntil { h.scene.hasText("Блокировка При каждом входе") }

            h.clickRow("Блокировка")
            h.settle()
            h.clickText("Через 5 минут после выхода")
            h.waitUntil { lock.changes.isNotEmpty() }
            h.settle()
            assertEquals(listOf(AppLockChoice.AFTER_5), lock.changes)
            assertEquals(AppLockChoice.EVERY, lock.choice)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)
            assertTrue(h.scene.hasText("При каждом входе"))

            state.back()
            h.settle()
            assertEquals(SettingsAppSheet.NONE, state.settingsAppSheet)
            assertTrue(h.scene.hasText("Блокировка При каждом входе"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun noScreenLockShowsMessageAndChangesNothing(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions(initialSecure = false)
        val h = openHarness(state = state, lock = lock)
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            openApp(h)
            h.waitUntil { h.scene.hasText("Блокировка Выключена") }

            h.clickRow("Блокировка")
            h.settle()
            h.clickText("При каждом входе")
            h.waitUntil { h.scene.hasText(noScreenLockMessage) }
            assertTrue(lock.changes.isEmpty())
            assertEquals(AppLockChoice.OFF, lock.choice)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)

            h.clickText("Выключена")
            h.waitUntil { state.settingsAppSheet == SettingsAppSheet.NONE }
            assertTrue(lock.changes.isEmpty())
            assertTrue(h.scene.hasText("Блокировка Выключена"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun lockScreenHidesEveryNodeOfTheAppAndKeepsState(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions()
        val h = openHarness(state = state, lock = lock)
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            openApp(h)
            h.waitUntil { h.scene.hasText("Блокировка Выключена") }
            h.clickRow("Блокировка")
            h.settle()
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)

            lock.locked = true
            h.settle()
            h.waitUntil { h.scene.hasText(lockMessage) }
            assertTrue(h.scene.hasText("bybb"))
            assertTrue(h.scene.hasClickableText("Открыть"))
            assertFalse(h.scene.hasText("Блокировка При каждом входе"))
            assertFalse(h.scene.hasText("При каждом входе"))
            assertFalse(h.scene.hasText("Выключена"))
            assertFalse(
                h.scene.hasText("Откроется отпечатком, лицом или кодом телефона."),
            )
            assertFalse(h.scene.hasClickableText("Настройки"))
            assertFalse(h.scene.hasText("Меню"))
            val appTexts = setOf(
                "Блокировка",
                "Блокировка Выключена",
                "Уведомления Выключены",
                "Язык Как в телефоне",
                "Тема Как в телефоне",
                "Единицы веса Килограммы (кг)",
            )
            assertTrue(
                h.scene.nodes().none { node -> node.text() in appTexts },
                "No node of the app is visible on the lock screen",
            )
            assertEquals(1, lock.openCalls)
            repeat(10) { h.clock.render(h.scene) }
            assertEquals(1, lock.openCalls, "The prompt opens once at every locking")

            h.clickText("Открыть")
            assertEquals(2, lock.openCalls)
            assertEquals(AppScreen.SettingsApp, state.screen)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)

            lock.locked = false
            h.settle()
            h.waitUntil { h.scene.hasText("При каждом входе") }
            assertFalse(h.scene.hasText(lockMessage))
            assertTrue(h.scene.hasText("Выключена"))
            assertTrue(
                h.scene.hasText("Откроется отпечатком, лицом или кодом телефона."),
            )
            assertEquals(AppScreen.SettingsApp, state.screen)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun openingTheLockShowsTheSameScreenAgain(): Unit = withLocale(ru) {
        val state = AppState().apply {
            openMenu()
            openSettings()
            openSettingsApp()
            openSettingsAppSheet(SettingsAppSheet.LOCK)
        }
        val lock = FakeLockActions(initialLocked = true)
        lock.unlockOnOpen = true
        val h = openHarness(state = state, lock = lock)
        try {
            h.settle()
            h.waitUntil { lock.openCalls == 1 }
            h.waitUntil { !lock.locked }
            h.settle()
            h.waitUntil { h.scene.hasText("При каждом входе") }
            assertTrue(h.scene.hasClickableText("Открыть").not())
            assertTrue(h.scene.hasText("Выключена"))
            assertEquals(AppScreen.SettingsApp, state.screen)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun lockAgainOpensThePromptAgain(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions(initialLocked = true)
        val h = openHarness(state = state, lock = lock)
        try {
            h.settle()
            h.waitUntil { lock.openCalls == 1 }
            lock.locked = false
            h.settle()
            h.waitUntil { h.scene.hasText("Меню") }
            lock.locked = true
            h.settle()
            h.waitUntil { lock.openCalls == 2 }
            assertTrue(h.scene.hasText(lockMessage))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun intakeDayIntentWaitsUntilTheLockIsOpened(): Unit = withLocale(ru) {
        val day = LocalDate(2026, 12, 20)
        val state = AppState()
        val lock = FakeLockActions(initialLocked = true)
        val h = openHarness(state = state, lock = lock, openIntakesDay = day)
        try {
            h.settle()
            repeat(10) { h.clock.render(h.scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(0, h.handled())
            assertTrue(h.scene.hasText(lockMessage))

            lock.locked = false
            h.settle()
            h.waitUntil { state.screen == AppScreen.Intakes }
            assertEquals(1, h.handled())
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun backOnTheLockScreenDoesNotChangeTheApp(): Unit = withLocale(ru) {
        val state = AppState().apply {
            openMenu()
            openSettings()
            openSettingsApp()
            openSettingsAppSheet(SettingsAppSheet.LOCK)
        }
        val lock = FakeLockActions(initialLocked = true)
        val h = openHarness(state = state, lock = lock)
        try {
            h.settle()
            h.waitUntil { h.scene.hasText(lockMessage) }
            assertTrue(state.canGoBack)
            // A tap where the app screen under the lock had its Back button.
            h.clock.click(h.scene, 24f, 24f)
            h.settle()
            assertEquals(AppScreen.SettingsApp, state.screen)
            assertEquals(SettingsAppSheet.LOCK, state.settingsAppSheet)
            assertEquals(AppScreen.Settings, state.originOf(AppScreen.SettingsApp))
            assertTrue(h.scene.hasText(lockMessage))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun scrolledListKeepsItsPositionWhileLocked(): Unit = withLocale(ru) {
        val exercises = listOf(
            "row",
            "squat",
            "bench",
            "pullup",
            "deadlift",
            "press",
            "curl",
            "pulldown",
            "cablerow",
            "plank",
        )
        val program = Program(
            id = "p1",
            name = "Спина",
            color = ProgramColor.MAIN.first(),
            schedule = null,
            items = exercises.mapIndexed { index, exerciseId ->
                ProgramItem(
                    id = "item-$index",
                    exerciseId = exerciseId,
                    restSeconds = null,
                    weightStepGrams = null,
                    prepSeconds = null,
                    plannedMinutes = null,
                )
            },
            lastWorkout = null,
        )
        val state = AppState()
        val lock = FakeLockActions()
        val h = openHarness(state = state, lock = lock, programs = flowOf(listOf(program)))
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            state.openProgram("p1")
            h.settle()
            h.waitUntil { h.scene.hasExerciseText("Тяга штанги в наклоне") }
            val firstTop = h.scene.topOfText("Тяга штанги в наклоне")
            h.scene.scrollDown(h.clock, x = 195f, y = 250f)
            val plankTop = h.scene.topOfText("Планка")
            assertTrue(
                abs(plankTop - firstTop) > 1f,
                "Program did not scroll: first row top $firstTop, plank top $plankTop",
            )

            lock.locked = true
            h.settle()
            h.waitUntil { h.scene.hasText(lockMessage) }
            assertFalse(h.scene.hasExerciseText("Планка"))
            lock.locked = false
            h.settle()
            h.waitUntil { !h.scene.hasText(lockMessage) }
            h.settle()
            val afterTop = h.scene.topOfText("Планка")
            assertTrue(
                abs(afterTop - plankTop) <= 1f,
                "List position changed after lock: expected $plankTop but was $afterTop",
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun hostSuspendActionFinishesWhileLocked(): Unit = withLocale(ru) {
        val state = AppState()
        val lock = FakeLockActions()
        val gate = CompletableDeferred<Unit>()
        var started = false
        val intakeSource = IntakeSource(
            items = flowOf(emptyList()),
            saveItem = {
                started = true
                gate.await()
                "n1"
            },
        )
        val h = openHarness(state = state, lock = lock, intakeSource = intakeSource)
        try {
            h.waitUntil { h.scene.hasText("Меню") }
            h.settle()
            state.openIntakes()
            state.intake.openAdd()
            state.intake.openEditor(newIntakeDraft("Омега-3", today))
            h.settle()
            h.waitUntil { h.scene.hasClickableText("Сохранить") }
            h.clickText("Сохранить")
            h.waitUntil { started }

            lock.locked = true
            h.settle()
            h.waitUntil { h.scene.hasText(lockMessage) }
            gate.complete(Unit)
            h.waitUntil { state.intake.page != IntakePage.EDITOR }
            lock.locked = false
            h.settle()
            h.waitUntil { !h.scene.hasText(lockMessage) }
            assertTrue(state.intake.page != IntakePage.EDITOR)
        } finally {
            h.scene.closeFrames()
        }
    }

    private fun ImageComposeScene.scrollDown(clock: Clock, x: Float, y: Float, times: Int = 40) {
        repeat(times) {
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(x, y),
                scrollDelta = Offset(0f, 10f),
            )
            clock.render(this)
        }
    }

    private fun SemanticsNode.hasExerciseText(text: String): Boolean {
        val values = if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text]
        } else {
            null
        }
        return values?.any { it.text == text } == true &&
            boundsInRoot.width > 0f &&
            boundsInRoot.height > 0f
    }

    private fun ImageComposeScene.hasExerciseText(text: String): Boolean =
        nodes().any { it.hasExerciseText(text) }

    private fun ImageComposeScene.topOfText(text: String): Float =
        nodes().firstOrNull { it.hasExerciseText(text) }?.boundsInRoot?.top
            ?: error("Node with text '$text' was not found")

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

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
    }

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(title: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(title) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$title' was not found")

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
