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
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.resolveDay
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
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
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val UndoDurationNanos = 5_000_000_000L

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
    onWorkouts: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val notReady = stringResource(Res.string.screen_not_ready)
    val saveFailed = stringResource(Res.string.save_changes_failed)

    var modeLoaded by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf<FoodMode?>(null) }
    LaunchedEffect(source.mode) {
        source.mode.collect {
            mode = it
            modeLoaded = true
        }
    }
    var mealsLoaded by remember { mutableStateOf(false) }
    var plainMeals by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(source.plainMeals) {
        source.plainMeals.collect {
            plainMeals = it
            mealsLoaded = true
        }
    }
    var norms by remember { mutableStateOf(emptyList<Norm>()) }
    LaunchedEffect(source.norms) {
        source.norms.collect { norms = it }
    }
    var mealLists by remember { mutableStateOf(emptyList<MealList>()) }
    LaunchedEffect(source.mealLists) {
        source.mealLists.collect { mealLists = it }
    }
    var products by remember { mutableStateOf(emptyList<OwnProduct>()) }
    LaunchedEffect(source.products) {
        source.products.collect { products = it }
    }
    var dishes by remember { mutableStateOf(emptyList<Dish>()) }
    LaunchedEffect(source.dishes) {
        source.dishes.collect { dishes = it }
    }

    val screen = state.screen ?: if (mode == null) FoodScreen.FIRST else FoodScreen.DIARY
    val selectedDay = state.currentDay(today)
    var dayData by remember { mutableStateOf<FoodDay?>(null) }
    LaunchedEffect(source, selectedDay) {
        dayData = null
        try {
            source.day(selectedDay).collect { dayData = it }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Unit
        }
    }
    var previousDate by remember { mutableStateOf<LocalDate?>(null) }
    var previousData by remember { mutableStateOf<FoodDay?>(null) }
    LaunchedEffect(source, selectedDay) {
        previousDate = null
        previousData = null
        val prev = try {
            source.previousDay(selectedDay)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (prev != null) {
            previousDate = prev
            try {
                source.day(prev).collect { previousData = it }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Unit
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

    val day = dayData?.takeIf { it.day == selectedDay } ?: FoodDay(
        day = selectedDay,
        entries = emptyList(),
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )
    val norm = resolveDay(
        day = selectedDay,
        today = today,
        choice = day.choice,
        saved = day.saved,
        norms = norms,
        isTraining = { false },
        counting = mode == FoodMode.NORM,
    )
    val view = diaryView(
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
    )

    fun saveMeals() {
        if (!state.canDone()) return
        if (!state.beginWrite()) return
        val selected = state.markedMeals()
        val needsMode = mode == null
        scope.launch {
            try {
                actions.setPlainMeals(selected)
                if (needsMode) actions.setMode(FoodMode.PLAIN)
                state.mealsDone()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun changeCounting(next: Boolean) {
        if (next) {
            onMessage(notReady)
            return
        }
        if (!state.beginWrite()) return
        scope.launch {
            try {
                actions.setMode(FoodMode.PLAIN)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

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

    fun copyMeal(meal: String) {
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
        val toDay = selectedDay
        val skipped = day.skippedMeals
        runWrite {
            source.setSkipped(toDay, skipped + meal)
        }
    }

    fun returnMeal(meal: String) {
        val toDay = selectedDay
        val skipped = day.skippedMeals.filterNot { it.trim().equals(meal.trim(), ignoreCase = true) }
        runWrite {
            source.setSkipped(toDay, skipped)
        }
    }

    fun confirmAddMeal() {
        val name = state.validateAddMeal(view.usedMeals) ?: return
        val toDay = selectedDay
        val meals = view.plannedMeals + name
        if (!state.beginWrite()) return
        scope.launch {
            try {
                source.setDayMeals(toDay, meals)
                state.addMealDone()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    val sheetOpen = state.mealSheetOpen && screen == FoodScreen.MEALS
    val addSheetOpen = state.addMealSheetOpen && screen == FoodScreen.DIARY
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = if (sheetOpen) {
                Modifier.fillMaxSize().clearAndSetSemantics {}
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            when (screen) {
                FoodScreen.FIRST -> FoodFirstScreen(
                    onWithNorm = { onMessage(notReady) },
                    onWithoutNorm = {
                        state.openMeals(plainMeals, language, FoodScreen.FIRST)
                    },
                    onWorkouts = onWorkouts,
                    onHistory = onHistory,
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
                        expanded = state.expandedMeals,
                        undoVisible = state.undoIds.isNotEmpty(),
                        addSheetOpen = addSheetOpen,
                        addDraft = state.addMealDraft,
                        addError = addErrorText,
                        addSuggestions = mealSuggestions(language, view.usedMeals),
                        onPrevious = { state.goPrevious(today) },
                        onNext = { state.goNext(today) },
                        onStats = { onMessage(notReady) },
                        onSettings = state::showSettings,
                        onNormPill = { onMessage(notReady) },
                        onToggleMeal = state::toggleMealOpen,
                        onEditMeal = { meal ->
                            state.openAdd(selectedDay, meal)
                            onMessage(notReady)
                        },
                        onAddFood = { meal ->
                            state.openAdd(selectedDay, meal)
                            onMessage(notReady)
                        },
                        onCopyMeal = ::copyMeal,
                        onSkipMeal = ::skipMeal,
                        onReturnMeal = ::returnMeal,
                        onUndo = ::undoCopy,
                        onAddMealOpen = state::openAddMealSheet,
                        onAddMealDraft = state::changeAddMealDraft,
                        onAddMealClose = state::closeAddMealSheet,
                        onAddMealConfirm = ::confirmAddMeal,
                        onEntry = { onMessage(notReady) },
                        onWorkouts = onWorkouts,
                        onHistory = onHistory,
                    )
                }
                FoodScreen.SETTINGS -> FoodSettingsScreen(
                    counting = mode == FoodMode.NORM,
                    mealsSubtitle = mealsSummary(plainMeals, language),
                    onBack = { state.back() },
                    onCountingChange = ::changeCounting,
                    onMeals = {
                        state.openMeals(plainMeals, language, FoodScreen.SETTINGS)
                    },
                )
            }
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
