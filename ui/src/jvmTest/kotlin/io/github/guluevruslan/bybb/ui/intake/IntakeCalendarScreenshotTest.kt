package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

class IntakeCalendarScreenshotTest {
    private val today = LocalDate(2026, 12, 24)
    private val month = YearMonth(2026, 12)

    private fun item(
        id: String,
        name: String,
        times: List<LocalTime>,
    ): IntakeItem = IntakeItem(
        id = id,
        name = name,
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(
                from = LocalDate(2026, 12, 1),
                start = LocalDate(2026, 12, 1),
                repeat = IntakeRepeat.EveryDay,
                end = CourseEnd.Never,
                times = times.map { IntakeTime(it, 1000) },
            ),
        ),
    )

    private val items = listOf(
        item("i1", "Железо", listOf(LocalTime(8, 0), LocalTime(13, 0), LocalTime(20, 0))),
        item("i2", "Витамин D", listOf(LocalTime(9, 0))),
    )

    private val slots = listOf(
        "i1" to LocalTime(8, 0),
        "i1" to LocalTime(13, 0),
        "i1" to LocalTime(20, 0),
        "i2" to LocalTime(9, 0),
    )

    private fun record(
        day: Int,
        slot: Int,
        status: IntakeStatus,
    ): IntakeRecord {
        val (itemId, time) = slots[slot]
        return IntakeRecord(
            itemId = itemId,
            day = LocalDate(2026, 12, day),
            time = time,
            status = status,
            amountMilli = 1000,
            takenAt = if (status == IntakeStatus.TAKEN) {
                LocalDateTime(LocalDate(2026, 12, day), time)
            } else {
                null
            },
        )
    }

    private val records: List<IntakeRecord> = buildList {
        for (day in 1..21) {
            when (day % 5) {
                0 -> for (slot in 0..3) add(record(day, slot, IntakeStatus.TAKEN))
                1 -> {
                    for (slot in 0..2) add(record(day, slot, IntakeStatus.TAKEN))
                    add(record(day, 3, IntakeStatus.SKIPPED))
                }
                2 -> {
                    add(record(day, 0, IntakeStatus.TAKEN))
                    add(record(day, 1, IntakeStatus.TAKEN))
                }
                3 -> for (slot in 0..3) add(record(day, slot, IntakeStatus.SKIPPED))
                else -> add(record(day, 0, IntakeStatus.TAKEN))
            }
        }
        add(record(22, 0, IntakeStatus.TAKEN))
        add(record(22, 1, IntakeStatus.TAKEN))
        add(record(22, 2, IntakeStatus.SKIPPED))
        add(record(24, 0, IntakeStatus.TAKEN))
    }

    @Composable
    private fun CalendarContent(
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        language: String,
        selectedDay: LocalDate?,
    ) {
        val state = remember { IntakeState(calendarDay = selectedDay) }
        val source = remember(items, records) {
            IntakeSource(
                items = flowOf(items),
                records = { _, _ -> flowOf(records) },
            )
        }
        HistoryScreen(
            state = historyState(
                history = emptyList(),
                month = month,
                today = today,
            ),
            backTitle = stringResource(Res.string.title_workouts),
            onBack = {},
            onPrevious = {},
            onNext = {},
            onWorkout = {},
            calendarKind = CalendarKind.INTAKES,
            onCalendarKind = {},
            intakes = {
                IntakeCalendarHost(
                    state = state,
                    source = source,
                    language = language,
                    today = today,
                    onMessage = {},
                    onOpenDay = {},
                )
            },
        )
    }

    @Test
    fun calendarIntakes() = screenshots("calendar-intakes") {
        CalendarContent(
            items = items,
            records = records,
            language = "ru",
            selectedDay = LocalDate(2026, 12, 22),
        )
    }

    @Test
    fun calendarIntakesEn() = screenshots(
        name = "calendar-intakes-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        CalendarContent(
            items = items,
            records = records,
            language = "en",
            selectedDay = LocalDate(2026, 12, 22),
        )
    }

    @Test
    fun calendarIntakesEmpty() = screenshots(
        name = "calendar-intakes-empty",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        CalendarContent(
            items = emptyList(),
            records = emptyList(),
            language = "ru",
            selectedDay = today,
        )
    }

    @Test
    fun calendarIntakesFourWithLongName() = screenshots(
        name = "calendar-intakes-long-name",
        screens = listOf(
            TestScreen.PHONE360,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        val longItems = listOf(
            item(
                "long",
                "Магний с витамином B6 и длинным названием препарата для проверки переноса строк",
                listOf(LocalTime(8, 0), LocalTime(14, 0)),
            ),
            item("d", "Витамин D3", listOf(LocalTime(9, 0))),
            item("omega", "Омега-3", listOf(LocalTime(20, 0))),
        )
        val longRecords = listOf(
            IntakeRecord(
                itemId = "long",
                day = today,
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(today, LocalTime(8, 5)),
            ),
            IntakeRecord(
                itemId = "long",
                day = today,
                time = LocalTime(14, 0),
                status = IntakeStatus.SKIPPED,
                amountMilli = 1000,
                takenAt = null,
            ),
            IntakeRecord(
                itemId = "d",
                day = today,
                time = LocalTime(9, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(today, LocalTime(9, 10)),
            ),
        )
        CalendarContent(
            items = longItems,
            records = longRecords,
            language = "ru",
            selectedDay = today,
        )
    }
}
