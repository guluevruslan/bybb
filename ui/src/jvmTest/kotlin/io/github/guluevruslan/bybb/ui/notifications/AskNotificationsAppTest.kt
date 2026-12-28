package io.github.guluevruslan.bybb.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.NotificationAsk
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.intake.DraftTime
import io.github.guluevruslan.bybb.ui.intake.newIntakeDraft
import io.github.guluevruslan.bybb.ui.schedule.ReminderChoice
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.NotificationSettingActions
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.clockClickStartFromHome
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.fakeWeightSet
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openAskScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalTime

class AskNotificationsAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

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
            val scrim = scene.nodeByDescription("Закрыть")
            val sheetTop = scene.nodes().first {
                SemanticsProperties.VerticalScrollAxisRange in it.config &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }.boundsInRoot.top
            clock.click(scene, scrim.center().x, sheetTop - 8f)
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
}
