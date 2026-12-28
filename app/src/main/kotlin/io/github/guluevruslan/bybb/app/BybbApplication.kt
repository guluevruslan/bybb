package io.github.guluevruslan.bybb.app

import android.app.Application
import io.github.guluevruslan.bybb.app.lock.LockState
import io.github.guluevruslan.bybb.app.reminder.IntakeReminders
import io.github.guluevruslan.bybb.app.reminder.ReminderNotifications
import io.github.guluevruslan.bybb.app.reminder.Reminders
import io.github.guluevruslan.bybb.app.signal.SignalFileStore
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.app.signal.SignalSchedule
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.FoodRepository
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NormRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.backup.BackupRepository
import io.github.guluevruslan.bybb.data.backup.JcaBackupCrypto
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles
import io.github.guluevruslan.bybb.data.openDatabase
import io.github.guluevruslan.bybb.data.openSnapshotFile
import io.github.guluevruslan.bybb.data.retry.retryOnFailure
import io.github.guluevruslan.bybb.data.trainingDaysRule
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import java.io.File
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

class BybbApplication : Application() {
    private val database: BybbDatabase by lazy { openDatabase(this) }

    val programs: ProgramRepository by lazy { ProgramRepository(database) }

    val exercises: ExerciseRepository by lazy { ExerciseRepository(database) }

    val workouts: WorkoutRepository by lazy { WorkoutRepository(database) }

    val settings: SettingRepository by lazy { SettingRepository(database) }

    /** The app lock state of the whole process, not in the saved instance state. */
    val lock: LockState by lazy { LockState(this) }

    val body: BodyRepository by lazy {
        BodyRepository(database) {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        }
    }

    val food: FoodRepository by lazy {
        FoodRepository(database, today = { todayDate() }, trainingDays = { trainingDays() })
    }

    val intakes: IntakeRepository by lazy { IntakeRepository(database) }

    val norms: NormRepository by lazy {
        NormRepository(database, today = { todayDate() }, trainingDays = { trainingDays() })
    }

    val backups: BackupRepository by lazy {
        BackupRepository(
            database = database,
            crypto = JcaBackupCrypto(),
            files = JcaBackupFiles(File(cacheDir, "backup")),
            now = { Clock.System.now().toEpochMilliseconds() },
            openSnapshot = { path -> openSnapshotFile(this, path) },
            dispatcher = Dispatchers.IO,
        )
    }

    internal fun todayDate(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    /**
     * A training day has a planned workout in the calendar, a finished workout or the
     * start day of the running workout. A day removed from the plan by hand is not a
     * training day.
     */
    private suspend fun trainingDays(): (LocalDate) -> Boolean =
        trainingDaysRule(
            today = todayDate(),
            programs = programs.programs.first(),
            history = workouts.history.first(),
            running = workouts.running.first(),
        )

    /** The process scope used by reminder broadcasts and flows. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Prepared bytes of a backup save whose system window is open in this process,
     * so that an activity recreated during the window still writes the file. Null
     * after a real process death, when only a document that stayed empty is removed.
     */
    @Volatile
    var pendingBackupSave: ByteArray? = null

    /**
     * Results of restores that ended while no screen was waiting for them, so
     * that the new activity after a recreation still shows the end message.
     */
    val restoreOrphans = Channel<BackupOrphan>(Channel.UNLIMITED)

    val reminders: Reminders by lazy { Reminders(this) }

    val intakeReminders: IntakeReminders by lazy { IntakeReminders(this) }

    /** One schedule for the whole process, so a signal fires once across service restarts. */
    val signals: SignalSchedule by lazy {
        SignalSchedule(store = SignalFileStore(File(filesDir, SIGNAL_DELIVERED_FILE)))
    }

    @Volatile
    var activityStarted: Boolean = false
        private set

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        AppLanguage.applyDefaultLocale(this)
        SignalNotifications.createChannels(this)
        runCatching { JcaBackupFiles.clearFolder(File(cacheDir, "backup")) }
        scope.launch {
            retryOnFailure { succeeded ->
                combine(
                    programs.programs,
                    settings.notifications,
                ) { programList, _ -> programList }.collect {
                    reminders.check()
                    succeeded()
                }
            }
        }
        scope.launch {
            retryOnFailure { succeeded ->
                val today = todayDate()
                combine(
                    intakes.items,
                    intakes.records(
                        today.minus(DatePeriod(days = 1)),
                        today.plus(DatePeriod(years = 1)),
                    ),
                    settings.intakeReminders,
                    settings.notifications.map { it.exactTime }.distinctUntilChanged(),
                ) { _, _, _, _ -> Unit }
                    .debounce(INTAKE_CHECK_DEBOUNCE_MILLIS)
                    .collect {
                        intakeReminders.check()
                        succeeded()
                    }
            }
        }
        scope.launch {
            retryOnFailure { succeeded ->
                workouts.running.collect { workout ->
                    val programId = workout?.programId
                    if (programId != null) {
                        ReminderNotifications.cancel(this@BybbApplication, programId)
                    }
                    succeeded()
                }
            }
        }
        scope.launch {
            retryOnFailure { succeeded ->
                combine(
                    programs.programs,
                    workouts.history,
                    workouts.running,
                ) { _, _, _ -> Unit }.collect {
                    norms.freezePastDays()
                    succeeded()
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

    private companion object {
        const val INTAKE_CHECK_DEBOUNCE_MILLIS = 500L
        const val SIGNAL_DELIVERED_FILE = "delivered_signals.txt"
    }
}
