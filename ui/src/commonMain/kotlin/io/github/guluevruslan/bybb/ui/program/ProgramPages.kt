package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.toDraftOrUnknown
import io.github.guluevruslan.bybb.ui.item.toProgramItem
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleScreen
import io.github.guluevruslan.bybb.ui.schedule.toDraft
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProgramPages(
    state: AppState,
    program: Program?,
    actions: ProgramActions,
    library: ExerciseLibrary,
    localeLanguage: String,
    weightUnit: WeightUnit,
    workout: Workout?,
    saveChangesFailed: String,
    shownNotifications: NotificationSettings,
    notificationsEnabled: Boolean,
    focusManager: FocusManager,
    scope: CoroutineScope,
    onPending: (String) -> Unit,
    onCreate: () -> Unit,
    onSave: (Program) -> Unit,
    onSaveSchedule: (Program) -> Unit,
    onNotifyDuring: (Boolean) -> Unit,
    onChangeScheduleDraft: (ScheduleDraft) -> Unit,
    onStart: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onMessage: (String) -> Unit,
) {
    when (state.screen) {
        AppScreen.NewProgram -> {
            val chosenSchedule = state.program.schedule.toSchedule()
            val unknownName = stringResource(Res.string.unknown_exercise)
            val formState = NewProgramState(
                name = state.program.name,
                color = state.program.color,
                scheduleText = if (chosenSchedule != null) scheduleText(chosenSchedule) else null,
                items = state.program.items.map { draft ->
                    val entry = library.display(draft.exerciseId, localeLanguage, unknownName)
                    NewProgramItem(
                        id = draft.exerciseId,
                        name = entry.name,
                        details = itemDetails(draft),
                        move = figureMove(entry.move),
                    )
                },
                colorSheet = state.colorSheet,
                figure = state.program.figure,
                pictureOpen = state.program.pictureOpen,
            )
            NewProgramScreen(
                state = formState,
                onBack = state::back,
                onName = { state.program.name = it },
                onColor = { state.program.color = it },
                onColorSheet = { open ->
                    if (open) focusManager.clearFocus()
                    state.colorSheet = open
                },
                onPictureOpen = { open ->
                    if (open) focusManager.clearFocus()
                    state.program.pictureOpen = open
                },
                onFigure = { state.program.figure = it },
                onSchedule = {
                    focusManager.clearFocus()
                    state.openSchedule(state.program.schedule)
                },
                onMove = state.program::moveItem,
                onAddItem = {
                    focusManager.clearFocus()
                    state.openPicker()
                },
                onItem = { exerciseId ->
                    focusManager.clearFocus()
                    state.openItem(exerciseId)
                },
                onCreate = {
                    focusManager.clearFocus()
                    onCreate()
                },
                notifyDuring = state.program.notifyDuring,
                notifications = shownNotifications,
                notificationsEnabled = notificationsEnabled,
                onNotifyDuring = onNotifyDuring,
                onOpenNotificationSettings = state::openSettingsNotifications,
                modifier = Modifier.hiddenWhen(state.itemSheet.draft != null || state.notificationsSheet),
            )
        }

        AppScreen.EditProgram -> {
            if (program != null) {
                val unknownName = stringResource(Res.string.unknown_exercise)
                val editState = EditProgramState(
                    name = state.program.name,
                    color = state.program.color,
                    move = programFigure(
                        null,
                        state.program.items.map { draft ->
                            library.display(draft.exerciseId, localeLanguage, unknownName)
                                .let { figureMove(it.move) }
                        },
                        whenEmpty = FigureMove.PRESS,
                    ),
                    items = state.program.items.map { draft ->
                        val entry = library.display(draft.exerciseId, localeLanguage, unknownName)
                        ReorderItem(
                            id = draft.exerciseId,
                            name = entry.name,
                            removable = entry.known,
                        )
                    },
                    colorSheet = state.colorSheet,
                    notifyDuring = state.program.notifyDuring,
                    figure = state.program.figure,
                    pictureOpen = state.program.pictureOpen,
                )
                EditProgramScreen(
                    state = editState,
                    backTitle = program.name,
                    onBack = state::back,
                    onName = { state.program.name = it },
                    onColor = { state.program.color = it },
                    onColorSheet = { open ->
                        if (open) focusManager.clearFocus()
                        state.colorSheet = open
                    },
                    onPictureOpen = { open ->
                        if (open) focusManager.clearFocus()
                        state.program.pictureOpen = open
                    },
                    onFigure = { state.program.figure = it },
                    onMove = state.program::moveItem,
                    onRemove = state.program::removeItem,
                    onAddItem = {
                        focusManager.clearFocus()
                        state.openPicker()
                    },
                    onSave = {
                        focusManager.clearFocus()
                        onSave(program)
                    },
                    notifications = shownNotifications,
                    notificationsEnabled = notificationsEnabled,
                    onNotifyDuring = onNotifyDuring,
                    onOpenNotificationSettings = state::openSettingsNotifications,
                    modifier = Modifier.hiddenWhen(state.itemSheet.draft != null || state.notificationsSheet),
                )
            }
        }

        AppScreen.Program -> {
            if (program != null) {
                val separator = stringResource(Res.string.decimal_separator).first()
                ProgramPage(
                    state = state,
                    program = program,
                    actions = actions,
                    library = library,
                    localeLanguage = localeLanguage,
                    saveChangesFailed = saveChangesFailed,
                    onPending = onPending,
                    onEdit = {
                        state.openEditProgram(
                            name = program.name,
                            color = program.color,
                            items = program.items.map {
                                it.toDraftOrUnknown(library, separator, weightUnit)
                            },
                            notifyDuring = program.notifyDuring,
                            figure = program.figure,
                        )
                    },
                    onSchedule = { state.openSchedule(program.schedule.toDraft()) },
                    onStart = { onStart(program.id) },
                    onResume = {
                        val running = workout
                        if (running != null) state.openWorkout(running.id)
                    },
                    onRemoveItem = onRemoveItem,
                    onMessage = onMessage,
                    focusManager = focusManager,
                    scope = scope,
                    workout = workout,
                )
            }
        }

        AppScreen.Schedule -> {
            if (state.scheduleForProgram) {
                if (program != null) {
                    ScheduleScreen(
                        draft = state.scheduleEdit.draft,
                        sheet = state.scheduleEdit.sheet,
                        backTitle = program.name,
                        programName = program.name,
                        onBack = state::back,
                        onDraft = onChangeScheduleDraft,
                        onSheet = { state.scheduleEdit.sheet = it },
                        showNotificationsNote =
                            !shownNotifications.workoutRemindersOn ||
                                !notificationsEnabled,
                        onOpenNotificationSettings =
                            state::openSettingsNotifications,
                        modifier = Modifier.hiddenWhen(state.notificationsSheet),
                        onSave = {
                            focusManager.clearFocus()
                            onSaveSchedule(program)
                        },
                    )
                }
            } else {
                ScheduleScreen(
                    draft = state.scheduleEdit.draft,
                    sheet = state.scheduleEdit.sheet,
                    backTitle = stringResource(Res.string.new_program),
                    programName = state.program.name,
                    onBack = state::back,
                    onDraft = onChangeScheduleDraft,
                    onSheet = { state.scheduleEdit.sheet = it },
                    showNotificationsNote =
                        !shownNotifications.workoutRemindersOn ||
                            !notificationsEnabled,
                    onOpenNotificationSettings = state::openSettingsNotifications,
                    modifier = Modifier.hiddenWhen(state.notificationsSheet),
                    onSave = state::saveSchedule,
                )
            }
        }

        else -> Unit
    }
}
