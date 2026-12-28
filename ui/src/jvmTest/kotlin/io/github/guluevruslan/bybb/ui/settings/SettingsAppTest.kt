package io.github.guluevruslan.bybb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsChoiceSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDataScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsExercisesScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsExtendSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsPrepSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsRestSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsStepSheet
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.hasClickableText
import io.github.guluevruslan.bybb.ui.testing.hasText
import io.github.guluevruslan.bybb.ui.testing.nodeByClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.textFieldText
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SettingsAppTest {
    private val today = kotlinx.datetime.LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val workoutNow = Instant.parse("2026-12-24T18:24:00Z")
    private val noCreateExercise: suspend (NewExercise) -> String = { error("Not used") }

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

        // Renders frames for 300 ms so that a layer change settles before the next tap.
        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    private class FakeSettingActions(
        private val flow: MutableStateFlow<AppSettings>,
        private val notificationsFlow: MutableStateFlow<NotificationSettings> =
            MutableStateFlow(NotificationSettings()),
    ) : SettingActions {
        val calls = mutableListOf<String>()
        var failNext = 0
        var gate: CompletableDeferred<Unit>? = null

        private suspend fun record(call: String, apply: (AppSettings) -> AppSettings) {
            calls += call
            gate?.await()
            if (failNext > 0) {
                failNext -= 1
                throw IllegalStateException("Write failed")
            }
            flow.value = apply(flow.value)
        }

        private suspend fun recordNotification(
            call: String,
            apply: (NotificationSettings) -> NotificationSettings,
        ) {
            calls += call
            gate?.await()
            if (failNext > 0) {
                failNext -= 1
                throw IllegalStateException("Write failed")
            }
            notificationsFlow.value = apply(notificationsFlow.value)
        }

        override suspend fun setRestSeconds(seconds: Int) =
            record("rest:$seconds") { it.copy(restSeconds = seconds) }

        override suspend fun setExtendSeconds(seconds: Int) =
            record("extend:$seconds") { it.copy(extendSeconds = seconds) }

        override suspend fun setWeightStepGrams(grams: Int) =
            record("step:$grams") { it.copy(weightStepGrams = grams) }

        override suspend fun setPrepSeconds(seconds: Int) =
            record("prep:$seconds") { it.copy(prepSeconds = seconds) }

        override suspend fun setTheme(theme: ThemeChoice) =
            record("theme:${theme.name}") { it.copy(theme = theme) }

        override suspend fun setLanguage(language: LanguageChoice) =
            record("language:${language.name}") { it }

        override suspend fun setWeightUnit(unit: WeightUnit) =
            record("unit:${unit.name}") { it.copy(weightUnit = unit) }

        override suspend fun setNotifyWorkouts(on: Boolean) =
            recordNotification("notify_workouts:$on") { it.copy(workouts = on) }

        override suspend fun setNotifyWorkoutReminders(on: Boolean) =
            recordNotification("notify_workout_reminders:$on") { it.copy(workoutReminders = on) }

        override suspend fun setNotifyDuringWorkout(on: Boolean) =
            recordNotification("notify_during_workout:$on") { it.copy(duringWorkout = on) }

        override suspend fun setNotifyIntakes(on: Boolean) =
            recordNotification("notify_intakes:$on") { it.copy(intakes = on) }

        override suspend fun setIntakeRemindersOn(on: Boolean) =
            recordNotification("intake_reminders:$on") { it.copy(takeOn = on) }

        override suspend fun setIntakeReminderMode(mode: ReminderMode) =
            recordNotification(
                "intake_reminder_mode:" + when (mode) {
                    ReminderMode.Once -> "once"
                    is ReminderMode.Repeat -> mode.minutes.toString()
                },
            ) { it.copy(mode = mode) }

        override suspend fun setCourseNoticesOn(on: Boolean) =
            recordNotification("intake_course:$on") { it.copy(course = on) }

        override suspend fun setIntakeExactTime(on: Boolean) =
            recordNotification("intake_exact_time:$on") { it.copy(exactTime = on) }
    }

    private class FakeProgramActions : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")

        override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) {
            error("Not used")
        }

        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) {
            error("Not used")
        }

        override suspend fun setFigure(id: String, figure: String?) = Unit
        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
        override suspend fun setSchedule(id: String, schedule: Schedule?) {
            error("Not used")
        }

        override suspend fun copy(id: String, name: String): String = error("Not used")

        override suspend fun delete(id: String) {
            error("Not used")
        }

        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
            error("Not used")
        }

        override suspend fun restoreDay(programId: String, day: LocalDate) {
            error("Not used")
        }
    }

    private class MiniWorkoutActions : WorkoutActions {
        val workoutFlow = MutableStateFlow<Workout?>(null)
        val notesFlow = MutableStateFlow<Map<String, String>>(emptyMap())
        var extendCalls = 0

        override suspend fun start(programId: String): String = error("Not used")

        override suspend fun finish(id: String) {
            error("Not used")
        }

        override suspend fun cancel(id: String) {
            error("Not used")
        }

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
        ) {
            error("Not used")
        }

        override suspend fun deleteSet(setId: String) {
            error("Not used")
        }

        override suspend fun setDone(itemId: String, done: Boolean) {
            error("Not used")
        }

        override suspend fun extendRest(workoutId: String) {
            extendCalls += 1
        }

        override suspend fun skipRest(workoutId: String) {
            error("Not used")
        }

        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) {
            error("Not used")
        }

        override suspend fun skipTimerPrep(itemId: String) {
            error("Not used")
        }

        override suspend fun cancelTimer(itemId: String) {
            error("Not used")
        }

        override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")

        override suspend fun setPrep(itemId: String, seconds: Int) {
            error("Not used")
        }

        override suspend fun setExerciseNote(exerciseId: String, note: String) {
            error("Not used")
        }

        override suspend fun startActivity(itemId: String) {
            error("Not used")
        }

        override suspend fun pauseActivity(itemId: String) {
            error("Not used")
        }

        override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
            error("Not used")
        }

        override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")

        override suspend fun setStart(workoutId: String, at: Instant) {
            error("Not used")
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
            error("Not used")
        }

        override suspend fun moveItem(itemId: String, toIndex: Int) {
            error("Not used")
        }

        override suspend fun setNote(workoutId: String, note: String) {
            error("Not used")
        }

        override suspend fun deleteFinished(id: String) {
            error("Not used")
        }

        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
            error("Not used")
        }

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
        ) {
            error("Not used")
        }

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
            error("Not used")
        }

        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }

    private inner class Harness(
        val state: AppState,
        val settingsFlow: MutableStateFlow<AppSettings>,
        val settingActions: FakeSettingActions,
        val workoutActions: MiniWorkoutActions,
        val clock: Clock,
        val scene: ImageComposeScene,
    ) {
        private var lastEventTime = 0L

        fun settle() = clock.settle(scene)

        fun clickNode(node: SemanticsNode) {
            val center = node.center()
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(title: String) = clickNode(scene.nodeByClickableTextPrefix(title))

        fun clickDescription(description: String) =
            clickNode(scene.nodeByDescription(description))

        fun waitUntil(condition: () -> Boolean) {
            repeat(40) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun setTextFieldText(description: String, text: String) {
            scene.setTextFieldText(description, text)
            clock.render(scene)
        }

        fun selection(description: String): TextRange {
            val node = scene.nodeByDescription(description)
            return node.config.valueOrNull(SemanticsProperties.TextSelectionRange)
                ?: error("Node '$description' has no selection")
        }

        fun insertTextAtCursor(description: String, text: String) {
            val action = scene.nodeByDescription(description)
                .config[SemanticsActions.InsertTextAtCursor]
            assertTrue(action.action!!.invoke(AnnotatedString(text)) == true)
            clock.render(scene)
        }

        fun tapLater(description: String) {
            val center = scene.nodeByDescription(description).center()
            val later = maxOf(System.currentTimeMillis(), lastEventTime) + 2000
            scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = later)
            clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = later + 50)
            lastEventTime = later + 50
            clock.render(scene)
            settle()
        }
    }

    private fun openHarness(
        state: AppState = AppState(),
        settingsFlow: MutableStateFlow<AppSettings> = MutableStateFlow(AppSettings()),
        notificationsFlow: MutableStateFlow<NotificationSettings> =
            MutableStateFlow(NotificationSettings()),
        settingActions: FakeSettingActions? = null,
        workoutActions: MiniWorkoutActions = MiniWorkoutActions(),
        language: LanguageChoice = LanguageChoice.SYSTEM,
        notificationsEnabled: () -> Boolean = { false },
        onNotificationSettings: () -> Unit = {},
        exactAlarmsAllowed: () -> Boolean = { true },
        onExactAlarmSettings: () -> Unit = {},
        askNotifications: Boolean = false,
    ): Harness {
        val actions = settingActions ?: FakeSettingActions(settingsFlow, notificationsFlow)
        val programs = MutableStateFlow(emptyList<Program>())
        val own = MutableStateFlow(emptyList<CatalogExercise>())
        val programActions = FakeProgramActions()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = own,
                actions = programActions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                language = language,
                notificationsEnabled = notificationsEnabled(),
                onNotificationSettings = onNotificationSettings,
                exactAlarmsAllowed = exactAlarmsAllowed(),
                onExactAlarmSettings = onExactAlarmSettings,
                askNotifications = askNotifications,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                settings = settingsFlow,
                notifications = notificationsFlow,
                settingActions = actions,
            )
        }
        return Harness(state, settingsFlow, actions, workoutActions, clock, scene)
    }

    private fun openExercises(h: Harness) {
        h.state.openMenu()
        h.state.openSettings()
        h.state.openSettingsExercises()
        h.settle()
        assertEquals(AppScreen.SettingsExercises, h.state.screen)
    }

    private fun openApp(h: Harness) {
        h.state.openMenu()
        h.state.openSettings()
        h.state.openSettingsApp()
        h.settle()
        assertEquals(AppScreen.SettingsApp, h.state.screen)
    }

    private fun openNotifications(h: Harness) {
        openApp(h)
        h.clickRow("Уведомления")
        h.settle()
        assertEquals(AppScreen.SettingsNotifications, h.state.screen)
    }

    private fun workoutWithRest(): Workout {
        val item = WorkoutItem(
            id = "i-row",
            exerciseId = "row",
            restSeconds = 60,
            weightStepGrams = 2500,
            prepSeconds = null,
            plannedMinutes = null,
            done = false,
            sets = emptyList(),
            last = null,
        )
        return Workout(
            id = "w1",
            programId = null,
            name = "Ноги",
            color = ProgramColor.MAIN.first(),
            startedAt = Instant.parse("2026-12-24T18:00:00Z"),
            note = "",
            rest = RestTimer(workoutNow + 72.seconds),
            items = listOf(item),
        )
    }

    @Test
    fun navigationEveryScreenAndBack(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            h.settle()
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            h.clickRow("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "Настройки" })
            assertTrue(h.scene.nodes().any { it.text() == "Меню" })
            assertTrue(h.scene.nodes().none { it.text() == "Календарь" })

            h.clickRow("Упражнения")
            h.settle()
            assertEquals(AppScreen.SettingsExercises, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "Настройки" })
            assertTrue(
                h.scene.nodes().any {
                    it.text().startsWith("Отдых, шаг и подготовка подставятся")
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Отдых между подходами 1:30" })
            assertTrue(h.scene.nodes().none { it.text() == "Календарь" })

            h.clickText("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)

            h.clickRow("Приложение")
            h.settle()
            assertEquals(AppScreen.SettingsApp, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "Приложение" })
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Выключены" })
            assertTrue(h.scene.nodes().any { it.text() == "Язык Как в телефоне" })
            assertTrue(h.scene.nodes().any { it.text() == "Тема Как в телефоне" })
            assertTrue(h.scene.nodes().none { it.text() == "Календарь" })

            h.clickText("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)

            h.clickRow("Данные")
            h.settle()
            assertEquals(AppScreen.SettingsData, h.state.screen)
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Резервная копия Сохранить в файл или восстановить"
                },
            )
            assertTrue(h.scene.nodes().none { it.text().startsWith("Выгрузка") })
            assertTrue(
                h.scene.nodes().none { node ->
                    val value = node.text()
                    "Google" in value || "3:12" in value || "сегодня" in value.lowercase()
                },
                "Backup row should not state a backup time",
            )
            assertTrue(h.scene.nodes().none { it.text() == "Календарь" })

            h.clickRow("Резервная копия")
            h.settle()
            assertEquals(AppScreen.SettingsBackup, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "В файл" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() ==
                        "Весь дневник одним файлом. Без пароля его откроет любой, к кому он попадёт."
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Защитить паролем" })
            assertTrue(h.scene.nodes().any { it.text() == "Сохранить в файл" })
            assertTrue(h.scene.nodes().any { it.text() == "Восстановить из файла" })

            h.state.back()
            h.settle()
            assertEquals(AppScreen.SettingsData, h.state.screen)
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            h.clickRow("Тренировки")
            h.settle()
            assertEquals(AppScreen.Home, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun exercisesRowsShowTheSettingsFlowValues(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            assertTrue(h.scene.nodes().any { it.text() == "Отдых между подходами 1:30" })
            assertTrue(h.scene.nodes().any { it.text() == "Прибавлять к отдыху 10 секунд" })
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса 2,5 кг" })
            assertTrue(
                h.scene.nodes().any { it.text() == "Подготовка перед таймером 5 секунд" },
            )

            h.settingsFlow.value = AppSettings(
                restSeconds = 0,
                extendSeconds = 7,
                weightStepGrams = 3000,
                prepSeconds = 0,
            )
            repeat(5) { h.clock.render(h.scene) }
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Отдых между подходами Без таймера отдыха"
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "Прибавлять к отдыху 7 секунд" })
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса 3 кг" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Подготовка перед таймером Без подготовки"
                },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun restSheetSwitchWheelSaveAndCancel(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Отдых между подходами")
            h.settle()
            assertEquals(SettingsSheet.REST, h.state.settingsDraft.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "По умолчанию" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Таймер отдыха Запускается после каждого подхода"
                },
            )
            assertTrue(h.scene.nodes().any { it.text() == "1:30" })

            h.clickDescription("Отдых меньше на 10 секунд")
            h.clock.render(h.scene)
            assertEquals(80, h.state.settingsDraft.restSeconds)
            assertTrue(h.scene.nodes().any { it.text() == "1:20" })

            h.clickNode(h.scene.nodeContaining("Таймер отдыха"))
            h.clock.render(h.scene)
            assertEquals(0, h.state.settingsDraft.restSeconds)
            assertEquals(80, h.state.settingsDraft.restBeforeOff)
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Таймер отдыха Можно отдыхать сколько угодно"
                },
            )
            assertTrue(h.scene.nodes().none { it.text() == "1:20" })

            h.clickNode(h.scene.nodeContaining("Таймер отдыха"))
            h.clock.render(h.scene)
            assertEquals(80, h.state.settingsDraft.restSeconds)
            assertTrue(h.scene.nodes().any { it.text() == "1:20" })

            h.clickDescription("Отдых 1:20, изменить")
            h.settle()
            assertTrue(h.state.settingsDraft.wheel)
            h.clickNodeAt(195f, 40f)
            h.settle()
            assertFalse(h.state.settingsDraft.wheel)
            assertEquals(SettingsSheet.REST, h.state.settingsDraft.sheet)
            assertEquals(80, h.state.settingsDraft.restSeconds)

            h.clickDescription("Отдых 1:20, изменить")
            h.settle()
            h.clickText("Готово")
            h.settle()
            assertFalse(h.state.settingsDraft.wheel)
            assertEquals(80, h.state.settingsDraft.restSeconds)
            assertTrue(h.scene.nodes().any { it.text() == "По умолчанию" })

            // Tapping outside the sheet closes it and changes nothing.
            h.clickNodeAt(195f, 100f)
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)
            assertEquals(90, h.settingsFlow.value.restSeconds)
            assertTrue(h.settingActions.calls.isEmpty())
            assertTrue(h.scene.nodes().any { it.text() == "Отдых между подходами 1:30" })

            h.clickRow("Отдых между подходами")
            h.settle()
            h.clickDescription("Отдых больше на 10 секунд")
            h.clock.render(h.scene)
            assertEquals(100, h.state.settingsDraft.restSeconds)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.restSeconds == 100
            }
            h.settle()
            assertEquals(listOf("rest:100"), h.settingActions.calls)
            assertTrue(
                h.scene.nodes().any { it.text() == "Отдых между подходами 1:40" },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun extendSheetChoicesOwnValidationSaveAndBackCancel(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Прибавлять к отдыху")
            h.settle()
            assertEquals(SettingsSheet.EXTEND, h.state.settingsDraft.sheet)
            for (label in listOf("5 секунд", "10 секунд", "15 секунд", "20 секунд", "30 секунд")) {
                assertTrue(h.scene.nodes().any { it.text() == label }, "Missing choice $label")
            }
            assertTrue(h.scene.nodes().any { it.text() == "Свой" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Столько прибавит жёлтая кнопка во время отдыха. " +
                        "Одно значение для всех упражнений."
                },
            )

            h.clickText("20 секунд")
            h.clock.render(h.scene)
            assertEquals(20, h.state.settingsDraft.extendPreset)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.extendSeconds == 20
            }
            h.settle()
            assertEquals(listOf("extend:20"), h.settingActions.calls)
            assertTrue(h.scene.nodes().any { it.text() == "Прибавлять к отдыху 20 секунд" })

            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("Свой")
            h.clock.render(h.scene)
            assertNull(h.state.settingsDraft.extendPreset)
            assertTrue(h.scene.nodes().any { it.text() == "От 1 до 300 секунд" })

            val invalid = listOf("0", "301", "")
            for (text in invalid) {
                h.setTextFieldText("Своё время прибавки в секундах", text)
                assertFalse(h.state.settingsDraft.extendValid, "Extend '$text' should be invalid")
                h.clickText("Сохранить")
                repeat(3) { h.clock.render(h.scene) }
                assertEquals(1, h.settingActions.calls.size, "Invalid extend '$text' was saved")
            }

            h.setTextFieldText("Своё время прибавки в секундах", "7")
            assertTrue(h.state.settingsDraft.extendValid)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.extendSeconds == 7
            }
            h.settle()
            assertEquals(listOf("extend:20", "extend:7"), h.settingActions.calls)
            assertTrue(h.scene.nodes().any { it.text() == "Прибавлять к отдыху 7 секунд" })

            // Back closes the sheet without saving.
            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("15 секунд")
            h.clock.render(h.scene)
            h.state.back()
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)
            assertEquals(2, h.settingActions.calls.size)
            assertEquals(7, h.settingsFlow.value.extendSeconds)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun numberFieldInExtendSheetSelectsWholeValueOnTap(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("Свой")
            h.clock.render(h.scene)
            val field = "Своё время прибавки в секундах"
            h.setTextFieldText(field, "100")
            assertEquals("100", h.scene.textFieldText(field))

            h.tapLater(field)
            assertEquals(TextRange(0, 3), h.selection(field))

            h.insertTextAtCursor(field, "5")
            assertEquals("5", h.scene.textFieldText(field))
            assertEquals("5", h.state.settingsDraft.extendOwn)

            // A second tap while focused puts the cursor and removes the selection.
            h.tapLater(field)
            assertTrue(h.selection(field).collapsed)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun stepSheetPresetsAndOwnValidationSave(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Шаг веса")
            h.settle()
            assertEquals(SettingsSheet.STEP, h.state.settingsDraft.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса, кг" })
            for (label in listOf("0,5", "1", "1,25", "2,5", "5", "Свой")) {
                assertTrue(h.scene.nodes().any { it.text() == label }, "Missing step $label")
            }

            h.clickText("5")
            h.clock.render(h.scene)
            assertEquals(5000, h.state.settingsDraft.stepGrams)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.weightStepGrams == 5000
            }
            h.settle()
            assertEquals(listOf("step:5000"), h.settingActions.calls)
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса 5 кг" })

            h.clickRow("Шаг веса")
            h.settle()
            h.clickText("Свой")
            h.clock.render(h.scene)
            assertEquals("", h.state.settingsDraft.ownStep)

            for (text in listOf("0,05", "51")) {
                h.setTextFieldText("Свой шаг веса в килограммах", text)
                assertFalse(h.state.settingsDraft.stepValid, "Step '$text' should be invalid")
                h.clickText("Сохранить")
                repeat(3) { h.clock.render(h.scene) }
                assertEquals(1, h.settingActions.calls.size, "Invalid step '$text' was saved")
            }

            h.setTextFieldText("Свой шаг веса в килограммах", "1,5")
            assertTrue(h.state.settingsDraft.stepValid)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.weightStepGrams == 1500
            }
            h.settle()
            assertEquals(listOf("step:5000", "step:1500"), h.settingActions.calls)
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса 1,5 кг" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun prepSheetLimitsAndZeroValueText(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Подготовка перед таймером")
            h.settle()
            assertEquals(SettingsSheet.PREP, h.state.settingsDraft.sheet)
            assertTrue(h.scene.nodes().any { it.text() == "5" })

            repeat(6) { h.clickDescription("Подготовка меньше на секунду") }
            h.clock.render(h.scene)
            assertEquals(0, h.state.settingsDraft.prepSeconds)
            assertTrue(h.scene.nodes().any { it.text() == "0" })

            h.clickDescription("Подготовка меньше на секунду")
            h.clock.render(h.scene)
            assertEquals(0, h.state.settingsDraft.prepSeconds)

            h.clickDescription("Подготовка больше на секунду")
            h.clock.render(h.scene)
            assertEquals(1, h.state.settingsDraft.prepSeconds)

            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.prepSeconds == 1
            }
            h.settle()
            assertEquals(listOf("prep:1"), h.settingActions.calls)
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Подготовка перед таймером 1 секунда"
                },
            )

            h.settingsFlow.value = h.settingsFlow.value.copy(prepSeconds = 0)
            repeat(5) { h.clock.render(h.scene) }
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Подготовка перед таймером Без подготовки"
                },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun saveErrorKeepsSheetAndSecondTryWrites(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            h.settingActions.failNext = 1
            openExercises(h)
            h.clickRow("Подготовка перед таймером")
            h.settle()
            h.clickDescription("Подготовка больше на секунду")
            h.clock.render(h.scene)
            assertEquals(6, h.state.settingsDraft.prepSeconds)

            h.clickText("Сохранить")
            h.waitUntil { h.settingActions.calls.size == 1 }
            h.settle()
            assertEquals(SettingsSheet.PREP, h.state.settingsDraft.sheet)
            assertEquals(6, h.state.settingsDraft.prepSeconds)
            assertEquals(5, h.settingsFlow.value.prepSeconds)
            assertTrue(h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" })

            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.prepSeconds == 6
            }
            h.settle()
            assertEquals(listOf("prep:6", "prep:6"), h.settingActions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun doubleTapWritesOnce(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Подготовка перед таймером")
            h.settle()
            val gate = CompletableDeferred<Unit>()
            h.settingActions.gate = gate

            h.clickText("Сохранить")
            h.clock.render(h.scene)
            h.clickText("Сохранить")
            h.clock.render(h.scene)
            assertEquals(SettingsSheet.PREP, h.state.settingsDraft.sheet)

            gate.complete(Unit)
            h.waitUntil { h.state.settingsDraft.sheet == SettingsSheet.NONE }
            h.settle()
            assertEquals(1, h.settingActions.calls.size)
            assertEquals(5, h.settingsFlow.value.prepSeconds)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun restoredOpenSheetKeepsTypedTextAndSaves(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(AppSettings())
        val settingActions = FakeSettingActions(settingsFlow)
        val h = openHarness(settingsFlow = settingsFlow, settingActions = settingActions)
        var saved: Any? = null
        try {
            openExercises(h)
            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("Свой")
            h.clock.render(h.scene)
            h.setTextFieldText("Своё время прибавки в секундах", "7")
            assertTrue(h.state.settingsDraft.extendValid)
            saved = assertNotNull(saveState(h.state))
        } finally {
            h.scene.closeFrames()
        }

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.SettingsExercises, restored.screen)
        assertEquals(SettingsSheet.EXTEND, restored.settingsDraft.sheet)
        assertEquals("7", restored.settingsDraft.extendOwn)

        val h2 = openHarness(
            state = restored,
            settingsFlow = settingsFlow,
            settingActions = settingActions,
        )
        try {
            h2.settle()
            assertEquals(
                "7",
                h2.scene.textFieldText("Своё время прибавки в секундах"),
            )
            h2.clickText("Сохранить")
            h2.waitUntil { restored.settingsDraft.sheet == SettingsSheet.NONE }
            h2.settle()
            assertEquals(listOf("extend:7"), settingActions.calls)
            assertEquals(7, settingsFlow.value.extendSeconds)
        } finally {
            h2.scene.closeFrames()
        }
    }

    @Test
    fun changedDefaultsApplyToNewExerciseAndRestBar(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Отдых между подходами")
            h.settle()
            repeat(3) { h.clickDescription("Отдых больше на 10 секунд") }
            h.clock.render(h.scene)
            assertEquals(120, h.state.settingsDraft.restSeconds)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.restSeconds == 120
            }
            h.settle()

            // A new exercise takes the changed default.
            h.state.goHome()
            h.state.openNewProgram()
            h.state.openPicker()
            h.state.toggle(
                requireNotNull(Catalog.byId("row")),
                h.settingsFlow.value,
                ',',
            )
            assertEquals(120, h.state.itemSheet.draft?.restSeconds)
            h.state.goHome()

            // The rest bar takes the changed added time.
            h.settle()
            h.clickText("Меню")
            h.settle()
            h.clickRow("Настройки")
            h.settle()
            h.clickRow("Упражнения")
            h.settle()
            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("20 секунд")
            h.clock.render(h.scene)
            h.clickText("Сохранить")
            h.waitUntil {
                h.state.settingsDraft.sheet == SettingsSheet.NONE &&
                    h.settingsFlow.value.extendSeconds == 20
            }
            h.settle()

            val workout = workoutWithRest()
            h.workoutActions.workoutFlow.value = workout
            h.state.goHome()
            h.state.openWorkout("w1")
            h.state.openLog(workout.items.single(), SetKind.WEIGHT_REPS)
            h.waitUntil {
                h.scene.nodes().any { it.description() == "Отдых 1:12, прибавить 20 секунд" }
            }
            val button = h.scene.nodeByDescription("Отдых 1:12, прибавить 20 секунд")
            assertTrue("+20" in button.text())
            assertTrue(h.scene.nodes().none { "+10" in it.text() })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun closingEverySheetWithoutSaveChangesNothing(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openExercises(h)
            h.clickRow("Отдых между подходами")
            h.settle()
            h.clickDescription("Отдых больше на 10 секунд")
            h.clock.render(h.scene)
            h.state.back()
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)

            h.clickRow("Прибавлять к отдыху")
            h.settle()
            h.clickText("20 секунд")
            h.clock.render(h.scene)
            h.state.back()
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)

            h.clickRow("Шаг веса")
            h.settle()
            h.clickText("5")
            h.clock.render(h.scene)
            h.state.back()
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)

            h.clickRow("Подготовка перед таймером")
            h.settle()
            h.clickDescription("Подготовка больше на секунду")
            h.clock.render(h.scene)
            h.state.back()
            h.settle()
            assertEquals(SettingsSheet.NONE, h.state.settingsDraft.sheet)

            assertEquals(AppSettings(), h.settingsFlow.value)
            assertTrue(h.settingActions.calls.isEmpty())
            assertTrue(h.scene.nodes().any { it.text() == "Отдых между подходами 1:30" })
            assertTrue(h.scene.nodes().any { it.text() == "Прибавлять к отдыху 10 секунд" })
            assertTrue(h.scene.nodes().any { it.text() == "Шаг веса 2,5 кг" })
            assertTrue(
                h.scene.nodes().any { it.text() == "Подготовка перед таймером 5 секунд" },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun appRowsShowValuesAndNotificationChangesWhileOpen(): Unit = withLocale(ru) {
        val enabled = androidx.compose.runtime.mutableStateOf(false)
        var opened = 0
        val flow = MutableStateFlow(
            AppSettings(theme = ThemeChoice.DARK),
        )
        val h = openHarness(
            settingsFlow = flow,
            notificationsFlow = MutableStateFlow(
                NotificationSettings(workouts = true, intakes = true),
            ),
            language = LanguageChoice.EN,
            notificationsEnabled = { enabled.value },
            onNotificationSettings = { opened += 1 },
        )
        try {
            openApp(h)
            assertTrue(h.scene.nodes().any { it.text() == "Приложение" })
            assertTrue(h.scene.nodes().any { it.text() == "Настройки" })
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Выключены" })
            assertTrue(h.scene.nodes().any { it.text() == "Язык English" })
            assertTrue(h.scene.nodes().any { it.text() == "Тема Тёмная" })
            assertTrue(h.scene.nodes().any { it.text() == "Блокировка Выключена" })

            h.clock.render(h.scene)
            h.clickRow("Уведомления")
            h.settle()
            assertEquals(AppScreen.SettingsNotifications, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления" })
            assertTrue(h.scene.nodes().any { it.text() == "Приложение" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Уведомления выключены в телефоне"
                },
            )
            assertEquals(0, opened)

            h.clickText("Включить")
            h.waitUntil { opened == 1 }
            enabled.value = true
            h.settle()
            assertTrue(
                h.scene.nodes().none {
                    it.text() == "Уведомления выключены в телефоне"
                },
            )

            h.clickText("Приложение")
            h.settle()
            assertEquals(AppScreen.SettingsApp, h.state.screen)
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Включены" })
            assertTrue(h.scene.nodes().none { it.text() == "Уведомления Выключены" })

            h.clickText("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun notificationsGroupExpandsAndSwitchesKindsAndGroup(): Unit = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true),
        )
        val h = openHarness(notificationsFlow = notificationsFlow)
        try {
            openNotifications(h)
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены все" })
            assertTrue(h.scene.nodes().any { it.text() == "БАДы и витамины Включены все" })
            assertTrue(h.scene.nodes().none { it.text().startsWith("Напоминания о тренировках") })

            h.clickRow("Тренировки")
            h.settle()
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Напоминания о тренировках По расписанию программ"
                },
            )
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Во время тренировки Отдых, таймер, план занятия"
                },
            )

            h.clickRow("Напоминания о тренировках")
            h.waitUntil { notificationsFlow.value.workoutReminders == false }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены 1 из 2" })
            assertEquals(true, notificationsFlow.value.workouts)
            assertTrue(h.settingActions.calls.contains("notify_workout_reminders:false"))

            h.clickRow("Во время тренировки")
            h.waitUntil { notificationsFlow.value.workouts == false }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Выключены" })
            assertTrue(h.settingActions.calls.contains("notify_during_workout:false"))
            assertTrue(h.settingActions.calls.contains("notify_workouts:false"))
            val disabled = h.scene.nodes().single {
                it.text() == "Напоминания о тренировках По расписанию программ"
            }
            assertTrue(SemanticsProperties.Disabled in disabled.config)

            h.clickDescription("Тренировки")
            h.waitUntil {
                notificationsFlow.value.workouts && notificationsFlow.value.workoutReminders
            }
            h.settle()
            assertTrue(notificationsFlow.value.duringWorkout)
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены все" })
            assertTrue(h.settingActions.calls.contains("notify_workouts:true"))
            assertTrue(h.settingActions.calls.contains("notify_workout_reminders:true"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun notificationsGroupOffAndOnKeepsItsKinds(): Unit = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true),
        )
        val h = openHarness(notificationsFlow = notificationsFlow)
        try {
            openNotifications(h)
            h.clickRow("Тренировки")
            h.settle()
            h.clickRow("Напоминания о тренировках")
            h.waitUntil { notificationsFlow.value.workoutReminders == false }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены 1 из 2" })

            h.clickDescription("Тренировки")
            h.waitUntil { notificationsFlow.value.workouts == false }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Выключены" })

            h.clickDescription("Тренировки")
            h.waitUntil { notificationsFlow.value.workouts == true }
            h.settle()
            assertEquals(false, notificationsFlow.value.workoutReminders)
            assertEquals(true, notificationsFlow.value.duringWorkout)
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены 1 из 2" })
            assertTrue(h.settingActions.calls.contains("notify_workouts:true"))
            assertFalse(h.settingActions.calls.contains("notify_workout_reminders:true"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun notificationsIntakeModesChipsAndStepperWriteTheLastValue(): Unit = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true),
        )
        val h = openHarness(notificationsFlow = notificationsFlow)
        try {
            openNotifications(h)
            h.clickRow("БАДы и витамины")
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Пора принять В назначенное время" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Начало и конец приёма Последний день, конец перерыва"
                },
            )
            val once = h.scene.nodes().single {
                it.text() == "Один раз" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(true, once.config.valueOrNull(SemanticsProperties.Selected))

            h.clickText("Повторять, пока не отмечу")
            h.waitUntil {
                notificationsFlow.value.mode == ReminderMode.Repeat(30) &&
                    "intake_reminder_mode:30" in h.settingActions.calls
            }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "30 минут" })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Повторы остановит «Принято», «Пропустить» или следующий приём."
                },
            )

            h.clickText("Своё")
            h.waitUntil {
                notificationsFlow.value.mode == ReminderMode.Repeat(45) &&
                    "intake_reminder_mode:45" in h.settingActions.calls
            }
            h.settle()
            assertEquals("45", h.scene.textFieldText("Каждые"))
            assertTrue(h.scene.nodes().any { it.text() == "мин" })
            assertTrue(h.scene.nodes().none { it.text() == "45 мин" })

            val before = h.settingActions.calls.size
            h.clickDescription("Каждые: на 15 минут больше")
            h.clock.render(h.scene)
            h.clickDescription("Каждые: на 15 минут больше")
            h.waitUntil {
                notificationsFlow.value.mode == ReminderMode.Repeat(75) &&
                    h.settingActions.calls.size > before
            }
            h.settle()
            val written = h.settingActions.calls.drop(before)
            assertEquals(listOf("intake_reminder_mode:75"), written)
            assertTrue(h.scene.nodes().any { it.text() == "1 ч 15 мин" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun exactTimeSwitchSavesFirstThenOpensSettingsWhenPermissionMissing() = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true),
        )
        var opened = 0
        val h = openHarness(
            notificationsFlow = notificationsFlow,
            exactAlarmsAllowed = { false },
            onExactAlarmSettings = { opened += 1 },
        )
        try {
            openNotifications(h)
            h.clickRow("БАДы и витамины")
            h.settle()
            val hint = "Нужно разрешение «Будильники и напоминания» в настройках телефона."
            assertTrue(h.scene.nodes().none { it.text() == hint })
            assertTrue(
                h.scene.nodes().any {
                    it.text() == "Точно по времени Без этого Android может задержать " +
                        "напоминание на несколько минут или дольше."
                },
            )

            val gate = CompletableDeferred<Unit>()
            h.settingActions.gate = gate
            h.clickRow("Точно по времени")
            h.waitUntil { "intake_exact_time:true" in h.settingActions.calls }
            h.settle()
            assertEquals(0, opened)
            gate.complete(Unit)
            h.waitUntil { opened == 1 }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == hint })

            h.clickText("Открыть настройки")
            h.settle()
            assertEquals(2, opened)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun exactTimeFailedSaveOpensNothingAndSwitchIsHiddenWithTakeOff() = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true, takeOn = false),
        )
        var opened = 0
        val h = openHarness(
            notificationsFlow = notificationsFlow,
            exactAlarmsAllowed = { false },
            onExactAlarmSettings = { opened += 1 },
        )
        try {
            openNotifications(h)
            h.clickRow("БАДы и витамины")
            h.settle()
            assertTrue(h.scene.nodes().none { it.text().startsWith("Точно по времени") })

            notificationsFlow.value = notificationsFlow.value.copy(takeOn = true)
            h.settle()
            h.settingActions.failNext = 1
            h.clickRow("Точно по времени")
            h.waitUntil { "intake_exact_time:true" in h.settingActions.calls }
            h.settle()
            assertEquals(0, opened)
            assertFalse(notificationsFlow.value.exactTime)
            assertTrue(h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun notificationsSaveFailurePutsTheSwitchBack(): Unit = withLocale(ru) {
        val initial = NotificationSettings(workouts = true, intakes = true)
        val notificationsFlow = MutableStateFlow(initial)
        val h = openHarness(notificationsFlow = notificationsFlow)
        try {
            openNotifications(h)
            h.settingActions.failNext = 1
            h.clickDescription("Тренировки")
            h.waitUntil { h.settingActions.calls.size == 1 }
            h.settle()
            assertEquals(initial, notificationsFlow.value)
            assertTrue(h.scene.nodes().any { it.text() == "Тренировки Включены все" })
            assertTrue(h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun appRowShowsOffWhenBothGroupsAreOff() = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = false),
        )
        val h = openHarness(
            notificationsFlow = notificationsFlow,
            notificationsEnabled = { true },
        )
        try {
            openApp(h)
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Включены" })
            notificationsFlow.value = NotificationSettings(workouts = false, intakes = false)
            repeat(5) { h.clock.render(h.scene) }
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Выключены" })
            notificationsFlow.value = NotificationSettings(workouts = false, intakes = true)
            repeat(5) { h.clock.render(h.scene) }
            assertTrue(h.scene.nodes().any { it.text() == "Уведомления Включены" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun restoreWithGroupsOnAndNoPermissionAsksNothingAndShowsThePhoneLine() =
        withLocale(ru) {
            val notificationsFlow = MutableStateFlow(
                NotificationSettings(workouts = true, intakes = true),
            )
            val h = openHarness(
                notificationsFlow = notificationsFlow,
                notificationsEnabled = { false },
                askNotifications = true,
            )
            try {
                h.settle()
                assertFalse(h.state.notificationsSheet)
                openNotifications(h)
                assertTrue(
                    h.scene.nodes().any {
                        it.text() == "Уведомления выключены в телефоне"
                    },
                )
            } finally {
                h.scene.closeFrames()
            }
        }

    @Test
    fun restoredNotificationsPageKeepsExpandedGroups(): Unit = withLocale(ru) {
        val state = AppState()
        val notificationsFlow = MutableStateFlow(
            NotificationSettings(workouts = true, intakes = true),
        )
        val h = openHarness(state = state, notificationsFlow = notificationsFlow)
        var saved: Any? = null
        try {
            openNotifications(h)
            h.clickRow("Тренировки")
            h.settle()
            saved = assertNotNull(saveState(state))
        } finally {
            h.scene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.SettingsNotifications, restored.screen)
        assertTrue(NotificationGroup.WORKOUTS in restored.notificationExpanded)
        restored.back()
        assertEquals(AppScreen.SettingsApp, restored.screen)
    }

    @Test
    fun languageSheetSelectsAndClosesAndBackChangesNothing(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openApp(h)
            h.clickRow("Язык")
            h.settle()
            assertEquals(SettingsAppSheet.LANGUAGE, h.state.settingsAppSheet)
            assertTrue(h.scene.nodes().any { it.text() == "Как в телефоне" })
            assertTrue(h.scene.nodes().any { it.text() == "Русский" })
            assertTrue(h.scene.nodes().any { it.text() == "English" })
            val system = h.scene.nodes().single {
                it.text() == "Как в телефоне" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(true, system.config.valueOrNull(SemanticsProperties.Selected))
            val english = h.scene.nodes().single {
                it.text() == "English" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(false, english.config.valueOrNull(SemanticsProperties.Selected))
            assertTrue(
                h.scene.nodes().single {
                    it.text() == "Русский" &&
                        it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
                }.config.valueOrNull(SemanticsProperties.Selected) == false,
            )

            h.state.back()
            h.settle()
            assertEquals(SettingsAppSheet.NONE, h.state.settingsAppSheet)
            assertEquals(AppScreen.SettingsApp, h.state.screen)
            assertTrue(h.settingActions.calls.isEmpty())
            assertTrue(h.scene.nodes().any { it.text() == "Язык Как в телефоне" })

            h.clickRow("Язык")
            h.settle()
            h.clickText("English")
            h.waitUntil { "language:EN" in h.settingActions.calls }
            h.settle()
            assertEquals(listOf("language:EN"), h.settingActions.calls)
            assertEquals(SettingsAppSheet.NONE, h.state.settingsAppSheet)
            assertEquals(AppScreen.SettingsApp, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun themeSheetSelectsAndClosesAndBackChangesNothing(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openApp(h)
            h.clickRow("Тема")
            h.settle()
            assertEquals(SettingsAppSheet.THEME, h.state.settingsAppSheet)
            assertTrue(h.scene.nodes().any { it.text() == "Светлая" })
            assertTrue(h.scene.nodes().any { it.text() == "Тёмная" })
            val system = h.scene.nodes().single {
                it.text() == "Как в телефоне" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(true, system.config.valueOrNull(SemanticsProperties.Selected))
            val darkOption = h.scene.nodes().single {
                it.text() == "Тёмная" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(false, darkOption.config.valueOrNull(SemanticsProperties.Selected))

            h.state.back()
            h.settle()
            assertEquals(SettingsAppSheet.NONE, h.state.settingsAppSheet)
            assertEquals(AppScreen.SettingsApp, h.state.screen)
            assertTrue(h.settingActions.calls.isEmpty())
            assertTrue(h.scene.nodes().any { it.text() == "Тема Как в телефоне" })

            h.clickRow("Тема")
            h.settle()
            h.clickText("Тёмная")
            h.waitUntil { "theme:DARK" in h.settingActions.calls }
            h.settle()
            assertEquals(listOf("theme:DARK"), h.settingActions.calls)
            assertEquals(ThemeChoice.DARK, h.settingsFlow.value.theme)
            assertEquals(SettingsAppSheet.NONE, h.state.settingsAppSheet)
            assertTrue(h.scene.nodes().any { it.text() == "Тема Тёмная" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun appScreenInEnglish(): Unit = withLocale(Locale.ENGLISH) {
        val h = openHarness()
        try {
            openApp(h)
            assertTrue(h.scene.nodes().any { it.text() == "App" })
            assertTrue(h.scene.nodes().any { it.text() == "Settings" })
            assertTrue(h.scene.nodes().any { it.text() == "Notifications Off" })
            assertTrue(h.scene.nodes().any { it.text() == "Language Same as phone" })
            assertTrue(h.scene.nodes().any { it.text() == "Theme Same as phone" })

            h.clickRow("Language")
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Same as phone" })
            assertTrue(h.scene.nodes().any { it.text() == "Русский" })
            assertTrue(h.scene.nodes().any { it.text() == "English" })
            h.clickText("English")
            h.waitUntil { "language:EN" in h.settingActions.calls }
            h.settle()

            h.clickRow("Theme")
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Light" })
            assertTrue(h.scene.nodes().any { it.text() == "Dark" })
            h.clickText("Light")
            h.waitUntil { "theme:LIGHT" in h.settingActions.calls }
            h.settle()
            assertTrue(h.scene.nodes().any { it.text() == "Theme Light" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun restoredAppScreenKeepsOpenSheet(): Unit = withLocale(ru) {
        val state = AppState()
        val h = openHarness(state = state)
        try {
            openApp(h)
            h.clickRow("Тема")
            h.settle()
            assertEquals(SettingsAppSheet.THEME, state.settingsAppSheet)
            val saved = saveState(state)
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(AppScreen.SettingsApp, restored.screen)
            assertEquals(SettingsAppSheet.THEME, restored.settingsAppSheet)
            restored.back()
            assertEquals(SettingsAppSheet.NONE, restored.settingsAppSheet)
            assertEquals(AppScreen.SettingsApp, restored.screen)
            restored.back()
            assertEquals(AppScreen.Settings, restored.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun everyScreenSizeFitsAndButtonsAreLargeEnough(): Unit = withLocale(ru) {
        checkSizes("settings") {
            SettingsScreen(
                backTitle = "Тренировки",
                onBack = {},
                onExercises = {},
                onData = {},
                onApp = {},
            )
        }
        checkSizes("app") {
            SettingsAppScreen(
                backTitle = "Настройки",
                language = LanguageChoice.RU,
                theme = ThemeChoice.DARK,
                notificationsEnabled = true,
                onBack = {},
                onNotifications = {},
                onLanguage = {},
                onTheme = {},
            )
        }
        checkSizes("language") {
            SettingsChoiceSheet(
                title = "Язык",
                options = listOf("Как в телефоне", "Русский", "English"),
                selectedIndex = 1,
                onSelect = {},
                onClose = {},
            )
        }
        checkSizes("theme") {
            SettingsChoiceSheet(
                title = "Тема",
                options = listOf("Как в телефоне", "Светлая", "Тёмная"),
                selectedIndex = 0,
                onSelect = {},
                onClose = {},
            )
        }
        checkSizes("exercises") {
            SettingsExercisesScreen(
                settings = AppSettings(),
                backTitle = "Настройки",
                onBack = {},
                onRest = {},
                onExtend = {},
                onStep = {},
                onPrep = {},
            )
        }
        checkSizes("data") {
            SettingsDataScreen(
                backTitle = "Настройки",
                onBack = {},
                onBackup = {},
            )
        }
        checkSizes("rest") {
            SettingsRestSheet(
                draft = SettingsDraft.forRest(AppSettings()),
                onDraft = {},
                onWheel = {},
                onSave = {},
                onClose = {},
            )
        }
        checkSizes("extend") {
            SettingsExtendSheet(
                draft = SettingsDraft.forExtend(AppSettings()),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
        checkSizes("extendOwn") {
            SettingsExtendSheet(
                draft = SettingsDraft.forExtend(AppSettings()).withExtendOwn("7"),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
        checkSizes("step") {
            SettingsStepSheet(
                draft = SettingsDraft.forStep(AppSettings(), ','),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
        checkSizes("prep") {
            SettingsPrepSheet(
                draft = SettingsDraft.forPrep(AppSettings()),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    private fun checkSizes(name: String, content: @Composable () -> Unit) {
        for (screen in TestScreen.entries) {
            val scene = testScene(
                width = screen.width,
                height = screen.height,
                density = Density(1f, screen.fontScale),
            ) {
                BybbTheme(dark = screen.dark) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BybbTheme.colors.background),
                    ) {
                        content()
                    }
                }
            }
            try {
                var time = 0L
                repeat(3) {
                    time += FRAME_NANO
                    scene.frame(time)
                }
                for (node in scene.nodes()) {
                    val bounds = node.boundsInRoot
                    if (bounds.width <= 0.5f || bounds.height <= 0.5f) continue
                    val role = node.config.valueOrNull(SemanticsProperties.Role)
                    val button = role == Role.Button ||
                        role == Role.Switch ||
                        role == Role.RadioButton ||
                        role == Role.Tab
                    if (button) {
                        val layoutHeight = node.size.height.toFloat()
                        assertTrue(
                            layoutHeight >= 47.5f,
                            "$name/${screen.name}: button '${node.text()}${node.description()}' " +
                                "is only $layoutHeight dp high",
                        )
                    }
                    assertTrue(
                        bounds.left >= -1f && bounds.right <= screen.width + 1f,
                        "$name/${screen.name}: node '${node.text()}' is cut horizontally: $bounds",
                    )
                }
            } finally {
                scene.closeFrames()
            }
        }
    }

    private fun checkNoGearOnRoots(
        locale: Locale,
        settingsLabel: String,
        homeLabel: String,
        calendarLabel: String,
        foodLabel: String,
    ) {
        withLocale(locale) {
            val roots = listOf(
                Triple(AppScreen.Home, homeLabel, { _: AppState -> Unit }),
                Triple(AppScreen.History, calendarLabel, { state: AppState -> state.openHistory() }),
                Triple(AppScreen.Food, foodLabel, { state: AppState -> state.openFood() }),
            )
            for ((origin, title, setup) in roots) {
                val state = AppState().apply(setup)
                val h = openHarness(state = state)
                try {
                    h.waitUntil { h.scene.hasText(title) }
                    h.settle()
                    assertTrue(
                        h.scene.nodes().none { it.description() == settingsLabel },
                        "The gear must be gone from $origin",
                    )
                    if (origin != AppScreen.History) {
                        val calendar = h.scene.nodeByDescription(calendarLabel)
                        assertTrue(calendar.text().isEmpty(), "The calendar button has no text")
                        assertEquals(
                            Role.Button,
                            calendar.config.valueOrNull(SemanticsProperties.Role),
                        )
                    }
                } finally {
                    h.scene.closeFrames()
                }
            }
        }
    }

    @Test
    fun noGearOnRootsInRussian() {
        checkNoGearOnRoots(
            locale = ru,
            settingsLabel = "Настройки",
            homeLabel = "Тренировки",
            calendarLabel = "Календарь",
            foodLabel = "Питание",
        )
    }

    @Test
    fun noGearOnRootsInEnglish() {
        checkNoGearOnRoots(
            locale = Locale.ENGLISH,
            settingsLabel = "Settings",
            homeLabel = "Workouts",
            calendarLabel = "Calendar",
            foodLabel = "Nutrition",
        )
    }

    @Test
    fun settingsOpensFromMenuWithMenuBackLabel(): Unit = withLocale(ru) {
        val state = AppState().apply { openMenu() }
        val h = openHarness(state = state)
        try {
            h.waitUntil { h.scene.hasText("Настройки") }
            h.settle()
            val row = h.scene.nodeByClickableTextPrefix("Настройки")
            assertEquals(Role.Button, row.config.valueOrNull(SemanticsProperties.Role))
            h.clickNode(row)
            h.settle()
            assertEquals(AppScreen.Settings, state.screen)
            assertEquals(AppScreen.Menu, state.originOf(AppScreen.Settings))
            assertTrue(h.scene.hasClickableText("Меню"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun menuAndSettingsKeepFoodDiaryDayAndMeal(): Unit = withLocale(ru) {
        val food = AppState().apply {
            openFood()
            food.finishSetupConfirm()
            food.goPrevious(today)
            food.toggleMealOpen("Завтрак")
        }
        val previousDay = food.food.currentDay(today)
        val h = openHarness(state = food)
        try {
            h.waitUntil { h.scene.hasText("Вчера") }
            h.settle()
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, food.screen)
            h.clickRow("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, food.screen)
            h.clickText("Меню")
            h.settle()
            h.clickRow("Питание ")
            h.settle()
            assertEquals(AppScreen.Food, food.screen)
            h.waitUntil { h.scene.hasText("Вчера") }
            h.settle()
            assertEquals(previousDay, food.food.currentDay(today))
            assertTrue(food.food.isMealOpen("Завтрак"))
            assertTrue(h.scene.hasText("Вчера"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun totalsAndMealsLabelsNameTheirBackScreen(): Unit = withLocale(ru) {
        val fromCalendar = AppState().apply {
            openHistory()
            openFoodTotals(PeriodKind.MONTH, LocalDate(2026, 12, 1))
        }
        val calendarHarness = openHarness(state = fromCalendar)
        try {
            calendarHarness.waitUntil { calendarHarness.scene.hasText("Итоги") }
            calendarHarness.settle()
            assertTrue(
                calendarHarness.scene.hasClickableText("Календарь"),
                "Totals from the calendar go back to the calendar",
            )
            assertFalse(calendarHarness.scene.hasClickableText("Питание"))
            calendarHarness.clickText("Календарь")
            calendarHarness.settle()
            assertEquals(AppScreen.History, fromCalendar.screen)
        } finally {
            calendarHarness.scene.closeFrames()
        }

        val fromDiary = AppState().apply {
            openFood()
            food.openStats(PeriodKind.WEEK, today, fromCalendar = false)
        }
        val diaryHarness = openHarness(state = fromDiary)
        try {
            diaryHarness.waitUntil { diaryHarness.scene.hasText("Итоги") }
            diaryHarness.settle()
            assertTrue(diaryHarness.scene.hasClickableText("Питание"))
            assertFalse(diaryHarness.scene.hasClickableText("Календарь"))
        } finally {
            diaryHarness.scene.closeFrames()
        }

        val mealsFromSettings = AppState().apply {
            openFood()
            food.openMeals(listOf("Завтрак"), "ru", FoodScreen.SETTINGS)
        }
        val settingsHarness = openHarness(state = mealsFromSettings)
        try {
            settingsHarness.waitUntil { settingsHarness.scene.hasText("Приёмы пищи") }
            settingsHarness.settle()
            assertTrue(
                settingsHarness.scene.hasClickableText("Настройка питания"),
                "The meals screen from the nutrition setup goes back to it",
            )
            settingsHarness.clickText("Настройка питания")
            settingsHarness.settle()
            assertEquals(FoodScreen.SETTINGS, mealsFromSettings.food.screen)
            assertTrue(settingsHarness.scene.hasClickableText("Питание"))
        } finally {
            settingsHarness.scene.closeFrames()
        }

        val mealsFromFirst = AppState().apply {
            openFood()
            food.openMeals(listOf("Завтрак"), "ru", FoodScreen.FIRST)
        }
        val firstHarness = openHarness(state = mealsFromFirst)
        try {
            firstHarness.waitUntil { firstHarness.scene.hasText("Приёмы пищи") }
            firstHarness.settle()
            assertTrue(firstHarness.scene.hasClickableText("Питание"))
            assertFalse(firstHarness.scene.hasClickableText("Настройка питания"))
        } finally {
            firstHarness.scene.closeFrames()
        }
    }

    private fun Harness.clickNodeAt(x: Float, y: Float) {
        clock.click(scene, x, y)
    }

    private fun saveState(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
