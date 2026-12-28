package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.ui.card.ExerciseCardScreen
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import kotlinx.datetime.LocalDate

internal fun exerciseCardBest(
    day: Int,
    month: Int,
    weightGrams: Int,
    reps: Int = 10,
) = BestSet(
    workoutId = "w-$month-$day",
    date = LocalDate(2026, month, day),
    values = SetValues(weightGrams = weightGrams, reps = reps),
)

@Composable
internal fun ExerciseCardScreenshotContent(
    state: ExerciseCardState,
    backTitle: String,
    today: LocalDate,
) {
    ExerciseCardScreen(
        state = state,
        backTitle = backTitle,
        onBack = {},
        onAdd = {},
        onEdit = {},
        onDone = {},
        today = today,
    )
}
