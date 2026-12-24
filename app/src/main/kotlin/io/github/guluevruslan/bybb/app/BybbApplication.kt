package io.github.guluevruslan.bybb.app

import android.app.Application
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.app.signal.SignalSchedule
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.openDatabase

class BybbApplication : Application() {
    private val database: BybbDatabase by lazy { openDatabase(this) }

    val programs: ProgramRepository by lazy { ProgramRepository(database) }

    val exercises: ExerciseRepository by lazy { ExerciseRepository(database) }

    val workouts: WorkoutRepository by lazy { WorkoutRepository(database) }

    val settings: SettingRepository by lazy { SettingRepository(database) }

    /** One schedule for the whole process, so a signal fires once across service restarts. */
    val signals = SignalSchedule()

    @Volatile
    var activityStarted: Boolean = false
        private set

    override fun onCreate() {
        super.onCreate()
        SignalNotifications.createChannels(this)
    }

    fun onActivityStarted() {
        activityStarted = true
        SignalNotifications.cancelAlert(this)
    }

    fun onActivityStopped() {
        activityStarted = false
    }
}
