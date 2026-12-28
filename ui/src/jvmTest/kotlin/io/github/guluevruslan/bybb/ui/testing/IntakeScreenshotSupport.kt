package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.ui.intake.IntakeHost
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.intake.IntakeState
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal fun intakePlan(
    from: LocalDate,
    start: LocalDate = from,
    repeat: IntakeRepeat = IntakeRepeat.EveryDay,
    end: CourseEnd = CourseEnd.Never,
    time: LocalTime = LocalTime(8, 0),
    amountMilli: Int = 1000,
) = IntakePlan(
    from = from,
    start = start,
    repeat = repeat,
    end = end,
    times = listOf(IntakeTime(time, amountMilli)),
)

internal fun intakeItem(
    id: String,
    name: String,
    unit: DoseUnit,
    meal: MealRelation,
    plans: List<IntakePlan>,
) = IntakeItem(
    id = id,
    name = name,
    unit = unit,
    plans = plans.map { plan ->
        plan.copy(times = plan.times.map { time -> time.copy(meal = meal) })
    },
)

@Composable
internal fun IntakeDayScreenshotContent(
    items: List<IntakeItem>,
    today: LocalDate,
    records: List<IntakeRecord> = emptyList(),
    language: String = "ru",
    currentTime: LocalTime = LocalTime(10, 15),
    stateFactory: () -> IntakeState = { IntakeState() },
) {
    val state = remember { stateFactory() }
    val source = remember(items, records) {
        IntakeSource(
            items = flowOf(items),
            records = { _, _ -> flowOf(records) },
        )
    }
    IntakeHost(
        state = state,
        source = source,
        language = language,
        today = today,
        currentTime = { currentTime },
        onMessage = {},
        onCalendar = {},
    )
}
