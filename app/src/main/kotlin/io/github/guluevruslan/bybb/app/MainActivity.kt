package io.github.guluevruslan.bybb.app

import android.Manifest
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import io.github.guluevruslan.bybb.app.backup.AndroidBackupActions
import io.github.guluevruslan.bybb.app.lock.AndroidLock
import io.github.guluevruslan.bybb.app.reminder.IntakeNotifications
import io.github.guluevruslan.bybb.app.reminder.ReminderNotifications
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.app.signal.SignalService
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.settings.duringWorkoutAllowed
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
import io.github.guluevruslan.bybb.ui.body.BodyActions
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.trainingDaysRule
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.rememberAppState
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(currentDate())
    private var notificationsAsked by mutableStateOf(true)
    private var notificationsEnabled by mutableStateOf(false)
    private var language by mutableStateOf(LanguageChoice.SYSTEM)
    private var startProgramId by mutableStateOf<String?>(null)
    private var openIntakesDay by mutableStateOf<LocalDate?>(null)
    private var signalJob: Job? = null
    private val backupActions: AndroidBackupActions by lazy {
        AndroidBackupActions(this, application as BybbApplication)
    }
    private val feedbackActions: AndroidFeedback by lazy {
        AndroidFeedback(this)
    }
    private val lockController: AndroidLock by lazy {
        AndroidLock(this, (application as BybbApplication).lock)
    }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
        if (granted) {
            val app = application as BybbApplication
            lifecycleScope.launch {
                val workout = app.workouts.running.first()
                val notifications = app.settings.notifications.first()
                startServiceIfSignals(
                    app,
                    workout,
                    duringWorkoutAllowed(notifications, workout?.notifyDuring),
                )
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val backupBridge = backupActions
        AppLanguage.applyDefaultLocale(this)
        language = AppLanguage.choice(this)
        if (savedInstanceState == null) {
            readStartProgram(intent)
            readOpenIntakes(intent)
        }
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
        SignalNotifications.createChannels(this)
        enableEdgeToEdge()
        applyRecentsProtection(lockController.choice != AppLockChoice.OFF)
        setContent {
            val app = application as BybbApplication
            var loadedSettings by remember { mutableStateOf<AppSettings?>(null) }
            LaunchedEffect(Unit) {
                app.settings.settings.collect { loadedSettings = it }
            }
            LaunchedEffect(Unit) {
                app.settings.notificationsAsked.collect { asked ->
                    notificationsAsked = asked
                }
            }
            val state = rememberAppState()
            val currentSettings = loadedSettings ?: return@setContent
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

                    override suspend fun setFigure(id: String, figure: String?) {
                        app.programs.setFigure(id, figure)
                    }

                    override suspend fun setSchedule(id: String, schedule: Schedule?) {
                        app.programs.setSchedule(id, schedule)
                    }

                    override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) {
                        app.programs.setNotifyDuring(id, notifyDuring)
                    }

                    override suspend fun copy(id: String, name: String): String =
                        app.programs.copy(id, name)

                    override suspend fun delete(id: String) {
                        app.programs.delete(id)
                    }

                    override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
                        app.programs.skipDay(programId, day, today)
                    }

                    override suspend fun restoreDay(programId: String, day: LocalDate) {
                        app.programs.restoreDay(programId, day)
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

                    override suspend fun setNotifyWorkouts(on: Boolean) {
                        app.settings.setNotifyWorkouts(on)
                    }

                    override suspend fun setNotifyWorkoutReminders(on: Boolean) {
                        app.settings.setNotifyWorkoutReminders(on)
                    }

                    override suspend fun setNotifyDuringWorkout(on: Boolean) {
                        app.settings.setNotifyDuringWorkout(on)
                    }

                    override suspend fun setNotifyIntakes(on: Boolean) {
                        app.settings.setNotifyIntakes(on)
                    }

                    override suspend fun setIntakeRemindersOn(on: Boolean) {
                        app.settings.setIntakeRemindersOn(on)
                    }

                    override suspend fun setIntakeReminderMode(mode: ReminderMode) {
                        app.settings.setIntakeReminderMode(mode)
                    }

                    override suspend fun setCourseNoticesOn(on: Boolean) {
                        app.settings.setCourseNoticesOn(on)
                    }

                    override suspend fun setTheme(theme: ThemeChoice) {
                        app.settings.setTheme(theme)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            applyNightMode(theme)
                        }
                    }

                    override suspend fun setWeightUnit(unit: WeightUnit) {
                        app.settings.setWeightUnit(unit)
                    }

                    override suspend fun setLanguage(choice: LanguageChoice) {
                        if (choice == AppLanguage.choice(this@MainActivity)) return
                        language = choice
                        AppLanguage.set(this@MainActivity, choice)
                        SignalNotifications.createChannels(this@MainActivity)
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            recreate()
                        }
                    }
                }
            }
            val bodyActions = remember {
                object : BodyActions {
                    override suspend fun save(
                        day: LocalDate,
                        values: Map<BodyMetric, Int>,
                        today: LocalDate,
                    ) {
                        app.body.save(day, values, today)
                    }

                    override suspend fun delete(metric: BodyMetric, day: LocalDate) {
                        app.body.delete(metric, day)
                    }

                    override suspend fun setSex(sex: Sex?) {
                        app.body.setSex(sex)
                    }

                    override suspend fun setBirthDate(date: LocalDate?) {
                        app.body.setBirthDate(date)
                    }

                    override suspend fun setHeight(heightMillimetres: Int?) {
                        app.body.setHeight(heightMillimetres)
                    }
                }
            }
            val foodSource = remember {
                val prefs = getSharedPreferences("bybb", MODE_PRIVATE)
                val calendarKindFlow = MutableStateFlow(
                    CalendarKind.fromStored(prefs.getString("calendar_kind", null)),
                )
                FoodSource(
                    calendarKind = calendarKindFlow,
                    setCalendarKind = { kind ->
                        prefs.edit().putString("calendar_kind", kind.name).apply()
                        calendarKindFlow.value = kind
                    },
                    products = app.food.products,
                    dishes = app.food.dishes,
                    history = app.food::history,
                    day = app.food::day,
                    range = app.food::range,
                    previousDay = app.food::previousDay,
                    addItems = { day, meal, items -> app.food.add(day, meal, items) },
                    addItem = { day, meal, item -> app.food.add(day, meal, item) },
                    addNumbers = app.food::addNumbers,
                    updateAmount = app.food::updateAmount,
                    remove = app.food::remove,
                    restore = app.food::restore,
                    copyMeal = app.food::copyMeal,
                    setChoice = app.food::setChoice,
                    setDayMeals = app.food::setDayMeals,
                    setSkipped = app.food::setSkipped,
                    saveProduct = app.food::saveProduct,
                    updateProduct = app.food::updateProduct,
                    archiveProduct = app.food::archiveProduct,
                    saveDish = app.food::saveDish,
                    updateDish = app.food::updateDish,
                    archiveDish = app.food::archiveDish,
                    countEntries = app.food::countEntries,
                    norms = app.norms.norms,
                    mealLists = app.norms.mealLists,
                    trainingDays = combine(
                        app.programs.programs,
                        app.workouts.history,
                    ) { programList, history ->
                        trainingDaysRule(app.todayDate(), programList, history)
                    },
                    mode = app.norms.mode,
                    plainMeals = app.norms.plainMeals,
                    saveNorm = app.norms::saveNorm,
                    deleteNorm = app.norms::deleteNorm,
                    saveMealList = app.norms::saveMealList,
                    deleteMealList = app.norms::deleteMealList,
                    setMode = app.norms::setMode,
                    setPlainMeals = app.norms::setPlainMeals,
                    freezePastDays = app.norms::freezePastDays,
                    bodyProfile = app.body.profile,
                    bodyRecords = app.body.records,
                    saveBody = { write ->
                        write.sex?.let { app.body.setSex(it) }
                        write.birthDate?.let { app.body.setBirthDate(it) }
                        write.heightMillimetres?.let { app.body.setHeight(it) }
                        write.weightGrams?.let { grams ->
                            val day = write.weightDay ?: app.todayDate()
                            app.body.save(
                                day,
                                mapOf(BodyMetric.WEIGHT to grams),
                                day,
                            )
                        }
                    },
                )
            }
            val intakeSource = remember {
                IntakeSource(
                    items = app.intakes.items,
                    records = app.intakes::records,
                    mark = app.intakes::mark,
                    markAll = app.intakes::markAll,
                    clearMark = app.intakes::clearMark,
                    saveItem = app.intakes::saveItem,
                    deleteItem = app.intakes::deleteItem,
                )
            }
            BackHandler(enabled = lockController.locked || state.canGoBack) {
                if (lockController.locked) {
                    moveTaskToBack(true)
                } else {
                    state.back()
                }
            }
            val lockChoice = lockController.choice
            SideEffect {
                applyRecentsProtection(lockChoice != AppLockChoice.OFF)
            }
            val dark = when (currentSettings.theme) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            val view = LocalView.current
            val lightStatusBars = state.screen != AppScreen.Card &&
                state.screen != AppScreen.Log &&
                state.screen != AppScreen.Activity &&
                state.screen != AppScreen.Summary &&
                !dark
            val lightNavigationBars = !dark
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                if (controller.isAppearanceLightStatusBars != lightStatusBars) {
                    controller.isAppearanceLightStatusBars = lightStatusBars
                }
                if (controller.isAppearanceLightNavigationBars != lightNavigationBars) {
                    controller.isAppearanceLightNavigationBars = lightNavigationBars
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
                language = language,
                notificationsEnabled = notificationsEnabled,
                onNotificationSettings = ::openNotificationSettings,
                onSystemNotificationSettings = ::openSystemNotificationSettings,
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
                askNotifications = !notificationsAsked,
                onNotificationsAnswer = { enable ->
                    notificationsAsked = true
                    lifecycleScope.launch {
                        app.settings.setNotificationsAsked()
                    }
                    if (enable) requestNotificationPermission()
                },
                onEnableNotifications = ::requestNotificationPermission,
                startProgramId = startProgramId,
                onStartProgramHandled = {
                    startProgramId = null
                    intent?.removeExtra(ReminderNotifications.EXTRA_START_PROGRAM_ID)
                },
                openIntakesDay = openIntakesDay,
                onOpenIntakesHandled = {
                    openIntakesDay = null
                    intent?.removeExtra(IntakeNotifications.EXTRA_INTAKE_DAY)
                },
                finishedWorkout = app.workouts::finishedWorkout,
                bestBefore = app.workouts::bestBefore,
                bestSets = app.workouts::bestSets,
                history = app.workouts.history,
                settings = app.settings.settings,
                notifications = app.settings.notifications,
                settingActions = settingActions,
                bodyProfile = app.body.profile,
                bodyRecords = app.body.records,
                bodyActions = bodyActions,
                foodSource = foodSource,
                intakeSource = intakeSource,
                backupActions = backupBridge,
                feedbackActions = feedbackActions,
                lock = lockController,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readStartProgram(intent)
        readOpenIntakes(intent)
    }

    private fun readOpenIntakes(intent: Intent?) {
        if (intent == null) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intent.action != IntakeNotifications.ACTION_OPEN_INTAKES) return
        val day = intent.getStringExtra(IntakeNotifications.EXTRA_INTAKE_DAY)
            ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() } ?: return
        openIntakesDay = day
        intent.removeExtra(IntakeNotifications.EXTRA_INTAKE_DAY)
    }

    private fun readStartProgram(intent: Intent?) {
        if (intent == null) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val programId = intent.getStringExtra(ReminderNotifications.EXTRA_START_PROGRAM_ID) ?: return
        startProgramId = programId
        ReminderNotifications.cancel(this, programId)
    }

    override fun onStart() {
        lockController.onStart()
        super.onStart()
        val app = application as BybbApplication
        app.onActivityStarted()
        signalJob?.cancel()
        signalJob = lifecycleScope.launch {
            combine(
                app.workouts.running,
                app.settings.notifications,
            ) { workout, notifications -> workout to notifications }.collect { (workout, notifications) ->
                startServiceIfSignals(
                    app,
                    workout,
                    duringWorkoutAllowed(notifications, workout?.notifyDuring),
                )
            }
        }
    }

    private fun startServiceIfSignals(
        app: BybbApplication,
        workout: Workout?,
        duringWorkoutOn: Boolean,
    ) {
        if (workout != null && workout.signals(Clock.System.now()).isNotEmpty()) {
            val intent = Intent(this, SignalService::class.java)
            if (duringWorkoutOn) {
                ContextCompat.startForegroundService(this, intent)
            } else {
                intent.putExtra(SignalService.EXTRA_QUIET, true)
                try {
                    startService(intent)
                } catch (_: IllegalStateException) {
                    // The system does not count the app as visible yet; the next
                    // change of the workout or the next onStart starts it again.
                }
            }
        }
    }

    override fun onStop() {
        lockController.onStop()
        signalJob?.cancel()
        signalJob = null
        val app = application as BybbApplication
        app.onActivityStopped()
        app.scope.launch {
            val notifications = app.settings.notifications.first()
            val duringWorkoutOn = duringWorkoutAllowed(
                notifications,
                app.workouts.running.first()?.notifyDuring,
            )
            if (!app.activityStarted && !duringWorkoutOn) {
                stopService(Intent(this@MainActivity, SignalService::class.java))
            }
        }
        super.onStop()
    }

    override fun onResume() {
        lockController.onResume()
        super.onResume()
        today = currentDate()
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
    }

    override fun onDestroy() {
        lockController.onDestroy()
        super.onDestroy()
    }

    private fun applyRecentsProtection(on: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!on)
        }
        if (on && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun openNotificationSettings() {
        requestNotificationPermission()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val enabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
            if (hasNotificationsPermission() && enabled) return
            if (!hasNotificationsPermission()) {
                val prefs = getSharedPreferences("bybb", MODE_PRIVATE)
                val requested = prefs.getBoolean(PERMISSION_REQUESTED_KEY, false)
                val canAsk = !requested ||
                    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                if (canAsk) {
                    prefs.edit().putBoolean(PERMISSION_REQUESTED_KEY, true).apply()
                    lockController.markOwnWindow()
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return
                }
            }
            openSystemNotificationSettings()
        } else if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            openSystemNotificationSettings()
        }
    }

    private fun openSystemNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        lockController.markOwnWindow()
        try {
            startActivity(intent)
        } catch (_: Exception) {
            lockController.clearOwnWindow()
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun applyNightMode(theme: ThemeChoice) {
        val manager = getSystemService(UiModeManager::class.java) ?: return
        manager.setApplicationNightMode(
            when (theme) {
                ThemeChoice.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeChoice.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeChoice.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    private fun hasNotificationsPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private companion object {
        const val PERMISSION_REQUESTED_KEY = "notification_permission_requested"
    }
}

private fun currentDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
