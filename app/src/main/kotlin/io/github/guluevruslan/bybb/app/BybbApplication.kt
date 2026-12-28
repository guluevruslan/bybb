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
import io.github.guluevruslan.bybb.data.cleanUpDatabaseCopies
import io.github.guluevruslan.bybb.data.isNoSpaceFailure
import io.github.guluevruslan.bybb.data.openDatabase
import io.github.guluevruslan.bybb.data.openSnapshotFile
import io.github.guluevruslan.bybb.data.retry.retryOnFailure
import io.github.guluevruslan.bybb.data.trainingDaysRule
import io.github.guluevruslan.bybb.data.withOpenedDatabase
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import java.io.File
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** State of the database opening at the start of the app. */
sealed interface AppStartState {
    /** The database is being opened off the main thread. */
    data object Loading : AppStartState

    /** The database is open and the repositories are ready. */
    data object Ready : AppStartState

    /** The database could not be opened; [noSpace] tells whether the disk is full. */
    data class Failed(val noSpace: Boolean) : AppStartState
}

class BybbApplication : Application() {
    private class Components(
        val programs: ProgramRepository,
        val exercises: ExerciseRepository,
        val workouts: WorkoutRepository,
        val settings: SettingRepository,
        val body: BodyRepository,
        val food: FoodRepository,
        val intakes: IntakeRepository,
        val norms: NormRepository,
        val backups: BackupRepository,
        val reminders: Reminders,
        val intakeReminders: IntakeReminders,
    )

    private val openMutex = Mutex()
    private val startStateFlow = MutableStateFlow<AppStartState>(AppStartState.Loading)

    /** The opening state observed by the activity and by receivers. */
    val startState: StateFlow<AppStartState> = startStateFlow.asStateFlow()

    @Volatile
    private var components: Components? = null

    private var collectorsStarted = false

    private fun ready(): Components = components ?: error("The database is not open yet")

    val programs: ProgramRepository get() = ready().programs

    val exercises: ExerciseRepository get() = ready().exercises

    val workouts: WorkoutRepository get() = ready().workouts

    val settings: SettingRepository get() = ready().settings

    /** The app lock state of the whole process, not in the saved instance state. */
    val lock: LockState by lazy { LockState(this) }

    val body: BodyRepository get() = ready().body

    val food: FoodRepository get() = ready().food

    val intakes: IntakeRepository get() = ready().intakes

    val norms: NormRepository get() = ready().norms

    val backups: BackupRepository get() = ready().backups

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

    val reminders: Reminders get() = ready().reminders

    val intakeReminders: IntakeReminders get() = ready().intakeReminders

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
        openDatabaseInBackground()
    }

    /** Starts the database opening again after the start screen showed a failure. */
    fun retryDatabaseOpen() {
        if (startStateFlow.value is AppStartState.Loading) return
        startStateFlow.value = AppStartState.Loading
        openDatabaseInBackground()
    }

    /**
     * Waits for the same opening of the database that the start screen waits for.
     * Returns false when the opening failed, so a receiver or the signal service
     * gives up quietly.
     */
    suspend fun awaitDatabase(): Boolean =
        startState.first { it !is AppStartState.Loading } is AppStartState.Ready

    private fun openDatabaseInBackground() {
        scope.launch {
            openMutex.withLock {
                if (components != null) {
                    startStateFlow.value = AppStartState.Ready
                    return@withLock
                }
                startStateFlow.value = AppStartState.Loading
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        withOpenedDatabase(
                            open = { openDatabase(this@BybbApplication) },
                        ) { database ->
                            // Open the file, run the migration and check the schema on this thread.
                            database.settingDao().value("")
                            val path = getDatabasePath("bybb.db").absolutePath
                            val folder = File(path).absoluteFile.parentFile ?: filesDir
                            try {
                                cleanUpDatabaseCopies(
                                    database = database,
                                    path = path,
                                    files = JcaBackupFiles(folder),
                                    today = todayDate(),
                                )
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                // Cleaning up old copies must not stop the app from opening.
                            }
                            createComponents(database)
                        }
                    }
                }
                result.fold(
                    onSuccess = { created ->
                        components = created
                        startStateFlow.value = AppStartState.Ready
                        startCollectorsOnce()
                    },
                    onFailure = { error ->
                        startStateFlow.value = AppStartState.Failed(
                            noSpace = isNoSpaceFailure(error),
                        )
                    },
                )
            }
        }
    }

    private fun createComponents(database: BybbDatabase): Components {
        val programs = ProgramRepository(database)
        val exercises = ExerciseRepository(database)
        val workouts = WorkoutRepository(database)
        val settings = SettingRepository(database)
        val body = BodyRepository(database) { todayDate() }
        val food = FoodRepository(
            database,
            today = { todayDate() },
            trainingDays = { trainingDays() },
        )
        val intakes = IntakeRepository(database)
        val norms = NormRepository(
            database,
            today = { todayDate() },
            trainingDays = { trainingDays() },
        )
        val backups = BackupRepository(
            database = database,
            crypto = JcaBackupCrypto(),
            files = JcaBackupFiles(File(cacheDir, "backup")),
            now = { Clock.System.now().toEpochMilliseconds() },
            openSnapshot = { path -> openSnapshotFile(this, path) },
            dispatcher = Dispatchers.IO,
        )
        return Components(
            programs = programs,
            exercises = exercises,
            workouts = workouts,
            settings = settings,
            body = body,
            food = food,
            intakes = intakes,
            norms = norms,
            backups = backups,
            reminders = Reminders(this),
            intakeReminders = IntakeReminders(this),
        )
    }

    @OptIn(FlowPreview::class)
    private fun startCollectorsOnce() {
        if (collectorsStarted) return
        collectorsStarted = true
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
