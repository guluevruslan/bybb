package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.clashes
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.core.food.nextTaken
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillAddChip
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.components.ReorderList
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.UnsavedChangesSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.food_calculate
import io.github.guluevruslan.bybb.ui.generated.resources.food_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.food_done
import io.github.guluevruslan.bybb.ui.generated.resources.food_enter_own
import io.github.guluevruslan.bybb.ui.generated.resources.food_more_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_new_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_norms_section
import io.github.guluevruslan.bybb.ui.generated.resources.food_schedule_sheet_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_body
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_check_sub
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_check_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_step1
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_step2
import io.github.guluevruslan.bybb.ui.generated.resources.food_setup_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.screen_not_ready
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

internal fun normRgb(rgb: Int): Color =
    Color(0xFF000000L or (rgb.toLong() and 0xFFFFFFL))

/**
 * The host of the norm screens of this task: the setup steps, the norm editor, the meal
 * list editor and their writes. FoodHost only calls it for those screens.
 */
@Composable
internal fun FoodNormHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    bodyProfile: BodyProfile,
    bodyRecords: List<BodyRecord>,
    bodyLoaded: Boolean,
    norms: List<Norm>,
    mealLists: List<MealList>,
    trainingDays: (LocalDate) -> Boolean,
    ready: Boolean,
    onMessage: (String) -> Unit,
    onInfo: (InfoTopic) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    when (state.screen) {
        FoodScreen.SETUP -> FoodSetNormScreen(
            onBack = { state.back() },
            onCalculate = {
                if (ready && bodyLoaded) {
                    state.openCalc(
                        CalcOrigin.SETUP,
                        calcSeed(bodyProfile, bodyRecords, today, language),
                    )
                }
            },
            onOwn = {
                if (ready) {
                    state.openNewNorm(
                        origin = NormOrigin.SETUP,
                        firstMealListId = mealLists.firstOrNull()?.id,
                        firstNorm = norms.isEmpty(),
                        usedColors = norms.map { it.color },
                    )
                }
            },
            modifier = modifier,
        )
        FoodScreen.SETUP_CHECK -> FoodSetPlanHost(
            state = state,
            source = source,
            language = language,
            norms = norms,
            mealLists = mealLists,
            ready = ready,
            onMessage = onMessage,
            modifier = modifier,
        )
        FoodScreen.NORM -> NormEditorHost(
            state = state,
            source = source,
            language = language,
            today = today,
            bodyProfile = bodyProfile,
            bodyRecords = bodyRecords,
            bodyLoaded = bodyLoaded,
            norms = norms,
            mealLists = mealLists,
            trainingDays = trainingDays,
            ready = ready,
            onMessage = onMessage,
            modifier = modifier,
        )
        FoodScreen.MEAL_LIST -> MealListEditorHost(
            state = state,
            source = source,
            language = language,
            ready = ready,
            onMessage = onMessage,
            modifier = modifier,
        )
        FoodScreen.CALC -> FoodCalcHost(
            state = state,
            source = source,
            language = language,
            today = today,
            profile = bodyProfile,
            records = bodyRecords,
            loaded = bodyLoaded,
            norms = norms,
            mealLists = mealLists,
            ready = ready,
            onMessage = onMessage,
            onInfo = onInfo,
            modifier = modifier,
        )
        else -> Box(modifier.fillMaxSize().background(colors.background))
    }
}

@Composable
private fun NormHeader(
    parentTitle: String,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
        ) {
            ScreenHeader(title = parentTitle, onBack = onBack)
        }
    }
}

@Composable
private fun FoodSetNormScreen(
    onBack: () -> Unit,
    onCalculate: () -> Unit,
    onOwn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        NormHeader(parentTitle = stringResource(Res.string.food_title), onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column {
                    Text(
                        text = stringResource(Res.string.food_setup_step1),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    Text(
                        text = stringResource(Res.string.food_setup_title),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                }
                Text(
                    text = stringResource(Res.string.food_setup_body),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.secondaryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        text = stringResource(Res.string.food_calculate),
                        onClick = onCalculate,
                    )
                    SecondaryButton(
                        text = stringResource(Res.string.food_enter_own),
                        onClick = onOwn,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodSetPlanHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    norms: List<Norm>,
    mealLists: List<MealList>,
    ready: Boolean,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val rows = remember(norms, mealLists, language) {
        norms.map { norm ->
            PlanRow(
                id = norm.id,
                title = norm.name,
                subtitle = normPlanSubtitle(norm, mealLists, language),
                color = norm.color,
            )
        }
    }
    fun confirm() {
        if (!ready || norms.isEmpty()) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                source.setMode(FoodMode.NORM)
                state.finishSetupConfirm()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }
    FoodSetPlanScreen(
        rows = rows,
        enabled = ready && norms.isNotEmpty() && !state.saving,
        onBack = { state.back() },
        onRow = { id ->
            norms.firstOrNull { it.id == id }?.let { norm ->
                state.openNormEdit(norm, NormOrigin.SETUP_CHECK)
            }
        },
        onAdd = {
            if (ready) {
                state.openNewNorm(
                    origin = NormOrigin.SETUP_CHECK,
                    firstMealListId = mealLists.firstOrNull()?.id,
                    firstNorm = norms.isEmpty(),
                    usedColors = norms.map { it.color },
                )
            }
        },
        onConfirm = ::confirm,
        modifier = modifier,
    )
}

private data class PlanRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Int,
)

@Composable
private fun FoodSetPlanScreen(
    rows: List<PlanRow>,
    enabled: Boolean,
    onBack: () -> Unit,
    onRow: (String) -> Unit,
    onAdd: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        NormHeader(parentTitle = stringResource(Res.string.food_title), onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column {
                    Text(
                        text = stringResource(Res.string.food_setup_step2),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    Text(
                        text = stringResource(Res.string.food_setup_check_title),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                }
                Text(
                    text = stringResource(Res.string.food_setup_check_sub),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.secondaryText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeading(stringResource(Res.string.food_norms_section))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        for (row in rows) {
                            FoodNormRow(
                                title = row.title,
                                subtitle = row.subtitle,
                                color = row.color,
                                onClick = { onRow(row.id) },
                            )
                        }
                    }
                    TextAction(
                        text = stringResource(Res.string.food_more_norm),
                        icon = BybbIconKind.PLUS,
                        onClick = onAdd,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryButton(
                text = stringResource(Res.string.food_confirm),
                onClick = onConfirm,
                enabled = enabled,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

/** One tappable row with a norm color dot, a title, a subtitle and a chevron. */
@Composable
internal fun FoodNormRow(
    title: String,
    subtitle: String,
    color: Int?,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (color != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(normRgb(color)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 22.dp,
                color = colors.text,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun NormEditorHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    bodyProfile: BodyProfile,
    bodyRecords: List<BodyRecord>,
    bodyLoaded: Boolean,
    norms: List<Norm>,
    mealLists: List<MealList>,
    trainingDays: (LocalDate) -> Boolean,
    ready: Boolean,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val editor = state.normUi.editor
    if (editor == null) {
        Box(modifier.fillMaxSize().background(colors.background))
        return
    }
    val view = remember(editor, mealLists, language) {
        normEditorView(editor, mealLists, language)
    }
    val scheduleDraft = editor.scheduleDraft ?: scheduleDraftOf(editor.days)
    val options = remember(scheduleDraft.kind, language) {
        scheduleOptionsFor(scheduleDraft.kind, language)
    }
    val shownMonth = scheduleMonthOf(editor, today)
    val weekCells = remember(scheduleDraft, norms, today, trainingDays, language, editor.editId) {
        weekdayScheduleCells(
            draft = scheduleDraft,
            norms = norms,
            today = today,
            isTraining = trainingDays,
            candidateId = editor.editId,
            language = language,
        )
    }
    val trainingCells = remember(scheduleDraft, norms, today, trainingDays, language, editor.editId) {
        trainingScheduleCells(
            draft = scheduleDraft,
            norms = norms,
            today = today,
            isTraining = trainingDays,
            candidateId = editor.editId,
            language = language,
        )
    }
    val dateCells = remember(scheduleDraft, norms, shownMonth, today, trainingDays, language, editor.editId) {
        if (scheduleDraft.kind == ScheduleOptionKind.DATES) {
            datesScheduleCells(
                draft = scheduleDraft,
                month = shownMonth,
                norms = norms,
                today = today,
                isTraining = trainingDays,
                candidateId = editor.editId,
                language = language,
            )
        } else {
            emptyList()
        }
    }
    val legendNorms = remember(scheduleDraft.kind, weekCells, trainingCells, dateCells) {
        when (scheduleDraft.kind) {
            ScheduleOptionKind.WEEKDAYS -> takenNorms(weekCells)
            ScheduleOptionKind.BY_TRAINING -> takenNorms(trainingCells)
            ScheduleOptionKind.DATES -> takenNorms(dateCells)
            else -> emptyList()
        }
    }
    val deleteQuestion = remember(editor.name, language) { deleteNormQuestion(editor.name, language) }
    val deleteNote = remember(language) { deleteNormNote(language) }
    val unsavedSubtitle = remember(editor, language) { normUnsavedSubtitle(editor, language) }
    val blocked = remember(editor, language) { normProblem(editor, language) }
    val clashItems = remember(editor, norms, trainingDays, today, language) {
        if (!editor.clashAsk || !normDaysChanged(editor)) {
            emptyList()
        } else {
            val candidate = editorNormCandidate(editor, norms)
            if (candidate == null) {
                emptyList()
            } else {
                clashRows(clashes(norms, candidate, trainingDays, today), language)
            }
        }
    }

    fun performSave() {
        val current = state.normUi.editor ?: return
        if (!ready) return
        if (normProblem(current, language) != null) return
        val macros = normMacros(current) ?: return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                var mealListId = current.mealListId
                if (mealListId == null) {
                    val created = source.saveMealList(
                        MealList(
                            id = "",
                            name = defaultMealListName(language),
                            meals = defaultMeals(language),
                        ),
                    )
                    mealListId = created
                    state.selectNormMealList(created)
                }
                val daysGiven = normDaysChanged(current)
                val id = source.saveNorm(
                    current.editId,
                    current.name.trim(),
                    current.color,
                    macros,
                    mealListId,
                    current.days,
                    daysGiven,
                )
                state.finishNormSave(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun saveNorm() {
        val current = state.normUi.editor ?: return
        if (!ready) return
        if (normProblem(current, language) != null) return
        if (normDaysChanged(current)) {
            val candidate = editorNormCandidate(current, norms) ?: return
            if (clashes(norms, candidate, trainingDays, today).isNotEmpty()) {
                state.openNormClash()
                return
            }
        }
        performSave()
    }

    fun deleteNorm() {
        val current = state.normUi.editor ?: return
        val id = current.editId ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                source.deleteNorm(id)
                state.finishNormDelete()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    val clashOpen = editor.clashAsk && clashItems.isNotEmpty()
    val covered = editor.scheduleSheet || editor.deleteAsk || editor.unsavedAsk || clashOpen
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = if (covered) {
                Modifier.fillMaxSize().clearAndSetSemantics {}
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            FoodNormEditorScreen(
                view = view,
                onBack = { state.back() },
                onName = state::changeNormName,
                onColor = state::selectNormColor,
                onCalculate = {
                    if (ready && bodyLoaded && state.normUi.editor != null) {
                        state.openCalc(
                            CalcOrigin.NORM,
                            calcSeed(bodyProfile, bodyRecords, today, language),
                        )
                    }
                },
                onMacroText = { index, text ->
                    when (index) {
                        0 -> state.changeNormProtein(text)
                        1 -> state.changeNormFat(text)
                        2 -> state.changeNormCarbs(text)
                    }
                },
                onMacroStep = state::stepNormMacro,
                onMealChip = state::selectNormMealList,
                onNewMeal = { state.openNewMealList(MealListOrigin.NORM, language) },
                onSchedule = state::openNormScheduleSheet,
                onDelete = state::askNormDelete,
                onSave = ::saveNorm,
            )
        }
        if (editor.scheduleSheet) {
            NormScheduleSheet(
                state = state,
                draft = scheduleDraft,
                options = options,
                shownMonth = shownMonth,
                weekCells = weekCells,
                trainingCells = trainingCells,
                dateCells = dateCells,
                legendNorms = legendNorms,
                today = today,
                language = language,
            )
        }
        if (clashOpen) {
            NormClashSheet(
                editor = editor,
                rows = clashItems,
                language = language,
                enabled = ready && !state.saving,
                onGive = {
                    state.closeNormClash()
                    performSave()
                },
                onOther = state::chooseOtherNormDays,
                onClose = state::closeNormClash,
            )
        }
        if (editor.deleteAsk) {
            val confirm = stringResource(Res.string.delete_confirm)
            MenuSheet(
                title = "",
                actions = emptyList(),
                danger = "",
                question = deleteQuestion,
                note = deleteNote,
                confirm = confirm,
                asking = true,
                onAsk = {},
                onConfirm = ::deleteNorm,
                onClose = state::cancelNormDelete,
            )
        }
        if (editor.unsavedAsk) {
            UnsavedChangesSheet(
                subtitle = unsavedSubtitle,
                onSave = {
                    state.closeNormUnsaved()
                    saveNorm()
                },
                onDiscard = {
                    state.closeNormUnsaved()
                    state.normEditorDone()
                },
                onStay = state::closeNormUnsaved,
                blocked = blocked,
            )
        }
    }
}

private fun normDaysChanged(editor: NormEditorState): Boolean =
    editor.editId == null || editor.days != editor.baseline.days

private fun editorNormCandidate(editor: NormEditorState, norms: List<Norm>): Norm? {
    val macros = normMacros(editor) ?: return null
    return Norm(
        id = editor.editId ?: "",
        name = editor.name.trim(),
        color = editor.color,
        macros = macros,
        mealListId = editor.mealListId ?: "",
        days = editor.days,
        taken = nextTaken(norms),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NormScheduleSheet(
    state: FoodState,
    draft: ScheduleDraft,
    options: List<ScheduleOption>,
    shownMonth: YearMonth,
    weekCells: List<ScheduleDayCell>,
    trainingCells: List<ScheduleDayCell>,
    dateCells: List<ScheduleDayCell?>,
    legendNorms: List<Norm>,
    today: LocalDate,
    language: String,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val previousDescription = stringResource(Res.string.month_previous)
    val nextDescription = stringResource(Res.string.month_next)

    fun cellClick(cell: ScheduleDayCell) {
        val day = cell.day
        val training = cell.training
        val date = cell.date
        when {
            day != null -> state.toggleScheduleWeekday(day)
            training != null -> if (training) {
                state.toggleScheduleTraining()
            } else {
                state.toggleScheduleRest()
            }
            date != null -> state.toggleScheduleDate(date, today)
        }
    }

    BottomSheet(
        onClose = state::closeNormScheduleSheet,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.food_schedule_sheet_title))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (option in options) {
                if (option.selected) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.field),
                    ) {
                        ScheduleKindRow(
                            option = option,
                            onClick = { state.selectScheduleKind(option.kind) },
                        )
                        when (option.kind) {
                            ScheduleOptionKind.WEEKDAYS -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        for (week in weekCells.chunked(7)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                for (cell in week) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        ScheduleCell(
                                                            cell = cell,
                                                            minHeight = 56.dp,
                                                            onClick = { cellClick(cell) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    ScheduleLegend(norms = legendNorms, language = language)
                                }
                            }
                            ScheduleOptionKind.BY_TRAINING -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (cell in trainingCells) {
                                        ScheduleTrainingRow(
                                            cell = cell,
                                            language = language,
                                            onClick = { cellClick(cell) },
                                        )
                                    }
                                }
                            }
                            ScheduleOptionKind.DATES -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = monthTitle(shownMonth, language),
                                            modifier = Modifier.weight(1f),
                                            style = TextStyle(
                                                fontFamily = typography.bodyFont,
                                                fontWeight = FontWeight.W700,
                                                fontSize = 16.sp,
                                                lineHeight = 21.6.sp,
                                            ),
                                            color = colors.text,
                                        )
                                        ScheduleMonthArrow(
                                            icon = BybbIconKind.BACK,
                                            description = previousDescription,
                                            enabled = shownMonth > YearMonth.of(today),
                                            onClick = { state.shiftScheduleMonth(-1, today) },
                                        )
                                        ScheduleMonthArrow(
                                            icon = BybbIconKind.NEXT,
                                            description = nextDescription,
                                            enabled = true,
                                            onClick = { state.shiftScheduleMonth(1, today) },
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        for (week in dateCells.chunked(7)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                for (cell in week) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        if (cell == null) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(48.dp),
                                                            )
                                                        } else {
                                                            ScheduleCell(
                                                                cell = cell,
                                                                minHeight = 48.dp,
                                                                onClick = { cellClick(cell) },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    ScheduleLegend(norms = legendNorms, language = language)
                                }
                            }
                            else -> Unit
                        }
                    }
                } else {
                    ScheduleKindRow(
                        option = option,
                        onClick = { state.selectScheduleKind(option.kind) },
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(Res.string.food_done),
            onClick = state::finishNormSchedule,
            enabled = scheduleDraftDays(draft) != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ScheduleKindRow(
    option: ScheduleOption,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = option.selected }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(
                    width = if (option.selected) 7.dp else 2.dp,
                    color = if (option.selected) colors.primaryText else colors.secondaryText,
                    shape = CircleShape,
                ),
        )
        Text(
            text = option.title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = if (option.selected) FontWeight.W700 else FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleLegend(
    norms: List<Norm>,
    language: String,
) {
    if (norms.isEmpty()) return
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val texts = scheduleLegendTexts(norms, language)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        norms.forEachIndexed { index, norm ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(normRgb(norm.color)),
                )
                Text(
                    text = texts[index],
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun ScheduleTrainingRow(
    cell: ScheduleDayCell,
    language: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(colors.background)
            .toggleable(value = cell.selected, role = Role.Checkbox, onValueChange = { onClick() })
            .semantics { contentDescription = cell.description }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = cell.label,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            val taken = cell.taken
            if (taken != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(normRgb(taken.color)),
                    )
                    Text(
                        text = scheduleOwnerText(taken, language),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            } else {
                Text(
                    text = scheduleOwnerText(null, language),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (cell.selected) colors.primaryFill else colors.background)
                .then(
                    if (cell.selected) {
                        Modifier
                    } else {
                        Modifier.border(2.dp, colors.secondaryText, RoundedCornerShape(7.dp))
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (cell.selected) {
                BybbIcon(
                    icon = BybbIconKind.CHECK,
                    contentDescription = null,
                    size = 18.dp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ScheduleMonthArrow(
    icon: BybbIconKind,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun ScheduleCell(
    cell: ScheduleDayCell,
    minHeight: Dp,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(if (cell.selected) colors.text else colors.background)
            .clickable(enabled = cell.enabled, role = Role.Button, onClick = onClick)
            .semantics {
                selected = cell.selected
                contentDescription = cell.description
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = cell.label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = when {
                !cell.enabled -> colors.secondaryText
                cell.selected -> colors.background
                else -> colors.text
            },
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(cell.taken?.let { normRgb(it.color) } ?: Color.Transparent)
                .then(
                    if (cell.taken != null && cell.selected) {
                        Modifier.border(1.5.dp, colors.background, CircleShape)
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Composable
private fun NormClashSheet(
    editor: NormEditorState,
    rows: List<ClashRowView>,
    language: String,
    enabled: Boolean,
    onGive: () -> Unit,
    onOther: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(clashTitleText(language))
        Text(
            text = clashSubtitleText(language),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            for (row in rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(normRgb(row.color)),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = row.title,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                        )
                        Text(
                            text = row.subtitle,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.line),
                )
            }
        }
        PrimaryButton(
            text = clashGiveText(editor.name, language),
            onClick = onGive,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = clashOtherText(language),
            onClick = onOther,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FoodNormEditorScreen(
    view: NormEditorView,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onColor: (Int) -> Unit,
    onCalculate: () -> Unit,
    onMacroText: (Int, String) -> Unit,
    onMacroStep: (Int, Int) -> Unit,
    onMealChip: (String) -> Unit,
    onNewMeal: () -> Unit,
    onSchedule: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val fontScale = density.fontScale
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        NormHeader(parentTitle = view.parentTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(normRgb(view.selectedColor)),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        HeadingField(
                            value = view.name,
                            onValueChange = onName,
                            placeholder = view.namePlaceholder,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NORM_COLORS.forEachIndexed { index, color ->
                        val description = view.colorNames.getOrElse(index) { "" }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(role = Role.RadioButton) { onColor(color) }
                                .semantics {
                                    contentDescription = description
                                    selected = color == view.selectedColor
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(normRgb(color)),
                            )
                            if (color == view.selectedColor) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .border(3.dp, colors.text, CircleShape),
                                )
                            }
                        }
                    }
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.field)
                        .padding(14.dp),
                ) {
                    val stacked = maxWidth < 300.dp * fontScale.coerceIn(1f, 1.6f)
                    val number: @Composable (Modifier) -> Unit = { modifier ->
                        Column(modifier = modifier) {
                            Text(
                                text = view.kcalNumber,
                                style = TextStyle(
                                    fontFamily = typography.headingFont,
                                    fontWeight = FontWeight.W800,
                                    fontSize = 48.sp,
                                    lineHeight = 48.sp,
                                ),
                                color = colors.text,
                            )
                            Text(
                                text = view.kcalLabel,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W400,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = colors.secondaryText,
                            )
                        }
                    }
                    val button: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.buttonOnCard)
                                .clickable(role = Role.Button, onClick = onCalculate)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BybbIcon(
                                icon = BybbIconKind.CALC,
                                contentDescription = null,
                                size = 20.dp,
                                color = colors.text,
                            )
                            Text(
                                text = view.calculateText,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.text,
                            )
                        }
                    }
                    if (stacked) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            number(Modifier.fillMaxWidth())
                            button()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            number(Modifier.weight(1f))
                            button()
                        }
                    }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    view.macros.forEachIndexed { index, field ->
                        NumberStepper(
                            label = field.label,
                            labelHint = field.labelHint,
                            value = field.value,
                            onValueChange = { text -> onMacroText(index, text) },
                            lessDescription = field.lessLabel,
                            moreDescription = field.moreLabel,
                            inputDescription = field.inputLabel,
                            onLess = { onMacroStep(index, -1) },
                            onMore = { onMacroStep(index, 1) },
                            suffix = field.suffix,
                            placeholder = field.placeholder,
                            modifier = Modifier.padding(vertical = 5.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeading(view.mealsTitle)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (chip in view.mealChips) {
                            PillChip(
                                text = chip.label,
                                selected = chip.selected,
                                onClick = { onMealChip(chip.id) },
                            )
                        }
                        PillAddChip(text = view.newMealText, onClick = onNewMeal)
                    }
                    if (view.mealsSubtitle.isNotEmpty()) {
                        NoteText(view.mealsSubtitle)
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeading(view.scheduleTitle)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 66.dp)
                                .clickable(role = Role.Button, onClick = onSchedule)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = view.scheduleRowTitle,
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W600,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.text,
                                )
                                val subtitle = view.scheduleRowSubtitle
                                if (!subtitle.isNullOrEmpty()) {
                                    Text(
                                        text = subtitle,
                                        style = TextStyle(
                                            fontFamily = typography.bodyFont,
                                            fontWeight = FontWeight.W400,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp,
                                        ),
                                        color = colors.secondaryText,
                                    )
                                }
                            }
                            BybbIcon(
                                icon = BybbIconKind.NEXT,
                                contentDescription = null,
                                size = 22.dp,
                                color = colors.text,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                    }
                }
                val deleteText = view.deleteText
                if (deleteText != null) {
                    DestructiveAction(text = deleteText, onClick = onDelete)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryButton(
                text = view.saveText,
                onClick = onSave,
                enabled = view.canSave,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MealListEditorHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    ready: Boolean,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val editor = state.normUi.mealEditor
    val normEditor = state.normUi.editor
    if (editor == null) {
        Box(modifier.fillMaxSize().background(colors.background))
        return
    }
    val parentTitle = when (editor.origin) {
        MealListOrigin.NORM -> normParentTitle(normEditor?.origin ?: NormOrigin.SETTINGS, language)
        MealListOrigin.DAY -> nutritionTitleText(language)
        MealListOrigin.SETTINGS -> settingsTitleText(language)
    }
    val view = remember(editor, parentTitle, language) { mealListView(editor, parentTitle, language) }
    val unsavedSubtitle = remember(editor, language) { mealListUnsavedSubtitle(editor, language) }
    val blocked = remember(editor, language) { mealListProblem(editor, language) }
    val deleteQuestion = remember(editor.name, language) { deleteMealListQuestion(editor.name, language) }
    val deleteNote = remember(language) { deleteMealListNote(language) }

    fun saveMealList() {
        val current = state.normUi.mealEditor ?: return
        if (!ready) return
        if (mealListProblem(current, language) != null) return
        val list = mealListToSave(current) ?: return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                val id = source.saveMealList(list)
                state.finishMealListSave(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun deleteMealList() {
        val current = state.normUi.mealEditor ?: return
        val id = current.editId ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launch {
            try {
                val names = source.deleteMealList(id)
                if (names.isEmpty()) {
                    state.finishMealListDelete()
                } else {
                    state.cancelMealListDelete()
                    onMessage(mealListUsedMessage(names, language))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    val covered = editor.deleteAsk || editor.unsavedAsk
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = if (covered) {
                Modifier.fillMaxSize().clearAndSetSemantics {}
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            FoodMealListEditorScreen(
                view = view,
                editor = editor,
                onBack = { state.back() },
                onName = state::changeMealListName,
                onPreset = { count -> state.applyMealListPreset(count, language) },
                onRename = state::changeMealListRow,
                onRemove = state::removeMealListRow,
                onMove = state::moveMealListRow,
                onMoveItem = state::moveMealListRowById,
                onAdd = state::addMealListRow,
                onDelete = state::askMealListDelete,
                onSave = ::saveMealList,
            )
        }
        if (editor.deleteAsk) {
            val confirm = stringResource(Res.string.delete_confirm)
            MenuSheet(
                title = "",
                actions = emptyList(),
                danger = "",
                question = deleteQuestion,
                note = deleteNote,
                confirm = confirm,
                asking = true,
                onAsk = {},
                onConfirm = ::deleteMealList,
                onClose = state::cancelMealListDelete,
            )
        }
        if (editor.unsavedAsk) {
            UnsavedChangesSheet(
                subtitle = unsavedSubtitle,
                onSave = {
                    state.closeMealListUnsaved()
                    saveMealList()
                },
                onDiscard = {
                    state.closeMealListUnsaved()
                    state.mealListEditorDone()
                },
                onStay = state::closeMealListUnsaved,
                blocked = blocked,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodMealListEditorScreen(
    view: MealListEditorView,
    editor: MealListEditorState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onPreset: (Int) -> Unit,
    onRename: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onMoveItem: (String, Int) -> Unit,
    onAdd: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val labels = remember(editor, view.rowFallback) { mealRowLabels(editor, view.rowFallback) }
    val rows = editor.rows.mapIndexed { index, row ->
        ReorderItem(
            id = row.id,
            name = row.text,
            removable = editor.rows.size > MealList.MIN_MEALS,
            label = labels[index],
            placeholder = view.mealPlaceholder,
            editDescription = view.mealEditDescription,
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        NormHeader(parentTitle = view.parentTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .onGloballyPositioned { viewport = it }
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HeadingField(
                    value = view.name,
                    onValueChange = onName,
                    placeholder = view.namePlaceholder,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeading(view.presetsTitle)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (preset in view.presets) {
                            PillChip(
                                text = preset.label,
                                selected = false,
                                onClick = { onPreset(preset.count) },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReorderList(
                        items = rows,
                        onMove = onMove,
                        onRemove = onRemove,
                        scrollState = scroll,
                        viewport = { viewport },
                        onMoveItem = onMoveItem,
                        showNumbers = false,
                        handleLeading = true,
                        rowMinHeight = 56.dp,
                        nameFontSize = 16.sp,
                        nameLineHeight = 21.6.sp,
                        editable = true,
                        onRename = onRename,
                        removeIcon = BybbIconKind.MINUS,
                    )
                    TextAction(
                        text = view.addText,
                        icon = BybbIconKind.PLUS,
                        onClick = onAdd,
                    )
                    NoteText(view.hint)
                }
                val problem = view.problem
                if (problem != null) {
                    ErrorText(problem)
                }
                val deleteText = view.deleteText
                if (deleteText != null) {
                    DestructiveAction(text = deleteText, onClick = onDelete)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryButton(
                text = view.saveText,
                onClick = onSave,
                enabled = view.canSave,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

