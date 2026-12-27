package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.ui.ImageComposeScene
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.NoSettingActions
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class IntakeRemindersAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T10:15:00Z")

    private class FakeIntake {
        val itemsFlow = MutableStateFlow(emptyList<IntakeItem>())
        val calls = mutableListOf<String>()
        val source = IntakeSource(
            items = itemsFlow,
            records = { _, _ -> MutableStateFlow(emptyList<IntakeRecord>()) },
            saveItem = { item ->
                calls += "save"
                val saved = if (item.id.isEmpty()) item.copy(id = "i1") else item
                itemsFlow.value = itemsFlow.value.filterNot { it.id == saved.id } + saved
                saved.id
            },
        )
    }

    private object NoProgramActions : ProgramActions {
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

    private class Clock {
        private var time = 0L

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun settle(scene: ImageComposeScene) = repeat(20) { render(scene) }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }
    }

    private inner class Harness(
        val state: AppState = AppState(),
        val intake: FakeIntake = FakeIntake(),
        val notificationsFlow: MutableStateFlow<NotificationSettings> = MutableStateFlow(
            NotificationSettings(intakes = true, workouts = true),
        ),
        notificationsEnabled: Boolean = true,
        settingActions: SettingActions = NoSettingActions,
        onEnableNotifications: () -> Unit = {},
    ) {
        val clock = Clock()
        val scene = testScene(width = 390, height = 1600, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = MutableStateFlow(emptyList<Program>()),
                ownExercises = MutableStateFlow(emptyList<CatalogExercise>()),
                workout = MutableStateFlow<Workout?>(null),
                exerciseNotes = MutableStateFlow<Map<String, String>>(emptyMap()),
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { now },
                zone = TimeZone.UTC,
                notifications = notificationsFlow,
                notificationsEnabled = notificationsEnabled,
                settingActions = settingActions,
                onEnableNotifications = onEnableNotifications,
                intakeSource = intake.source,
            )
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun waitUntil(condition: () -> Boolean) {
            repeat(160) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun settle() = clock.settle(scene)

        fun close() = scene.closeFrames()

        fun openEditor(draft: IntakeDraft) {
            state.openIntakes()
            state.intake.openAdd()
            state.intake.openEditor(draft)
            settle()
            assertEquals(IntakePage.EDITOR, state.intake.page)
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
            settle()
        }

        fun clickText(text: String) {
            clickNode(scene.nodeByText(text))
        }

        fun clickRowPrefix(prefix: String) {
            clickNode(scene.nodeByClickableTextPrefix(prefix))
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
        }
    }

    private fun draftWithTwoTimes(): IntakeDraft {
        val fresh = newIntakeDraft("Омега-3", today)
        val base = fresh.copy(
            times = listOf(
                DraftTime(1, LocalTime(8, 0), "1"),
                DraftTime(2, LocalTime(20, 0), "1"),
            ),
            reminder = IntakeReminder(on = true),
            initial = null,
        )
        return base.copy(initial = base)
    }

    private fun draftWithReminderOff(): IntakeDraft {
        val fresh = newIntakeDraft("Омега-3", today)
        val base = fresh.copy(
            times = listOf(DraftTime(1, LocalTime(8, 0), "1")),
            reminder = IntakeReminder(on = false),
            initial = null,
        )
        return base.copy(initial = base)
    }

    private class FakeSettingActions(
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

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(prefix: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(prefix) &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$prefix' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.fieldText(description: String): String {
        val node = nodeByDescription(description)
        return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
    }

    @Test
    fun itemRemindersPageEditsDraftAndSavesWithEditor(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openEditor(draftWithTwoTimes())
            assertTrue(h.scene.hasText("Напоминания Включены"))
            h.clickRowPrefix("Напоминания")
            assertTrue(h.state.intake.editorReminders)
            assertTrue(h.scene.hasText("Напоминания"))
            assertTrue(h.scene.hasText("Пора принять В 08:00 и в 20:00"))
            assertTrue(h.scene.hasText("Как в настройках Сейчас: один раз"))
            assertTrue(h.scene.hasText("Один раз"))
            assertTrue(h.scene.hasText("Повторять, пока не отмечу"))
            assertTrue(
                h.scene.hasText(
                    "Показывать название На заблокированном экране. Сейчас там будет «Пора принять»",
                ),
            )
            assertFalse(h.scene.hasText("Не беспокоить ночью С 23:00 до 08:00"))

            h.clickText("Повторять, пока не отмечу")
            assertEquals(ReminderMode.Repeat(30), h.state.intake.editor?.reminder?.mode)
            assertTrue(h.scene.hasText("Не беспокоить ночью С 23:00 до 08:00"))
            assertTrue(
                h.scene.hasText(
                    "Повторы остановит «Принято», «Пропустить» или следующий приём.",
                ),
            )

            h.clickRowPrefix("Не беспокоить ночью")
            assertEquals(true, h.state.intake.editor?.reminder?.nightRepeats)
            val quiet = h.scene.nodes().single {
                it.text() == "Не беспокоить ночью С 23:00 до 08:00"
            }
            assertEquals(
                ToggleableState.Off,
                quiet.config.valueOrNull(SemanticsProperties.ToggleableState),
            )

            h.clickText("1 час")
            assertEquals(ReminderMode.Repeat(60), h.state.intake.editor?.reminder?.mode)
            h.clickText("Своё")
            assertEquals(ReminderMode.Repeat(45), h.state.intake.editor?.reminder?.mode)
            assertEquals("45", h.scene.fieldText("Каждые"))
            assertTrue(h.scene.hasText("мин"))
            assertFalse(h.scene.hasText("45 мин"))
            h.clickDescription("Каждые: на 15 минут больше")
            assertEquals(ReminderMode.Repeat(60), h.state.intake.editor?.reminder?.mode)
            assertEquals("60", h.scene.fieldText("Каждые"))
            h.clickDescription("Каждые: на 15 минут больше")
            assertEquals(ReminderMode.Repeat(75), h.state.intake.editor?.reminder?.mode)
            assertTrue(h.scene.hasText("1 ч 15 мин"))

            h.clickRowPrefix("Показывать название")
            assertEquals(true, h.state.intake.editor?.reminder?.showName)
            assertTrue(h.scene.hasText("Показывать название На заблокированном экране"))
            assertFalse(
                h.scene.hasText(
                    "Показывать название На заблокированном экране. Сейчас там будет «Пора принять»",
                ),
            )

            h.clickRowPrefix("Как в настройках")
            assertEquals(null, h.state.intake.editor?.reminder?.mode)

            // Back returns to the editor keeping the choice in the draft.
            h.state.back()
            h.settle()
            assertFalse(h.state.intake.editorReminders)
            assertFalse(h.state.intake.editorAsk)
            assertEquals(IntakePage.EDITOR, h.state.intake.page)
            assertTrue(h.scene.hasText("Напоминания Включены"))
            h.clickRowPrefix("Напоминания")
            assertTrue(h.state.intake.editorReminders)

            h.clickText("Готово")
            assertFalse(h.state.intake.editorReminders)
            assertEquals(IntakePage.EDITOR, h.state.intake.page)
            assertTrue(h.scene.hasText("Напоминания Включены"))

            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.contains("save") }
            val saved = assertNotNull(h.intake.itemsFlow.value.firstOrNull())
            assertEquals(true, saved.reminder.on)
            assertEquals(true, saved.reminder.nightRepeats)
            assertEquals(true, saved.reminder.showName)
            assertEquals(null, saved.reminder.mode)
        } finally {
            h.close()
        }
    }

    @Test
    fun remindersPageAndDraftSurviveAppStateRestore(): Unit = withLocale(ru) {
        val h = Harness()
        var saved: Any? = null
        try {
            h.openEditor(draftWithTwoTimes())
            h.clickRowPrefix("Напоминания")
            h.clickText("Повторять, пока не отмечу")
            h.clickText("1 час")
            h.clickRowPrefix("Показывать название")
            assertEquals(ReminderMode.Repeat(60), h.state.intake.editor?.reminder?.mode)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
        } finally {
            h.close()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Intakes, restored.screen)
        assertTrue(restored.intake.editorReminders)
        assertEquals(IntakePage.EDITOR, restored.intake.page)
        val reminder = assertNotNull(restored.intake.editor?.reminder)
        assertEquals(ReminderMode.Repeat(60), reminder.mode)
        assertTrue(reminder.showName)
    }

    @Test
    fun itemReminderSwitchOffHidesModesAndShowsTheSettingsNote(): Unit = withLocale(ru) {
        val h = Harness(
            notificationsFlow = MutableStateFlow(NotificationSettings(intakes = true, takeOn = false)),
        )
        try {
            h.openEditor(draftWithTwoTimes())
            h.clickRowPrefix("Напоминания")
            assertTrue(h.scene.hasText("Уведомления о приёме выключены в настройках"))
            assertTrue(h.scene.hasText("Открыть настройки"))

            h.clickRowPrefix("Пора принять")
            assertEquals(false, h.state.intake.editor?.reminder?.on)
            assertFalse(h.scene.hasText("Один раз"))

            h.clickText("Открыть настройки")
            assertEquals(AppScreen.SettingsNotifications, h.state.screen)
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Intakes, h.state.screen)
            assertTrue(h.state.intake.editorReminders)

            h.clickText("Готово")
            assertTrue(h.scene.hasText("Напоминания Выключены"))
        } finally {
            h.close()
        }
    }

    @Test
    fun backLabelIsTheItemNameOrTheEditorTitleOfANewItem(): Unit = withLocale(ru) {
        val named = Harness()
        try {
            named.openEditor(draftWithTwoTimes())
            named.clickRowPrefix("Напоминания")
            assertTrue(named.scene.hasText("Омега-3"))
            assertFalse(named.scene.hasText("Что добавить"))
        } finally {
            named.close()
        }
        val blank = Harness()
        try {
            blank.openEditor(newIntakeDraft("", today))
            blank.clickRowPrefix("Напоминания")
            assertTrue(blank.scene.hasText("Что добавить"))
            assertFalse(blank.scene.hasText("Омега-3"))
        } finally {
            blank.close()
        }
    }

    @Test
    fun showNameSubtitleChangesWithTheSwitch(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openEditor(draftWithTwoTimes())
            h.clickRowPrefix("Напоминания")
            assertTrue(
                h.scene.hasText(
                    "Показывать название На заблокированном экране. Сейчас там будет «Пора принять»",
                ),
            )
            h.clickRowPrefix("Показывать название")
            assertEquals(true, h.state.intake.editor?.reminder?.showName)
            assertTrue(h.scene.hasText("Показывать название На заблокированном экране"))
            assertFalse(
                h.scene.hasText(
                    "Показывать название На заблокированном экране. Сейчас там будет «Пора принять»",
                ),
            )
            h.clickRowPrefix("Показывать название")
            assertEquals(false, h.state.intake.editor?.reminder?.showName)
            assertTrue(
                h.scene.hasText(
                    "Показывать название На заблокированном экране. Сейчас там будет «Пора принять»",
                ),
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun backFromRemindersReturnsToEditorThenAsksAndDiscardKeepsTheStoredReminder(): Unit =
        withLocale(ru) {
            val storedReminder = IntakeReminder(on = true, showName = false)
            val item = IntakeItem(
                id = "i1",
                name = "Омега-3",
                unit = DoseUnit.CAPSULE,
                plans = listOf(
                    IntakePlan(
                        from = today,
                        start = today,
                        repeat = IntakeRepeat.EveryDay,
                        end = CourseEnd.Never,
                        times = listOf(
                            IntakeTime(LocalTime(8, 0), 1000),
                            IntakeTime(LocalTime(20, 0), 1000),
                        ),
                    ),
                ),
                reminder = storedReminder,
            )
            val h = Harness()
            try {
                h.intake.itemsFlow.value = listOf(item)
                h.state.openIntakes()
                h.state.intake.openItem("i1")
                h.settle()
                h.state.intake.openEditor(intakeDraftFromItem(item, today, "ru"))
                h.settle()
                h.clickRowPrefix("Напоминания")
                assertTrue(h.state.intake.editorReminders)
                h.clickRowPrefix("Показывать название")
                assertEquals(true, h.state.intake.editor?.reminder?.showName)

                h.state.back()
                h.settle()
                assertFalse(h.state.intake.editorReminders)
                assertFalse(h.state.intake.editorAsk)
                assertEquals(IntakePage.EDITOR, h.state.intake.page)
                assertEquals(true, h.state.intake.editor?.reminder?.showName)

                h.state.back()
                h.settle()
                assertTrue(h.state.intake.editorAsk)
                assertTrue(h.scene.hasText("Сохранить изменения?"))

                h.clickText("Не сохранять")
                h.waitUntil { h.state.intake.editor == null }
                h.settle()
                assertFalse(h.intake.calls.contains("save"))
                assertEquals(storedReminder, h.intake.itemsFlow.value.single().reminder)
                assertFalse(h.scene.hasText("Сохранить изменения?"))
            } finally {
                h.close()
            }
        }

    @Test
    fun switchingReminderOnAsksOnlyWhenNeeded(): Unit = withLocale(ru) {
        data class Case(val notifications: NotificationSettings, val enabled: Boolean, val ask: Boolean)

        val cases = listOf(
            Case(NotificationSettings(intakes = false), enabled = true, ask = true),
            Case(
                NotificationSettings(intakes = true, takeOn = false),
                enabled = true,
                ask = true,
            ),
            Case(
                NotificationSettings(intakes = true, takeOn = true),
                enabled = false,
                ask = true,
            ),
            Case(
                NotificationSettings(intakes = true, takeOn = true),
                enabled = true,
                ask = false,
            ),
        )
        for (case in cases) {
            val h = Harness(
                notificationsFlow = MutableStateFlow(case.notifications),
                notificationsEnabled = case.enabled,
            )
            try {
                h.openEditor(draftWithReminderOff())
                h.clickRowPrefix("Напоминания")
                assertEquals(false, h.state.intake.editor?.reminder?.on)
                h.clickRowPrefix("Пора принять")
                if (case.ask) {
                    h.waitUntil { h.state.notificationsSheet }
                    assertTrue(h.scene.hasText("Включить уведомления?"))
                    assertTrue(h.scene.hasText("Напомним, когда пора принять."))
                } else {
                    repeat(20) { h.clock.render(h.scene) }
                    assertFalse(h.state.notificationsSheet, "No question for $case")
                    assertFalse(h.scene.hasText("Включить уведомления?"))
                }
                assertEquals(true, h.state.intake.editor?.reminder?.on)
            } finally {
                h.close()
            }
        }
    }

    @Test
    fun notNowKeepsTheReminderAndShowsTheNoteInRemindersAndEditor(): Unit = withLocale(ru) {
        val h = Harness(
            notificationsFlow = MutableStateFlow(NotificationSettings(intakes = false)),
        )
        try {
            h.openEditor(draftWithReminderOff())
            h.clickRowPrefix("Напоминания")
            h.clickRowPrefix("Пора принять")
            h.waitUntil { h.state.notificationsSheet }
            h.clickText("Не сейчас")
            h.waitUntil { !h.state.notificationsSheet }
            h.settle()
            assertEquals(true, h.state.intake.editor?.reminder?.on)
            assertTrue(h.scene.hasText("Уведомления о приёме выключены в настройках"))
            assertTrue(h.scene.hasText("Открыть настройки"))

            // Turning it off and on again asks again.
            h.clickRowPrefix("Пора принять")
            assertEquals(false, h.state.intake.editor?.reminder?.on)
            h.clickRowPrefix("Пора принять")
            h.waitUntil { h.state.notificationsSheet }
            h.clickText("Не сейчас")
            h.waitUntil { !h.state.notificationsSheet }
            h.settle()

            h.clickText("Открыть настройки")
            assertEquals(AppScreen.SettingsNotifications, h.state.screen)
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Intakes, h.state.screen)
            assertTrue(h.state.intake.editorReminders)

            h.clickText("Готово")
            h.settle()
            assertTrue(h.scene.hasText("Напоминания Включены"))
            assertTrue(h.scene.hasText("Уведомления о приёме выключены в настройках"))
            assertTrue(h.scene.hasText("Открыть настройки"))
        } finally {
            h.close()
        }
    }

    @Test
    fun enableSwitchesGroupAndKindAndAsksTheSystem(): Unit = withLocale(ru) {
        val notificationsFlow = MutableStateFlow(NotificationSettings())
        val settingActions = FakeSettingActions(notificationsFlow)
        var enables = 0
        val h = Harness(
            notificationsFlow = notificationsFlow,
            notificationsEnabled = false,
            settingActions = settingActions,
            onEnableNotifications = { enables += 1 },
        )
        try {
            h.openEditor(draftWithReminderOff())
            h.clickRowPrefix("Напоминания")
            h.clickRowPrefix("Пора принять")
            h.waitUntil { h.state.notificationsSheet }
            h.clickText("Включить")
            h.waitUntil { enables == 1 }
            h.settle()
            assertTrue(notificationsFlow.value.intakes)
            assertTrue(notificationsFlow.value.takeOn)
            assertFalse(notificationsFlow.value.workouts)
            assertTrue(settingActions.calls.contains("notify_intakes:true"))
            assertFalse(h.state.notificationsSheet)
            assertEquals(true, h.state.intake.editor?.reminder?.on)
            assertTrue(h.scene.hasText("Уведомления о приёме выключены в настройках"))
        } finally {
            h.close()
        }
    }
}
