package io.github.guluevruslan.bybb.app

import android.Manifest
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.runtime.collectAsState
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
import io.github.guluevruslan.bybb.app.reminder.ExactAlarms
import io.github.guluevruslan.bybb.app.reminder.IntakeNotifications
import io.github.guluevruslan.bybb.app.reminder.ReminderNotifications
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.app.signal.SignalService
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.settings.duringWorkoutAllowed
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.signals
import io.github.guluevruslan.bybb.data.trainingDaysRule
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.RepositoryBodyActions
import io.github.guluevruslan.bybb.ui.RepositoryProgramActions
import io.github.guluevruslan.bybb.ui.RepositorySettingActions
import io.github.guluevruslan.bybb.ui.RepositoryWorkoutActions
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.rememberAppState
import io.github.guluevruslan.bybb.ui.start.StartFailure
import io.github.guluevruslan.bybb.ui.start.StartScreen
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(currentDate())
    private var notificationsAsked by mutableStateOf(true)
    private var notificationsEnabled by mutableStateOf(false)
    private var exactAlarmsAllowed by mutableStateOf(true)
    private var language by mutableStateOf(LanguageChoice.SYSTEM)
    private var startProgramId by mutableStateOf<String?>(null)
    private var openIntakesDay by mutableStateOf<LocalDate?>(null)
    private var signalJob: Job? = null
    private var notificationRequestJob: Job? = null
    private var dateReceiverRegistered = false
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshToday()
        }
    }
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
                if (!app.awaitDatabase()) return@launch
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
        exactAlarmsAllowed = ExactAlarms.allowed(this)
        SignalNotifications.createChannels(this)
        enableEdgeToEdge()
        applyRecentsProtection(lockController.choice != AppLockChoice.OFF)
        setContent {
            val app = application as BybbApplication
            val startState by app.startState.collectAsState()
            var startWaiting by remember { mutableStateOf(false) }
            LaunchedEffect(startState) {
                if (startState is AppStartState.Loading) {
                    startWaiting = false
                    delay(START_WAITING_DELAY_MILLIS)
                    startWaiting = true
                } else {
                    startWaiting = false
                }
            }
            when (val openState = startState) {
                is AppStartState.Loading -> {
                    BybbTheme(dark = isSystemInDarkTheme()) {
                        StartScreen(
                            failure = null,
                            waiting = startWaiting,
                            onRetry = app::retryDatabaseOpen,
                        )
                    }
                    return@setContent
                }
                is AppStartState.Failed -> {
                    BybbTheme(dark = isSystemInDarkTheme()) {
                        StartScreen(
                            failure = if (openState.noSpace) {
                                StartFailure.NO_SPACE
                            } else {
                                StartFailure.OTHER
                            },
                            waiting = false,
                            onRetry = app::retryDatabaseOpen,
                        )
                    }
                    return@setContent
                }
                AppStartState.Ready -> Unit
            }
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
            val actions = remember { RepositoryProgramActions(app.programs) }
            val workoutActions = remember { RepositoryWorkoutActions(app.workouts) }
            val settingActions = remember {
                RepositorySettingActions(
                    settings = app.settings,
                    onTheme = { theme ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            applyNightMode(theme)
                        }
                    },
                    onLanguage = onLanguage@{ choice ->
                        if (choice == AppLanguage.choice(this@MainActivity)) return@onLanguage
                        language = choice
                        AppLanguage.set(this@MainActivity, choice)
                        SignalNotifications.createChannels(this@MainActivity)
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            recreate()
                        }
                    },
                )
            }
            val bodyActions = remember { RepositoryBodyActions(app.body) }
            val foodSource = remember {
                FoodSource(
                    calendarKind = app.settings.calendarKind.map { CalendarKind.fromStored(it) },
                    setCalendarKind = { kind -> app.settings.setCalendarKind(kind.name) },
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
                        app.workouts.running,
                    ) { programList, history, running ->
                        trainingDaysRule(app.todayDate(), programList, history, running)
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
                        val values = buildMap {
                            write.weightGrams?.let { put(BodyMetric.WEIGHT, it) }
                            write.bodyFatTenthsPercent?.let { put(BodyMetric.FAT, it) }
                        }
                        if (values.isNotEmpty()) {
                            val day = write.bodyDay ?: app.todayDate()
                            app.body.save(day, values, app.todayDate())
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
                exactAlarmsAllowed = exactAlarmsAllowed,
                onExactAlarmSettings = ::openExactAlarmSettings,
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
        refreshToday()
        registerDateReceiver()
        val app = application as BybbApplication
        app.onActivityStarted()
        signalJob?.cancel()
        signalJob = lifecycleScope.launch {
            if (!app.awaitDatabase()) return@launch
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
                try {
                    ContextCompat.startForegroundService(this, intent)
                } catch (_: IllegalStateException) {
                    // The system does not count the app as visible yet; the next
                    // change of the workout or the next onStart starts it again.
                }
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
        unregisterDateReceiver()
        lockController.onStop()
        signalJob?.cancel()
        signalJob = null
        val app = application as BybbApplication
        app.onActivityStopped()
        app.scope.launch {
            if (!app.awaitDatabase()) return@launch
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
        refreshToday()
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
        val allowed = ExactAlarms.allowed(this)
        if (allowed != exactAlarmsAllowed) {
            exactAlarmsAllowed = allowed
            val app = application as BybbApplication
            lifecycleScope.launch {
                if (!app.awaitDatabase()) return@launch
                app.intakeReminders.check()
            }
        }
    }

    override fun onDestroy() {
        unregisterDateReceiver()
        lockController.onDestroy()
        super.onDestroy()
    }

    private fun refreshToday() {
        val date = currentDate()
        if (date != today) today = date
    }

    private fun registerDateReceiver() {
        if (dateReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            dateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        dateReceiverRegistered = true
    }

    private fun unregisterDateReceiver() {
        if (!dateReceiverRegistered) return
        dateReceiverRegistered = false
        runCatching { unregisterReceiver(dateReceiver) }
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
        if (notificationRequestJob?.isActive == true) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val enabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
            if (hasNotificationsPermission() && enabled) return
            if (!hasNotificationsPermission()) {
                val app = application as BybbApplication
                notificationRequestJob = lifecycleScope.launch {
                    if (!app.awaitDatabase()) return@launch
                    val requested = app.settings.notificationPermissionRequested()
                    val canAsk = !requested ||
                        shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                    if (canAsk) {
                        app.settings.setNotificationPermissionRequested()
                        lockController.markOwnWindow()
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openSystemNotificationSettings()
                    }
                }
                return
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

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        openExactAlarmSettingsS()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun openExactAlarmSettingsS() {
        val packageUri = Uri.parse("package:$packageName")
        lockController.markOwnWindow()
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(packageUri),
            )
        } catch (_: Exception) {
            try {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri),
                )
            } catch (_: Exception) {
                lockController.clearOwnWindow()
            }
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
}

private fun currentDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

private const val START_WAITING_DELAY_MILLIS = 300L
