package io.github.guluevruslan.bybb.app.signal

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import io.github.guluevruslan.bybb.app.AppLanguage
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.duringWorkoutAllowed
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.currentSignals
import io.github.guluevruslan.bybb.data.retry.retryOnFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Foreground service of the health type that delivers the signals of the
 * running workout: the end of a rest, the goal of a timer, the plan of an
 * activity. It runs only while a signal is ahead.
 */
class SignalService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val actionMutex = Mutex()
    private var loopJob: Job? = null
    private var activeActions = 0

    @Volatile
    private var library = ExerciseLibrary()
    private var lastShown: Notification? = null
    private var lastStartId: Int = 0

    private val schedule: SignalSchedule
        get() = (application as BybbApplication).signals

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        SignalNotifications.createChannels(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val quiet = intent?.getBooleanExtra(EXTRA_QUIET, false) == true
        if (!quiet) {
            val notification = lastShown ?: SignalNotifications.placeholder(this)
            if (!showForeground(notification)) {
                stopSelf()
                return START_STICKY
            }
        }
        val action = intent?.action
        val extend = action == SignalNotifications.ACTION_EXTEND
        val skip = action == SignalNotifications.ACTION_SKIP
        if (extend || skip) {
            activeActions++
            scope.launch {
                try {
                    actionMutex.withLock {
                        val app = application as BybbApplication
                        if (!app.awaitDatabase()) return@withLock
                        val workout = app.workouts.running.first()
                        if (workout != null) {
                            if (extend) {
                                app.workouts.extendRest(workout.id)
                            } else {
                                app.workouts.skipRest(workout.id)
                            }
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    // One try only; the workout may have ended in between.
                } finally {
                    activeActions--
                    if (activeActions == 0) {
                        restartLoop()
                    }
                }
            }
        } else {
            restartLoop()
        }
        return if (quiet) START_NOT_STICKY else START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        loopJob = null
        super.onDestroy()
    }

    private fun showForeground(notification: Notification): Boolean =
        try {
            ServiceCompat.startForeground(
                this,
                SignalNotifications.PROGRESS_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,
            )
            true
        } catch (_: IllegalStateException) {
            false
        } catch (_: SecurityException) {
            false
        }

    private fun restartLoop() {
        loopJob?.cancel()
        loopJob = scope.launch {
            val appForOpen = application as BybbApplication
            if (!appForOpen.awaitDatabase()) {
                stopWhenIdle()
                return@launch
            }
            library = try {
                val app = application as BybbApplication
                ExerciseLibrary(app.exercises.own.first())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                ExerciseLibrary()
            }
            launch {
                retryOnFailure { succeeded ->
                    val app = application as BybbApplication
                    app.exercises.own.collect { own ->
                        library = ExerciseLibrary(own)
                        succeeded()
                    }
                }
            }
            retryOnFailure { succeeded ->
                val app = application as BybbApplication
                combine(
                    app.workouts.running,
                    app.settings.settings,
                    app.settings.notifications,
                ) { workout, settings, notifications ->
                    Triple(workout, settings, notifications)
                }.collectLatest { (workout, settings, notifications) ->
                    val duringWorkoutOn = workout?.let {
                        duringWorkoutAllowed(notifications, it.notifyDuring)
                    } ?: notifications.duringWorkoutOn
                    if (workout == null || (!duringWorkoutOn && !app.activityStarted)) {
                        SignalAlarms.cancelAll(this@SignalService)
                        schedule.forgetWorkout()
                        if (!duringWorkoutOn) {
                            lastShown = null
                            SignalNotifications.cancelAlert(this@SignalService)
                            ServiceCompat.stopForeground(
                                this@SignalService,
                                ServiceCompat.STOP_FOREGROUND_REMOVE,
                            )
                        }
                        stopWhenIdle()
                        succeeded()
                        return@collectLatest
                    }
                    if (!duringWorkoutOn) {
                        SignalAlarms.cancelAll(this@SignalService)
                        ServiceCompat.stopForeground(
                            this@SignalService,
                            ServiceCompat.STOP_FOREGROUND_REMOVE,
                        )
                        runWorkout(app, workout, settings, duringWorkoutOn = false)
                        succeeded()
                        return@collectLatest
                    }
                    if (schedule.trackNewRestOrTimer(workout, Clock.System.now())) {
                        SignalNotifications.cancelAlert(this@SignalService)
                    }
                    runWorkout(app, workout, settings, duringWorkoutOn = true)
                    succeeded()
                }
            }
        }
    }

    private suspend fun runWorkout(
        app: BybbApplication,
        workout: Workout,
        settings: AppSettings,
        duringWorkoutOn: Boolean,
    ) {
        while (true) {
            val now = Clock.System.now()
            if (duringWorkoutOn) {
                val wanted = workout.currentSignals()
                    .filter { it.at >= now - SIGNAL_ALARM_LATE_LIMIT }
                    .filterNot { schedule.wasFired(it) }
                SignalAlarms.replace(this, wanted, now)
            } else {
                SignalAlarms.cancelAll(this)
            }
            val signal = schedule.next(workout, now) ?: break
            val item = signal.itemId?.let { id -> workout.items.firstOrNull { it.id == id } }
            if (duringWorkoutOn) {
                val progress = SignalNotifications.progress(
                    this,
                    library,
                    workout,
                    signal,
                    item,
                    settings.extendSeconds,
                )
                lastShown = progress
                showForeground(progress)
            }
            val leftMillis = (signal.at - now).inWholeMilliseconds
            val lock = if (signalWake(signal.at, now) == SignalWake.WAKE_LOCK) {
                acquireWakeLock(leftMillis.coerceAtLeast(0L) + WAKE_LOCK_EXTRA_MILLIS)
            } else {
                null
            }
            try {
                awaitSignal(signal)
                val firedAt = Clock.System.now()
                if (!schedule.isLate(signal, firedAt) && schedule.claimFired(signal)) {
                    fireSignal(
                        context = this,
                        app = app,
                        workout = workout,
                        signal = signal,
                        item = item,
                        library = library,
                        weightUnit = settings.weightUnit,
                        duringWorkoutOn = duringWorkoutOn,
                    )
                }
            } finally {
                releaseWakeLock(lock)
            }
        }
        stopWhenIdle()
    }

    private fun stopWhenIdle() {
        if (activeActions > 0) return
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelfResult(lastStartId)
        loopJob?.cancel()
    }

    private suspend fun awaitSignal(signal: WorkoutSignal) {
        while (true) {
            if (schedule.wasFired(signal)) return
            val left = signal.at - Clock.System.now()
            if (left <= Duration.ZERO) return
            // Wake every half minute to read the clock again, because a delay
            // does not count the time the phone slept; also stop at once when
            // the alarm receiver claims this signal.
            val step = minOf(left.inWholeMilliseconds.coerceAtLeast(1L), AWAIT_STEP_MILLIS)
            withTimeoutOrNull(step) {
                schedule.firedSignals.first { signal in it }
            }
        }
    }

    private fun acquireWakeLock(timeoutMillis: Long): PowerManager.WakeLock? {
        val power = getSystemService(PowerManager::class.java) ?: return null
        val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
        lock.setReferenceCounted(false)
        return try {
            lock.acquire(timeoutMillis)
            lock
        } catch (_: SecurityException) {
            null
        }
    }

    private fun releaseWakeLock(lock: PowerManager.WakeLock?) {
        if (lock != null && lock.isHeld) {
            try {
                lock.release()
            } catch (_: RuntimeException) {
                // Already released by its timeout.
            }
        }
    }

    companion object {
        const val EXTRA_QUIET = "quiet"

        private const val WAKE_LOCK_TAG = "bybb:signal"
        private const val WAKE_LOCK_EXTRA_MILLIS = 10_000L
        private const val AWAIT_STEP_MILLIS = 30_000L
    }
}
