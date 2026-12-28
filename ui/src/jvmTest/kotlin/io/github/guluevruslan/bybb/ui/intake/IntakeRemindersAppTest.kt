package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.NoSettingActions
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.testing.NoProgramActions
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.hasText
import io.github.guluevruslan.bybb.ui.testing.nodeByClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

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
        private var pointerTime = 1_000L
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

        private fun press(position: Offset, waitMs: Long = 50) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        private fun move(position: Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Move, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        private fun release(position: Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        fun dragWheel(label: String, rows: Float) {
            val bounds = scene.nodeByDescription(label).boundsInRoot
            val start = bounds.center
            val end = Offset(start.x, start.y - rows * 48f)
            press(start)
            val steps = maxOf(2, round(abs(rows) * 2f).toInt())
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps
                move(Offset(start.x, start.y + (end.y - start.y) * fraction), waitMs = 100)
            }
            move(end, waitMs = 300)
            release(end, waitMs = 200)
            clock.settle(scene)
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
            settle()
        }

        fun clickText(text: String) {
            clickNode(scene.nodeByText(text))
        }

        fun scrollToText(text: String) {
            repeat(60) {
                val node = scene.nodes().firstOrNull { it.text() == text }
                if (node != null && node.boundsInRoot.bottom <= 1520f) {
                    settle()
                    return
                }
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(195f, 600f),
                    scrollDelta = Offset(0f, 10f),
                )
                clock.render(scene)
            }
            settle()
        }

        fun clickTextInPage(text: String) {
            scrollToText(text)
            clickText(text)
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

    private fun draftWithTimes(
        times: List<LocalTime>,
        beforeMinutes: Int? = null,
    ): IntakeDraft {
        val fresh = newIntakeDraft("Омега-3", today)
        val base = fresh.copy(
            times = times.mapIndexed { index, time -> DraftTime(index + 1, time, "1") },
            reminder = IntakeReminder(on = true, beforeMinutes = beforeMinutes),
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

        override suspend fun setIntakeExactTime(on: Boolean) {
            calls += "intake_exact_time:$on"
            flow.value = flow.value.copy(exactTime = on)
        }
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
            assertTrue(h.scene.hasText("Напоминания В момент приёма Включены"))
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
            assertTrue(h.scene.hasText("Напоминания В момент приёма Включены"))
            h.clickRowPrefix("Напоминания")
            assertTrue(h.state.intake.editorReminders)

            h.clickText("Готово")
            assertFalse(h.state.intake.editorReminders)
            assertEquals(IntakePage.EDITOR, h.state.intake.page)
            assertTrue(h.scene.hasText("Напоминания В момент приёма Включены"))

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
            assertTrue(h.scene.hasText("Напоминания В момент приёма Включены"))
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

    @Test
    fun leadTimeChipShowsRealTimesAndAtTimeChoice() = withLocale(ru) {
        val h = Harness()
        try {
            h.openEditor(draftWithTimes(listOf(LocalTime(9, 0))))
            h.clickRowPrefix("Напоминания")
            assertTrue(h.scene.hasText("Когда напомнить"))
            assertTrue(h.scene.hasText("В момент приёма"))
            assertTrue(h.scene.hasText("Заранее"))
            assertTrue(h.scene.hasText("Пора принять В 09:00"))

            h.clickText("Заранее")
            assertNotNull(h.state.intake.leadSheet)
            assertEquals(15, h.state.intake.leadSheet?.minutes)
            assertEquals(false, h.state.intake.leadSheet?.own)
            assertTrue(h.scene.hasText("За сколько напомнить"))
            assertTrue(h.scene.hasText("5 мин"))
            assertTrue(h.scene.hasText("15 мин"))
            assertTrue(h.scene.hasText("1 ч"))
            assertTrue(h.scene.hasText("Своё время"))

            // Closing without Done changes nothing.
            h.state.back()
            h.settle()
            assertNull(h.state.intake.leadSheet)
            assertNull(h.state.intake.editor?.reminder?.beforeMinutes)
            assertTrue(h.scene.hasText("Пора принять В 09:00"))

            h.clickTextInPage("Заранее")
            h.clickText("15 мин")
            h.clickText("Готово")
            assertNull(h.state.intake.leadSheet)
            assertEquals(15, h.state.intake.editor?.reminder?.beforeMinutes)
            assertTrue(h.scene.hasText("Заранее За 15 мин"))
            assertTrue(h.scene.hasText("Пора принять В 08:45"))

            h.clickTextInPage("В момент приёма")
            assertNull(h.state.intake.editor?.reminder?.beforeMinutes)
            assertTrue(h.scene.hasText("Пора принять В 09:00"))
        } finally {
            h.close()
        }
    }

    @Test
    fun ownTimeAndBackClosesWheelsThenSheet() = withLocale(ru) {
        val h = Harness()
        try {
            h.openEditor(draftWithTimes(listOf(LocalTime(9, 0)), beforeMinutes = 15))
            h.clickRowPrefix("Напоминания")
            assertTrue(h.scene.hasText("Заранее За 15 мин"))

            h.clickTextInPage("Заранее За 15 мин")
            assertNotNull(h.state.intake.leadSheet)
            h.clickText("Своё время")
            assertEquals(true, h.state.intake.leadSheet?.ownOpen)
            assertNotNull(h.scene.nodeByDescription("Часы"))
            assertNotNull(h.scene.nodeByDescription("Минуты"))

            // Back closes the wheels, then the sheet, changing nothing.
            h.state.back()
            h.settle()
            assertEquals(false, h.state.intake.leadSheet?.ownOpen)
            assertNotNull(h.state.intake.leadSheet)
            h.state.back()
            h.settle()
            assertNull(h.state.intake.leadSheet)
            assertEquals(15, h.state.intake.editor?.reminder?.beforeMinutes)

            h.clickTextInPage("Заранее За 15 мин")
            h.clickText("Своё время")
            h.dragWheel("Часы", 1f)
            h.clickText("Готово")
            assertEquals(false, h.state.intake.leadSheet?.ownOpen)
            assertEquals(true, h.state.intake.leadSheet?.own)
            assertEquals(75, h.state.intake.leadSheet?.minutes)
            assertTrue(h.scene.hasText("Своё время: 1 ч 15 мин"))
            h.clickText("Готово")
            assertNull(h.state.intake.leadSheet)
            assertEquals(75, h.state.intake.editor?.reminder?.beforeMinutes)
            assertTrue(h.scene.hasText("Заранее За 1 ч 15 мин"))
            assertTrue(h.scene.hasText("Пора принять В 07:45"))

            // Closing the sheet after another chip changes nothing.
            h.clickTextInPage("Заранее За 1 ч 15 мин")
            h.clickText("30 мин")
            h.state.back()
            h.settle()
            assertNull(h.state.intake.leadSheet)
            assertEquals(75, h.state.intake.editor?.reminder?.beforeMinutes)
        } finally {
            h.close()
        }
    }

    @Test
    fun reminderTimesInRussianNameRealTimesAndDayBefore() = withLocale(ru) {
        val same = Harness()
        try {
            same.openEditor(
                draftWithTimes(listOf(LocalTime(9, 0), LocalTime(23, 50)), beforeMinutes = 15),
            )
            same.clickRowPrefix("Напоминания")
            assertTrue(same.scene.hasText("Пора принять В 08:45 и в 23:35"))
        } finally {
            same.close()
        }
        val previous = Harness()
        try {
            previous.openEditor(
                draftWithTimes(listOf(LocalTime(0, 10), LocalTime(9, 0)), beforeMinutes = 15),
            )
            previous.clickRowPrefix("Напоминания")
            assertTrue(previous.scene.hasText("Пора принять Накануне в 23:55 и в 08:45"))
        } finally {
            previous.close()
        }
    }

    @Test
    fun reminderTimesInEnglishNameRealTimesAndDayBefore() = withLocale(Locale.ENGLISH) {
        val same = Harness()
        try {
            same.openEditor(
                draftWithTimes(listOf(LocalTime(9, 0), LocalTime(23, 50)), beforeMinutes = 15),
            )
            same.clickRowPrefix("Reminders")
            assertTrue(same.scene.hasText("Time to take At 08:45 and 23:35"))
        } finally {
            same.close()
        }
        val previous = Harness()
        try {
            previous.openEditor(
                draftWithTimes(listOf(LocalTime(0, 10), LocalTime(9, 0)), beforeMinutes = 15),
            )
            previous.clickRowPrefix("Reminders")
            assertTrue(previous.scene.hasText("Time to take The day before at 23:55 and at 08:45"))
        } finally {
            previous.close()
        }
    }

    @Test
    fun leadSheetAndChosenTimeSurviveAppStateRestore(): Unit = withLocale(ru) {
        val h = Harness()
        var saved: Any? = null
        try {
            h.openEditor(draftWithTwoTimes())
            h.clickRowPrefix("Напоминания")
            h.clickTextInPage("Заранее")
            h.clickText("30 мин")
            assertEquals(30, h.state.intake.leadSheet?.minutes)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
        } finally {
            h.close()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertTrue(restored.intake.editorReminders)
        assertEquals(LeadSheetDraft(minutes = 30), restored.intake.leadSheet)
        assertNull(restored.intake.editor?.reminder?.beforeMinutes)

        val second = Harness(state = restored)
        try {
            second.settle()
            assertTrue(second.scene.hasText("За сколько напомнить"))
            second.clickText("Готово")
            assertEquals(30, restored.intake.editor?.reminder?.beforeMinutes)
        } finally {
            second.close()
        }
    }
}
