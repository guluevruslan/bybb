package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.ui.common.collectLoaded
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The norms, training days and the choice of today shared by the calendar and the
 * statistics. [loaded] is true only when all three flows have delivered a value.
 */
internal class FoodDayContext(
    val norms: List<Norm>,
    val trainingDays: (LocalDate) -> Boolean,
    val todayChoice: DayChoice?,
    val loaded: Boolean,
)

/**
 * Collects the norms, the training days and the choice of today once per [source].
 * The norms keep their old value while a new source loads, the training days drop it,
 * and the choice of today keeps its value when only [today] changes. A failure shows
 * the existing error message through [onFailed].
 */
@Composable
internal fun rememberFoodDayContext(
    source: FoodSource,
    today: LocalDate,
    onFailed: () -> Unit,
): FoodDayContext {
    val normsState = collectLoaded<List<Norm>>(
        initial = emptyList(),
        effectKeys = listOf(source),
        loadedKey = source,
        valueKey = Unit,
        onFailed = onFailed,
    ) { source.norms }
    val trainingDaysState = collectLoaded<(LocalDate) -> Boolean>(
        initial = { _: LocalDate -> false },
        effectKeys = listOf(source, today),
        loadedKey = source,
        valueKey = source,
        onFailed = onFailed,
    ) { source.trainingDays }
    val todayState = collectLoaded<DayChoice?>(
        initial = null,
        effectKeys = listOf(source, today),
        loadedKey = source,
        valueKey = Unit,
        onFailed = onFailed,
    ) { source.day(today).map { it.choice } }
    return FoodDayContext(
        norms = normsState.value,
        trainingDays = trainingDaysState.value,
        todayChoice = todayState.value,
        loaded = normsState.loaded && trainingDaysState.loaded && todayState.loaded,
    )
}
