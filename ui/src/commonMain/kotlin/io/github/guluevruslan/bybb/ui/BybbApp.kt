package io.github.guluevruslan.bybb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_to_program
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_new_program
import io.github.guluevruslan.bybb.ui.generated.resources.remove_from_program
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.save_program_failed
import io.github.guluevruslan.bybb.ui.generated.resources.screen_not_ready
import io.github.guluevruslan.bybb.ui.home.HomeScreen
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.home.homeState
import io.github.guluevruslan.bybb.ui.item.ItemSheet
import io.github.guluevruslan.bybb.ui.item.catalogDetails
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.toProgramItem
import io.github.guluevruslan.bybb.ui.picker.PickerItem
import io.github.guluevruslan.bybb.ui.picker.PickerScreen
import io.github.guluevruslan.bybb.ui.picker.PickerState
import io.github.guluevruslan.bybb.ui.picker.pickerIds
import io.github.guluevruslan.bybb.ui.program.NewProgramItem
import io.github.guluevruslan.bybb.ui.program.NewProgramScreen
import io.github.guluevruslan.bybb.ui.program.NewProgramState
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val MessageDurationNanos = 3_000_000_000L
private const val LayerSettleNanos = 250_000_000L

@Composable
fun BybbApp(
    state: AppState,
    programs: Flow<List<Program>>,
    createProgram: suspend (NewProgram) -> Unit,
    today: LocalDate,
    dark: Boolean,
) {
    BybbTheme(dark = dark) {
        val colors = BybbTheme.colors
        val typography = BybbTheme.typography
        val notReady = stringResource(Res.string.screen_not_ready)
        val saveFailed = stringResource(Res.string.save_program_failed)
        val language = Locale.current.language
        val search = remember { Catalog.search() }

        var message by remember { mutableStateOf<String?>(null) }
        var messageToken by remember { mutableStateOf(0) }

        val showMessage: (String) -> Unit = { text ->
            message = text
            messageToken += 1
        }

        LaunchedEffect(messageToken) {
            if (message != null) {
                var start: Long? = null
                while (true) {
                    val now = withFrameNanos { it }
                    if (start == null) start = now
                    if (now - start >= MessageDurationNanos) {
                        message = null
                        break
                    }
                }
            }
        }

        val layer = Triple(state.screen, state.sheet?.exerciseId, state.colorSheet)
        var settledLayer by remember { mutableStateOf(layer) }
        val blocked = settledLayer != layer
        LaunchedEffect(layer) {
            var start: Long? = null
            while (true) {
                val now = withFrameNanos { it }
                if (start == null) start = now
                if (now - start >= LayerSettleNanos) {
                    settledLayer = layer
                    break
                }
            }
        }

        val programsState = remember(programs) { mutableStateOf<List<Program>?>(null) }
        LaunchedEffect(programs) {
            programs.collect { programsState.value = it }
        }
        val programList = programsState.value

        val scope = rememberCoroutineScope()
        val focusManager = LocalFocusManager.current
        var creating by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            if (programList != null) {
                when (state.screen) {
                    AppScreen.Home -> {
                        val home = remember(programList, today) {
                            homeState(programList, today)
                        }
                        HomeScreen(
                            state = home,
                            onSettings = { showMessage(notReady) },
                            onResume = { showMessage(notReady) },
                            onCreate = state::openNewProgram,
                            onRestore = { showMessage(notReady) },
                            onProgram = { showMessage(notReady) },
                            onHistory = { showMessage(notReady) },
                        )
                    }

                    AppScreen.NewProgram -> {
                        val formState = NewProgramState(
                            name = state.name,
                            color = state.color,
                            scheduleText = null,
                            items = state.items.mapNotNull { draft ->
                                val entry = Catalog.byId(draft.exerciseId) ?: return@mapNotNull null
                                NewProgramItem(
                                    id = draft.exerciseId,
                                    name = entry.name(language),
                                    details = itemDetails(draft),
                                    move = figureMove(entry.move),
                                )
                            },
                            colorSheet = state.colorSheet,
                        )
                        NewProgramScreen(
                            state = formState,
                            onBack = state::back,
                            onName = { state.name = it },
                            onColor = { state.color = it },
                            onColorSheet = { open ->
                                if (open) focusManager.clearFocus()
                                state.colorSheet = open
                            },
                            onSchedule = { showMessage(notReady) },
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
                                if (!creating) {
                                    creating = true
                                    val draftId = state.draftId
                                    val draft = NewProgram(
                                        name = state.name.trim(),
                                        color = state.color,
                                        schedule = null,
                                        items = state.items.map { it.toProgramItem() },
                                    )
                                    scope.launch {
                                        try {
                                            createProgram(draft)
                                            state.finishNewProgram(draftId)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveFailed)
                                        } finally {
                                            creating = false
                                        }
                                    }
                                }
                            },
                            modifier = if (state.sheet != null) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.Picker -> {
                        val ids = remember(search, state.query, state.section, state.group) {
                            pickerIds(search, state.query, state.section, state.group)
                        }
                        val pickerState = PickerState(
                            backTitle = stringResource(Res.string.new_program),
                            purpose = stringResource(Res.string.picker_for_new_program),
                            query = state.query,
                            section = state.section,
                            group = state.group,
                            items = ids.mapNotNull { id ->
                                val entry = Catalog.byId(id) ?: return@mapNotNull null
                                PickerItem(
                                    id = entry.id,
                                    name = entry.name(language),
                                    details = catalogDetails(entry, state.query, language),
                                    move = figureMove(entry.move),
                                    chosen = state.items.any { it.exerciseId == entry.id },
                                )
                            },
                            chosenCount = state.items.size,
                        )
                        PickerScreen(
                            state = pickerState,
                            onBack = state::back,
                            onQuery = { state.query = it },
                            onSection = state::chooseSection,
                            onGroup = { state.group = it },
                            onOpen = { showMessage(notReady) },
                            onToggle = { exerciseId ->
                                focusManager.clearFocus()
                                state.toggle(exerciseId)
                            },
                            onCreateOwn = { showMessage(notReady) },
                            modifier = if (state.sheet != null) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }
                }
            }

            val sheetDraft = state.sheet
            if (sheetDraft != null) {
                val entry = Catalog.byId(sheetDraft.exerciseId)
                if (entry != null) {
                    ItemSheet(
                        name = entry.name(language),
                        move = figureMove(entry.move),
                        draft = sheetDraft,
                        saveText = stringResource(
                            if (state.sheetIsNew) Res.string.add_to_program else Res.string.save,
                        ),
                        onDraft = state::changeSheet,
                        onSave = state::saveSheet,
                        onClose = state::back,
                        removeText = if (state.sheetIsNew) {
                            null
                        } else {
                            stringResource(Res.string.remove_from_program)
                        },
                        onRemove = state::removeSheetItem,
                    )
                }
            }

            if (blocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes
                                        .forEach { it.consume() }
                                }
                            }
                        },
                )
            }

            val currentMessage = message
            if (currentMessage != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.text)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = currentMessage,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.background,
                    )
                }
            }
        }
    }
}
