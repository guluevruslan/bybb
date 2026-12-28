package io.github.guluevruslan.bybb.ui.ios

import androidx.compose.ui.text.intl.Locale
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.intake.IntakeShownSlot
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.duringWorkoutAllowed
import io.github.guluevruslan.bybb.data.reminder.NotificationPlan
import io.github.guluevruslan.bybb.data.reminder.ReminderStore
import io.github.guluevruslan.bybb.data.reminder.ShownWorkoutReminder
import io.github.guluevruslan.bybb.data.retry.retryOnFailure
import io.github.guluevruslan.bybb.data.signals
import io.github.guluevruslan.bybb.ui.AppRepositories
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_skip
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_snooze
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_take_all
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_taken
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_start
import io.github.guluevruslan.bybb.ui.notification.NotificationContent
import io.github.guluevruslan.bybb.ui.notification.NotificationTarget
import io.github.guluevruslan.bybb.ui.notification.reminderContent
import io.github.guluevruslan.bybb.ui.notification.signalContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

/**
 * Keeps the notifications that wait in the system in step with the stored data. iOS cannot
 * wake the app, so everything is planned ahead and planned again after every change.
 */
internal class IosNotifications(private val repositories: AppRepositories) {
    private val store = ReminderStore(
        programs = repositories.programs,
        workouts = repositories.workouts,
        intakes = repositories.intakes,
        settings = repositories.settings,
    )
    private val remindersMutex = Mutex()
    private val signalsMutex = Mutex()

    /** Changes when the app comes to the screen or the permission changes. */
    private val refresh = MutableStateFlow(0)
    private val permissionFlow = MutableStateFlow(
        IosPermission(allowed = false, canAsk = false, openPreviews = true),
    )

    val permission: StateFlow<IosPermission> = permissionFlow.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch { retryOnFailure { succeeded -> keepReminders(succeeded) } }
        scope.launch { retryOnFailure { succeeded -> keepSignals(succeeded) } }
        scope.launch {
            retryOnFailure { _ -> soundSignals(repositories.workouts.running, IosScreenState.active) }
        }
        scope.launch { IosLock.choices.collect { refresh() } }
    }

    /** The app came to the screen: the permission or the clock may be different now. */
    suspend fun refresh() {
        permissionFlow.value = IosNotificationCenter.permission()
        refresh.update { it + 1 }
    }

    /** Asks the person once; after that only the settings of the phone can change the answer. */
    suspend fun ask(openSettings: () -> Unit) {
        val current = IosNotificationCenter.permission()
        when {
            current.allowed -> Unit
            current.canAsk -> IosNotificationCenter.ask()
            else -> openSettings()
        }
        refresh()
    }

    /** Does what the button [action] of a notification says, also when the app is not open. */
    suspend fun act(action: String, target: NotificationTarget) {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        when (target) {
            is NotificationTarget.Intake -> when (action) {
                IosNotificationCenter.ACTION_TAKEN ->
                    store.mark(target.slot, target.itemIds.toSet(), IntakeStatus.TAKEN, now, zone)
                IosNotificationCenter.ACTION_SKIP ->
                    store.mark(target.slot, target.itemIds.toSet(), IntakeStatus.SKIPPED, now, zone)
                IosNotificationCenter.ACTION_LATER -> store.snoozeIntake(target.slot, now)
                else -> return
            }
            is NotificationTarget.Workout -> when (action) {
                IosNotificationCenter.ACTION_LATER ->
                    store.snoozeWorkout(target.programId, target.day, now)
                else -> return
            }
            is NotificationTarget.Course, NotificationTarget.Signal -> return
        }
        takeBackThread(target)
        planReminders()
    }

    private suspend fun takeBackThread(target: NotificationTarget) {
        IosNotificationCenter.takeBack(
            IosNotificationCenter.delivered()
                .filter { it.target.thread == target.thread }
                .map { it.id },
        )
    }

    @OptIn(FlowPreview::class)
    private suspend fun keepReminders(succeeded: () -> Unit) {
        val today = todayDate()
        val records = repositories.intakes.records(
            today.minus(DatePeriod(days = 1)),
            today.plus(DatePeriod(years = 1)),
        )
        combine(
            repositories.programs.programs,
            combine(repositories.intakes.items, records) { _, _ -> },
            repositories.settings.notifications,
            repositories.workouts.running,
            refresh,
        ) { _, _, _, _, _ -> }
            .debounce(PLAN_DEBOUNCE_MILLIS)
            .collect {
                planReminders()
                succeeded()
            }
    }

    private suspend fun planReminders() = remindersMutex.withLock {
        val permission = IosNotificationCenter.permission()
        permissionFlow.value = permission
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val delivered = IosNotificationCenter.delivered()
        val shownSlots = delivered.mapNotNull { shown ->
            (shown.target as? NotificationTarget.Intake)?.let { IntakeShownSlot(it.slot, it.itemIds.toSet()) }
        }
        val shownWorkouts = delivered.mapNotNull { shown ->
            (shown.target as? NotificationTarget.Workout)?.let { ShownWorkoutReminder(it.programId, it.day) }
        }
        val inputs = store.inputs(now, zone, shownSlots.map { it.slot })
        store.dropOldSnoozes(inputs, now)
        val stale = store.stale(shownSlots, shownWorkouts, inputs, now, zone)
        IosNotificationCenter.takeBack(
            delivered.filter { shown ->
                when (val target = shown.target) {
                    is NotificationTarget.Intake -> target.slot in stale.slots
                    is NotificationTarget.Workout -> target.programId in stale.programIds
                    is NotificationTarget.Course, NotificationTarget.Signal -> false
                }
            }.map { it.id },
        )
        setButtons()
        val planned = if (permission.allowed) {
            NotificationPlan.reminders(inputs, now, zone, language())
                .map { reminderContent(it, permission.openPreviews, lockOn()) }
        } else {
            emptyList()
        }
        replace(planned) { id -> !isSignal(id) }
    }

    private suspend fun keepSignals(succeeded: () -> Unit) {
        combine(
            repositories.workouts.running,
            repositories.settings.notifications,
            repositories.settings.settings,
            repositories.exercises.own,
            refresh,
        ) { workout, notifications, settings, own, _ ->
            suspend {
                val permission = IosNotificationCenter.permission()
                val allowed = workout != null &&
                    duringWorkoutAllowed(notifications, workout.notifyDuring) &&
                    permission.allowed
                val hidden = permission.openPreviews && lockOn()
                if (workout == null || !allowed) {
                    emptyList()
                } else {
                    val library = ExerciseLibrary(own)
                    workout.signals(Clock.System.now())
                        .take(NotificationPlan.SIGNAL_LIMIT)
                        .map { signal ->
                            signalContent(
                                workout = workout,
                                signal = signal,
                                library = library,
                                weightUnit = settings.weightUnit,
                                language = language(),
                                hidden = hidden,
                            )
                        }
                }
            }
        }.collect { plan ->
            signalsMutex.withLock {
                IosNotificationCenter.takeBack(
                    IosNotificationCenter.delivered()
                        .filter { it.target == NotificationTarget.Signal }
                        .map { it.id },
                )
                replace(plan(), ::isSignal)
            }
            succeeded()
        }
    }

    /** Leaves exactly [planned] waiting among the notifications that are [mine]. */
    private suspend fun replace(planned: List<NotificationContent>, mine: (String) -> Boolean) {
        val ids = planned.map { it.id }.toSet()
        IosNotificationCenter.cancelWaiting(
            IosNotificationCenter.waiting().filter { mine(it) && it !in ids },
        )
        for (content in planned) IosNotificationCenter.add(content)
    }

    private suspend fun setButtons() {
        IosNotificationCenter.setButtons(
            ButtonTitles(
                start = getString(Res.string.notification_reminder_start),
                later = getString(Res.string.notification_intake_snooze),
                taken = getString(Res.string.notification_intake_taken),
                takeAll = getString(Res.string.notification_intake_take_all),
                skip = getString(Res.string.notification_intake_skip),
            ),
        )
    }

    private fun isSignal(id: String): Boolean = id.startsWith("${NotificationTarget.Signal.thread}|")

    private fun lockOn(): Boolean = IosLock.choices.value != AppLockChoice.OFF

    private fun language(): String = Locale.current.language

    private companion object {
        const val PLAN_DEBOUNCE_MILLIS = 300L
    }
}
