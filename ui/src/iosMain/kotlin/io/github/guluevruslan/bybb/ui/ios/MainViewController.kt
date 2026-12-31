package io.github.guluevruslan.bybb.ui.ios

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.RepositoryBodyActions
import io.github.guluevruslan.bybb.ui.RepositoryProgramActions
import io.github.guluevruslan.bybb.ui.RepositorySettingActions
import io.github.guluevruslan.bybb.ui.RepositoryWorkoutActions
import io.github.guluevruslan.bybb.ui.common.LocalPhoneSystem
import io.github.guluevruslan.bybb.ui.common.PhoneSystem
import io.github.guluevruslan.bybb.ui.rememberAppState
import io.github.guluevruslan.bybb.ui.start.StartFailure
import io.github.guluevruslan.bybb.ui.start.StartScreen
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIViewController
import kotlin.time.Clock

/** Called from the Swift shell before the start of the app ends, also when no screen opens. */
fun prepareApp(cipher: IosCipher) {
    IosApp.cipher = cipher
    IosApp.taps.listen()
    IosScreenState.listen()
}

/**
 * The whole app as one view controller, called from the Swift shell. [onStatusBar] gets true
 * when the clock and the battery of the phone have to be dark.
 */
fun mainViewController(onStatusBar: (Boolean) -> Unit): UIViewController {
    IosApp.open()
    return ComposeUIViewController { IosContent(onStatusBar) }
}

@Composable
private fun IosContent(onStatusBar: (Boolean) -> Unit) {
    val start by IosApp.start.collectAsState()
    when (val state = start) {
        is IosStart.Ready -> AppContent(state, onStatusBar)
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
private fun AppContent(ready: IosStart.Ready, onStatusBar: (Boolean) -> Unit) {
    val repositories = ready.repositories
    val notifications = ready.notifications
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
    // The day, the permission and the language can change while the app is not in front.
    val returns by IosScreenState.returns.collectAsState()
    var today by remember { mutableStateOf(todayDate()) }
    var language by remember { mutableStateOf(IosLanguage.choice()) }
    LaunchedEffect(returns) {
        today = todayDate()
        language = IosLanguage.choice()
        notifications.refresh()
    }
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
            onLanguage = { choice ->
                IosLanguage.set(choice)
                language = choice
                scope.launch { notifications.refresh() }
            },
        )
    }
    val foodSource = remember { repositories.foodSource() }
    val intakeSource = remember { repositories.intakeSource() }
    val dark = when (settings.theme) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    // The swipe from the left edge does the same as the back button of Android.
    val locked = IosLock.locked
    val darkIcons = state.darkStatusBarIcons(darkTheme = dark, locked = locked)
    LaunchedEffect(darkIcons) { onStatusBar(darkIcons) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !locked && state.canGoBack,
        onBackCompleted = state::back,
    )
    // Texts are read again when the language changes.
    key(language) {
        CompositionLocalProvider(LocalPhoneSystem provides PhoneSystem.IOS) {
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
                language = language,
                lock = IosLock,
                backupActions = ready.backup,
                feedbackActions = IosFeedback,
                exactTimeChoice = false,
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
    }
}

private fun openNotificationSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return
    IosLock.markOwnWindow()
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
}

private const val START_WAITING_DELAY_MILLIS = 300L
