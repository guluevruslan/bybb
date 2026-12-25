package io.github.guluevruslan.bybb.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import io.github.guluevruslan.bybb.app.reminder.ReminderNotifications
import io.github.guluevruslan.bybb.app.signal.SignalService
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.data.signals
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.rememberAppState
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(currentDate())
    private var notificationsAsked by mutableStateOf(true)
    private var notificationsPermission by mutableStateOf(false)
    private var startProgramId by mutableStateOf<String?>(null)
    private var signalJob: Job? = null

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsPermission = granted
        if (granted) {
            val app = application as BybbApplication
            lifecycleScope.launch {
                startServiceIfSignals(app, app.workouts.running.first())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            readStartProgram(intent)
        }
        notificationsPermission = hasNotificationsPermission()
        enableEdgeToEdge()
        setContent {
            val app = application as BybbApplication
            LaunchedEffect(Unit) {
                app.settings.notificationsAsked.collect { asked ->
                    notificationsAsked = asked
                }
            }
            val state = rememberAppState()
            val actions = remember {
                object : ProgramActions {
                    override suspend fun create(new: NewProgram): String = app.programs.create(new)

                    override suspend fun changeItems(
                        id: String,
                        change: (List<ProgramItem>) -> List<ProgramItem>,
                    ) {
                        app.programs.changeItems(id, change)
                    }

                    override suspend fun change(
                        id: String,
                        name: String,
                        color: ProgramColor,
                        change: (List<ProgramItem>) -> List<ProgramItem>,
                    ) {
                        app.programs.change(id, name, color, change)
                    }

                    override suspend fun setSchedule(id: String, schedule: Schedule?) {
                        app.programs.setSchedule(id, schedule)
                    }

                    override suspend fun copy(id: String, name: String): String =
                        app.programs.copy(id, name)

                    override suspend fun delete(id: String) {
                        app.programs.delete(id)
                    }
                }
            }
            val workoutActions = remember {
                object : WorkoutActions {
                    override suspend fun start(programId: String): String = app.workouts.start(programId)

                    override suspend fun finish(id: String) {
                        app.workouts.finish(id)
                    }

                    override suspend fun cancel(id: String) {
                        app.workouts.cancel(id)
                    }

                    override suspend fun logSet(
                        itemId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ): String = app.workouts.logSet(itemId, kind, values, warmUp)

                    override suspend fun correctSet(
                        setId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ) {
                        app.workouts.correctSet(setId, kind, values, warmUp)
                    }

                    override suspend fun deleteSet(setId: String) {
                        app.workouts.deleteSet(setId)
                    }

                    override suspend fun setDone(itemId: String, done: Boolean) {
                        app.workouts.setDone(itemId, done)
                    }

                    override suspend fun extendRest(workoutId: String) {
                        app.workouts.extendRest(workoutId)
                    }

                    override suspend fun skipRest(workoutId: String) {
                        app.workouts.skipRest(workoutId)
                    }

                    override suspend fun startTimer(
                        itemId: String,
                        goalSeconds: Int,
                        meters: Int?,
                        warmUp: Boolean,
                    ) {
                        app.workouts.startTimer(itemId, goalSeconds, meters, warmUp)
                    }

                    override suspend fun skipTimerPrep(itemId: String) {
                        app.workouts.skipTimerPrep(itemId)
                    }

                    override suspend fun cancelTimer(itemId: String) {
                        app.workouts.cancelTimer(itemId)
                    }

                    override suspend fun stopTimer(itemId: String): WorkoutSet? =
                        app.workouts.stopTimer(itemId)

                    override suspend fun setPrep(itemId: String, seconds: Int) {
                        app.workouts.setPrep(itemId, seconds)
                    }

                    override suspend fun setExerciseNote(exerciseId: String, note: String) {
                        app.workouts.setExerciseNote(exerciseId, note)
                    }

                    override suspend fun startActivity(itemId: String) {
                        app.workouts.startActivity(itemId)
                    }

                    override suspend fun pauseActivity(itemId: String) {
                        app.workouts.pauseActivity(itemId)
                    }

                    override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
                        app.workouts.addActivityMinutes(itemId, minutes)
                    }

                    override suspend fun logActivity(itemId: String): WorkoutSet? =
                        app.workouts.logActivity(itemId)

                    override suspend fun setStart(workoutId: String, at: Instant) {
                        app.workouts.setStart(workoutId, at)
                    }

                    override suspend fun addItem(
                        workoutId: String,
                        exerciseId: String,
                        restSeconds: Int?,
                        weightStepGrams: Int?,
                        prepSeconds: Int?,
                        plannedMinutes: Int?,
                    ): String = app.workouts.addItem(
                        workoutId,
                        exerciseId,
                        restSeconds,
                        weightStepGrams,
                        prepSeconds,
                        plannedMinutes,
                    )

                    override suspend fun removeItem(itemId: String) {
                        app.workouts.removeItem(itemId)
                    }

                    override suspend fun moveItem(itemId: String, toIndex: Int) {
                        app.workouts.moveItem(itemId, toIndex)
                    }

                    override suspend fun setNote(workoutId: String, note: String) {
                        app.workouts.setNote(workoutId, note)
                    }

                    override suspend fun deleteFinished(id: String) {
                        app.workouts.deleteFinished(id)
                    }

                    override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
                        app.workouts.setFinishedMinutes(workoutId, minutes)
                    }

                    override suspend fun addFinishedItem(
                        workoutId: String,
                        exerciseId: String,
                    ): String = app.workouts.addFinishedItem(workoutId, exerciseId)

                    override suspend fun addFinishedSet(
                        itemId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ): String = app.workouts.addFinishedSet(itemId, kind, values, warmUp)

                    override suspend fun correctFinishedSet(
                        setId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ) {
                        app.workouts.correctFinishedSet(setId, kind, values, warmUp)
                    }

                    override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
                        app.workouts.setFinishedActivity(itemId, seconds)
                    }

                    override suspend fun deleteFinishedSet(setId: String): Boolean =
                        app.workouts.deleteFinishedSet(setId)
                }
            }
            val settingActions = remember {
                object : SettingActions {
                    override suspend fun setRestSeconds(seconds: Int) {
                        app.settings.setRestSeconds(seconds)
                    }

                    override suspend fun setExtendSeconds(seconds: Int) {
                        app.settings.setExtendSeconds(seconds)
                    }

                    override suspend fun setWeightStepGrams(grams: Int) {
                        app.settings.setWeightStepGrams(grams)
                    }

                    override suspend fun setPrepSeconds(seconds: Int) {
                        app.settings.setPrepSeconds(seconds)
                    }
                }
            }
            BackHandler(enabled = state.canGoBack) { state.back() }
            val dark = isSystemInDarkTheme()
            val view = LocalView.current
            val lightStatusBars = state.screen != AppScreen.Card &&
                state.screen != AppScreen.Log &&
                state.screen != AppScreen.Activity &&
                state.screen != AppScreen.Summary &&
                !dark
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                if (controller.isAppearanceLightStatusBars != lightStatusBars) {
                    controller.isAppearanceLightStatusBars = lightStatusBars
                }
            }
            BybbApp(
                state = state,
                programs = app.programs.programs,
                ownExercises = app.exercises.own,
                actions = actions,
                createExercise = app.exercises::create,
                today = today,
                dark = dark,
                workout = app.workouts.running,
                exerciseNotes = app.workouts.exerciseNotes,
                workoutActions = workoutActions,
                now = Clock.System::now,
                onKeepScreenOn = { keep ->
                    if (keep) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                },
                askNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !notificationsPermission &&
                    !notificationsAsked,
                onNotificationsAnswer = { enable ->
                    notificationsAsked = true
                    lifecycleScope.launch {
                        app.settings.setNotificationsAsked()
                    }
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                startProgramId = startProgramId,
                onStartProgramHandled = {
                    startProgramId = null
                    intent?.removeExtra(ReminderNotifications.EXTRA_START_PROGRAM_ID)
                },
                finishedWorkout = app.workouts::finishedWorkout,
                bestBefore = app.workouts::bestBefore,
                bestSets = app.workouts::bestSets,
                history = app.workouts.history,
                settings = app.settings.settings,
                settingActions = settingActions,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readStartProgram(intent)
    }

    private fun readStartProgram(intent: Intent?) {
        if (intent == null) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val programId = intent.getStringExtra(ReminderNotifications.EXTRA_START_PROGRAM_ID) ?: return
        startProgramId = programId
        ReminderNotifications.cancel(this, programId)
    }

    override fun onStart() {
        super.onStart()
        val app = application as BybbApplication
        notificationsPermission = hasNotificationsPermission()
        app.onActivityStarted()
        signalJob?.cancel()
        signalJob = lifecycleScope.launch {
            app.workouts.running.collect { workout ->
                startServiceIfSignals(app, workout)
            }
        }
    }

    private fun startServiceIfSignals(app: BybbApplication, workout: Workout?) {
        if (workout != null && workout.signals(Clock.System.now()).isNotEmpty()) {
            ContextCompat.startForegroundService(
                this,
                Intent(this, SignalService::class.java),
            )
        }
    }

    override fun onStop() {
        signalJob?.cancel()
        signalJob = null
        (application as BybbApplication).onActivityStopped()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        today = currentDate()
    }

    private fun hasNotificationsPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}

private fun currentDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
