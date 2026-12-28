package io.github.guluevruslan.bybb.ui.ios

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.AppRepositories
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.RepositoryBodyActions
import io.github.guluevruslan.bybb.ui.RepositoryProgramActions
import io.github.guluevruslan.bybb.ui.RepositorySettingActions
import io.github.guluevruslan.bybb.ui.RepositoryWorkoutActions
import io.github.guluevruslan.bybb.ui.rememberAppState
import io.github.guluevruslan.bybb.ui.start.StartFailure
import io.github.guluevruslan.bybb.ui.start.StartScreen
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationSignificantTimeChangeNotification
import platform.UIKit.UIViewController
import kotlin.time.Clock

/** Called from the Swift shell before the start of the app ends, also when no screen opens. */
fun prepareApp() {
    IosNotificationTaps.listen()
}

/** The whole app as one view controller, called from the Swift shell. */
fun mainViewController(): UIViewController {
    IosApp.open()
    return ComposeUIViewController { IosContent() }
}

@Composable
private fun IosContent() {
    val start by IosApp.start.collectAsState()
    when (val state = start) {
        is IosStart.Ready -> AppContent(state.repositories, state.notifications)
        is IosStart.Failed -> BybbTheme(dark = isSystemInDarkTheme()) {
            StartScreen(
                failure = if (state.noSpace) StartFailure.NO_SPACE else StartFailure.OTHER,
                waiting = false,
                onRetry = IosApp::open,
            )
        }
        IosStart.Loading, null -> {
            var waiting by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(START_WAITING_DELAY_MILLIS)
                waiting = true
            }
            BybbTheme(dark = isSystemInDarkTheme()) {
                StartScreen(failure = null, waiting = waiting, onRetry = IosApp::open)
            }
        }
    }
}

@Composable
private fun AppContent(repositories: AppRepositories, notifications: IosNotifications) {
    val scope = rememberCoroutineScope()
    val state = rememberAppState()
    var loadedSettings by remember { mutableStateOf<AppSettings?>(null) }
    LaunchedEffect(repositories) {
        repositories.settings.settings.collect { loadedSettings = it }
    }
    var asked by remember { mutableStateOf(true) }
    LaunchedEffect(repositories) {
        repositories.settings.notificationsAsked.collect { asked = it }
    }
    LaunchedEffect(notifications) { notifications.refresh() }
    val today = rememberToday(onActive = { scope.launch { notifications.refresh() } })
    val permission by notifications.permission.collectAsState()
    val startProgram by IosLinks.startProgram.collectAsState()
    val openIntakesDay by IosLinks.openIntakesDay.collectAsState()
    val allowNotifications: () -> Unit = {
        scope.launch { notifications.ask(openSettings = ::openNotificationSettings) }
    }
    val settings = loadedSettings ?: return
    val programActions = remember { RepositoryProgramActions(repositories.programs) }
    val workoutActions = remember { RepositoryWorkoutActions(repositories.workouts) }
    val bodyActions = remember { RepositoryBodyActions(repositories.body) }
    val settingActions = remember {
        RepositorySettingActions(
            settings = repositories.settings,
            onTheme = {},
            onLanguage = {},
        )
    }
    val foodSource = remember { repositories.foodSource() }
    val intakeSource = remember { repositories.intakeSource() }
    val dark = when (settings.theme) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    BybbApp(
        state = state,
        programs = repositories.programs.programs,
        ownExercises = repositories.exercises.own,
        workout = repositories.workouts.running,
        exerciseNotes = repositories.workouts.exerciseNotes,
        actions = programActions,
        createExercise = repositories.exercises::create,
        workoutActions = workoutActions,
        today = today,
        dark = dark,
        now = Clock.System::now,
        notificationsEnabled = permission.allowed,
        onNotificationSettings = allowNotifications,
        onSystemNotificationSettings = ::openNotificationSettings,
        askNotifications = !asked,
        onNotificationsAnswer = { enable ->
            asked = true
            scope.launch { repositories.settings.setNotificationsAsked() }
            if (enable) allowNotifications()
        },
        onEnableNotifications = allowNotifications,
        startProgramId = startProgram,
        onStartProgramHandled = { IosLinks.startProgram.value = null },
        openIntakesDay = openIntakesDay,
        onOpenIntakesHandled = { IosLinks.openIntakesDay.value = null },
        onKeepScreenOn = { keep -> UIApplication.sharedApplication.idleTimerDisabled = keep },
        finishedWorkout = repositories.workouts::finishedWorkout,
        bestBefore = repositories.workouts::bestBefore,
        bestSets = repositories.workouts::bestSets,
        history = repositories.workouts.history,
        settings = repositories.settings.settings,
        notifications = repositories.settings.notifications,
        settingActions = settingActions,
        bodyProfile = repositories.body.profile,
        bodyRecords = repositories.body.records,
        bodyActions = bodyActions,
        foodSource = foodSource,
        intakeSource = intakeSource,
    )
}

/** The calendar day, read again when the app comes back and when the day or the zone changes. */
@Composable
private fun rememberToday(onActive: () -> Unit): LocalDate {
    val currentOnActive by rememberUpdatedState(onActive)
    var today by remember { mutableStateOf(todayDate()) }
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        val observers = listOf(
            UIApplicationDidBecomeActiveNotification,
            UIApplicationSignificantTimeChangeNotification,
        ).map { name ->
            center.addObserverForName(
                name = name,
                `object` = null,
                queue = NSOperationQueue.mainQueue,
            ) { _ ->
                today = todayDate()
                currentOnActive()
            }
        }
        onDispose { observers.forEach { center.removeObserver(it) } }
    }
    return today
}

private fun openNotificationSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
}

private const val START_WAITING_DELAY_MILLIS = 300L
