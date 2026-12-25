package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.model.SetValues
import kotlinx.datetime.LocalDate

/** The best working set of an exercise in one finished workout. */
data class BestSet(
    val workoutId: String,
    val date: LocalDate,
    val values: SetValues,
)
