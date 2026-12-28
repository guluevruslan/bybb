package io.github.guluevruslan.bybb.ui.testing

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlin.time.Instant

internal class FakeActions(
    val flow: MutableStateFlow<List<Program>>,
) : ProgramActions {
    var stored: List<Program> = flow.value
        private set

    val created = mutableListOf<NewProgram>()
    var createCalls = 0
    var createGate: CompletableDeferred<Unit>? = null
    var createError: Exception? = null
    var deferCreateEmit = false
    var pendingCreateProgram: Program? = null

    var changeCalls = 0
    var changeGate: CompletableDeferred<Unit>? = null
    var changeError: Exception? = null
    val changes = mutableListOf<Pair<String, List<ProgramItem>>>()
    var deferDelivery = false

    data class ProgramChangeCall(
        val name: String,
        val color: ProgramColor,
        val items: List<ProgramItem>,
    )

    var programChangeCalls = 0
    var programChangeGate: CompletableDeferred<Unit>? = null
    var programChangeError: Exception? = null
    val programChanges = mutableListOf<ProgramChangeCall>()

    var copyCalls = 0
    var copyError: Exception? = null
    var deferCopyEmit = false
    var pendingCopyProgram: Program? = null
    var lastCopyName: String? = null

    var deleteCalls = 0
    var deleteError: Exception? = null

    private var nextId = 0

    private fun newId(prefix: String): String = "$prefix-${nextId++}"

    private fun publish() {
        if (!deferDelivery) flow.value = stored
    }

    fun deliverStored() {
        flow.value = stored
    }

    fun replaceStored(programs: List<Program>) {
        stored = programs
        flow.value = stored
    }

    override suspend fun create(new: NewProgram): String {
        createCalls += 1
        val id = new.id ?: newId("new")
        val program = Program(
            id = id,
            name = new.name,
            color = new.color,
            schedule = new.schedule,
            items = new.items,
            lastWorkout = null,
            notifyDuring = new.notifyDuring,
            figure = new.figure,
        )
        createGate?.await()
        createError?.let { throw it }
        if (stored.any { it.id == id } || flow.value.any { it.id == id }) return id
        created += new.copy(id = id)
        stored = stored + program
        if (deferCreateEmit) {
            pendingCreateProgram = program
        } else {
            publish()
        }
        return id
    }

    override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) {
        changeCalls += 1
        changeGate?.await()
        changeError?.let { throw it }
        val program = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        val items = change(program.items)
        changes += id to items
        stored = stored.map { if (it.id == id) it.copy(items = items) else it }
        publish()
    }

    override suspend fun change(
        id: String,
        name: String,
        color: ProgramColor,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        programChangeCalls += 1
        programChangeGate?.await()
        programChangeError?.let { throw it }
        val program = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        val items = change(program.items)
        programChanges += ProgramChangeCall(name, color, items)
        stored = stored.map {
            if (it.id == id) it.copy(name = name, color = color, items = items) else it
        }
        publish()
    }

    val figures = mutableListOf<Pair<String, String?>>()

    override suspend fun setFigure(id: String, figure: String?) {
        val program = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        figures += id to figure
        stored = stored.map { if (it.id == id) it.copy(figure = figure) else it }
        publish()
    }

    var scheduleCalls = 0
    var scheduleGate: CompletableDeferred<Unit>? = null
    var scheduleError: Exception? = null
    var deferScheduleDelivery = false
    val schedules = mutableListOf<Pair<String, Schedule?>>()

    override suspend fun setSchedule(id: String, schedule: Schedule?) {
        scheduleCalls += 1
        scheduleGate?.await()
        scheduleError?.let { throw it }
        val program = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        schedules += id to schedule
        stored = stored.map { if (it.id == id) it.copy(schedule = schedule) else it }
        if (!deferScheduleDelivery) publish()
    }

    var notifyCalls = 0
    val notifies = mutableListOf<Pair<String, Boolean?>>()

    override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) {
        notifyCalls += 1
        val program = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        notifies += id to notifyDuring
        stored = stored.map { if (it.id == id) it.copy(notifyDuring = notifyDuring) else it }
        publish()
    }

    override suspend fun copy(id: String, name: String): String {
        copyCalls += 1
        lastCopyName = name
        copyError?.let { throw it }
        val source = stored.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Program $id does not exist")
        val copyId = newId("copy")
        val copy = source.copy(
            id = copyId,
            name = name,
            items = source.items.mapIndexed { index, item ->
                item.copy(id = "$copyId-item-$index")
            },
        )
        stored = stored + copy
        if (deferCopyEmit) {
            pendingCopyProgram = copy
        } else {
            publish()
        }
        return copyId
    }

    override suspend fun delete(id: String) {
        deleteCalls += 1
        deleteError?.let { throw it }
        stored = stored.filterNot { it.id == id }
        publish()
    }

    override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
        error("Not used")
    }

    override suspend fun restoreDay(programId: String, day: LocalDate) {
        error("Not used")
    }
}

internal class FakeExercises(
    val flow: MutableStateFlow<List<CatalogExercise>> = MutableStateFlow(emptyList()),
) {
    var createCalls = 0
    var createGate: CompletableDeferred<Unit>? = null
    var createError: Exception? = null
    var deferEmit = false
    val created = mutableListOf<NewExercise>()
    var lastId: String? = null
    private var pending: CatalogExercise? = null
    private var next = 0

    suspend fun create(new: NewExercise): String {
        createCalls += 1
        createGate?.await()
        createError?.let { throw it }
        created += new
        val id = "own:new${next++}"
        lastId = id
        val activity = new.section == CatalogSection.ACTIVITY
        val entry = CatalogExercise(
            id = id,
            section = new.section,
            group = if (activity) null else new.group,
            kind = if (activity) SetKind.TIME else new.kind,
            equipment = Equipment.NONE,
            move = new.move ?: "none",
            nameEn = new.name,
            nameRu = new.name,
            synonyms = emptyList(),
            own = true,
            color = new.color,
        )
        if (deferEmit) {
            pending = entry
        } else {
            flow.value = listOf(entry) + flow.value
        }
        return id
    }

    fun deliver() {
        val entry = pending ?: return
        pending = null
        flow.value = listOf(entry) + flow.value
    }
}

internal class FakeWorkoutActions(
    val workoutFlow: MutableStateFlow<Workout?> = MutableStateFlow(null),
    val notesFlow: MutableStateFlow<Map<String, String>> = MutableStateFlow(emptyMap()),
) : WorkoutActions {
    var startCalls = 0
    var startGate: CompletableDeferred<Unit>? = null
    var startError: Exception? = null
    var startId = "w1"
    var deferStartEmit = false
    var startedProgram: String? = null
    var newWorkout: ((String, String) -> Workout)? = null

    var now: Instant = Instant.parse("2026-12-24T18:24:00Z")
    var deferEmits = false
    private var pending: Workout? = null
    private var nextSet = 0

    private fun current(): Workout? = pending ?: workoutFlow.value

    private fun publish(workout: Workout?) {
        if (deferEmits) {
            pending = workout
        } else {
            pending = null
            workoutFlow.value = workout
        }
    }

    fun deliver() {
        val value = pending ?: return
        pending = null
        workoutFlow.value = value
    }

    override suspend fun start(programId: String): String {
        startCalls += 1
        startGate?.await()
        startError?.let { throw it }
        startedProgram = programId
        if (!deferStartEmit) {
            workoutFlow.value = newWorkout?.invoke(startId, programId) ?: Workout(
                id = startId,
                programId = programId,
                name = "Ноги",
                color = ProgramColor.MAIN.first(),
                startedAt = Instant.parse("2026-12-24T18:00:00Z"),
                note = "",
                rest = RestTimer(),
                items = emptyList(),
            )
        }
        return startId
    }

    var finishCalls = 0
    var finishGate: CompletableDeferred<Unit>? = null
    var finishError: Exception? = null
    var finishedWorkout: Workout? = null
    val finishedFlow = MutableStateFlow<FinishedWorkout?>(null)
    val bestFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    var clearBeforeFinishGate = false
    val callOrder = mutableListOf<String>()

    fun finishedWorkout(id: String): Flow<FinishedWorkout?> =
        finishedFlow.map { finished -> finished?.takeIf { it.id == id } }

    fun bestBefore(id: String): Flow<Map<String, Int>> = bestFlow

    override suspend fun finish(id: String) {
        finishCalls += 1
        val running = current()?.takeIf { it.id == id }
        if (clearBeforeFinishGate && running != null) {
            pending = null
            workoutFlow.value = null
        }
        finishGate?.await()
        finishError?.let { throw it }
        if (running != null) {
            val items = running.items.map { item ->
                val timer = item.timer
                if (timer != null) {
                    val values = timer.values(now)
                    val updatedTimer = item.copy(timer = null)
                    if (values != null) {
                        val set = WorkoutSet("set-${nextSet++}", normalized(timer.kind, values), timer.warmUp)
                        updatedTimer.copy(sets = item.sets + set, done = false)
                    } else {
                        updatedTimer
                    }
                } else {
                    val paused = item.activity.pause(now)
                    val seconds = paused.accumulatedSeconds.coerceIn(0, SetValues.MAX_SECONDS)
                    if (seconds >= 1) {
                        val existing = item.sets.firstOrNull()
                        val setId = existing?.id ?: "set-${nextSet++}"
                        val set = WorkoutSet(setId, SetValues(seconds = seconds), warmUp = false)
                        val sets = if (existing != null) {
                            item.sets.map { if (it.id == existing.id) set else it }
                        } else {
                            item.sets + set
                        }
                        item.copy(sets = sets, done = true, activity = ActivityTimer(seconds, null))
                    } else {
                        item
                    }
                }
            }
            finishedWorkout = running.copy(items = items)
            finishedFlow.value = FinishedWorkout(
                id = running.id,
                programId = running.programId,
                name = running.name,
                color = running.color,
                startedAt = running.startedAt,
                finishedAt = maxOf(now, running.startedAt),
                offset = UtcOffset(seconds = 10_800),
                note = running.note,
                items = items,
            )
            pending = null
            workoutFlow.value = null
        }
        callOrder += "finish"
    }

    var cancelCalls = 0
    var cancelGate: CompletableDeferred<Unit>? = null
    var cancelError: Exception? = null

    override suspend fun cancel(id: String) {
        cancelCalls += 1
        cancelGate?.await()
        cancelError?.let { throw it }
        if (workoutFlow.value?.id == id) {
            pending = null
            workoutFlow.value = null
        }
    }

    var logCalls = 0
    var logGate: CompletableDeferred<Unit>? = null
    var logError: Exception? = null

    override suspend fun logSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String {
        logCalls += 1
        logGate?.await()
        logError?.let { throw it }
        callOrder += "logSet"
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        val setId = "set-${nextSet++}"
        val set = WorkoutSet(id = setId, values = normalized(kind, values), warmUp = warmUp)
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(sets = it.sets + set, done = false) else it
                },
                rest = RestTimer().start(now, item.restSeconds ?: 0),
            ),
        )
        return setId
    }

    var correctCalls = 0
    var correctGate: CompletableDeferred<Unit>? = null
    var correctError: Exception? = null

    override suspend fun correctSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) {
        correctCalls += 1
        correctGate?.await()
        correctError?.let { throw it }
        callOrder += "correct"
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        var found = false
        val items = workout.items.map { item ->
            val sets = item.sets.map { set ->
                if (set.id == setId) {
                    found = true
                    set.copy(values = normalized(kind, values), warmUp = warmUp)
                } else {
                    set
                }
            }
            if (sets != item.sets) {
                item.copy(
                    sets = sets,
                    done = if (sets.any { !it.warmUp }) item.done else false,
                )
            } else {
                item
            }
        }
        if (!found) throw IllegalArgumentException("No set $setId")
        publish(workout.copy(items = items))
    }

    var doneCalls = 0
    var doneGate: CompletableDeferred<Unit>? = null
    var doneError: Exception? = null

    override suspend fun setDone(itemId: String, done: Boolean) {
        doneCalls += 1
        doneGate?.await()
        doneError?.let { throw it }
        callOrder += "done"
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (done && item.sets.none { !it.warmUp }) {
            throw IllegalArgumentException("No working sets")
        }
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(done = done) else it
                },
            ),
        )
    }

    var extendCalls = 0
    var extendError: Exception? = null
    var extendSeconds: Int = RestTimer.DEFAULT_EXTEND_SECONDS

    override suspend fun extendRest(workoutId: String) {
        extendCalls += 1
        extendError?.let { throw it }
        val workout = current()?.takeIf { it.id == workoutId }
            ?: throw IllegalArgumentException("No running workout $workoutId")
        val rest = workout.rest
        val endsAt = rest.endsAt
        if (endsAt != null && rest.isRunning(now)) {
            publish(workout.copy(rest = rest.extend(extendSeconds)))
        }
    }

    var skipCalls = 0
    var skipError: Exception? = null

    override suspend fun skipRest(workoutId: String) {
        skipCalls += 1
        skipError?.let { throw it }
        callOrder += "skipRest"
        val workout = current()?.takeIf { it.id == workoutId }
            ?: throw IllegalArgumentException("No running workout $workoutId")
        publish(workout.copy(rest = RestTimer(null)))
    }

    var deleteCalls = 0
    var deleteGate: CompletableDeferred<Unit>? = null
    var deleteError: Exception? = null

    override suspend fun deleteSet(setId: String) {
        deleteCalls += 1
        deleteGate?.await()
        deleteError?.let { throw it }
        callOrder += "delete"
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val lastId = workout.items.asReversed().firstNotNullOfOrNull { it.sets.lastOrNull() }?.id
        var found = false
        val items = workout.items.map { item ->
            val sets = item.sets.filterNot { it.id == setId }
            if (sets.size != item.sets.size) found = true
            if (sets != item.sets) {
                item.copy(sets = sets, done = if (sets.any { !it.warmUp }) item.done else false)
            } else {
                item
            }
        }
        if (!found) throw IllegalArgumentException("No set $setId")
        val rest = if (lastId == setId) RestTimer(null) else workout.rest
        publish(workout.copy(items = items, rest = rest))
    }

    var startTimerCalls = 0
    var startTimerGate: CompletableDeferred<Unit>? = null
    var startTimerError: Exception? = null

    override suspend fun startTimer(
        itemId: String,
        goalSeconds: Int,
        meters: Int?,
        warmUp: Boolean,
    ) {
        startTimerCalls += 1
        startTimerGate?.await()
        startTimerError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer != null) return
        val timer = SetTimer.start(
            now = now,
            prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
            goalSeconds = goalSeconds,
            meters = meters,
            warmUp = warmUp,
        )
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(timer = timer) else it
                },
                rest = RestTimer(null),
            ),
        )
    }

    var skipPrepCalls = 0
    var skipPrepGate: CompletableDeferred<Unit>? = null
    var skipPrepError: Exception? = null

    override suspend fun skipTimerPrep(itemId: String) {
        skipPrepCalls += 1
        skipPrepGate?.await()
        skipPrepError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        val timer = item.timer ?: return
        val skipped = timer.skipPrep(now)
        if (skipped != timer) {
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(timer = skipped) else it
                    },
                ),
            )
        }
    }

    var cancelTimerCalls = 0
    var cancelTimerGate: CompletableDeferred<Unit>? = null
    var cancelTimerError: Exception? = null

    override suspend fun cancelTimer(itemId: String) {
        cancelTimerCalls += 1
        cancelTimerGate?.await()
        cancelTimerError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer == null) return
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(timer = null) else it
                },
            ),
        )
    }

    var stopTimerCalls = 0
    var stopTimerGate: CompletableDeferred<Unit>? = null
    var stopTimerError: Exception? = null

    override suspend fun stopTimer(itemId: String): WorkoutSet? {
        stopTimerCalls += 1
        stopTimerGate?.await()
        stopTimerError?.let { throw it }
        callOrder += "stop"
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        val timer = item.timer ?: return null
        val values = timer.values(now) ?: return null
        val setId = "set-${nextSet++}"
        val set = WorkoutSet(
            id = setId,
            values = normalized(timer.kind, values),
            warmUp = timer.warmUp,
        )
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) {
                        it.copy(sets = it.sets + set, done = false, timer = null)
                    } else {
                        it
                    }
                },
                rest = RestTimer().start(now, item.restSeconds ?: 0),
            ),
        )
        return set
    }

    var setPrepCalls = 0
    var setPrepGate: CompletableDeferred<Unit>? = null
    var setPrepError: Exception? = null
    val savedPreps = mutableListOf<Pair<String, Int>>()

    override suspend fun setPrep(itemId: String, seconds: Int) {
        setPrepCalls += 1
        setPrepGate?.await()
        setPrepError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        savedPreps += itemId to seconds
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(prepSeconds = seconds) else it
                },
            ),
        )
    }

    var noteCalls = 0
    var noteGate: CompletableDeferred<Unit>? = null
    var noteError: Exception? = null
    val savedNotes = mutableListOf<Pair<String, String>>()

    override suspend fun setExerciseNote(exerciseId: String, note: String) {
        noteCalls += 1
        noteGate?.await()
        noteError?.let { throw it }
        savedNotes += exerciseId to note
        val map = notesFlow.value.toMutableMap()
        if (note.isBlank()) map.remove(exerciseId) else map[exerciseId] = note
        notesFlow.value = map
    }

    var startActivityCalls = 0
    var startActivityGate: CompletableDeferred<Unit>? = null
    var startActivityError: Exception? = null

    override suspend fun startActivity(itemId: String) {
        startActivityCalls += 1
        startActivityGate?.await()
        startActivityError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
        if (item.activity.isRunning) return
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) {
                        it.copy(activity = it.activity.start(now), done = false)
                    } else {
                        it
                    }
                },
                rest = RestTimer(null),
            ),
        )
    }

    var pauseActivityCalls = 0
    var pauseActivityGate: CompletableDeferred<Unit>? = null
    var pauseActivityError: Exception? = null

    override suspend fun pauseActivity(itemId: String) {
        pauseActivityCalls += 1
        pauseActivityGate?.await()
        pauseActivityError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) {
                        it.copy(activity = it.activity.pause(now))
                    } else {
                        it
                    }
                },
            ),
        )
    }

    var addActivityCalls = 0
    var addActivityGate: CompletableDeferred<Unit>? = null
    var addActivityError: Exception? = null
    val addedMinutes = mutableListOf<Pair<String, Int>>()

    override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
        addActivityCalls += 1
        addActivityGate?.await()
        addActivityError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
        addedMinutes += itemId to minutes
        val added = item.activity.addMinutes(minutes, now).let { timer ->
            timer.copy(accumulatedSeconds = minOf(timer.accumulatedSeconds, SetValues.MAX_SECONDS))
        }
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) it.copy(activity = added, done = false) else it
                },
            ),
        )
    }

    var logActivityCalls = 0
    var logActivityGate: CompletableDeferred<Unit>? = null
    var logActivityError: Exception? = null

    override suspend fun logActivity(itemId: String): WorkoutSet? {
        logActivityCalls += 1
        logActivityGate?.await()
        logActivityError?.let { throw it }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.timer != null) throw IllegalArgumentException("Item has a set timer")
        val paused = item.activity.pause(now)
        val seconds = paused.accumulatedSeconds.coerceIn(0, SetValues.MAX_SECONDS)
        if (seconds < 1) return null
        val existing = item.sets.firstOrNull()
        val setId = existing?.id ?: "set-${nextSet++}"
        val set = WorkoutSet(
            id = setId,
            values = SetValues(seconds = seconds),
            warmUp = false,
        )
        val sets = if (existing != null) {
            item.sets.map { if (it.id == existing.id) set else it }
        } else {
            item.sets + set
        }
        publish(
            workout.copy(
                items = workout.items.map {
                    if (it.id == itemId) {
                        it.copy(
                            activity = ActivityTimer(seconds, null),
                            sets = sets,
                            done = true,
                        )
                    } else {
                        it
                    }
                },
            ),
        )
        return set
    }

    private fun normalized(kind: SetKind, values: SetValues): SetValues = when (kind) {
        SetKind.WEIGHT_REPS -> SetValues(weightGrams = values.weightGrams, reps = values.reps)
        SetKind.REPS -> SetValues(reps = values.reps)
        SetKind.TIME -> SetValues(seconds = values.seconds)
        SetKind.DISTANCE_TIME -> SetValues(seconds = values.seconds, meters = values.meters)
    }

    override suspend fun setStart(workoutId: String, at: Instant) {
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        if (workout.id != workoutId) throw IllegalArgumentException("No running workout $workoutId")
        if (at > now) throw IllegalArgumentException("The start cannot be in the future")
        publish(workout.copy(startedAt = at))
    }

    override suspend fun addItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
    ): String = error("Not used")

    override suspend fun removeItem(itemId: String) {
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val item = workout.items.firstOrNull { it.id == itemId }
            ?: throw IllegalArgumentException("No item $itemId")
        if (item.sets.isNotEmpty()) throw IllegalStateException("Item has sets")
        publish(workout.copy(items = workout.items.filterNot { it.id == itemId }))
    }

    override suspend fun moveItem(itemId: String, toIndex: Int) {
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        val items = workout.items.toMutableList()
        val from = items.indexOfFirst { it.id == itemId }
        if (from < 0) throw IllegalArgumentException("No item $itemId")
        val item = items.removeAt(from)
        items.add(toIndex.coerceIn(0, items.size), item)
        publish(workout.copy(items = items))
    }

    val savedWorkoutNotes = mutableListOf<Pair<String, String>>()

    override suspend fun setNote(workoutId: String, note: String) {
        savedWorkoutNotes += workoutId to note
        val finished = finishedFlow.value
        if (finished?.id == workoutId) {
            finishedFlow.value = finished.copy(note = note.trim())
            return
        }
        val workout = current() ?: throw IllegalArgumentException("No running workout")
        if (workout.id != workoutId) throw IllegalArgumentException("No running workout $workoutId")
        publish(workout.copy(note = note.trim()))
    }

    var deleteFinishedCalls = 0
    var deleteFinishedGate: CompletableDeferred<Unit>? = null

    override suspend fun deleteFinished(id: String) {
        deleteFinishedCalls += 1
        deleteFinishedGate?.await()
        val finished = finishedFlow.value
        if (finished?.id == id) {
            finishedFlow.value = null
        }
    }

    override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) =
        error("Not used")

    override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
        error("Not used")

    override suspend fun addFinishedSet(
        itemId: String,
        kind: io.github.guluevruslan.bybb.core.model.SetKind,
        values: io.github.guluevruslan.bybb.core.model.SetValues,
        warmUp: Boolean,
    ): String = error("Not used")

    override suspend fun correctFinishedSet(
        setId: String,
        kind: io.github.guluevruslan.bybb.core.model.SetKind,
        values: io.github.guluevruslan.bybb.core.model.SetValues,
        warmUp: Boolean,
    ) = error("Not used")

    override suspend fun setFinishedActivity(itemId: String, seconds: Int) =
        error("Not used")

    override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
}

internal class NotificationSettingActions(
    val flow: MutableStateFlow<NotificationSettings>,
) : SettingActions {
    val calls = mutableListOf<String>()

    override suspend fun setRestSeconds(seconds: Int) = Unit
    override suspend fun setExtendSeconds(seconds: Int) = Unit
    override suspend fun setWeightStepGrams(grams: Int) = Unit
    override suspend fun setPrepSeconds(seconds: Int) = Unit
    override suspend fun setTheme(theme: ThemeChoice) = Unit
    override suspend fun setLanguage(language: LanguageChoice) = Unit
    override suspend fun setWeightUnit(unit: WeightUnit) = Unit

    override suspend fun setNotifyWorkouts(on: Boolean) {
        calls += "notify_workouts:$on"
        flow.value = flow.value.copy(workouts = on)
    }

    override suspend fun setNotifyWorkoutReminders(on: Boolean) {
        calls += "notify_workout_reminders:$on"
        flow.value = flow.value.copy(workoutReminders = on)
    }

    override suspend fun setNotifyDuringWorkout(on: Boolean) {
        calls += "notify_during_workout:$on"
        flow.value = flow.value.copy(duringWorkout = on)
    }

    override suspend fun setNotifyIntakes(on: Boolean) {
        calls += "notify_intakes:$on"
        flow.value = flow.value.copy(intakes = on)
    }

    override suspend fun setIntakeRemindersOn(on: Boolean) {
        calls += "intake_reminders:$on"
        flow.value = flow.value.copy(takeOn = on)
    }

    override suspend fun setIntakeReminderMode(mode: ReminderMode) {
        calls += "intake_reminder_mode:$mode"
        flow.value = flow.value.copy(mode = mode)
    }

    override suspend fun setCourseNoticesOn(on: Boolean) {
        calls += "intake_course:$on"
        flow.value = flow.value.copy(course = on)
    }

    override suspend fun setIntakeExactTime(on: Boolean) {
        calls += "intake_exact_time:$on"
        flow.value = flow.value.copy(exactTime = on)
    }
}
