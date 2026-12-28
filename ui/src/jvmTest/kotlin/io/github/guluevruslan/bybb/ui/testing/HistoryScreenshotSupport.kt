package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal fun historyWorkout(
    id: String,
    name: String,
    color: ProgramColor,
    date: LocalDate,
    minutes: Int,
    hour: Int = 18,
): HistoryWorkout {
    val month = (date.month.ordinal + 1).toString().padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')
    val hourText = hour.toString().padStart(2, '0')
    val startedAt = Instant.parse("${date.year}-$month-${day}T$hourText:00:00Z")
    return HistoryWorkout(
        id = id,
        name = name,
        color = color,
        startedAt = startedAt,
        finishedAt = startedAt + minutes.minutes,
        offset = UtcOffset(seconds = 0),
    )
}

internal fun historyProgram(
    id: String,
    name: String,
    color: ProgramColor,
    days: Map<DayOfWeek, LocalTime?>,
): Program = Program(
    id = id,
    name = name,
    color = color,
    schedule = Schedule(Repeat.Weekly(days)),
    items = emptyList(),
    lastWorkout = null,
)

@Composable
internal fun HistoryScreenshotContent(
    history: List<HistoryWorkout>?,
    month: YearMonth,
    today: LocalDate,
    programs: List<Program> = emptyList(),
    selectedDay: LocalDate? = null,
    backTitle: String,
) {
    HistoryScreen(
        history = history,
        month = month,
        today = today,
        programs = programs,
        selectedDay = selectedDay,
        backTitle = backTitle,
        onBack = {},
        onPrevious = {},
        onNext = {},
        onWorkout = {},
    )
}
