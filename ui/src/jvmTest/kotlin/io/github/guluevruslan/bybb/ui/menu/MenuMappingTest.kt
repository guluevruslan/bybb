package io.github.guluevruslan.bybb.ui.menu

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.ui.home.HomeState
import io.github.guluevruslan.bybb.ui.home.ProgramCard
import io.github.guluevruslan.bybb.ui.home.ProgramStatus
import io.github.guluevruslan.bybb.ui.home.RunningWorkout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MenuMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)
    private val tomorrow = LocalDate(2026, 12, 25)
    private val dayAfterTomorrow = LocalDate(2026, 12, 26)

    private fun card(
        name: String,
        status: ProgramStatus,
        id: String = name,
    ) = ProgramCard(
        id = id,
        name = name,
        color = ProgramColor.MAIN.first(),
        move = FigureMove.NONE,
        status = status,
    )

    private fun home(
        programs: List<ProgramCard>,
        running: RunningWorkout? = null,
    ) = HomeState(today = today, running = running, programs = programs)

    private val runningBack = RunningWorkout(
        name = "Спина",
        minutes = 12,
        done = 1,
        total = 5,
        move = FigureMove.NONE,
    )

    @Test
    fun runningWorkoutWinsInBothLanguages() {
        val state = home(
            programs = listOf(card("Спина", ProgramStatus.Planned(today, LocalTime(19, 0)))),
            running = runningBack,
        )
        assertEquals("Сейчас идёт: Спина", workoutsMenuSubtitle(state, today, "ru"))
        assertEquals("In progress: Спина", workoutsMenuSubtitle(state, today, "en"))
    }

    @Test
    fun plannedProgramTodayWithAndWithoutTime() {
        val timed = home(listOf(card("Спина", ProgramStatus.Planned(today, LocalTime(19, 0)))))
        assertEquals("Сегодня: Спина в 19:00", workoutsMenuSubtitle(timed, today, "ru"))
        assertEquals("Today: Спина at 19:00", workoutsMenuSubtitle(timed, today, "en"))

        val untimed = home(listOf(card("Спина", ProgramStatus.Planned(today, null))))
        assertEquals("Сегодня: Спина", workoutsMenuSubtitle(untimed, today, "ru"))
        assertEquals("Today: Спина", workoutsMenuSubtitle(untimed, today, "en"))
    }

    @Test
    fun plannedProgramTomorrowWithAndWithoutTime() {
        val timed = home(listOf(card("Спина", ProgramStatus.Planned(tomorrow, LocalTime(7, 5)))))
        assertEquals("Завтра: Спина в 07:05", workoutsMenuSubtitle(timed, today, "ru"))
        assertEquals("Tomorrow: Спина at 07:05", workoutsMenuSubtitle(timed, today, "en"))

        val untimed = home(listOf(card("Спина", ProgramStatus.Planned(tomorrow, null))))
        assertEquals("Завтра: Спина", workoutsMenuSubtitle(untimed, today, "ru"))
        assertEquals("Tomorrow: Спина", workoutsMenuSubtitle(untimed, today, "en"))
    }

    @Test
    fun plannedDateInThePastCountsAsToday() {
        val state = home(listOf(card("Спина", ProgramStatus.Planned(yesterday, LocalTime(19, 0)))))
        assertEquals("Сегодня: Спина в 19:00", workoutsMenuSubtitle(state, today, "ru"))
        assertEquals("Today: Спина at 19:00", workoutsMenuSubtitle(state, today, "en"))
    }

    @Test
    fun severalProgramsOnOneDayTakeEarliestTimeThenListOrder() {
        val state = home(
            listOf(
                card("Без времени", ProgramStatus.Planned(today, null)),
                card("Вечер", ProgramStatus.Planned(today, LocalTime(19, 0))),
                card("Утро", ProgramStatus.Planned(today, LocalTime(8, 30))),
                card("Тоже вечер", ProgramStatus.Planned(today, LocalTime(19, 0))),
            ),
        )
        assertEquals("Сегодня: Утро в 08:30", workoutsMenuSubtitle(state, today, "ru"))

        val tie = home(
            listOf(
                card("Первая", ProgramStatus.Planned(today, LocalTime(19, 0))),
                card("Вторая", ProgramStatus.Planned(today, LocalTime(19, 0))),
            ),
        )
        assertEquals("Сегодня: Первая в 19:00", workoutsMenuSubtitle(tie, today, "ru"))

        val untimed = home(
            listOf(
                card("Первая без времени", ProgramStatus.Planned(today, null)),
                card("Вторая без времени", ProgramStatus.Planned(today, null)),
            ),
        )
        assertEquals("Сегодня: Первая без времени", workoutsMenuSubtitle(untimed, today, "ru"))
    }

    @Test
    fun todayBeatsTomorrowAndLaterDaysAreIgnored() {
        val both = home(
            listOf(
                card("Завтра", ProgramStatus.Planned(tomorrow, LocalTime(8, 0))),
                card("Сегодня", ProgramStatus.Planned(today, LocalTime(20, 0))),
            ),
        )
        assertEquals("Сегодня: Сегодня в 20:00", workoutsMenuSubtitle(both, today, "ru"))

        val later = home(
            listOf(
                card("Позже", ProgramStatus.Planned(dayAfterTomorrow, LocalTime(8, 0))),
                card("Никогда", ProgramStatus.Never),
                card("Последняя", ProgramStatus.Last(yesterday)),
            ),
        )
        assertNull(workoutsMenuSubtitle(later, today, "ru"))
        assertNull(workoutsMenuSubtitle(later, today, "en"))
    }

    private fun entry(
        id: String,
        kcal: Int,
        day: LocalDate = today,
        meal: String = "Обед",
    ) = FoodLogEntry(
        id = id,
        day = day,
        meal = meal,
        position = 0,
        foodRef = null,
        name = "Еда",
        state = null,
        amount = null,
        nutrients = null,
        totals = FoodTotals(kcal = kcal * 10),
        createdAt = 0L,
    )

    private fun day(
        date: LocalDate = today,
        entries: List<FoodLogEntry> = emptyList(),
        choice: DayChoice? = null,
    ) = FoodDay(
        day = date,
        entries = entries,
        choice = choice,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private val usualNorm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val noTraining: (LocalDate) -> Boolean = { false }

    @Test
    fun nutritionShowsLeftOverEatenAndNothing() {
        // The norm is 2110 kcal: 4 * 140 + 9 * 70 + 4 * 230.
        val left = day(entries = listOf(entry("e1", 1123)))
        assertEquals(
            "Осталось 987\u00A0ккал",
            nutritionMenuSubtitle(left, listOf(usualNorm), noTraining, today, "ru"),
        )
        assertEquals(
            "987\u00A0kcal left",
            nutritionMenuSubtitle(left, listOf(usualNorm), noTraining, today, "en"),
        )

        val exact = day(entries = listOf(entry("e1", 2110)))
        assertEquals(
            "Осталось 0\u00A0ккал",
            nutritionMenuSubtitle(exact, listOf(usualNorm), noTraining, today, "ru"),
        )
        assertEquals(
            "0\u00A0kcal left",
            nutritionMenuSubtitle(exact, listOf(usualNorm), noTraining, today, "en"),
        )

        val over = day(entries = listOf(entry("e1", 2230)))
        assertEquals(
            "Сверх нормы 120\u00A0ккал",
            nutritionMenuSubtitle(over, listOf(usualNorm), noTraining, today, "ru"),
        )
        assertEquals(
            "120\u00A0kcal over the norm",
            nutritionMenuSubtitle(over, listOf(usualNorm), noTraining, today, "en"),
        )

        val eaten = day(entries = listOf(entry("e1", 540)))
        assertEquals(
            "Съедено 540\u00A0ккал",
            nutritionMenuSubtitle(eaten, emptyList(), noTraining, today, "ru"),
        )
        assertEquals(
            "540\u00A0kcal eaten",
            nutritionMenuSubtitle(eaten, emptyList(), noTraining, today, "en"),
        )

        val empty = day()
        assertNull(nutritionMenuSubtitle(empty, emptyList(), noTraining, today, "ru"))
        assertEquals(
            "Осталось 2\u00A0110\u00A0ккал",
            nutritionMenuSubtitle(empty, listOf(usualNorm), noTraining, today, "ru"),
        )
        assertEquals(
            "2,110\u00A0kcal left",
            nutritionMenuSubtitle(empty, listOf(usualNorm), noTraining, today, "en"),
        )
    }

    @Test
    fun nutritionUsesTheChoiceAndTrainingDays() {
        val norm = usualNorm.copy(id = "n2", macros = Macros(100, 50, 100), taken = 2L)
        val without = day(choice = DayChoice.WithoutNorm, entries = listOf(entry("e1", 540)))
        assertEquals(
            "Съедено 540\u00A0ккал",
            nutritionMenuSubtitle(without, listOf(usualNorm), noTraining, today, "ru"),
        )

        val withChoice = day(choice = DayChoice.Norm("n2"), entries = listOf(entry("e1", 540)))
        // 4 * 100 + 9 * 50 + 4 * 100 = 1250 kcal, 710 left.
        assertEquals(
            "Осталось 710\u00A0ккал",
            nutritionMenuSubtitle(withChoice, listOf(usualNorm, norm), noTraining, today, "ru"),
        )

        val restNorms = listOf(
            usualNorm.copy(
                id = "t1",
                macros = Macros(100, 50, 100),
                days = NormDays.ByTraining(training = true, rest = false),
                taken = 1L,
            ),
            usualNorm.copy(
                id = "r1",
                macros = Macros(140, 70, 230),
                days = NormDays.ByTraining(training = false, rest = true),
                taken = 2L,
            ),
        )
        val training = day(entries = listOf(entry("e1", 540)))
        assertEquals(
            "Осталось 710\u00A0ккал",
            nutritionMenuSubtitle(training, restNorms, { true }, today, "ru"),
        )
        assertEquals(
            "Осталось 1\u00A0570\u00A0ккал",
            nutritionMenuSubtitle(training, restNorms, { false }, today, "ru"),
        )
    }

    @Test
    fun nutritionGroupsLargeNumbers() {
        val bigNorm = usualNorm.copy(macros = Macros(400, 200, 500), taken = 1L)
        // 4 * 400 + 9 * 200 + 4 * 500 = 1600 + 1800 + 2000 = 5400 kcal.
        val small = day(entries = listOf(entry("e1", 1000)))
        assertEquals(
            "Осталось 4\u00A0400\u00A0ккал",
            nutritionMenuSubtitle(small, listOf(bigNorm), noTraining, today, "ru"),
        )
        assertEquals(
            "4,400\u00A0kcal left",
            nutritionMenuSubtitle(small, listOf(bigNorm), noTraining, today, "en"),
        )
    }

    private fun time(hour: Int, minute: Int = 0) = IntakeTime(LocalTime(hour, minute), 1000)

    private fun item(
        id: String,
        times: List<IntakeTime>,
        from: LocalDate = LocalDate(2026, 12, 1),
    ) = IntakeItem(
        id = id,
        name = "Железо $id",
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
        plans = listOf(
            IntakePlan(
                from = from,
                start = from,
                repeat = IntakeRepeat.EveryDay,
                end = CourseEnd.Never,
                times = times,
            ),
        ),
    )

    private fun record(
        itemId: String,
        time: LocalTime,
        status: IntakeStatus = IntakeStatus.TAKEN,
        day: LocalDate = today,
    ) = IntakeRecord(
        itemId = itemId,
        day = day,
        time = time,
        status = status,
        amountMilli = 1000,
        takenAt = if (status == IntakeStatus.TAKEN) LocalDateTime(day, time) else null,
    )

    @Test
    fun supplementsCountTakenLinesOfToday() {
        val items = listOf(
            item("a", listOf(time(8), time(13), time(20))),
            item("b", listOf(time(9), time(21))),
        )
        val records = listOf(
            record("a", LocalTime(8, 0)),
            record("b", LocalTime(9, 0), IntakeStatus.SKIPPED),
            record("a", LocalTime(13, 0)),
        )
        assertEquals(
            "Сегодня принято 2 из 5",
            supplementsMenuSubtitle(items, records, today, "ru"),
        )
        assertEquals(
            "2 of 5 taken today",
            supplementsMenuSubtitle(items, records, today, "en"),
        )
    }

    @Test
    fun supplementsIgnoreOtherDaysAndShowNothingWithoutLines() {
        val items = listOf(item("a", listOf(time(8))))
        val yesterdayRecord = record("a", LocalTime(8, 0), day = yesterday)
        assertEquals(
            "Сегодня принято 0 из 1",
            supplementsMenuSubtitle(items, listOf(yesterdayRecord), today, "ru"),
        )
        assertEquals(
            "0 of 1 taken today",
            supplementsMenuSubtitle(items, listOf(yesterdayRecord), today, "en"),
        )

        val empty = emptyList<IntakeItem>()
        assertNull(supplementsMenuSubtitle(empty, emptyList(), today, "ru"))
        val future = listOf(item("a", listOf(time(8)), from = tomorrow))
        assertNull(supplementsMenuSubtitle(future, emptyList(), today, "ru"))
        assertNull(supplementsMenuSubtitle(future, emptyList(), today, "en"))
    }
}
