package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class IntakeListItemScreensTest {
    private val today = LocalDate(2026, 12, 24)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(IntakeTime(LocalTime(8, 0), 1000)),
    ) = IntakePlan(from = from, start = start, repeat = repeat, end = end, times = times)

    private fun item(
        id: String,
        name: String,
        unit: DoseUnit = DoseUnit.CAPSULE,
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        meal = MealRelation.ANY,
        plans = plans,
        pauses = pauses,
    )

    private fun finishedRecords(): List<IntakeRecord> =
        (1..13).map { dayNumber ->
            IntakeRecord(
                itemId = "f1",
                day = LocalDate(2026, 12, dayNumber),
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(LocalDate(2026, 12, dayNumber), LocalTime(8, 10)),
            )
        }

    private fun listItems(): List<IntakeItem> = listOf(
        item(
            id = "a1",
            name = "Омега-3",
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        ),
        item(
            id = "b1",
            name = "Магний",
            unit = DoseUnit.TABLET,
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 10),
                    repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
                ),
            ),
        ),
        item(
            id = "f1",
            name = "Цинк",
            unit = DoseUnit.TABLET,
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        ),
    )

    @Composable
    private fun Content(
        items: List<IntakeItem>,
        records: List<IntakeRecord> = emptyList(),
        stateFactory: () -> IntakeState,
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
            language = "ru",
            today = today,
            currentTime = { LocalTime(10, 15) },
            onMessage = {},
            onCalendar = {},
        )
    }

    private val pageScreens = listOf(
        TestScreen.NORMAL,
        TestScreen.NORMAL_DARK,
        TestScreen.NARROW,
        TestScreen.PHONE360,
        TestScreen.BIG_FONT,
        TestScreen.LANDSCAPE,
    )

    @Test
    fun intakeList() = screenshots(
        name = "intake-list",
        screens = pageScreens,
    ) {
        Content(
            items = listItems(),
            records = finishedRecords(),
            stateFactory = {
                IntakeState().apply { openList() }
            },
        )
    }

    @Test
    fun intakeItemCourse() = screenshots(
        name = "intake-item-course",
        screens = pageScreens,
    ) {
        val course = item(
            id = "c1",
            name = "Витамин D3",
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 13),
                    end = CourseEnd.Length(30, PeriodUnit.DAY),
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(20, 0), 2000),
                    ),
                ),
            ),
        )
        Content(
            items = listOf(course),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("c1")
                }
            },
        )
    }

    @Test
    fun intakeItemEndless() = screenshots(
        name = "intake-item-endless",
        screens = pageScreens,
    ) {
        val endless = item(id = "e1", name = "Омега-3")
        Content(
            items = listOf(endless),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("e1")
                }
            },
        )
    }

    @Test
    fun intakeItemPaused() = screenshots(
        name = "intake-item-paused",
        screens = pageScreens,
    ) {
        val paused = item(
            id = "p1",
            name = "Магний",
            unit = DoseUnit.TABLET,
            pauses = listOf(IntakePause(LocalDate(2026, 12, 20), null)),
        )
        Content(
            items = listOf(paused),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                }
            },
        )
    }

    @Test
    fun intakeItemFinished() = screenshots(
        name = "intake-item-finished",
        screens = pageScreens,
    ) {
        val finished = item(
            id = "f1",
            name = "Цинк",
            unit = DoseUnit.TABLET,
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        )
        Content(
            items = listOf(finished),
            records = finishedRecords(),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("f1")
                }
            },
        )
    }
}
