package io.github.guluevruslan.bybb.app

import android.app.Application
import io.github.guluevruslan.bybb.app.reminder.ReminderNotifications
import io.github.guluevruslan.bybb.app.reminder.Reminders
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.app.signal.SignalSchedule
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.openDatabase
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class BybbApplication : Application() {
    private val database: BybbDatabase by lazy { openDatabase(this) }

    val programs: ProgramRepository by lazy { ProgramRepository(database) }

    val exercises: ExerciseRepository by lazy { ExerciseRepository(database) }

    val workouts: WorkoutRepository by lazy { WorkoutRepository(database) }

    val settings: SettingRepository by lazy { SettingRepository(database) }

    val body: BodyRepository by lazy {
        BodyRepository(database) {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        }
    }

    /** The process scope used by reminder broadcasts and flows. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val reminders: Reminders by lazy { Reminders(this) }

    /** One schedule for the whole process, so a signal fires once across service restarts. */
    val signals = SignalSchedule()

    @Volatile
    var activityStarted: Boolean = false
        private set

    override fun onCreate() {
        super.onCreate()
        AppLanguage.applyDefaultLocale(this)
        SignalNotifications.createChannels(this)
        scope.launch {
            programs.programs.collect {
                reminders.check()
            }
        }
        scope.launch {
            workouts.running.collect { workout ->
                val programId = workout?.programId
                if (programId != null) {
                    ReminderNotifications.cancel(this@BybbApplication, programId)
                }
            }
        }
    }

    fun onActivityStarted() {
        activityStarted = true
        SignalNotifications.cancelAlert(this)
    }

    fun onActivityStopped() {
        activityStarted = false
    }
}
