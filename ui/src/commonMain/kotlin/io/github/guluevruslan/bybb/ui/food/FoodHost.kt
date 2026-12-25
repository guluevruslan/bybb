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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.data.FoodMode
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
import org.jetbrains.compose.resources.stringResource

/**
 * The host of the Food tab: chooses the board from the saved mode and the FoodState,
 * collects the mode and plain meals, and runs the writes.
 */
@Composable
fun FoodHost(
    state: FoodState,
    source: FoodSource,
    actions: FoodActions,
    language: String,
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

    if (!modeLoaded || !mealsLoaded) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }

    val screen = state.screen ?: if (mode == null) FoodScreen.FIRST else FoodScreen.DIARY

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

    val sheetOpen = state.mealSheetOpen && screen == FoodScreen.MEALS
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
                FoodScreen.DIARY -> FoodDiaryScreen(
                    onSettings = state::showSettings,
                    onWorkouts = onWorkouts,
                    onHistory = onHistory,
                )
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
