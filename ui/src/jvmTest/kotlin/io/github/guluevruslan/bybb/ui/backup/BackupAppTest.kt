package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.data.backup.BackupPreview
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.testing.NoProgramActions
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class BackupAppTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val nowInstant: Instant = Instant.parse("2026-12-24T18:24:00Z")
    private val fileCreatedAt: Long = Instant.parse("2026-12-20T12:00:00Z").toEpochMilliseconds()

    private fun pageState(): AppState = AppState().apply {
        openMenu()
        openSettings()
        openSettingsData()
        openSettingsBackup()
    }

    private class Clock {
        var time = 0L
            private set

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

    private class FakeBackupActions : BackupActions {
        var phoneCounts = BackupCounts(0, 0, 0, 0, 0)
        var countsFailure = false
        private val orphanChannel = Channel<BackupOrphan>(Channel.UNLIMITED)
        override val orphans: Flow<BackupOrphan> = orphanChannel.receiveAsFlow()
        val createPasswords = mutableListOf<String?>()
        val savedNames = mutableListOf<String>()
        val savedBytes = mutableListOf<ByteArray>()
        val discarded = mutableListOf<BackupHandle>()
        val restoredCounts = mutableListOf<BackupCounts>()
        var createCalls = 0
        var saveCalls = 0
        var pickCalls = 0
        var openCalls = 0
        var restoreCalls = 0
        var saveResult: BackupSaveResult = BackupSaveResult.SAVED
        var pickResult: BackupPickResult = BackupPickResult.CANCELLED
        var createGate: CompletableDeferred<Unit>? = null
        var saveGate: CompletableDeferred<Unit>? = null
        var pickGate: CompletableDeferred<Unit>? = null
        var openGate: CompletableDeferred<Unit>? = null
        var restoreGate: CompletableDeferred<Unit>? = null
        var restoreFailure: Exception? = null
        private var nextHandle = 0
        private val countsByHandle = mutableMapOf<BackupHandle, BackupCounts>()

        fun plainFile(counts: BackupCounts, createdAt: Long): ByteArray =
            encode(counts = counts, password = null, createdAt = createdAt, version = 1)

        fun encryptedFile(counts: BackupCounts, password: String, createdAt: Long): ByteArray =
            encode(counts = counts, password = password, createdAt = createdAt, version = 1)

        fun newerFile(): ByteArray =
            encode(counts = BackupCounts(0, 0, 0, 0, 0), password = null, createdAt = 0, version = 2)

        fun damagedFile(): ByteArray = "not a bybb backup".encodeToByteArray()

        fun unavailableFile(): ByteArray = "UNAVAILABLE".encodeToByteArray()

        private fun encode(
            counts: BackupCounts,
            password: String?,
            createdAt: Long,
            version: Int,
        ): ByteArray = listOf(
            "BYBB",
            version.toString(),
            password.orEmpty(),
            createdAt.toString(),
            counts.programs.toString(),
            counts.finishedWorkouts.toString(),
            counts.foodDays.toString(),
            counts.bodyRecords.toString(),
            counts.intakeItems.toString(),
        ).joinToString("|").encodeToByteArray()

        private fun newHandle(): BackupHandle {
            val constructor = BackupHandle::class.java.getDeclaredConstructor(String::class.java)
            constructor.isAccessible = true
            return constructor.newInstance("handle-${nextHandle++}")
        }

        override suspend fun create(password: String?): ByteArray {
            createCalls += 1
            createPasswords += password
            createGate?.await()
            return encode(
                counts = phoneCounts,
                password = password,
                createdAt = fileCreatedAt,
                version = 1,
            )
        }

        override suspend fun save(bytes: ByteArray, name: String): BackupSaveResult {
            saveCalls += 1
            saveGate?.await()
            savedNames += name
            savedBytes += bytes
            return saveResult
        }

        override suspend fun pick(): BackupPickResult {
            pickCalls += 1
            pickGate?.await()
            return pickResult
        }

        override suspend fun open(bytes: ByteArray, password: String?): BackupOpen {
            openCalls += 1
            openGate?.await()
            if (bytes.contentEquals("UNAVAILABLE".encodeToByteArray())) {
                return BackupOpen.Unavailable
            }
            val parts = bytes.decodeToString().split("|")
            if (parts.size != 9 || parts[0] != "BYBB") return BackupOpen.Damaged
            val version = parts[1].toIntOrNull() ?: return BackupOpen.Damaged
            if (version > 1) return BackupOpen.TooNew
            if (version != 1) return BackupOpen.Damaged
            val storedPassword = parts[2]
            val createdAt = parts[3].toLongOrNull() ?: return BackupOpen.Damaged
            val counts = BackupCounts(
                programs = parts[4].toIntOrNull() ?: return BackupOpen.Damaged,
                finishedWorkouts = parts[5].toIntOrNull() ?: return BackupOpen.Damaged,
                foodDays = parts[6].toIntOrNull() ?: return BackupOpen.Damaged,
                bodyRecords = parts[7].toIntOrNull() ?: return BackupOpen.Damaged,
                intakeItems = parts[8].toIntOrNull() ?: return BackupOpen.Damaged,
            )
            if (storedPassword.isNotEmpty()) {
                if (password == null) return BackupOpen.NeedsPassword
                if (password != storedPassword) return BackupOpen.WrongPassword
            }
            val handle = newHandle()
            countsByHandle[handle] = counts
            return BackupOpen.Ready(
                preview = BackupPreview(createdAt = createdAt, counts = counts),
                handle = handle,
            )
        }

        override suspend fun restore(handle: BackupHandle) {
            restoreCalls += 1
            restoreGate?.await()
            restoreFailure?.let { throw it }
            val counts = countsByHandle.getValue(handle)
            phoneCounts = counts
            restoredCounts += counts
        }

        override suspend fun discard(handle: BackupHandle) {
            discarded += handle
            countsByHandle.remove(handle)
        }

        override suspend fun currentCounts(): BackupCounts {
            if (countsFailure) error("The counts could not be read")
            return phoneCounts
        }

        fun emitOrphan(orphan: BackupOrphan) {
            orphanChannel.trySend(orphan)
        }

        companion object {
            val fileCreatedAt: Long =
                Instant.parse("2026-12-20T12:00:00Z").toEpochMilliseconds()
        }
    }

    private inner class Harness(
        val state: AppState,
        val backup: FakeBackupActions = FakeBackupActions(),
        val workoutFlow: MutableStateFlow<Workout?> = MutableStateFlow(null),
        val notifications: Flow<NotificationSettings> = MutableStateFlow(NotificationSettings()),
        val notificationsEnabled: Boolean = false,
    ) {
        val clock = Clock()
        val todayState = mutableStateOf(today)
        val programs = MutableStateFlow(emptyList<Program>())
        val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
        val notes = MutableStateFlow(emptyMap<String, String>())
        val scene: ImageComposeScene = testScene(
            width = 390,
            height = 844,
            density = Density(1f),
        ) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workoutFlow,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = todayState.value,
                dark = false,
                now = { nowInstant },
                zone = TimeZone.UTC,
                notifications = notifications,
                notificationsEnabled = notificationsEnabled,
                backupActions = backup,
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

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
            clock.settle(scene)
        }

        fun clickText(text: String, prefix: Boolean = false) {
            clickNode(scene.nodeByText(text, prefix))
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
        }

        fun setText(description: String, text: String) {
            val node = scene.nodeByDescription(description)
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the text field $description")
            clock.render(scene)
        }

        fun close() = scene.closeFrames()
    }

    private fun flatten(value: Any?): List<Any?> = when (value) {
        is List<*> -> value.flatMap { flatten(it) }
        is Array<*> -> value.flatMap { flatten(it) }
        else -> listOf(value)
    }

    @Test
    fun saveWithoutPassword() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "В файл" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() ==
                        "Весь дневник одним файлом. Без пароля его откроет любой, к кому он попадёт."
                },
            )
            h.backup.phoneCounts = BackupCounts(1, 2, 3, 0, 4)

            h.clickText("Сохранить в файл")
            h.waitUntil { h.backup.saveCalls == 1 }

            assertEquals(1, h.backup.createCalls)
            assertEquals(listOf<String?>(null), h.backup.createPasswords)
            assertEquals(listOf("bybb-2026-12-24.bybb"), h.backup.savedNames)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertTrue(h.scene.nodes().any { it.text() == "Копия сохранена" })

            val bytes = h.backup.savedBytes.single()
            val opened = runBlocking { h.backup.open(bytes, null) }
            val ready = assertIs<BackupOpen.Ready>(opened)
            assertEquals(BackupCounts(1, 2, 3, 0, 4), ready.preview.counts)
            runBlocking { h.backup.discard(ready.handle) }
        } finally {
            h.close()
        }
    }

    @Test
    fun saveWithPassword() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)

            h.clickText("Защитить паролем")
            assertTrue(
                h.scene.nodes().any {
                    it.text() ==
                        "Весь дневник одним файлом. Открыть его можно будет только с паролем."
                },
            )

            h.clickText("Сохранить в файл")
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.SAVE_PASSWORD, h.state.backup.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "Пароль для файла" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() ==
                        "Запомните или запишите его: если забыть, файл уже никто не откроет."
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Не короче 6 символов" })

            // Shorter than six characters: the confirm button is off.
            h.setText("Пароль для файла", "12345")
            h.clickText("Сохранить файл")
            assertEquals(0, h.backup.createCalls)
            assertEquals(BackupSheet.SAVE_PASSWORD, h.state.backup.sheet)

            h.setText("Пароль для файла", "secret1")
            assertTrue(h.scene.nodes().any { it.text() == "Показать" })
            h.clickText("Показать")
            assertTrue(h.scene.nodes().any { it.text() == "Скрыть" })
            h.clickText("Скрыть")

            val savedState = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
            assertFalse(
                flatten(savedState).any { it is String && "secret1" in it },
                "The password leaked into the saved state",
            )

            h.clickText("Сохранить файл")
            h.waitUntil { h.backup.saveCalls == 1 }

            assertEquals(1, h.backup.createCalls)
            assertEquals(listOf<String?>("secret1"), h.backup.createPasswords)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals("", h.state.backup.password)
            assertTrue(h.scene.nodes().any { it.text() == "Копия сохранена" })

            val bytes = h.backup.savedBytes.single()
            assertEquals(
                BackupOpen.NeedsPassword,
                runBlocking { h.backup.open(bytes, null) },
            )
            assertEquals(
                BackupOpen.WrongPassword,
                runBlocking { h.backup.open(bytes, "wrong12") },
            )
            val ready = assertIs<BackupOpen.Ready>(
                runBlocking { h.backup.open(bytes, "secret1") },
            )
            runBlocking { h.backup.discard(ready.handle) }
        } finally {
            h.close()
        }
    }

    @Test
    fun restorePlainFileReplacesOnlyAfterConfirm() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.phoneCounts = BackupCounts(1, 0, 0, 0, 0)
            val fileCounts = BackupCounts(2, 3, 1, 4, 2)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(fileCounts, fileCreatedAt),
            )

            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)

            assertEquals(0, h.backup.restoreCalls)
            assertEquals(BackupCounts(1, 0, 0, 0, 0), h.backup.phoneCounts)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })
            assertTrue(h.scene.nodes().any { it.text() == "В файле от 20 декабря" })
            assertTrue(h.scene.nodes().any { it.text() == "Сейчас на телефоне" })
            assertTrue(h.scene.nodes().any { it.text() == "2 программы, 3 тренировки" })
            assertTrue(h.scene.nodes().any { it.text() == "дней питания: 1" })
            assertTrue(h.scene.nodes().any { it.text() == "БАДов: 2" })
            assertTrue(h.scene.nodes().any { it.text() == "1 программа, 0 тренировок" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() ==
                        "Всё, что сейчас на телефоне, заменится содержимым файла."
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Заменить" })
            assertTrue(h.scene.nodes().any { it.text() == "Сначала сохранить нынешние данные" })
            assertTrue(h.scene.nodes().any { it.text() == "Отмена" })

            h.clickText("Заменить")
            h.waitUntil { h.state.screen == AppScreen.Home && !h.state.canGoBack }
            h.waitUntil { h.backup.discarded.size == 1 }

            assertEquals(1, h.backup.restoreCalls)
            assertEquals(fileCounts, h.backup.phoneCounts)
            assertEquals(listOf(fileCounts), h.backup.restoredCounts)
            assertEquals(listOf("Home"), h.state.screenPaths)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "Данные восстановлены" })
        } finally {
            h.close()
        }
    }

    @Test
    fun todayChangeKeepsRestorePreviewAndReplacingWorks() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.phoneCounts = BackupCounts(1, 0, 0, 0, 0)
            val fileCounts = BackupCounts(2, 3, 1, 4, 2)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(fileCounts, fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })

            h.todayState.value = LocalDate(2026, 12, 25)
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.PREVIEW, h.state.backup.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })

            h.clickText("Заменить")
            h.waitUntil { h.state.screen == AppScreen.Home && !h.state.canGoBack }
            h.waitUntil { h.backup.discarded.size == 1 }
            assertEquals(1, h.backup.restoreCalls)
            assertEquals(fileCounts, h.backup.phoneCounts)
            assertEquals(listOf(fileCounts), h.backup.restoredCounts)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreWithPasswordAndWrongPassword() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.encryptedFile(BackupCounts(1, 1, 0, 0, 0), "secret1", fileCreatedAt),
            )

            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.OPEN_PASSWORD }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Введите пароль от файла" })
            assertTrue(h.scene.nodes().any { it.text() == "Не короче 6 символов" })

            h.setText("Введите пароль от файла", "wrong12")
            h.clickText("Открыть")
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() == "Пароль не подошёл или файл повреждён"
                }
            }
            assertEquals(BackupSheet.OPEN_PASSWORD, h.state.backup.sheet)
            assertEquals("wrong12", h.state.backup.password)
            assertTrue(h.scene.nodes().any { it.text() == "Введите пароль от файла" })
            assertFalse(h.scene.nodes().any { it.text() == "Заменить данные?" })

            h.setText("Введите пароль от файла", "secret1")
            h.clickText("Открыть")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })
            assertEquals("", h.state.backup.password)

            h.clickText("Отмена")
            h.waitUntil { h.state.backup.sheet == BackupSheet.NONE }
            h.waitUntil { h.backup.discarded.size == 1 }
            assertEquals(0, h.backup.restoreCalls)
            assertEquals(AppScreen.SettingsBackup, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun damagedFileShowsMessageAndChangesNothing() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(h.backup.damagedFile())

            h.clickText("Восстановить из файла")
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() == "Этот файл повреждён или создан не в bybb"
                }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals(0, h.backup.restoreCalls)
            assertEquals(0, h.backup.discarded.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun newerFileShowsUpdateMessage() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(h.backup.newerFile())

            h.clickText("Восстановить из файла")
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() == "Файл создан в более новой версии. Обновите приложение."
                }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals(0, h.backup.restoreCalls)
        } finally {
            h.close()
        }
    }

    @Test
    fun cancelInSystemWindowShowsNoMessage() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.saveResult = BackupSaveResult.CANCELLED
            h.clickText("Сохранить в файл")
            h.waitUntil { h.backup.saveCalls == 1 }
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertFalse(h.scene.nodes().any { it.text() == "Копия сохранена" })
            assertFalse(h.scene.nodes().any { it.text() == "Не получилось сохранить файл" })

            h.backup.pickResult = BackupPickResult.CANCELLED
            h.clickText("Восстановить из файла")
            h.waitUntil { h.backup.pickCalls == 1 }
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals(0, h.backup.restoreCalls)
            assertFalse(
                h.scene.nodes().any {
                    it.text() == "Этот файл повреждён или создан не в bybb"
                },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun saveFailureShowsMessage() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.saveResult = BackupSaveResult.FAILED

            h.clickText("Сохранить в файл")
            h.waitUntil {
                h.scene.nodes().any { it.text() == "Не получилось сохранить файл" }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
        } finally {
            h.close()
        }
    }

    @Test
    fun duringWorkoutRestoreIsOffAndSaveWarns() = withLocale(ru) {
        val running = Workout(
            id = "w1",
            programId = "p1",
            name = "Спина",
            color = ProgramColor.MAIN.first(),
            startedAt = Instant.parse("2026-12-24T18:00:00Z"),
            note = "",
            rest = RestTimer(),
            items = emptyList(),
        )
        val h = Harness(pageState(), workoutFlow = MutableStateFlow(running))
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertTrue(
                h.scene.nodes().any { it.text() == "Идущая тренировка в файл не попадёт" },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Чтобы восстановить данные, завершите тренировку" })
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(0, 0, 0, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            assertEquals(0, h.backup.pickCalls)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
        } finally {
            h.close()
        }
    }

    @Test
    fun secondTapAndBackDoNothingWhileSaving() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            val gate = CompletableDeferred<Unit>()
            h.backup.createGate = gate

            h.clickText("Сохранить в файл")
            h.clock.render(h.scene)
            assertEquals(1, h.backup.createCalls)
            assertEquals(BackupBusy.SAVING, h.state.backup.busy)
            assertTrue(h.scene.nodes().any { it.text() == "Сохранить в файл" })

            h.clickText("Сохранить в файл")
            assertEquals(1, h.backup.createCalls)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.SettingsBackup, h.state.screen)
            assertEquals(BackupBusy.SAVING, h.state.backup.busy)

            gate.complete(Unit)
            h.waitUntil { h.backup.saveCalls == 1 }
            h.waitUntil { h.scene.nodes().any { it.text() == "Копия сохранена" } }
            h.waitUntil { h.state.backup.busy == BackupBusy.NONE }
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertTrue(h.scene.nodes().any { it.text() == "Копия сохранена" })
        } finally {
            h.close()
        }
    }

    @Test
    fun secondTapAndBackDoNothingWhileRestoring() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(1, 1, 0, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)

            val gate = CompletableDeferred<Unit>()
            h.backup.restoreGate = gate
            h.clickText("Заменить")
            h.clock.render(h.scene)
            assertEquals(1, h.backup.restoreCalls)
            assertEquals(BackupBusy.RESTORING, h.state.backup.busy)

            h.clickText("Заменить")
            assertEquals(1, h.backup.restoreCalls)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.PREVIEW, h.state.backup.sheet)
            assertEquals(BackupBusy.RESTORING, h.state.backup.busy)

            gate.complete(Unit)
            h.waitUntil { h.state.screen == AppScreen.Home }
            assertEquals(1, h.backup.restoreCalls)
            assertEquals(listOf("Home"), h.state.screenPaths)
        } finally {
            h.close()
        }
    }

    @Test
    fun savingCurrentFirstKeepsThePreview() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.phoneCounts = BackupCounts(1, 0, 0, 0, 0)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(2, 1, 0, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)

            h.clickText("Сначала сохранить нынешние данные")
            h.waitUntil { h.backup.saveCalls == 1 }
            assertEquals(BackupSheet.PREVIEW, h.state.backup.sheet)
            assertEquals(0, h.backup.restoreCalls)
            assertEquals(1, h.backup.createCalls)
            assertEquals(listOf<String?>(null), h.backup.createPasswords)
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })
            assertTrue(h.scene.nodes().any { it.text() == "Копия сохранена" })
            assertEquals(BackupBusy.NONE, h.state.backup.busy)

            h.clickText("Заменить")
            h.waitUntil { h.state.screen == AppScreen.Home }
            assertEquals(1, h.backup.restoreCalls)
        } finally {
            h.close()
        }
    }

    @Test
    fun savingCurrentFirstWithPasswordReturnsToPreviewOnBack() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.clickText("Защитить паролем")
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.encryptedFile(BackupCounts(1, 1, 0, 0, 0), "secret1", fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.OPEN_PASSWORD }
            h.clock.settle(h.scene)
            h.setText("Введите пароль от файла", "secret1")
            h.clickText("Открыть")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)

            h.clickText("Сначала сохранить нынешние данные")
            h.waitUntil { h.state.backup.sheet == BackupSheet.SAVE_PASSWORD }
            h.clock.settle(h.scene)
            assertEquals(0, h.backup.saveCalls)

            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.PREVIEW, h.state.backup.sheet)
            assertEquals("", h.state.backup.password)
            assertEquals(0, h.backup.restoreCalls)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })

            h.clickText("Заменить")
            h.waitUntil { h.state.screen == AppScreen.Home }
            assertEquals(1, h.backup.restoreCalls)
            assertEquals(1, h.backup.discarded.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreFromHomeStartsTheSameFlow() = withLocale(ru) {
        val h = Harness(AppState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(0, 0, 0, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })

            h.clickText("Заменить")
            h.waitUntil { h.state.screen == AppScreen.Home && !h.state.canGoBack }
            assertEquals(listOf("Home"), h.state.screenPaths)
            assertTrue(h.scene.nodes().any { it.text() == "Данные восстановлены" })
        } finally {
            h.close()
        }
    }

    @Test
    fun orphanSaveSuccessShowsMessage() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.emitOrphan(BackupOrphan.Saved)
            h.waitUntil {
                h.scene.nodes().any { it.text() == "Копия сохранена" }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
        } finally {
            h.close()
        }
    }

    @Test
    fun orphanSaveFailureShowsMessage() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.emitOrphan(BackupOrphan.SaveFailed)
            h.waitUntil {
                h.scene.nodes().any { it.text() == "Не получилось сохранить файл" }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
        } finally {
            h.close()
        }
    }

    @Test
    fun orphanPickedFileContinuesOpening() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.phoneCounts = BackupCounts(1, 0, 0, 0, 0)
            val bytes = h.backup.plainFile(BackupCounts(2, 3, 1, 0, 0), fileCreatedAt)
            h.backup.emitOrphan(BackupOrphan.PickResult(BackupPickResult.Picked(bytes)))
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertEquals(0, h.backup.pickCalls)
            assertEquals(0, h.backup.restoreCalls)
            assertTrue(h.scene.nodes().any { it.text() == "Заменить данные?" })
            assertTrue(h.scene.nodes().any { it.text() == "2 программы, 3 тренировки" })
            assertTrue(h.scene.nodes().any { it.text() == "1 программа, 0 тренировок" })

            // Another result while the sheet is open is ignored.
            h.backup.emitOrphan(
                BackupOrphan.PickResult(
                    BackupPickResult.Picked(
                        h.backup.plainFile(BackupCounts(5, 5, 0, 0, 0), fileCreatedAt),
                    ),
                ),
            )
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "2 программы, 3 тренировки" })
            assertFalse(h.scene.nodes().any { it.text() == "5 программ, 5 тренировок" })

            h.clickText("Отмена")
            h.waitUntil { h.state.backup.sheet == BackupSheet.NONE }

            val encrypted = h.backup.encryptedFile(
                BackupCounts(1, 1, 0, 0, 0),
                "secret1",
                fileCreatedAt,
            )
            h.backup.emitOrphan(BackupOrphan.PickResult(BackupPickResult.Picked(encrypted)))
            h.waitUntil { h.state.backup.sheet == BackupSheet.OPEN_PASSWORD }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Введите пароль от файла" })
        } finally {
            h.close()
        }
    }

    @Test
    fun orphanPickedFileIgnoredDuringWorkout() = withLocale(ru) {
        val running = Workout(
            id = "w1",
            programId = "p1",
            name = "Спина",
            color = ProgramColor.MAIN.first(),
            startedAt = Instant.parse("2026-12-24T18:00:00Z"),
            note = "",
            rest = RestTimer(),
            items = emptyList(),
        )
        val h = Harness(pageState(), workoutFlow = MutableStateFlow(running))
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.emitOrphan(
                BackupOrphan.PickResult(
                    BackupPickResult.Picked(
                        h.backup.plainFile(BackupCounts(1, 1, 0, 0, 0), fileCreatedAt),
                    ),
                ),
            )
            h.clock.settle(h.scene)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertEquals(0, h.backup.pickCalls)
            assertFalse(h.scene.nodes().any { it.text() == "Заменить данные?" })
        } finally {
            h.close()
        }
    }

    @Test
    fun previewWithoutCurrentCountsShowsUnreadable() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.countsFailure = true
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(2, 3, 1, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "Сейчас на телефоне" })
            assertTrue(h.scene.nodes().any { it.text() == "Не удалось прочитать" })
            assertTrue(h.scene.nodes().any { it.text() == "2 программы, 3 тренировки" })
            assertFalse(h.scene.nodes().any { it.text() == "0 программ, 0 тренировок" })
        } finally {
            h.close()
        }
    }

    @Test
    fun oldFileDateShowsTheYear() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            val lastYear = Instant.parse("2025-12-20T12:00:00Z").toEpochMilliseconds()
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(1, 1, 0, 0, 0), lastYear),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.text() == "В файле от 20 декабря 2025" })
        } finally {
            h.close()
        }
    }

    @Test
    fun orphanRestoredShowsMessageAndReturnsHome() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.SettingsBackup, h.state.screen)

            h.backup.emitOrphan(BackupOrphan.Restored)
            h.waitUntil {
                h.scene.nodes().any { it.text() == "Данные восстановлены" }
            }
            assertEquals(AppScreen.Home, h.state.screen)
            assertEquals(listOf("Home"), h.state.screenPaths)
            assertFalse(h.state.canGoBack)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertFalse(h.scene.nodes().any { it.text() == "Заменить данные?" })
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreAsksToEnableNotificationsOnlyWhenRemindersAreOnAndNotAllowed(): Unit =
        withLocale(ru) {
            data class Case(
                val name: String,
                val notifications: NotificationSettings,
                val enabled: Boolean,
                val ask: Boolean,
            )

            val cases = listOf(
                Case(
                    name = "intake reminders on",
                    notifications = NotificationSettings(intakes = true, takeOn = true),
                    enabled = false,
                    ask = true,
                ),
                Case(
                    name = "workout reminders on",
                    notifications = NotificationSettings(workouts = true, workoutReminders = true),
                    enabled = false,
                    ask = true,
                ),
                Case(
                    name = "notifications allowed",
                    notifications = NotificationSettings(intakes = true, takeOn = true),
                    enabled = true,
                    ask = false,
                ),
                Case(
                    name = "reminders off",
                    notifications = NotificationSettings(),
                    enabled = false,
                    ask = false,
                ),
            )
            for (case in cases) {
                val h = Harness(
                    pageState(),
                    notifications = MutableStateFlow(case.notifications),
                    notificationsEnabled = case.enabled,
                )
                try {
                    h.waitForContent()
                    h.clock.settle(h.scene)
                    h.backup.pickResult = BackupPickResult.Picked(
                        h.backup.plainFile(BackupCounts(1, 0, 0, 0, 1), fileCreatedAt),
                    )
                    h.clickText("Восстановить из файла")
                    h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
                    h.clock.settle(h.scene)
                    h.clickText("Заменить")
                    h.waitUntil { h.state.screen == AppScreen.Home }
                    h.waitUntil { h.backup.discarded.size == 1 }
                    if (case.ask) {
                        h.waitUntil { h.state.notificationsSheet }
                        h.clock.settle(h.scene)
                        assertTrue(
                            h.scene.nodes().any { it.text() == "Включить уведомления?" },
                            case.name,
                        )
                        assertTrue(
                            h.scene.nodes().any {
                                it.text() ==
                                    "Данные восстановлены. Напомним о приёме и тренировках."
                            },
                            case.name,
                        )
                        assertFalse(
                            h.scene.nodes().any { it.text() == "Данные восстановлены" },
                            case.name,
                        )
                    } else {
                        h.clock.settle(h.scene)
                        assertFalse(h.state.canGoBack, case.name)
                        assertFalse(h.state.notificationsSheet, case.name)
                        assertTrue(
                            h.scene.nodes().any { it.text() == "Данные восстановлены" },
                            case.name,
                        )
                    }
                } finally {
                    h.close()
                }
            }
        }

    @Test
    fun orphanRestoreFailedShowsDamagedMessageAndStays() = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)

            h.backup.emitOrphan(BackupOrphan.RestoreFailed(BackupRestoreFailure.FAILED))
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() == "Этот файл повреждён или создан не в bybb"
                }
            }
            assertEquals(AppScreen.SettingsBackup, h.state.screen)
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertFalse(h.scene.nodes().any { it.text() == "Данные восстановлены" })
        } finally {
            h.close()
        }
    }

    @Test
    fun unavailableFileShowsNotDamagedMessage(): Unit = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(h.backup.unavailableFile())

            h.clickText("Восстановить из файла")
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() ==
                        "Не получилось открыть копию. Освободите место и попробуйте ещё раз. " +
                        "Файл не пострадал."
                }
            }
            assertEquals(BackupSheet.NONE, h.state.backup.sheet)
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
            assertFalse(
                h.scene.nodes().any { it.text() == "Этот файл повреждён или создан не в bybb" },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreWhileWorkoutRunningShowsFinishFirstMessage(): Unit = withLocale(ru) {
        val h = Harness(pageState())
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.backup.pickResult = BackupPickResult.Picked(
                h.backup.plainFile(BackupCounts(1, 0, 0, 0, 0), fileCreatedAt),
            )
            h.clickText("Восстановить из файла")
            h.waitUntil { h.state.backup.sheet == BackupSheet.PREVIEW }
            h.clock.settle(h.scene)
            h.backup.restoreFailure = io.github.guluevruslan.bybb.data.backup.WorkoutRunningException()
            h.clickText("Заменить")
            h.waitUntil {
                h.scene.nodes().any { it.text() == "Чтобы восстановить данные, завершите тренировку" }
            }
            assertEquals(BackupBusy.NONE, h.state.backup.busy)
        } finally {
            h.close()
        }
    }
}
