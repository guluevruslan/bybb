package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.food.FoodEntry
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.resolveDay
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.common.collectLoaded
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_duplicate
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_empty
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_long
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_sheet_title
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.screen_not_ready
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val UndoDurationNanos = 5_000_000_000L
private const val HISTORY_DAYS = 60L

private val EmptyProgramsFlow: Flow<List<Program>> = flowOf(emptyList())
private val EmptyWorkoutHistoryFlow: Flow<List<HistoryWorkout>> = flowOf(emptyList())

/** Search results together with the query they were computed for. */
private data class SearchResults(
    val query: String,
    val results: List<FoodEntry>,
)

/**
 * The host of the Food tab: chooses the board from the saved mode and the FoodState,
 * collects the mode, meals, diary flows, and runs the writes.
 */
@Composable
fun FoodHost(
    state: FoodState,
    source: FoodSource,
    actions: FoodActions,
    language: String,
    today: LocalDate,
    onMessage: (String) -> Unit,
    onCalendar: () -> Unit,
    programs: Flow<List<Program>> = EmptyProgramsFlow,
    workoutHistoryFlow: Flow<List<HistoryWorkout>> = EmptyWorkoutHistoryFlow,
    programActions: ProgramActions? = null,
    onExit: () -> Unit = {},
    onInfo: (InfoTopic) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val notReady = stringResource(Res.string.screen_not_ready)
    val saveFailed = stringResource(Res.string.save_changes_failed)

    val modeState = collectLoaded<FoodMode?>(
        initial = null,
        effectKeys = listOf(source.mode),
        loadedKey = Unit,
        valueKey = Unit,
        onFailed = null,
    ) { source.mode }
    val mode = modeState.value
    val modeLoaded = modeState.loaded
    val plainMealsState = collectLoaded<List<String>>(
        initial = emptyList(),
        effectKeys = listOf(source.plainMeals),
        loadedKey = Unit,
        valueKey = Unit,
        onFailed = null,
    ) { source.plainMeals }
    val plainMeals = plainMealsState.value
    val mealsLoaded = plainMealsState.loaded
    val normsState = collectLoaded<List<Norm>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = Unit,
        onFailed = null,
    ) { source.norms }
    val norms = normsState.value
    val normsLoaded = normsState.loaded
    val mealListsState = collectLoaded<List<MealList>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = Unit,
        onFailed = null,
    ) { source.mealLists }
    val mealLists = mealListsState.value
    val mealListsLoaded = mealListsState.loaded
    val productsState = collectLoaded<List<OwnProduct>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = Unit,
        onFailed = { onMessage(saveFailed) },
    ) { source.products }
    val products = productsState.value
    val productsLoaded = productsState.loaded
    val dishesState = collectLoaded<List<Dish>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = Unit,
        onFailed = { onMessage(saveFailed) },
    ) { source.dishes }
    val dishes = dishesState.value
    val dishesLoaded = dishesState.loaded
    val trainingDaysState = collectLoaded<(LocalDate) -> Boolean>(
        initial = { _: LocalDate -> false },
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = source,
        onFailed = { onMessage(saveFailed) },
    ) { source.trainingDays }
    val trainingDays = trainingDaysState.value
    val trainingLoaded = trainingDaysState.loaded
    val bodyProfileState = collectLoaded(
        initial = BodyProfile(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = source,
        onFailed = { onMessage(saveFailed) },
    ) { source.bodyProfile }
    val bodyProfile = bodyProfileState.value
    val bodyProfileLoaded = bodyProfileState.loaded
    val bodyRecordsState = collectLoaded<List<BodyRecord>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = source,
        onFailed = { onMessage(saveFailed) },
    ) { source.bodyRecords }
    val bodyRecords = bodyRecordsState.value
    val bodyRecordsLoaded = bodyRecordsState.loaded
    val historyState = collectLoaded<List<UsedFood>>(
        initial = emptyList(),
        effectKeys = listOf(source, today),
        loadedKey = source,
        valueKey = source,
        onFailed = { onMessage(saveFailed) },
    ) {
        val since = LocalDate.fromEpochDays(today.toEpochDays() - HISTORY_DAYS)
        source.history(since)
    }
    val history = historyState.value
    val historyLoaded = historyState.loaded
    val trainingProgramsState = collectLoaded<List<Program>>(
        initial = emptyList(),
        effectKeys = listOf(programs),
        loadedKey = programs,
        valueKey = programs,
        onFailed = { onMessage(saveFailed) },
    ) { programs }
    val trainingPrograms = trainingProgramsState.value
    val trainingProgramsLoaded = trainingProgramsState.loaded
    val workoutHistoryState = collectLoaded<List<HistoryWorkout>>(
        initial = emptyList(),
        effectKeys = listOf(workoutHistoryFlow),
        loadedKey = workoutHistoryFlow,
        valueKey = workoutHistoryFlow,
        onFailed = { onMessage(saveFailed) },
    ) { workoutHistoryFlow }
    val workoutHistory = workoutHistoryState.value
    val workoutHistoryLoaded = workoutHistoryState.loaded

    val screen = state.screen ?: if (mode == null) FoodScreen.FIRST else FoodScreen.DIARY
    val selectedDay = state.currentDay(today)
    LaunchedEffect(selectedDay) {
        val sheet = state.daySheet
        if (sheet != null && sheet.day != selectedDay) state.closeDaySheet()
    }
    val addTarget = state.addTarget
    val viewedDay = addTarget?.day ?: selectedDay
    var dayLoaded by remember(source) { mutableStateOf(false) }
    var dayData by remember { mutableStateOf<FoodDay?>(null) }
    LaunchedEffect(source, viewedDay) {
        dayData = null
        dayLoaded = false
        try {
            source.day(viewedDay).collect {
                if (it.day == viewedDay) {
                    dayData = it
                    dayLoaded = true
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            dayData = null
            dayLoaded = false
            onMessage(saveFailed)
        }
    }
    var previousLoaded by remember(source) { mutableStateOf(false) }
    var previousDate by remember { mutableStateOf<LocalDate?>(null) }
    var previousData by remember { mutableStateOf<FoodDay?>(null) }
    LaunchedEffect(source, viewedDay) {
        previousDate = null
        previousData = null
        previousLoaded = false
        val prev = try {
            source.previousDay(viewedDay)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (prev == null) {
            previousLoaded = true
        } else {
            previousDate = prev
            try {
                source.day(prev).collect {
                    previousData = it
                    previousLoaded = true
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                previousLoaded = true
            }
        }
    }
    LaunchedEffect(state.undoIds) {
        if (state.undoIds.isNotEmpty()) {
            var start: Long? = null
            while (true) {
                val now = withFrameNanos { it }
                if (start == null) start = now
                if (now - start >= UndoDurationNanos) {
                    state.clearUndo()
                    break
                }
            }
        }
    }

    if (!modeLoaded || !mealsLoaded) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }

    val storedDay = dayData?.takeIf { it.day == viewedDay }
    val day = storedDay ?: FoodDay(
        day = viewedDay,
        entries = emptyList(),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )
    val norm = resolveDay(
        day = viewedDay,
        today = today,
        choice = day.choice,
        saved = day.saved,
        norms = norms,
        isTraining = trainingDays,
    )
    val view = remember(
        selectedDay,
        viewedDay,
        storedDay,
        today,
        norm,
        mealLists,
        plainMeals,
        previousData,
        products,
        dishes,
        norms,
        language,
    ) {
        diaryView(
            day = selectedDay,
            today = today,
            data = day,
            norm = norm,
            mealLists = mealLists,
            plainMeals = plainMeals,
            previous = previousData,
            products = products,
            dishes = dishes,
            language = language,
            norms = norms,
        )
    }
    val contentReady = dayLoaded &&
        normsLoaded &&
        mealListsLoaded &&
        productsLoaded &&
        dishesLoaded &&
        trainingLoaded &&
        mealsLoaded &&
        previousLoaded &&
        trainingProgramsLoaded &&
        workoutHistoryLoaded
    val addReady = contentReady && historyLoaded
    val dayTraining = remember(selectedDay, today, trainingPrograms, workoutHistory) {
        dayTrainingInfo(
            day = selectedDay,
            today = today,
            programs = trainingPrograms,
            history = workoutHistory,
        )
    }
    val daySheet = state.daySheet
    val daySheetVisible = screen == FoodScreen.DIARY && daySheet != null
    val daySheetViewData = if (
        daySheetVisible && daySheet != null && contentReady && daySheet.day == selectedDay
    ) {
        remember(
            selectedDay,
            today,
            day,
            norms,
            mealLists,
            trainingDays,
            mode,
            daySheet,
            dayTraining,
            language,
        ) {
            daySheetView(
                day = selectedDay,
                today = today,
                data = day,
                norms = norms,
                mealLists = mealLists,
                trainingDays = trainingDays,
                draftChoice = daySheet.choice,
                draftListId = daySheet.listId,
                trainingInfo = dayTraining,
                language = language,
                draftMeals = daySheet.meals,
                choiceTouched = daySheet.choiceTouched,
            )
        }
    } else {
        null
    }
    val allFoodEntries = remember(language, products, dishes, productsLoaded, dishesLoaded) {
        if (productsLoaded && dishesLoaded) {
            foodEntries(language, products, dishes)
        } else {
            emptyList()
        }
    }
    var searchState by remember { mutableStateOf(SearchResults("", emptyList())) }
    LaunchedEffect(state.addQuery, allFoodEntries) {
        val query = state.addQuery
        val results = if (query.isNotBlank() && allFoodEntries.isNotEmpty()) {
            searchFood(allFoodEntries, query)
        } else {
            emptyList()
        }
        searchState = SearchResults(query, results)
    }
    val query = state.addQuery
    val addView = remember(
        viewedDay,
        addTarget?.meal,
        storedDay,
        previousData,
        today,
        norm != null,
        allFoodEntries,
        history,
        query,
        searchState,
        language,
    ) {
        if (addTarget == null) {
            null
        } else {
            foodAddView(
                day = viewedDay,
                meal = addTarget.meal,
                data = day,
                previous = previousData,
                today = today,
                hasNorm = norm != null,
                allEntries = allFoodEntries,
                history = history,
                query = query,
                searchResults = searchState.results,
                language = language,
                resultsReady = searchState.query == query,
            )
        }
    }
    val amountSheet = state.amount
    val amountViewData = amountSheet?.let { amountView(it, norm != null, language) }
    val numbersSheet = state.numbers
    val numbersViewData = numbersSheet?.let { numbersView(it, language, addReady) }

    fun runWrite(block: suspend () -> Unit) {
        if (!state.beginWrite()) return
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun saveMeals() {
        if (!state.canDone()) return
        val selected = state.markedMeals()
        val needsMode = mode == null
        runWrite {
            actions.setPlainMeals(selected)
            if (needsMode) actions.setMode(FoodMode.PLAIN)
            state.mealsDone()
        }
    }

    fun openDaySheet() {
        if (!contentReady) {
            onMessage(notReady)
            return
        }
        val listId = daySheetInitialListId(
            data = day,
            normId = norm?.normId,
            norms = norms,
            mealLists = mealLists,
        )
        state.openDaySheet(
            day = selectedDay,
            choice = day.choice,
            meals = day.meals,
            listId = listId,
        )
    }

    fun confirmDaySheet() {
        val sheet = state.daySheet ?: return
        if (!contentReady) return
        val pastDay = sheet.day < today
        val needsChoice = sheet.choiceTouched &&
            (sheet.choice != sheet.originalChoice || pastDay)
        val needsMeals = sheet.meals != sheet.originalMeals
        if (!needsChoice && !needsMeals) {
            state.closeDaySheet()
            return
        }
        runWrite {
            if (needsChoice) {
                source.setChoice(sheet.day, sheet.choice)
                state.markDaySheetChoiceSaved()
            }
            if (needsMeals) {
                source.setDayMeals(sheet.day, sheet.meals)
                state.markDaySheetMealsSaved()
            }
            state.closeDaySheet()
        }
    }

    fun selectDaySheetMealList(id: String) {
        val list = mealLists.firstOrNull { it.id == id } ?: return
        val sheet = state.daySheet ?: return
        val normListId = daySheetSelectedNormId(
            day = sheet.day,
            today = today,
            data = day,
            norms = norms,
            trainingDays = trainingDays,
            draftChoice = sheet.choice,
            choiceTouched = sheet.choiceTouched,
        )?.let { normId -> norms.firstOrNull { it.id == normId }?.mealListId }
        if (list.id == normListId) {
            state.selectDaySheetMeals(list.id, null)
        } else {
            state.selectDaySheetMeals(list.id, list.meals)
        }
    }

    fun openNewNormFromDaySheet() {
        if (!contentReady) return
        val sheet = state.daySheet ?: return
        state.openNewNorm(
            origin = NormOrigin.DAY,
            firstMealListId = sheet.listId ?: mealLists.firstOrNull()?.id,
            firstNorm = norms.isEmpty(),
            usedColors = norms.map { it.color },
        )
    }

    fun openNewMealListFromDaySheet() {
        if (!contentReady) return
        state.openNewMealList(MealListOrigin.DAY, language)
    }

    fun handleTrainingCard(card: DayTrainingCard) {
        val programId = card.programId ?: return
        val actions = programActions ?: return
        if (!contentReady) return
        val sheetDay = state.daySheet?.day ?: selectedDay
        when (card.action) {
            DayTrainingAction.REMOVE -> runWrite { actions.skipDay(programId, sheetDay, today) }
            DayTrainingAction.RESTORE -> runWrite { actions.restoreDay(programId, sheetDay) }
            null -> Unit
        }
    }

    fun copyMeal(meal: String) {
        if (!contentReady) return
        val from = previousDate ?: return
        val toDay = selectedDay
        runWrite {
            val ids = source.copyMeal(from, meal, toDay, meal)
            if (ids.isNotEmpty()) state.showUndo(ids)
        }
    }

    fun undoCopy() {
        val ids = state.undoIds
        if (ids.isEmpty()) return
        runWrite {
            val remaining = mutableListOf<String>()
            for (id in ids) {
                try {
                    source.remove(id)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    remaining += id
                }
            }
            if (remaining.isEmpty()) {
                state.clearUndo()
            } else {
                state.showUndo(remaining)
                onMessage(saveFailed)
            }
        }
    }

    fun skipMeal(meal: String) {
        if (!contentReady) return
        val toDay = selectedDay
        val skipped = day.skippedMeals
        runWrite {
            source.setSkipped(toDay, skipped + meal)
        }
    }

    fun returnMeal(meal: String) {
        if (!contentReady) return
        val toDay = selectedDay
        val skipped = day.skippedMeals.filterNot { it.trim().equals(meal.trim(), ignoreCase = true) }
        runWrite {
            source.setSkipped(toDay, skipped)
        }
    }

    fun confirmAddMeal() {
        if (!contentReady) return
        val name = state.validateAddMeal(view.usedMeals) ?: return
        val toDay = selectedDay
        val meals = view.plannedMeals + name
        runWrite {
            source.setDayMeals(toDay, meals)
            state.addMealDone()
        }
    }

    fun removeRecord(id: String) {
        if (!addReady) return
        runWrite {
            source.remove(id)
        }
    }

    fun openRow(row: FoodAddRow) {
        val target = state.addTarget ?: return
        state.showAmount(
            newAmountSheet(
                day = target.day,
                meal = target.meal,
                ref = row.ref,
                name = row.name,
                state = row.state,
                nutrients = row.nutrients,
                units = row.units,
                amount = row.amount,
                language = language,
                unitKind = row.unitKind,
                dish = row.dish,
            ),
        )
    }

    fun toggleRow(row: FoodAddRow) {
        val target = state.addTarget ?: return
        if (!addReady) return
        if (row.checked) {
            val recorded = addView?.recorded?.lastOrNull { it.ref == row.ref } ?: return
            removeRecord(recorded.id)
            return
        }
        runWrite {
            source.addItem(
                target.day,
                target.meal,
                FoodToLog(
                    foodRef = row.ref,
                    name = row.name,
                    state = row.state,
                    amount = row.amount,
                    nutrients = row.nutrients,
                    unit = row.unitKind,
                    unitAmount = row.unitAmount,
                    unitWeighted = row.unitWeighted,
                ),
            )
        }
    }

    fun openRecord(row: FoodRecordRow) {
        val target = state.addTarget ?: return
        state.showAmount(
            entryAmountSheet(
                entry = row.entry,
                day = target.day,
                meal = target.meal,
                units = row.units,
                language = language,
                dish = row.dish,
            ),
        )
    }

    fun openDiaryEntry(line: DiaryEntryLine) {
        val dayEntries = storedDay?.entries ?: return
        val entry = dayEntries.firstOrNull { it.id == line.id } ?: return
        val row = recordRows(
            entries = listOf(entry),
            allEntries = allFoodEntries,
            language = language,
            hasNorm = norm != null,
        ).firstOrNull() ?: return
        state.openAdd(selectedDay, line.meal)
        state.showAmount(
            entryAmountSheet(
                entry = row.entry,
                day = selectedDay,
                meal = line.meal,
                units = row.units,
                language = language,
                dish = row.dish,
            ),
        )
    }

    fun repeatMeal() {
        val target = state.addTarget ?: return
        if (!addReady) return
        if (addView?.repeat == null) return
        val previous = previousData ?: return
        val fromMeal = mealEntries(previous, target.meal).firstOrNull()?.meal ?: target.meal
        runWrite {
            source.copyMeal(previous.day, fromMeal, target.day, target.meal)
        }
    }

    fun confirmAmount() {
        val sheet = state.amount ?: return
        val target = state.addTarget ?: return
        if (!addReady || sheet.isTotals) return
        val amount = sheet.amount() ?: return
        val entryId = sheet.entryId
        if (entryId == null) {
            val nutrients = sheet.nutrients ?: return
            val unitKind = sheet.unitKind.takeIf { it != FoodUnitKind.GRAM }
            val dishUnit = unitKind == FoodUnitKind.PART || unitKind == FoodUnitKind.WHOLE
            val unitAmount = if (dishUnit) sheet.unit().amount else null
            val unitWeighted = if (unitKind == FoodUnitKind.PART && sheet.isDish) {
                sheet.dishCookedWeight != null
            } else {
                true
            }
            runWrite {
                source.addItem(
                    target.day,
                    target.meal,
                    FoodToLog(
                        foodRef = sheet.ref,
                        name = sheet.name,
                        state = sheet.state,
                        amount = amount,
                        nutrients = nutrients,
                        unit = unitKind,
                        unitAmount = unitAmount,
                        unitWeighted = unitWeighted,
                    ),
                )
                state.closeAmount()
            }
        } else {
            runWrite {
                source.updateAmount(entryId, amount, sheet.unitKind)
                state.closeAmount()
            }
        }
    }

    fun editAmountDish() {
        val sheet = state.amount ?: return
        val ref = sheet.ref ?: return
        val dish = dishes.firstOrNull { it.id == ref } ?: return
        if (state.own.editor != null) return
        val unitsByRef = allFoodEntries.associate { it.ref to it.units }
        state.closeAmount()
        state.own.openDishEdit(dish, language, unitsByRef)
    }

    fun removeAmount() {
        val sheet = state.amount ?: return
        val entryId = sheet.entryId ?: return
        if (!addReady) return
        runWrite {
            source.remove(entryId)
            state.closeAmount()
        }
    }

    fun openNumbers() {
        val target = state.addTarget ?: return
        state.openNumbers(target.day, target.meal)
    }

    fun confirmNumbers() {
        val sheet = state.numbers ?: return
        if (!addReady) return
        val totals = numbersTotals(sheet.protein, sheet.fat, sheet.carbs) ?: return
        if (!numbersHasValue(sheet.protein, sheet.fat, sheet.carbs)) return
        val name = sheet.name.trim().ifEmpty { untitledFood(language) }
        runWrite {
            source.addNumbers(sheet.day, sheet.meal, totals, name)
            state.closeNumbers()
        }
    }

    val sheetOpen = state.mealSheetOpen && screen == FoodScreen.MEALS
    val addSheetOpen = state.addMealSheetOpen && screen == FoodScreen.DIARY
    val covered = sheetOpen || daySheetVisible
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().hiddenWhen(covered),
        ) {
            if (screen == FoodScreen.TOTALS) {
                FoodStatsHost(
                    state = state,
                    source = source,
                    language = language,
                    today = today,
                    onMessage = onMessage,
                    onBack = { if (!state.back()) onExit() },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (state.own.editor != null || screen == FoodScreen.MINE) {
                FoodOwnHost(
                    state = state,
                    source = source,
                    language = language,
                    today = today,
                    products = products,
                    dishes = dishes,
                    productsLoaded = productsLoaded,
                    dishesLoaded = dishesLoaded,
                    addReady = addReady,
                    onMessage = onMessage,
                    onInfo = onInfo,
                )
            } else if (addTarget != null && addView != null) {
                FoodAddScreen(
                    view = addView,
                    ready = addReady,
                    amount = amountViewData,
                    numbers = numbersViewData,
                    onBack = { state.back() },
                    onQuery = state::changeAddQuery,
                    onRepeat = ::repeatMeal,
                    onOnlyMacros = ::openNumbers,
                    onOwnProduct = {
                        if (addTarget != null) {
                            state.openOwnProduct(addTarget, name = state.addQuery.trim())
                        }
                    },
                    onOwnDish = {
                        if (addTarget != null) {
                            state.openOwnDish(addTarget, name = state.addQuery.trim())
                        }
                    },
                    onRow = ::openRow,
                    onToggle = ::toggleRow,
                    onRecord = ::openRecord,
                    onRemoveRecord = ::removeRecord,
                    onDone = { state.closeAdd() },
                    onAmountClose = state::closeAmount,
                    onAmountText = state::changeAmountText,
                    onAmountUnit = { kind -> state.selectAmountUnit(kind, language) },
                    onAmountShare = { share -> state.selectAmountShare(share, language) },
                    onAmountEditDish = ::editAmountDish,
                    onAmountStep = { direction -> state.stepAmount(direction, language) },
                    onAmountConfirm = ::confirmAmount,
                    onAmountRemove = ::removeAmount,
                    onNumbersClose = state::closeNumbers,
                    onNumbersName = state::changeNumbersName,
                    onNumbersProtein = state::changeNumbersProtein,
                    onNumbersFat = state::changeNumbersFat,
                    onNumbersCarbs = state::changeNumbersCarbs,
                    onNumbersStepProtein = { direction -> state.stepNumbersProtein(direction, language) },
                    onNumbersStepFat = { direction -> state.stepNumbersFat(direction, language) },
                    onNumbersStepCarbs = { direction -> state.stepNumbersCarbs(direction, language) },
                    onNumbersConfirm = ::confirmNumbers,
                )
            } else if (
                screen == FoodScreen.SETUP ||
                screen == FoodScreen.SETUP_CHECK ||
                screen == FoodScreen.NORM ||
                screen == FoodScreen.MEAL_LIST ||
                screen == FoodScreen.CALC
            ) {
                FoodNormHost(
                    state = state,
                    source = source,
                    language = language,
                    today = today,
                    bodyProfile = bodyProfile,
                    bodyRecords = bodyRecords,
                    bodyLoaded = bodyProfileLoaded && bodyRecordsLoaded,
                    norms = norms,
                    mealLists = mealLists,
                    trainingDays = trainingDays,
                    ready = contentReady,
                    onMessage = onMessage,
                    onInfo = onInfo,
                )
            } else {
                when (screen) {
                    FoodScreen.FIRST -> FoodFirstScreen(
                        onWithNorm = {
                            if (contentReady) {
                                if (norms.isNotEmpty()) {
                                    runWrite {
                                        actions.setMode(FoodMode.NORM)
                                        state.finishSetupConfirm()
                                    }
                                } else {
                                    state.openSetup(fromSettings = false)
                                }
                            }
                        },
                        onWithoutNorm = {
                            if (contentReady) {
                                state.openMeals(plainMeals, language, FoodScreen.FIRST)
                            }
                        },
                        onCalendar = onCalendar,
                    )
                    FoodScreen.MEALS -> FoodMealsScreen(
                        state = state,
                        onBack = { state.back() },
                        onDone = { saveMeals() },
                    )
                    FoodScreen.DIARY -> {
                        val addErrorText = when (state.addMealError) {
                            MealError.EMPTY -> stringResource(Res.string.food_meal_empty)
                            MealError.TOO_LONG -> stringResource(Res.string.food_meal_long)
                            MealError.DUPLICATE -> stringResource(Res.string.food_meal_duplicate)
                            null -> null
                        }
                        FoodDiaryScreen(
                            view = view,
                            contentReady = contentReady,
                            expanded = state.expandedMeals,
                            undoVisible = state.undoIds.isNotEmpty(),
                            addSheetOpen = addSheetOpen,
                            addDraft = state.addMealDraft,
                            addError = addErrorText,
                            addSuggestions = mealSuggestions(language, view.usedMeals),
                            onPrevious = { state.goPrevious(today) },
                            onNext = { state.goNext(today) },
                            onStats = {
                                if (contentReady) {
                                    state.openStats(PeriodKind.WEEK, today, fromCalendar = false)
                                } else {
                                    onMessage(notReady)
                                }
                            },
                            onSettings = state::showSettings,
                            onCalendar = onCalendar,
                            onNormPill = ::openDaySheet,
                            onToggleMeal = state::toggleMealOpen,
                            onEditMeal = { meal ->
                                state.openAdd(selectedDay, meal)
                            },
                            onAddFood = { meal ->
                                state.openAdd(selectedDay, meal)
                            },
                            onCopyMeal = ::copyMeal,
                            onSkipMeal = ::skipMeal,
                            onReturnMeal = ::returnMeal,
                            onUndo = ::undoCopy,
                            onAddMealOpen = state::openAddMealSheet,
                            onAddMealDraft = state::changeAddMealDraft,
                            onAddMealClose = state::closeAddMealSheet,
                            onAddMealConfirm = ::confirmAddMeal,
                            onEntry = ::openDiaryEntry,
                        )
                    }
                    FoodScreen.SETTINGS -> FoodSettingsScreen(
                        norms = if (contentReady) {
                            normRows(norms, mealLists, today, trainingDays, language)
                        } else {
                            emptyList()
                        },
                        mealLists = if (contentReady) mealListRows(mealLists) else emptyList(),
                        mealsSubtitle = mealsSummary(plainMeals, language),
                        ownFoodValue = if (productsLoaded && dishesLoaded) {
                            ownFoodSummary(products, dishes, language)
                        } else {
                            ""
                        },
                        ownFoodSubtitle = if (productsLoaded && dishesLoaded) {
                            ownFoodSubtitle(products, dishes, language)
                        } else {
                            ""
                        },
                        onBack = { state.back() },
                        onMeals = {
                            state.openMeals(plainMeals, language, FoodScreen.SETTINGS)
                        },
                        onNorm = { id ->
                            if (contentReady) {
                                norms.firstOrNull { it.id == id }?.let { norm ->
                                    state.openNormEdit(norm, NormOrigin.SETTINGS)
                                }
                            }
                        },
                        onNewNorm = {
                            if (contentReady) {
                                state.openNewNorm(
                                    origin = NormOrigin.SETTINGS,
                                    firstMealListId = mealLists.firstOrNull()?.id,
                                    firstNorm = norms.isEmpty(),
                                    usedColors = norms.map { it.color },
                                )
                            }
                        },
                        onMealList = { id ->
                            if (contentReady) {
                                mealLists.firstOrNull { it.id == id }?.let { list ->
                                    state.openMealListEdit(list, MealListOrigin.SETTINGS)
                                }
                            }
                        },
                        onNewMealList = {
                            if (contentReady) {
                                state.openNewMealList(MealListOrigin.SETTINGS, language)
                            }
                        },
                        onOwnFood = state::openMine,
                    )
                    else -> Unit
                }
            }
        }
        if (daySheetVisible && daySheetViewData != null) {
            FoodDaySheet(
                view = daySheetViewData,
                enabled = contentReady && !state.saving,
                onClose = state::closeDaySheet,
                onNorm = { row ->
                    if (row.key == "saved") {
                        state.resetDaySheetChoice()
                    } else {
                        state.selectDaySheetChoice(row.choice)
                    }
                },
                onNewNorm = ::openNewNormFromDaySheet,
                onMealList = ::selectDaySheetMealList,
                onNewMealList = ::openNewMealListFromDaySheet,
                onTrainingAction = ::handleTrainingCard,
                onDone = ::confirmDaySheet,
            )
        }
        if (sheetOpen) {
            val errorText = when (state.mealError) {
                MealError.EMPTY -> stringResource(Res.string.food_meal_empty)
                MealError.TOO_LONG -> stringResource(Res.string.food_meal_long)
                MealError.DUPLICATE -> stringResource(Res.string.food_meal_duplicate)
                null -> null
            }
            TextSheet(
                title = stringResource(Res.string.food_meal_sheet_title),
                placeholder = stringResource(Res.string.food_meal_placeholder),
                text = state.mealDraft,
                limit = MealList.MAX_MEAL_NAME,
                onText = state::changeMealDraft,
                onClose = state::closeMealSheet,
                onSave = { state.addOwnMeal() },
                error = errorText,
            )
        }
    }
}
