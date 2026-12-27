package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.datetime.LocalDate

@Composable
internal fun LogPage(
    draft: LogDraft,
    workout: Workout,
    item: WorkoutItem,
    entry: CatalogExercise,
    state: AppState,
    session: LogSession,
    logToken: Int,
    pending: PendingWorkout,
    localeLanguage: String,
    today: LocalDate,
    extendSeconds: Int,
    restBusy: BusyFlag,
    scope: CoroutineScope,
    writes: Mutex,
    writeRunner: WriteRunner,
    workoutActions: WorkoutActions,
    controller: LogController,
    saveChangesFailed: String,
    showMessage: (String) -> Unit,
    now: () -> Instant,
) {
    val itemId = item.id
    val exerciseId = item.exerciseId
    val kind = entry.kind
    val effectiveSets = pending.effective(item)
    val slots = buildLogSlots(
        logged = effectiveSets.map { set ->
            LoggedSlotItem(
                setId = set.id,
                text = setText(kind, set.values, unit = draft.unit),
                warmUp = set.warmUp,
            )
        },
        nextWorkingNumber = nextWorkingSetNumber(effectiveSets),
        correctingSetId = draft.correction?.setId,
    )
    val screenState = LogState(
        name = entry.name(localeLanguage),
        move = figureMove(entry.move),
        last = logLastText(kind, item.last, today, draft.unit),
        header = LogHeader(workout.name, workout.startedAt),
        slots = slots,
        draft = draft,
        canCorrect = effectiveSets.isNotEmpty(),
        note = session.noteText,
        rest = workout.rest,
        canFinish = effectiveSets.any { !it.warmUp },
        timer = item.timer,
        prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
        extendSeconds = extendSeconds,
        showWarmUp = showWarmUpButton(effectiveSets, draft),
    )
    val target = LogTarget(
        workoutId = workout.id,
        item = item,
        kind = kind,
        sets = effectiveSets,
    )
    LogEffects(
        draft = draft,
        logToken = logToken,
        exerciseId = exerciseId,
        session = session,
        state = state,
        scope = scope,
        writes = writes,
        workoutActions = workoutActions,
        saveChangesFailed = saveChangesFailed,
        showMessage = showMessage,
        controller = controller,
    )
    LogScreen(
        state = screenState,
        onBack = state::back,
        onCard = { state.openCardFromLog(exerciseId) },
        onDraft = { next ->
            if (state.log?.itemId == itemId) state.log = next
        },
        onLog = { controller.log(target) },
        onCorrect = { controller.correctLast(target) },
        onCorrectSet = { setId -> controller.correctSet(target, setId) },
        onNote = { text ->
            if (state.log?.itemId == itemId) {
                session.noteText = text
                session.noteEdited = true
                session.noteDirty = true
            }
        },
        onExtend = {
            val workoutId = workout.id
            writeRunner.launch(
                restBusy,
                write = { workoutActions.extendRest(workoutId) },
            )
        },
        onSkip = {
            val workoutId = workout.id
            writeRunner.launch(
                restBusy,
                write = { workoutActions.skipRest(workoutId) },
            )
        },
        onFinish = { controller.finish(target, session) },
        onStartTimer = { controller.startTimer(target) },
        onStopTimer = { controller.stopTimer(target) },
        onSkipPrep = { controller.skipPrep(target) },
        onCancelTimer = { controller.cancelTimer(target) },
        onPrep = { controller.openPrep(target) },
        onDeleteStopped = { controller.deleteStopped(target) },
        now = now,
        modifier = Modifier.hiddenWhen(state.prepDraft != null),
    )
    val prepSeconds = state.prepDraft
    if (prepSeconds != null) {
        PrepSheet(
            name = entry.name(localeLanguage),
            seconds = prepSeconds,
            onSeconds = { next ->
                if (state.log?.itemId == itemId && state.prepDraft != null) {
                    state.prepDraft = next
                }
            },
            onDone = { controller.savePrep(target) },
            onClose = state::back,
        )
    }
}
