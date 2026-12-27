package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.MenuAction
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.copy_name
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program_note
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program_question
import io.github.guluevruslan.bybb.ui.generated.resources.make_copy
import io.github.guluevruslan.bybb.ui.generated.resources.menu_program_title
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.toDraft
import io.github.guluevruslan.bybb.ui.item.toDraftOrUnknown
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProgramPage(
    state: AppState,
    program: Program,
    actions: ProgramActions,
    library: ExerciseLibrary,
    localeLanguage: String,
    saveChangesFailed: String,
    onPending: (String) -> Unit,
    onEdit: () -> Unit,
    onSchedule: () -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onMessage: (String) -> Unit,
    focusManager: FocusManager,
    scope: CoroutineScope,
    workout: Workout?,
) {
    var busy by remember { mutableStateOf(false) }
    val separator = stringResource(Res.string.decimal_separator).first()
    val weightUnit = LocalWeightUnit.current
    val unknownName = stringResource(Res.string.unknown_exercise)
    val known = program.items.map { item ->
        library.display(item.exerciseId, localeLanguage, unknownName) to item
    }
    val exercises = known.count { it.first.section == CatalogSection.EXERCISE }
    val activities = known.count { it.first.section == CatalogSection.ACTIVITY }
    val screenItems = known.map { (entry, item) ->
        val draft = item.toDraftOrUnknown(library, separator, weightUnit)
        NewProgramItem(
            id = item.exerciseId,
            name = entry.name,
            details = itemDetails(draft),
            move = figureMove(entry.move),
        )
    }
    val start = when {
        workout == null -> if (screenItems.isEmpty()) ProgramStart.EMPTY else ProgramStart.READY
        workout.programId == program.id -> ProgramStart.RUNNING_THIS
        else -> ProgramStart.RUNNING_OTHER
    }
    val programState = ProgramState(
        name = program.name,
        color = program.color,
        countText = countText(exercises, activities),
        scheduleText = scheduleText(program.schedule),
        items = screenItems,
        start = start,
        runningName = workout?.name ?: "",
    )
    Box(modifier = Modifier.fillMaxSize()) {
        ProgramScreen(
            state = programState,
            onBack = state::back,
            onMenu = state::openProgramMenu,
            onEdit = onEdit,
            onSchedule = onSchedule,
            onItem = { exerciseId ->
                val item = program.items.firstOrNull { it.exerciseId == exerciseId }
                val draft = item?.toDraft(library, separator, weightUnit)
                if (draft != null) state.itemSheet.open(draft, isNew = false)
            },
            onAddItem = {
                focusManager.clearFocus()
                state.openPicker()
            },
            onStart = onStart,
            onResume = onResume,
            modifier = Modifier.hiddenWhen(
                state.itemSheet.draft != null || state.menu != ProgramMenu.NONE ||
                    state.notificationsSheet || state.repeatProgramId != null,
            ),
        )
        if (state.menu != ProgramMenu.NONE) {
            val menuTitle = stringResource(Res.string.menu_program_title, program.name)
            val copyText = stringResource(Res.string.make_copy)
            val copyName = stringResource(Res.string.copy_name, program.name)
            val dangerText = stringResource(Res.string.delete_program)
            val question = stringResource(Res.string.delete_program_question, program.name)
            val note = stringResource(Res.string.delete_program_note)
            val confirm = stringResource(Res.string.delete_confirm)
            MenuSheet(
                title = menuTitle,
                actions = listOf(
                    MenuAction(copyText) {
                        if (!busy) {
                            busy = true
                            val id = program.id
                            scope.launch {
                                try {
                                    val newId = actions.copy(id, copyName)
                                    state.showCopy(id, newId)
                                    if (state.programId == newId) onPending(newId)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    onMessage(saveChangesFailed)
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                ),
                danger = dangerText,
                question = question,
                note = note,
                confirm = confirm,
                asking = state.menu == ProgramMenu.ASK_DELETE,
                onAsk = state::askDelete,
                onConfirm = {
                    if (!busy) {
                        busy = true
                        val id = program.id
                        scope.launch {
                            try {
                                actions.delete(id)
                                state.leaveProgram(id)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                onMessage(saveChangesFailed)
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                onClose = state::closeMenu,
            )
        }
    }
}
