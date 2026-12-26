package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * The flows and functions of the intake repository, passed to the UI as one parameter.
 * The app module builds it from the repository; tests and previews replace the parts they need.
 */
data class IntakeSource(
    val items: Flow<List<IntakeItem>> = flowOf(emptyList()),
    val records: (LocalDate, LocalDate) -> Flow<List<IntakeRecord>> = { _, _ -> flowOf(emptyList()) },
    val mark: suspend (IntakeRecord) -> Unit = {},
    val markAll: suspend (List<IntakeRecord>) -> Unit = {},
    val clearMark: suspend (String, LocalDate, LocalTime) -> Unit = { _, _, _ -> },
    val saveItem: suspend (IntakeItem) -> String = { "" },
    val deleteItem: suspend (String) -> Unit = {},
)
