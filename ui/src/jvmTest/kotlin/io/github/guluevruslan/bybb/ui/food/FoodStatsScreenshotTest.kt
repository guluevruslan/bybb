package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class FoodStatsScreenshotTest {
    private val today = LocalDate(2027, 1, 22)
    private val macros = Macros(140, 70, 230)
    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = macros,
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )
    private val saved = SavedNorm("Обычная", 0x1F3FD6, macros)

    private fun eaten(
        kcal: Int,
        protein: Int,
        fat: Int,
        carbs: Int,
    ): Eaten = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    private fun daySum(
        day: Int,
        kcal: Int,
        protein: Int = 120,
        fat: Int = 60,
        carbs: Int = 200,
    ): FoodDaySum = FoodDaySum(
        day = LocalDate(2027, 1, day),
        eaten = eaten(kcal, protein, fat, carbs),
        saved = if (day == today.day) null else SavedDay.WithNorm(saved),
    )

    private val sums = listOf(
        daySum(1, 2178),
        daySum(2, 2041),
        daySum(3, 2712),
        daySum(4, 2178),
        daySum(5, 2041),
        daySum(6, 2178),
        daySum(7, 2041),
        daySum(8, 2041),
        daySum(9, 2178),
        daySum(10, 2712),
        daySum(11, 2041),
        daySum(12, 2178),
        daySum(13, 1353),
        daySum(14, 2178),
        daySum(15, 2041),
        daySum(16, 2041),
        daySum(17, 2178),
        daySum(18, 2041, 150, 80, 160),
        daySum(19, 2712, 160, 85, 180),
        daySum(20, 1353, 130, 65, 150),
        daySum(21, 1602, 144, 74, 170),
        daySum(22, 1123, 50, 30, 70),
    )

    private fun source() = FoodSource(
        mode = flowOf(FoodMode.NORM),
        plainMeals = flowOf(listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        norms = flowOf(listOf(norm)),
        trainingDays = flowOf({ _: LocalDate -> false }),
        range = { from, to -> flowOf(sums.filter { it.day >= from && it.day <= to }) },
        day = { date ->
            flowOf(
                FoodDay(
                    day = date,
                    entries = emptyList(),
                    choice = null,
                    meals = null,
                    skippedMeals = emptyList(),
                    saved = if (date < today) SavedDay.NoNorm else null,
                ),
            )
        },
    )

    @Composable
    private fun StatsContent(kind: PeriodKind, selected: LocalDate?) {
        val foodSource = remember { source() }
        val state = remember {
            FoodState().apply {
                openStats(kind, today, fromCalendar = false)
                if (selected != null) selectStatsDay(selected)
            }
        }
        FoodHost(
            state = state,
            source = foodSource,
            actions = NoFoodActions,
            language = "ru",
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Composable
    private fun StatsContentEn() {
        val foodSource = remember { source() }
        val state = remember {
            FoodState().apply {
                openStats(PeriodKind.WEEK, today, fromCalendar = false)
                selectStatsDay(LocalDate(2027, 1, 19))
            }
        }
        FoodHost(
            state = state,
            source = foodSource,
            actions = NoFoodActions,
            language = "en",
            today = today,
            onMessage = {},
            onWorkouts = {},
            onHistory = {},
        )
    }

    @Composable
    private fun CalendarContent() {
        val foodSource = remember { source() }
        val state = remember {
            FoodState().apply { selectCalendarDay(LocalDate(2027, 1, 19)) }
        }
        val startedAt = Instant.parse("2027-01-20T18:00:00Z")
        val workout = HistoryWorkout(
            id = "w1",
            name = "Спина",
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 58.minutes,
            offset = UtcOffset(seconds = 0),
        )
        HistoryScreen(
            state = historyState(
                history = listOf(workout),
                month = YearMonth(2027, 1),
                today = today,
            ),
            onSettings = {},
            onExport = {},
            onPrevious = {},
            onNext = {},
            onWorkout = {},
            onHome = {},
            calendarKind = CalendarKind.NUTRITION,
            onCalendarKind = {},
            nutrition = {
                FoodCalendarHost(
                    state = state,
                    source = foodSource,
                    language = "ru",
                    today = today,
                    onMessage = {},
                    onOpenDay = {},
                    onOpenTotals = {},
                )
            },
        )
    }

    @Test
    fun foodWeek() = screenshots(
        name = "food-week",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        StatsContent(PeriodKind.WEEK, LocalDate(2027, 1, 19))
    }

    @Test
    fun foodMonth() = screenshots(
        name = "food-month",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        StatsContent(PeriodKind.MONTH, LocalDate(2027, 1, 10))
    }

    @Test
    fun foodWeekEn() = screenshots(
        name = "food-week-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        StatsContentEn()
    }

    @Test
    fun calendarFood() = screenshots(
        name = "calendar-food",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
        ),
    ) {
        CalendarContent()
    }
}
