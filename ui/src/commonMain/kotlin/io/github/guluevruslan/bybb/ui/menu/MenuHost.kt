package io.github.guluevruslan.bybb.ui.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.home.homeState
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.rememberRunningMinutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

private sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
    data object Failed : Load<Nothing>
}

private fun <T> Load<T>.valueOrNull(): T? = when (this) {
    is Load.Ready -> value
    else -> null
}

private fun liveOrFixed(text: String?): MenuSubtitle =
    if (text == null) MenuSubtitle.Fixed else MenuSubtitle.Live(text)

@Composable
private fun <T> collectFlow(flow: Flow<T>, resetKey: Any?): Load<T> {
    var state by remember(flow, resetKey) { mutableStateOf<Load<T>>(Load.Loading) }
    LaunchedEffect(flow, resetKey) {
        try {
            flow.collect { state = Load.Ready(it) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            state = Load.Failed
        }
    }
    return state
}

/**
 * The host of the menu: collects the flows of the live subtitles only while the menu is on
 * the screen and shows the menu with the subtitles of today.
 */
@Composable
fun MenuHost(
    onCalendar: () -> Unit,
    onBody: () -> Unit,
    onWorkouts: () -> Unit,
    onNutrition: () -> Unit,
    onSupplements: () -> Unit,
    onSettings: () -> Unit,
    onFeedback: () -> Unit,
    onPrivacy: () -> Unit,
    programs: Flow<List<Program>>,
    ownExercises: Flow<List<CatalogExercise>>,
    workout: Flow<Workout?>,
    foodSource: FoodSource,
    intakeSource: IntakeSource,
    today: LocalDate,
    language: String,
    now: () -> Instant,
    modifier: Modifier = Modifier,
) {
    val programsState = collectFlow(programs, today)
    val ownState = collectFlow(ownExercises, today)
    val workoutState = collectFlow(workout, today)
    val programsValue = programsState.valueOrNull()
    val own = ownState.valueOrNull()
    val currentWorkout = workoutState.valueOrNull()
    val library = remember(own) { own?.let { ExerciseLibrary(it) } }
    val runningMinutes = rememberRunningMinutes(currentWorkout?.startedAt, now)
    val home = remember(programsValue, today, library, currentWorkout, runningMinutes) {
        if (programsValue != null && library != null) {
            homeState(programsValue, today, library, currentWorkout, runningMinutes)
        } else {
            null
        }
    }
    val workoutsSubtitle = when {
        programsState is Load.Failed || ownState is Load.Failed || workoutState is Load.Failed ->
            MenuSubtitle.Fixed
        programsState is Load.Loading || ownState is Load.Loading || workoutState is Load.Loading ->
            MenuSubtitle.Loading
        home == null -> MenuSubtitle.Fixed
        else -> liveOrFixed(workoutsMenuSubtitle(home, today, language))
    }

    val dayFlow = remember(foodSource, today) { foodSource.day(today) }
    val recordsFlow = remember(intakeSource, today) { intakeSource.records(today, today) }
    val dayState = collectFlow(dayFlow, today)
    val normsState = collectFlow(foodSource.norms, today)
    val trainingState = collectFlow(foodSource.trainingDays, today)
    val day = dayState.valueOrNull()
    val norms = normsState.valueOrNull()
    val trainingDays = trainingState.valueOrNull()
    val nutritionSubtitle = when {
        dayState is Load.Failed || normsState is Load.Failed || trainingState is Load.Failed ->
            MenuSubtitle.Fixed
        day == null || norms == null || trainingDays == null -> MenuSubtitle.Loading
        day.day != today -> MenuSubtitle.Loading
        else -> liveOrFixed(nutritionMenuSubtitle(day, norms, trainingDays, today, language))
    }

    val itemsState = collectFlow(intakeSource.items, today)
    val recordsState = collectFlow(recordsFlow, today)
    val items = itemsState.valueOrNull()
    val records = recordsState.valueOrNull()
    val supplementsSubtitle = when {
        itemsState is Load.Failed || recordsState is Load.Failed -> MenuSubtitle.Fixed
        items == null || records == null -> MenuSubtitle.Loading
        else -> liveOrFixed(supplementsMenuSubtitle(items, records, today, language))
    }

    MenuScreen(
        onCalendar = onCalendar,
        onBody = onBody,
        onWorkouts = onWorkouts,
        onNutrition = onNutrition,
        onSupplements = onSupplements,
        onSettings = onSettings,
        onFeedback = onFeedback,
        onPrivacy = onPrivacy,
        workoutsSubtitle = workoutsSubtitle,
        nutritionSubtitle = nutritionSubtitle,
        supplementsSubtitle = supplementsSubtitle,
        modifier = modifier,
    )
}
