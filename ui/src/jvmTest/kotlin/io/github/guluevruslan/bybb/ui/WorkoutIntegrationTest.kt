package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.ui.past.PastTarget
import io.github.guluevruslan.bybb.ui.testing.StringPreload
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.onUiThread
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.io.File
import java.nio.file.Files
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import javax.swing.SwingUtilities
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutIntegrationTest {
    private val ru = Locale.forLanguageTag("ru")
    private val workoutNow = Instant.parse("2026-12-24T18:00:00Z")
    private val offset = UtcOffset(seconds = 10_800)
    private val today = LocalDate(2026, 12, 26)

    // Runs continuations on the AWT event thread, where the scene renders and
    // the composition lives, even when a room query resumes on its own thread.
    private class SwingDispatcher : CoroutineDispatcher() {
        override fun isDispatchNeeded(context: CoroutineContext): Boolean =
            !SwingUtilities.isEventDispatchThread()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            SwingUtilities.invokeLater(block)
        }
    }

    private fun openDb(path: String): BybbDatabase =
        Room.databaseBuilder<BybbDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun programActions(repository: ProgramRepository): ProgramActions =
        object : ProgramActions {
            override suspend fun create(new: NewProgram): String = repository.create(new)

            override suspend fun changeItems(
                id: String,
                change: (List<ProgramItem>) -> List<ProgramItem>,
            ) {
                repository.changeItems(id, change)
            }

            override suspend fun change(
                id: String,
                name: String,
                color: ProgramColor,
                change: (List<ProgramItem>) -> List<ProgramItem>,
            ) {
                repository.change(id, name, color, change)
            }

            override suspend fun setFigure(id: String, figure: String?) = Unit
            override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
            override suspend fun setSchedule(id: String, schedule: Schedule?) {
                repository.setSchedule(id, schedule)
            }

            override suspend fun copy(id: String, name: String): String = repository.copy(id, name)

            override suspend fun delete(id: String) {
                repository.delete(id)
            }

            override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
                repository.skipDay(programId, day, today)
            }

            override suspend fun restoreDay(programId: String, day: LocalDate) {
                repository.restoreDay(programId, day)
            }
        }

    private fun workoutActions(repository: WorkoutRepository): WorkoutActions =
        object : WorkoutActions {
            override suspend fun start(programId: String): String = repository.start(programId)

            override suspend fun finish(id: String) {
                repository.finish(id)
            }

            override suspend fun cancel(id: String) {
                repository.cancel(id)
            }

            override suspend fun logSet(
                itemId: String,
                kind: SetKind,
                values: SetValues,
                warmUp: Boolean,
            ): String = repository.logSet(itemId, kind, values, warmUp)

            override suspend fun correctSet(
                setId: String,
                kind: SetKind,
                values: SetValues,
                warmUp: Boolean,
            ) {
                repository.correctSet(setId, kind, values, warmUp)
            }

            override suspend fun deleteSet(setId: String) {
                repository.deleteSet(setId)
            }

            override suspend fun setDone(itemId: String, done: Boolean) {
                repository.setDone(itemId, done)
            }

            override suspend fun extendRest(workoutId: String) {
                repository.extendRest(workoutId)
            }

            override suspend fun skipRest(workoutId: String) {
                repository.skipRest(workoutId)
            }

            override suspend fun startTimer(
                itemId: String,
                goalSeconds: Int,
                meters: Int?,
                warmUp: Boolean,
            ) {
                repository.startTimer(itemId, goalSeconds, meters, warmUp)
            }

            override suspend fun skipTimerPrep(itemId: String) {
                repository.skipTimerPrep(itemId)
            }

            override suspend fun cancelTimer(itemId: String) {
                repository.cancelTimer(itemId)
            }

            override suspend fun stopTimer(itemId: String): io.github.guluevruslan.bybb.data.WorkoutSet? =
                repository.stopTimer(itemId)

            override suspend fun setPrep(itemId: String, seconds: Int) {
                repository.setPrep(itemId, seconds)
            }

            override suspend fun setExerciseNote(exerciseId: String, note: String) {
                repository.setExerciseNote(exerciseId, note)
            }

            override suspend fun startActivity(itemId: String) {
                repository.startActivity(itemId)
            }

            override suspend fun pauseActivity(itemId: String) {
                repository.pauseActivity(itemId)
            }

            override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
                repository.addActivityMinutes(itemId, minutes)
            }

            override suspend fun logActivity(itemId: String): io.github.guluevruslan.bybb.data.WorkoutSet? =
                repository.logActivity(itemId)

            override suspend fun setStart(workoutId: String, at: Instant) {
                repository.setStart(workoutId, at)
            }

            override suspend fun addItem(
                workoutId: String,
                exerciseId: String,
                restSeconds: Int?,
                weightStepGrams: Int?,
                prepSeconds: Int?,
                plannedMinutes: Int?,
            ): String = repository.addItem(
                workoutId,
                exerciseId,
                restSeconds,
                weightStepGrams,
                prepSeconds,
                plannedMinutes,
            )

            override suspend fun removeItem(itemId: String) {
                repository.removeItem(itemId)
            }

            override suspend fun moveItem(itemId: String, toIndex: Int) {
                repository.moveItem(itemId, toIndex)
            }

            override suspend fun setNote(workoutId: String, note: String) {
                repository.setNote(workoutId, note)
            }

            override suspend fun deleteFinished(id: String) {
                repository.deleteFinished(id)
            }

            override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
                repository.setFinishedMinutes(workoutId, minutes)
            }

            override suspend fun addFinishedItem(
                workoutId: String,
                exerciseId: String,
            ): String = repository.addFinishedItem(workoutId, exerciseId)

            override suspend fun addFinishedSet(
                itemId: String,
                kind: SetKind,
                values: SetValues,
                warmUp: Boolean,
            ): String = repository.addFinishedSet(itemId, kind, values, warmUp)

            override suspend fun correctFinishedSet(
                setId: String,
                kind: SetKind,
                values: SetValues,
                warmUp: Boolean,
            ) {
                repository.correctFinishedSet(setId, kind, values, warmUp)
            }

            override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
                repository.setFinishedActivity(itemId, seconds)
            }

            override suspend fun deleteFinishedSet(setId: String): Boolean =
                repository.deleteFinishedSet(setId)
        }

    // Tracks the LaunchedEffect collectors inside BybbApp as they start: the
    // four always-on flows and the two summary flows while a summary is open.
    // A scene must be closed and its collectors finished before the database is closed.
    private class SceneFlows {
        private val lock = ReentrantLock()
        private val changed = lock.newCondition()
        private var active = 0

        fun <T> track(flow: Flow<T>): Flow<T> {
            lock.lock()
            try {
                active += 1
            } finally {
                lock.unlock()
            }
            val finished = AtomicBoolean(false)
            return flow.onCompletion {
                if (finished.compareAndSet(false, true)) {
                    lock.lock()
                    try {
                        active -= 1
                        changed.signalAll()
                    } finally {
                        lock.unlock()
                    }
                }
            }
        }

        fun awaitCollected() {
            lock.lock()
            try {
                val deadline = System.currentTimeMillis() + 10_000
                while (active > 0) {
                    val left = deadline - System.currentTimeMillis()
                    assertTrue(
                        left > 0,
                        "Scene flow collectors did not finish before the database closed",
                    )
                    changed.await(left, TimeUnit.MILLISECONDS)
                }
            } finally {
                lock.unlock()
            }
        }
    }

    private fun openScene(
        state: AppState,
        db: BybbDatabase,
        now: () -> Instant = { workoutNow },
        flows: SceneFlows = SceneFlows(),
    ): ImageComposeScene {
        val programs = ProgramRepository(db)
        val exercises = ExerciseRepository(db)
        val workouts = WorkoutRepository(
            database = db,
            now = now,
            offset = { offset },
        )
        val actions = programActions(programs)
        val workoutActions = workoutActions(workouts)
        StringPreload.ensure()
        return ImageComposeScene(
            width = 390,
            height = 844,
            density = Density(1f),
            coroutineContext = SwingDispatcher(),
        ) {
            BybbApp(
                state = state,
                programs = flows.track(programs.programs),
                ownExercises = flows.track(exercises.own),
                actions = actions,
                createExercise = exercises::create,
                today = today,
                dark = false,
                workout = flows.track(workouts.running),
                exerciseNotes = flows.track(workouts.exerciseNotes),
                workoutActions = workoutActions,
                now = now,
                finishedWorkout = { id -> flows.track(workouts.finishedWorkout(id)) },
                bestBefore = { id -> flows.track(workouts.bestBefore(id)) },
            )
        }
    }

    private fun semanticsNodes(scene: ImageComposeScene): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        scene.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun semanticsText(node: SemanticsNode): String {
        val values = if (SemanticsProperties.Text in node.config) {
            node.config[SemanticsProperties.Text]
        } else {
            null
        }
        return values?.joinToString(" ") { it.text } ?: ""
    }

    private fun semanticsDescription(node: SemanticsNode): String {
        val values = if (SemanticsProperties.ContentDescription in node.config) {
            node.config[SemanticsProperties.ContentDescription]
        } else {
            null
        }
        return values?.joinToString(" ") ?: ""
    }

    private fun waitUntil(
        scene: () -> ImageComposeScene?,
        state: AppState,
        advanceFrame: () -> Unit,
        what: String,
        timeoutMs: Long = 10_000,
        condition: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (onUiThread {
                    advanceFrame()
                    condition()
                }
            ) {
                return
            }
            if (System.currentTimeMillis() > deadline) {
                val seen = onUiThread {
                    semanticsNodes(scene()!!)
                        .filter { it.boundsInRoot.width > 0f }
                        .map { semanticsText(it) + "|" + semanticsDescription(it) }
                }
                error("Timed out waiting for $what; screen: ${state.screen}; visible: $seen")
            }
            Thread.sleep(16)
        }
    }

    @Test
    fun timedSetSurvivesRestartStopsWithRealTimeAndFinishLogsRunningTimer() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(ru)
        val dir = Files.createTempDirectory("bybb-it-timer").toFile()
        val path = File(dir, "bybb.db").absolutePath
        var db: BybbDatabase? = null
        var scene: ImageComposeScene? = null
        var sceneFlows: SceneFlows? = null
        var frameTime = 0L
        var currentTime = workoutNow
        try {
            db = openDb(path)
            val firstDb = db
            val programId = runBlocking {
                ProgramRepository(firstDb).create(
                    NewProgram(
                        name = "Минута",
                        color = ProgramColor.MAIN.first(),
                        schedule = null,
                        items = listOf(
                            ProgramItem(
                                id = "",
                                exerciseId = "plank",
                                restSeconds = null,
                                weightStepGrams = null,
                                prepSeconds = 0,
                                plannedMinutes = null,
                            ),
                        ),
                    ),
                )
            }

            val currentScene = { scene }
            val advanceFrame: () -> Unit = {
                frameTime += FRAME_NANOS
                scene!!.frame(frameTime)
            }

            fun render() {
                onUiThread {
                    advanceFrame()
                }
            }

            fun settle() {
                repeat(25) { render() }
            }

            fun nodes(): List<SemanticsNode> {
                val current = scene!!
                val result = mutableListOf<SemanticsNode>()
                fun visit(node: SemanticsNode) {
                    result += node
                    node.children.forEach(::visit)
                }
                current.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
                return result
            }

            fun textOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.Text in node.config) {
                    node.config[SemanticsProperties.Text]
                } else {
                    null
                }
                return values?.joinToString(" ") { it.text } ?: ""
            }

            fun visibleNode(text: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { textOf(it) == text }
                    ?: visible.firstOrNull { textOf(it).contains(text) }
                    ?: error("Node '$text' was not found")
            }

            fun clickText(text: String) {
                onUiThread {
                    val node = visibleNode(text)
                    val center: Offset = node.boundsInRoot.center
                    scene!!.sendPointerEvent(PointerEventType.Press, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                    scene!!.sendPointerEvent(PointerEventType.Release, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                }
            }

            fun <T> awaitFlow(what: String, flow: Flow<T>, predicate: (T) -> Boolean): T =
                runBlocking {
                    withTimeout(10_000) { flow.first(predicate) }
                }

            val state = AppState()
            var visibleState = state
            val firstFlows = SceneFlows()
            sceneFlows = firstFlows
            onUiThread { scene = openScene(state, firstDb, now = { currentTime }, flows = firstFlows) }
            waitUntil(currentScene, visibleState, advanceFrame, "home program card") {
                nodes().any { it.boundsInRoot.width > 0f && textOf(it).isNotEmpty() }
            }
            onUiThread { state.openProgram(programId) }
            settle()
            clickText("Начать тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen") { state.screen == AppScreen.Workout }
            waitUntil(currentScene, visibleState, advanceFrame, "workout row") {
                nodes().any { textOf(it).contains("Планка") && it.boundsInRoot.width > 0f }
            }
            settle()
            val workoutId = assertNotNull(state.workoutId)
            clickText("Планка")
            waitUntil(currentScene, visibleState, advanceFrame, "log screen") { state.screen == AppScreen.Log }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "start timer button") {
                nodes().any { textOf(it) == "Запустить таймер" && it.boundsInRoot.width > 0f }
            }
            clickText("Запустить таймер")
            val runningFirst = WorkoutRepository(
                database = firstDb,
                now = { currentTime },
                offset = { offset },
            ).running
            awaitFlow("stored timer", runningFirst) { workout ->
                workout?.items?.singleOrNull()?.timer != null
            }
            val itemId = runBlocking {
                firstDb.workoutDao().itemsNow(workoutId).single().id
            }

            // The app is restarted twenty-five seconds into the set.
            currentTime = workoutNow + 25.seconds
            val saved = onUiThread {
                with(AppState.Saver) {
                    with(SaverScope { true }) { save(state) }
                }
            }
            assertNotNull(saved)
            onUiThread { scene!!.closeFrames() }
            scene = null
            sceneFlows.awaitCollected()
            sceneFlows = null
            firstDb.close()
            db = null

            val secondDb = openDb(path)
            db = secondDb
            val restored = AppState()
            visibleState = restored
            val runningAgain = WorkoutRepository(
                database = secondDb,
                now = { currentTime },
                offset = { offset },
            ).running
            val secondFlows = SceneFlows()
            sceneFlows = secondFlows
            onUiThread { scene = openScene(restored, secondDb, now = { currentTime }, flows = secondFlows) }
            onUiThread { restored.openWorkout(workoutId) }
            waitUntil(currentScene, visibleState, advanceFrame, "resumed workout") {
                nodes().any { textOf(it).contains("Идёт таймер") && it.boundsInRoot.width > 0f }
            }
            settle()
            clickText("Планка")
            waitUntil(currentScene, visibleState, advanceFrame, "resumed log screen") { restored.screen == AppScreen.Log }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "resumed timer time") {
                nodes().any { textOf(it) == "0:25" && it.boundsInRoot.width > 0f }
            }

            currentTime = workoutNow + 40.seconds
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "forty seconds timer") {
                nodes().any { textOf(it) == "0:40" && it.boundsInRoot.width > 0f }
            }
            clickText("Стоп и записать")
            awaitFlow("stopped set", runningAgain) { workout ->
                workout?.items?.singleOrNull()?.sets?.size == 1
            }
            waitUntil(currentScene, visibleState, advanceFrame, "stopped draft") { restored.log?.correction?.afterStop == true }
            settle()
            val firstSet = runBlocking { secondDb.workoutDao().setsNow(itemId).single() }
            assertEquals(40, firstSet.seconds)
            assertEquals(40, restored.log?.values?.seconds)

            // Done without a change, then start the timer again.
            clickText("Готово")
            waitUntil(currentScene, visibleState, advanceFrame, "done prepared draft") { restored.log?.correction == null }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "start timer again") {
                nodes().any { textOf(it) == "Запустить таймер" && it.boundsInRoot.width > 0f }
            }
            clickText("Запустить таймер")
            awaitFlow("restarted timer", runningAgain) { workout ->
                workout?.items?.singleOrNull()?.timer != null
            }
            currentTime = workoutNow + 55.seconds
            settle()

            // Leave the log while the timer runs and finish the workout.
            onUiThread { restored.back() }
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen again") { restored.screen == AppScreen.Workout }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "finish workout button") {
                nodes().any { textOf(it) == "Завершить тренировку" && it.boundsInRoot.width > 0f }
            }
            clickText("Завершить тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "summary screen") {
                restored.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary totals") {
                nodes().any { textOf(it) == "Планка" && it.boundsInRoot.width > 0f } &&
                    nodes().any { textOf(it) == "0:40, 0:15" && it.boundsInRoot.width > 0f }
            }
            assertEquals("24 декабря, тренировка завершена", textOf(visibleNode("24 декабря, тренировка завершена")))
            assertEquals("2", textOf(visibleNode("2")))
            assertEquals("подхода", textOf(visibleNode("подхода")))
            assertEquals("1", textOf(visibleNode("1")))
            assertEquals("минута", textOf(visibleNode("минута")))
            assertTrue(nodes().none { textOf(it) == "кг поднято" })
            assertTrue(nodes().none { textOf(it) == "Новые рекорды" })
            settle()
            clickText("Готово")
            waitUntil(currentScene, visibleState, advanceFrame, "home screen") { restored.screen == AppScreen.Home }
            awaitFlow("finished workout", runningAgain) { it == null }

            val finished = assertNotNull(runBlocking { secondDb.workoutDao().lastFinished(programId) })
            val sets = runBlocking { secondDb.workoutDao().setsNow(itemId) }
            assertEquals(2, sets.size)
            assertEquals(listOf(40, 15), sets.map { it.seconds })
            assertEquals(listOf(0, 1), sets.map { it.position })
            assertEquals(0, runBlocking { secondDb.workoutDao().activeCount() })
        } finally {
            scene?.let { current -> onUiThread { runCatching { current.closeFrames() } } }
            sceneFlows?.awaitCollected()
            runCatching { db?.close() }
            dir.deleteRecursively()
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun fullWorkoutWithRealRepositorySurvivesRestart() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(ru)
        val dir = Files.createTempDirectory("bybb-it").toFile()
        val path = File(dir, "bybb.db").absolutePath
        var db: BybbDatabase? = null
        var scene: ImageComposeScene? = null
        var sceneFlows: SceneFlows? = null
        var frameTime = 0L
        try {
            db = openDb(path)
            val firstDb = db
            val programId = runBlocking {
                ProgramRepository(firstDb).create(
                    NewProgram(
                        name = "Ноги",
                        color = ProgramColor.MAIN.first(),
                        schedule = null,
                        items = listOf(
                            ProgramItem(
                                id = "",
                                exerciseId = "row",
                                restSeconds = null,
                                weightStepGrams = 2500,
                                prepSeconds = null,
                                plannedMinutes = null,
                            ),
                        ),
                    ),
                )
            }

            val currentScene = { scene }
            val advanceFrame: () -> Unit = {
                frameTime += FRAME_NANOS
                scene!!.frame(frameTime)
            }

            fun render() {
                onUiThread {
                    advanceFrame()
                }
            }

            fun settle() {
                repeat(25) { render() }
            }

            fun nodes(): List<SemanticsNode> {
                val current = scene!!
                val result = mutableListOf<SemanticsNode>()
                fun visit(node: SemanticsNode) {
                    result += node
                    node.children.forEach(::visit)
                }
                current.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
                return result
            }

            fun textOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.Text in node.config) {
                    node.config[SemanticsProperties.Text]
                } else {
                    null
                }
                return values?.joinToString(" ") { it.text } ?: ""
            }

            fun descriptionOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.ContentDescription in node.config) {
                    node.config[SemanticsProperties.ContentDescription]
                } else {
                    null
                }
                return values?.joinToString(" ") ?: ""
            }

            fun visibleNode(text: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { textOf(it) == text }
                    ?: visible.firstOrNull { textOf(it).contains(text) }
                    ?: error("Node '$text' was not found")
            }

            fun clickText(text: String) {
                onUiThread {
                    val node = visibleNode(text)
                    val center: Offset = node.boundsInRoot.center
                    scene!!.sendPointerEvent(PointerEventType.Press, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                    scene!!.sendPointerEvent(PointerEventType.Release, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                }
            }

            fun <T> awaitFlow(what: String, flow: Flow<T>, predicate: (T) -> Boolean): T =
                runBlocking {
                    withTimeout(10_000) { flow.first(predicate) }
                }

            // Session 1: start the workout and log two sets.
            val running = WorkoutRepository(
                database = firstDb,
                now = { workoutNow },
                offset = { offset },
            ).running
            val state = AppState()
            var visibleState = state
            val firstFlows = SceneFlows()
            sceneFlows = firstFlows
            onUiThread { scene = openScene(state, firstDb, flows = firstFlows) }
            waitUntil(currentScene, visibleState, advanceFrame, "home program card") {
                nodes().any {
                    descriptionOf(it) == "Ноги" && it.boundsInRoot.width > 0f
                }
            }
            onUiThread { state.openProgram(programId) }
            settle()
            clickText("Начать тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen") { state.screen == AppScreen.Workout }
            waitUntil(currentScene, visibleState, advanceFrame, "workout row") {
                nodes().any { textOf(it).contains("Тяга штанги в наклоне") && it.boundsInRoot.width > 0f }
            }
            settle()
            clickText("Тяга штанги в наклоне")
            waitUntil(currentScene, visibleState, advanceFrame, "log screen") { state.screen == AppScreen.Log }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "first log button") {
                nodes().any { textOf(it) == "Записать подход 1" && it.boundsInRoot.width > 0f }
            }

            onUiThread {
                state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            }
            render()
            clickText("Записать подход 1")
            awaitFlow("stored first set", running) { workout ->
                workout?.items?.singleOrNull()?.sets?.size == 1
            }
            waitUntil(currentScene, visibleState, advanceFrame, "second log button") {
                nodes().any { textOf(it) == "Записать подход 2" && it.boundsInRoot.width > 0f }
            }
            onUiThread {
                state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            }
            render()
            clickText("Записать подход 2")
            awaitFlow("stored second set", running) { workout ->
                workout?.items?.singleOrNull()?.sets?.size == 2
            }
            waitUntil(currentScene, visibleState, advanceFrame, "third log button") {
                nodes().any { textOf(it) == "Записать подход 3" && it.boundsInRoot.width > 0f }
            }

            // Close the scene and the database, restore the state from the Saver.
            val saved = onUiThread {
                with(AppState.Saver) {
                    with(SaverScope { true }) { save(state) }
                }
            }
            onUiThread { scene!!.closeFrames() }
            scene = null
            sceneFlows.awaitCollected()
            sceneFlows = null
            firstDb.close()
            db = null

            // Session 2: reopen the same database and the restored state.
            val secondDb = openDb(path)
            db = secondDb
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            visibleState = restored
            assertEquals(AppScreen.Log, restored.screen)
            val runningAgain = WorkoutRepository(
                database = secondDb,
                now = { workoutNow },
                offset = { offset },
            ).running
            val secondFlows = SceneFlows()
            sceneFlows = secondFlows
            onUiThread { scene = openScene(restored, secondDb, flows = secondFlows) }
            waitUntil(currentScene, visibleState, advanceFrame, "restored log screen") {
                nodes().any { textOf(it) == "Записать подход 3" && it.boundsInRoot.width > 0f }
            }

            onUiThread {
                restored.log = restored.log!!.copy(values = SetValues(weightGrams = 62_500, reps = 8))
            }
            render()
            clickText("Записать подход 3")
            awaitFlow("stored third set", runningAgain) { workout ->
                workout?.items?.singleOrNull()?.sets?.size == 3
            }
            waitUntil(currentScene, visibleState, advanceFrame, "correct previous") {
                nodes().any { textOf(it) == "Исправить прошлый" && it.boundsInRoot.width > 0f }
            }

            clickText("Исправить прошлый")
            waitUntil(currentScene, visibleState, advanceFrame, "correction draft") { restored.log?.correction != null }
            onUiThread {
                restored.log = restored.log!!.copy(values = SetValues(weightGrams = 61_000, reps = 8))
            }
            render()
            clickText("Сохранить исправление")
            awaitFlow("corrected set", runningAgain) { workout ->
                val sets = workout?.items?.singleOrNull()?.sets.orEmpty()
                sets.size == 3 && sets.last().values.weightGrams == 61_000
            }
            waitUntil(currentScene, visibleState, advanceFrame, "correction saved") { restored.log?.correction == null }

            // Finish the exercise and return to the workout.
            waitUntil(currentScene, visibleState, advanceFrame, "finish exercise button") {
                nodes().any { textOf(it) == "Закончить упражнение" && it.boundsInRoot.width > 0f }
            }
            clickText("Закончить упражнение")
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen again") { restored.screen == AppScreen.Workout }
            awaitFlow("done item", runningAgain) { workout ->
                workout?.items?.singleOrNull()?.done == true
            }
            settle()

            // Finish the workout and open its summary.
            clickText("Завершить тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "summary screen") {
                restored.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary totals") {
                nodes().any { textOf(it) == "1\u00A0448" && it.boundsInRoot.width > 0f }
            }
            assertEquals("24 декабря, тренировка завершена", textOf(visibleNode("24 декабря, тренировка завершена")))
            assertEquals("3", textOf(visibleNode("3")))
            assertEquals("подхода", textOf(visibleNode("подхода")))
            assertEquals("кг поднято", textOf(visibleNode("кг поднято")))
            assertEquals("1", textOf(visibleNode("1")))
            assertEquals("минута", textOf(visibleNode("минута")))
            assertEquals("Тяга штанги в наклоне", textOf(visibleNode("Тяга штанги в наклоне")))
            assertEquals("60×8, 60×8, 61×8", textOf(visibleNode("60×8, 60×8, 61×8")))
            assertTrue(nodes().none { textOf(it) == "Новые рекорды" })
            settle()
            clickText("Готово")
            waitUntil(currentScene, visibleState, advanceFrame, "home screen") { restored.screen == AppScreen.Home }
            awaitFlow("finished workout", runningAgain) { it == null }
            waitUntil(currentScene, visibleState, advanceFrame, "home last workout date") {
                nodes().any { textOf(it) == "Была 24 декабря" && it.boundsInRoot.width > 0f }
            }

            // The stored data: three sets, no running workout.
            val workoutDao = secondDb.workoutDao()
            val finished = runBlocking { workoutDao.lastFinished(programId) }
            assertNotNull(finished)
            assertEquals(false, finished.finishedAt == null)
            val items = runBlocking { workoutDao.itemsNow(finished.id) }
            assertEquals(1, items.size)
            assertTrue(items.single().done)
            val sets = runBlocking { workoutDao.setsNow(items.single().id) }
            assertEquals(3, sets.size)
            assertEquals(
                listOf(
                    Triple(60_000, 8, false),
                    Triple(60_000, 8, false),
                    Triple(61_000, 8, false),
                ),
                sets.map { Triple(it.weightGrams, it.reps, it.warmUp) },
            )
            assertEquals(0, runBlocking { workoutDao.activeCount() })
            assertTrue(runBlocking { workoutDao.active().first() } == null)
            assertNotNull(runBlocking { secondDb.programDao().byId(programId) })
        } finally {
            scene?.let { current -> onUiThread { runCatching { current.closeFrames() } } }
            sceneFlows?.awaitCollected()
            runCatching { db?.close() }
            dir.deleteRecursively()
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun activityStartsSurvivesRestartAndLogsRealTime() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(ru)
        val dir = Files.createTempDirectory("bybb-it-activity").toFile()
        val path = File(dir, "bybb.db").absolutePath
        var db: BybbDatabase? = null
        var scene: ImageComposeScene? = null
        var sceneFlows: SceneFlows? = null
        var frameTime = 0L
        var currentTime = workoutNow
        try {
            db = openDb(path)
            val firstDb = db
            val programId = runBlocking {
                ProgramRepository(firstDb).create(
                    NewProgram(
                        name = "Йога",
                        color = ProgramColor.MAIN.first(),
                        schedule = null,
                        items = listOf(
                            ProgramItem(
                                id = "",
                                exerciseId = "yoga",
                                restSeconds = null,
                                weightStepGrams = null,
                                prepSeconds = null,
                                plannedMinutes = 30,
                            ),
                        ),
                    ),
                )
            }

            val currentScene = { scene }
            val advanceFrame: () -> Unit = {
                frameTime += FRAME_NANOS
                scene!!.frame(frameTime)
            }

            fun render() {
                onUiThread {
                    advanceFrame()
                }
            }

            fun settle() {
                repeat(25) { render() }
            }

            fun nodes(): List<SemanticsNode> {
                val current = scene!!
                val result = mutableListOf<SemanticsNode>()
                fun visit(node: SemanticsNode) {
                    result += node
                    node.children.forEach(::visit)
                }
                current.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
                return result
            }

            fun textOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.Text in node.config) {
                    node.config[SemanticsProperties.Text]
                } else {
                    null
                }
                return values?.joinToString(" ") { it.text } ?: ""
            }

            fun visibleNode(text: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { textOf(it) == text }
                    ?: visible.firstOrNull { textOf(it).contains(text) }
                    ?: error("Node '$text' was not found")
            }

            fun clickText(text: String) {
                onUiThread {
                    val node = visibleNode(text)
                    val center: Offset = node.boundsInRoot.center
                    scene!!.sendPointerEvent(PointerEventType.Press, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                    scene!!.sendPointerEvent(PointerEventType.Release, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                }
            }

            fun <T> awaitFlow(what: String, flow: Flow<T>, predicate: (T) -> Boolean): T =
                runBlocking {
                    withTimeout(10_000) { flow.first(predicate) }
                }

            val state = AppState()
            var visibleState = state
            val firstFlows = SceneFlows()
            sceneFlows = firstFlows
            onUiThread { scene = openScene(state, firstDb, now = { currentTime }, flows = firstFlows) }
            waitUntil(currentScene, visibleState, advanceFrame, "home program card") {
                nodes().any { it.boundsInRoot.width > 0f && textOf(it).isNotEmpty() }
            }
            onUiThread { state.openProgram(programId) }
            settle()
            clickText("Начать тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen") { state.screen == AppScreen.Workout }
            waitUntil(currentScene, visibleState, advanceFrame, "activity row") {
                nodes().any { textOf(it).contains("Йога") && it.boundsInRoot.width > 0f }
            }
            settle()
            clickText("Йога План: 30 минут")
            waitUntil(currentScene, visibleState, advanceFrame, "activity screen") { state.screen == AppScreen.Activity }
            settle()
            clickText("Начать")
            val firstRunning = WorkoutRepository(
                database = firstDb,
                now = { currentTime },
                offset = { offset },
            ).running
            awaitFlow("stored activity timer", firstRunning) { workout ->
                workout?.items?.singleOrNull()?.activity?.isRunning == true
            }
            val itemId = runBlocking {
                firstDb.workoutDao().itemsNow(assertNotNull(state.workoutId)).single().id
            }
            val workoutId = assertNotNull(state.workoutId)

            // Restart the app twenty-five seconds into the activity.
            currentTime = workoutNow + 25.seconds
            val saved = onUiThread {
                with(AppState.Saver) {
                    with(SaverScope { true }) { save(state) }
                }
            }
            assertNotNull(saved)
            onUiThread { scene!!.closeFrames() }
            scene = null
            sceneFlows.awaitCollected()
            sceneFlows = null
            firstDb.close()
            db = null

            val secondDb = openDb(path)
            db = secondDb
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            visibleState = restored
            assertEquals(AppScreen.Activity, restored.screen)
            assertEquals(itemId, restored.activityItemId)
            val runningAgain = WorkoutRepository(
                database = secondDb,
                now = { currentTime },
                offset = { offset },
            ).running
            val secondFlows = SceneFlows()
            sceneFlows = secondFlows
            onUiThread { scene = openScene(restored, secondDb, now = { currentTime }, flows = secondFlows) }
            waitUntil(currentScene, visibleState, advanceFrame, "restored activity screen") {
                nodes().any { textOf(it) == "0:25" && it.boundsInRoot.width > 0f }
            }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "log button") {
                nodes().any { textOf(it) == "Записать 25 с" && it.boundsInRoot.width > 0f }
            }
            clickText("Записать 25 с")
            waitUntil(currentScene, visibleState, advanceFrame, "workout screen after log") { restored.screen == AppScreen.Workout }
            awaitFlow("logged activity set", runningAgain) { workout ->
                workout?.items?.singleOrNull()?.sets?.size == 1
            }
            settle()
            waitUntil(currentScene, visibleState, advanceFrame, "done row") {
                nodes().any { textOf(it).contains("25 с") && it.boundsInRoot.width > 0f }
            }

            clickText("Завершить тренировку")
            waitUntil(currentScene, visibleState, advanceFrame, "summary screen") {
                restored.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary totals") {
                nodes().any { textOf(it) == "занятие" && it.boundsInRoot.width > 0f }
            }
            assertEquals("24 декабря, тренировка завершена", textOf(visibleNode("24 декабря, тренировка завершена")))
            assertEquals("1", textOf(visibleNode("1")))
            assertEquals("занятие", textOf(visibleNode("занятие")))
            assertEquals("минута", textOf(visibleNode("минута")))
            assertEquals("Йога", textOf(visibleNode("Йога")))
            assertEquals("25 с", textOf(visibleNode("25 с")))
            assertTrue(nodes().none { textOf(it) == "подхода" })
            assertTrue(nodes().none { textOf(it) == "кг поднято" })
            settle()
            clickText("Готово")
            waitUntil(currentScene, visibleState, advanceFrame, "home after finish") { restored.screen == AppScreen.Home }
            awaitFlow("finished activity workout", runningAgain) { it == null }

            val finished = assertNotNull(runBlocking { secondDb.workoutDao().lastFinished(programId) })
            val items = runBlocking { secondDb.workoutDao().itemsNow(finished.id) }
            assertEquals(1, items.size)
            assertTrue(items.single().done)
            assertEquals(25, items.single().activitySeconds)
            assertNull(items.single().activityRunningSince)
            val sets = runBlocking { secondDb.workoutDao().setsNow(items.single().id) }
            assertEquals(1, sets.size)
            assertEquals(25, sets.single().seconds)
            assertEquals(0, runBlocking { secondDb.workoutDao().activeCount() })
            assertEquals(workoutId, finished.id)
        } finally {
            scene?.let { current -> onUiThread { runCatching { current.closeFrames() } } }
            sceneFlows?.awaitCollected()
            runCatching { db?.close() }
            dir.deleteRecursively()
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun correctingAPastSetUpdatesSummaryTotalsAndRecords() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(ru)
        val dir = Files.createTempDirectory("bybb-it-past").toFile()
        val path = File(dir, "bybb.db").absolutePath
        var db: BybbDatabase? = null
        var scene: ImageComposeScene? = null
        var sceneFlows: SceneFlows? = null
        var frameTime = 0L
        try {
            db = openDb(path)
            val firstDb = db
            val programId = runBlocking {
                ProgramRepository(firstDb).create(
                    NewProgram(
                        name = "Спина",
                        color = ProgramColor.MAIN.first(),
                        schedule = null,
                        items = listOf(
                            ProgramItem(
                                id = "",
                                exerciseId = "row",
                                restSeconds = null,
                                weightStepGrams = null,
                                prepSeconds = null,
                                plannedMinutes = null,
                            ),
                        ),
                    ),
                )
            }
            var dataTime = Instant.parse("2026-12-24T16:00:00Z")
            val dataRepo = WorkoutRepository(
                database = firstDb,
                now = { dataTime },
                offset = { offset },
            )
            val workoutId = runBlocking {
                val earlierId = dataRepo.start(programId)
                val earlierItemId = firstDb.workoutDao().itemsNow(earlierId).single().id
                dataRepo.logSet(
                    earlierItemId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 60_000, reps = 8),
                    false,
                )
                dataTime = Instant.parse("2026-12-24T16:10:00Z")
                dataRepo.finish(earlierId)

                dataTime = workoutNow
                val id = dataRepo.start(programId)
                val itemId = firstDb.workoutDao().itemsNow(id).single().id
                dataRepo.logSet(
                    itemId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 55_000, reps = 8),
                    false,
                )
                dataTime = workoutNow + 10.minutes
                dataRepo.finish(id)
                id
            }
            val itemId = runBlocking {
                firstDb.workoutDao().itemsNow(workoutId).single().id
            }

            val currentScene = { scene }
            val advanceFrame: () -> Unit = {
                frameTime += FRAME_NANOS
                scene!!.frame(frameTime)
            }

            fun render() {
                onUiThread {
                    advanceFrame()
                }
            }

            fun settle() {
                repeat(25) { render() }
            }

            fun nodes(): List<SemanticsNode> {
                val current = scene!!
                val result = mutableListOf<SemanticsNode>()
                fun visit(node: SemanticsNode) {
                    result += node
                    node.children.forEach(::visit)
                }
                current.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
                return result
            }

            fun textOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.Text in node.config) {
                    node.config[SemanticsProperties.Text]
                } else {
                    null
                }
                return values?.joinToString(" ") { it.text } ?: ""
            }

            fun descriptionOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.ContentDescription in node.config) {
                    node.config[SemanticsProperties.ContentDescription]
                } else {
                    null
                }
                return values?.joinToString(" ") ?: ""
            }

            fun visibleNode(text: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { textOf(it) == text }
                    ?: visible.firstOrNull { textOf(it).contains(text) }
                    ?: error("Node '$text' was not found")
            }

            fun visibleNodeByDescription(description: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { descriptionOf(it) == description }
                    ?: error("Node with description '$description' was not found")
            }

            fun clickNode(node: SemanticsNode) {
                onUiThread {
                    val center: Offset = node.boundsInRoot.center
                    scene!!.sendPointerEvent(PointerEventType.Press, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                    scene!!.sendPointerEvent(PointerEventType.Release, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                }
            }

            fun clickText(text: String) {
                onUiThread {
                    val node = visibleNode(text)
                    clickNode(node)
                }
            }

            fun clickDescription(description: String) {
                onUiThread {
                    val node = visibleNodeByDescription(description)
                    clickNode(node)
                }
            }

            val state = AppState()
            var visibleState = state
            val flows = SceneFlows()
            sceneFlows = flows
            onUiThread { scene = openScene(state, firstDb, now = { workoutNow }, flows = flows) }
            waitUntil(currentScene, visibleState, advanceFrame, "home") {
                nodes().any { it.boundsInRoot.width > 0f && textOf(it).isNotEmpty() }
            }
            onUiThread {
                state.openHistory()
                state.openPastWorkout(workoutId)
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary screen") {
                state.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary row") {
                nodes().any { textOf(it) == "55×8" && it.boundsInRoot.width > 0f }
            }
            settle()
            assertTrue(nodes().none { textOf(it) == "Новые рекорды" })
            assertEquals("24 декабря", textOf(visibleNode("24 декабря")))

            clickText("Изменить")
            waitUntil(currentScene, visibleState, advanceFrame, "edit past screen") {
                state.screen == AppScreen.EditPast
            }
            waitUntil(currentScene, visibleState, advanceFrame, "edit past title") {
                nodes().any { textOf(it) == "Изменить тренировку" && it.boundsInRoot.width > 0f }
            }
            settle()

            clickDescription("Тяга штанги в наклоне, подход 1: исправить")
            waitUntil(currentScene, visibleState, advanceFrame, "correction sheet") {
                state.pastEdit != null
            }
            settle()
            clickText("55")
            waitUntil(currentScene, visibleState, advanceFrame, "keypad") {
                nodes().any { textOf(it) == "Далее" && it.boundsInRoot.width > 0f }
            }
            clickText("7")
            clickText("0")
            clickText("Далее")
            clickText("Готово")
            clickText("Сохранить")
            waitUntil(currentScene, visibleState, advanceFrame, "sheet closed") {
                state.pastEdit == null
            }
            waitUntil(currentScene, visibleState, advanceFrame, "corrected row") {
                nodes().any { textOf(it) == "70×8" && it.boundsInRoot.width > 0f }
            }
            settle()

            clickText("Итог тренировки")
            waitUntil(currentScene, visibleState, advanceFrame, "summary again") {
                state.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "updated summary") {
                nodes().any { textOf(it) == "70×8" && it.boundsInRoot.width > 0f }
            }
            settle()
            assertEquals("70×8", textOf(visibleNode("70×8")))
            assertEquals("1", textOf(visibleNode("1")))
            assertEquals("подход", textOf(visibleNode("подход")))
            assertEquals("560", textOf(visibleNode("560")))
            assertEquals("кг поднято", textOf(visibleNode("кг поднято")))
            assertEquals("10", textOf(visibleNode("10")))
            assertEquals("минут", textOf(visibleNode("минут")))
            assertEquals("Новые рекорды", textOf(visibleNode("Новые рекорды")))
            assertEquals(
                "Тяга штанги в наклоне: 70\u00A0кг, было 60",
                textOf(visibleNode("Тяга штанги в наклоне: 70\u00A0кг, было 60")),
            )

            val storedSets = runBlocking { firstDb.workoutDao().setsNow(itemId) }
            assertEquals(1, storedSets.size)
            assertEquals(70_000, storedSets.single().weightGrams)
            assertEquals(8, storedSets.single().reps)
        } finally {
            scene?.let { current -> onUiThread { runCatching { current.closeFrames() } } }
            sceneFlows?.awaitCollected()
            runCatching { db?.close() }
            dir.deleteRecursively()
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun addingAForgottenExerciseUpdatesSummaryAndTotals() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(ru)
        val dir = Files.createTempDirectory("bybb-it-add").toFile()
        val path = File(dir, "bybb.db").absolutePath
        var db: BybbDatabase? = null
        var scene: ImageComposeScene? = null
        var sceneFlows: SceneFlows? = null
        var frameTime = 0L
        try {
            db = openDb(path)
            val firstDb = db
            val programId = runBlocking {
                ProgramRepository(firstDb).create(
                    NewProgram(
                        name = "Спина",
                        color = ProgramColor.MAIN.first(),
                        schedule = null,
                        items = listOf(
                            ProgramItem(
                                id = "",
                                exerciseId = "row",
                                restSeconds = null,
                                weightStepGrams = null,
                                prepSeconds = null,
                                plannedMinutes = null,
                            ),
                        ),
                    ),
                )
            }
            var dataTime = workoutNow
            val dataRepo = WorkoutRepository(
                database = firstDb,
                now = { dataTime },
                offset = { offset },
            )
            val workoutId = runBlocking {
                val id = dataRepo.start(programId)
                val itemId = firstDb.workoutDao().itemsNow(id).single().id
                dataRepo.logSet(
                    itemId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 55_000, reps = 8),
                    false,
                )
                dataTime = workoutNow + 10.minutes
                dataRepo.finish(id)
                id
            }

            val currentScene = { scene }
            val advanceFrame: () -> Unit = {
                frameTime += FRAME_NANOS
                scene!!.frame(frameTime)
            }

            fun render() {
                onUiThread {
                    advanceFrame()
                }
            }

            fun settle() {
                repeat(25) { render() }
            }

            fun nodes(): List<SemanticsNode> {
                val current = scene!!
                val result = mutableListOf<SemanticsNode>()
                fun visit(node: SemanticsNode) {
                    result += node
                    node.children.forEach(::visit)
                }
                current.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
                return result
            }

            fun textOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.Text in node.config) {
                    node.config[SemanticsProperties.Text]
                } else {
                    null
                }
                return values?.joinToString(" ") { it.text } ?: ""
            }

            fun descriptionOf(node: SemanticsNode): String {
                val values = if (SemanticsProperties.ContentDescription in node.config) {
                    node.config[SemanticsProperties.ContentDescription]
                } else {
                    null
                }
                return values?.joinToString(" ") ?: ""
            }

            fun visibleNode(text: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { textOf(it) == text }
                    ?: visible.firstOrNull { textOf(it).contains(text) }
                    ?: error("Node '$text' was not found")
            }

            fun visibleNodeByDescription(description: String): SemanticsNode {
                val visible = nodes().filter { node ->
                    node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
                }
                return visible.firstOrNull { descriptionOf(it) == description }
                    ?: error("Node with description '$description' was not found")
            }

            fun clickNode(node: SemanticsNode) {
                onUiThread {
                    val center: Offset = node.boundsInRoot.center
                    scene!!.sendPointerEvent(PointerEventType.Press, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                    scene!!.sendPointerEvent(PointerEventType.Release, center)
                    frameTime += FRAME_NANOS
                    scene!!.frame(frameTime)
                }
            }

            fun clickText(text: String) {
                onUiThread {
                    val node = visibleNode(text)
                    clickNode(node)
                }
            }

            fun clickDescription(description: String) {
                onUiThread {
                    val node = visibleNodeByDescription(description)
                    clickNode(node)
                }
            }

            val state = AppState()
            var visibleState = state
            val flows = SceneFlows()
            sceneFlows = flows
            onUiThread { scene = openScene(state, firstDb, now = { workoutNow }, flows = flows) }
            waitUntil(currentScene, visibleState, advanceFrame, "home") {
                nodes().any { it.boundsInRoot.width > 0f && textOf(it).isNotEmpty() }
            }
            onUiThread {
                state.openHistory()
                state.openPastWorkout(workoutId)
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary screen") {
                state.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "summary row") {
                nodes().any { textOf(it) == "55×8" && it.boundsInRoot.width > 0f }
            }
            settle()
            assertEquals("1", textOf(visibleNode("1")))
            assertEquals("440", textOf(visibleNode("440")))

            clickText("Изменить")
            waitUntil(currentScene, visibleState, advanceFrame, "edit past screen") {
                state.screen == AppScreen.EditPast
            }
            waitUntil(currentScene, visibleState, advanceFrame, "edit past title") {
                nodes().any { textOf(it) == "Изменить тренировку" && it.boundsInRoot.width > 0f }
            }
            settle()

            clickText("Добавить упражнение")
            waitUntil(currentScene, visibleState, advanceFrame, "past picker") {
                state.screen == AppScreen.Picker && state.pickerForPast
            }
            waitUntil(currentScene, visibleState, advanceFrame, "picker rows") {
                nodes().any { textOf(it) == "Для тренировки «Спина»" && it.boundsInRoot.width > 0f }
            }
            settle()
            onUiThread { state.query = "bench" }
            settle()
            clickDescription("Добавить: Жим лёжа")
            waitUntil(currentScene, visibleState, advanceFrame, "new exercise sheet") {
                state.pastEdit?.target == PastTarget.New("bench")
            }
            waitUntil(currentScene, visibleState, advanceFrame, "sheet content") {
                nodes().any { textOf(it) == "Новый подход" && it.boundsInRoot.width > 0f }
            }
            settle()
            clickText("Добавить")
            waitUntil(currentScene, visibleState, advanceFrame, "sheet closed") {
                state.pastEdit == null
            }
            waitUntil(currentScene, visibleState, advanceFrame, "new row visible") {
                nodes().any {
                    textOf(it) == "Жим лёжа" && it.boundsInRoot.width > 0f
                } && nodes().any {
                    textOf(it) == "20×10" && it.boundsInRoot.width > 0f
                }
            }
            settle()

            clickText("Итог тренировки")
            waitUntil(currentScene, visibleState, advanceFrame, "summary again") {
                state.screen == AppScreen.Summary
            }
            waitUntil(currentScene, visibleState, advanceFrame, "updated summary") {
                nodes().any { textOf(it) == "20×10" && it.boundsInRoot.width > 0f }
            }
            settle()
            assertEquals("55×8", textOf(visibleNode("55×8")))
            assertEquals("20×10", textOf(visibleNode("20×10")))
            assertEquals("2", textOf(visibleNode("2")))
            assertEquals("подхода", textOf(visibleNode("подхода")))
            assertEquals("640", textOf(visibleNode("640")))
            assertEquals("кг поднято", textOf(visibleNode("кг поднято")))

            val items = runBlocking { firstDb.workoutDao().itemsNow(workoutId) }
            assertEquals(2, items.size)
            val bench = items.first { it.exerciseId == "bench" }
            val sets = runBlocking { firstDb.workoutDao().setsNow(bench.id) }
            assertEquals(1, sets.size)
            assertEquals(20_000, sets.single().weightGrams)
            assertEquals(10, sets.single().reps)
        } finally {
            scene?.let { current -> onUiThread { runCatching { current.closeFrames() } } }
            sceneFlows?.awaitCollected()
            runCatching { db?.close() }
            dir.deleteRecursively()
            Locale.setDefault(previousLocale)
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
