package io.github.guluevruslan.bybb.ui.store

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.ui.card.CardAction
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_last_time
import io.github.guluevruslan.bybb.ui.home.HomeState
import io.github.guluevruslan.bybb.ui.home.ProgramCard
import io.github.guluevruslan.bybb.ui.home.ProgramStatus
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.testing.BodyMetricScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.ExerciseCardScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.FoodDiaryScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.HistoryScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.HomeScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.IntakeDayScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.LogScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.bodyRecord
import io.github.guluevruslan.bybb.ui.testing.exerciseCardBest
import io.github.guluevruslan.bybb.ui.testing.foodEntry
import io.github.guluevruslan.bybb.ui.testing.historyProgram
import io.github.guluevruslan.bybb.ui.testing.historyWorkout
import io.github.guluevruslan.bybb.ui.testing.intakeItem
import io.github.guluevruslan.bybb.ui.testing.intakePlan
import io.github.guluevruslan.bybb.ui.testing.logDraft
import io.github.guluevruslan.bybb.ui.testing.logSlots
import io.github.guluevruslan.bybb.ui.testing.logState
import io.github.guluevruslan.bybb.ui.testing.screenshot
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class StoreScreenshotTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val enLocale = Locale.ENGLISH

    /** The picture sizes the stores ask for. */
    private class Store(val prefix: String, val width: Int, val height: Int, val density: Float)

    private val stores = listOf(
        Store("store", width = 1080, height = 2160, density = 1080f / 390f),
        // iPhone of 6.9 inches, the App Store makes the smaller sizes from it.
        Store("appstore", width = 1320, height = 2868, density = 3f),
    )

    private fun text(english: Boolean, ruText: String, enText: String): String =
        if (english) enText else ruText

    private fun grams(value: Int): Int = value * 10

    private fun renderBoth(
        number: Int,
        name: String,
        dark: Boolean = false,
        content: @Composable (Boolean) -> Unit,
    ) {
        for ((locale, english) in listOf(ru to false, enLocale to true)) {
            for (store in stores) {
                screenshot(
                    fileName = "${store.prefix}-$number-$name-${if (english) "en" else "ru"}.png",
                    width = store.width,
                    height = store.height,
                    density = store.density,
                    dark = dark,
                    locale = locale,
                ) {
                    content(english)
                }
            }
        }
    }

    @Composable
    private fun storeLogState(
        english: Boolean,
        startedAt: Instant,
        nowAt: Instant,
    ) = logState(
        name = text(english, "Тяга в наклоне", "Bent-over row"),
        last = stringResource(
            Res.string.log_last_time,
            formatDate(LocalDate(2026, 12, 17), today),
            text(english, "62,5×8, 62,5×8", "62.5×8, 62.5×8"),
        ),
        slots = logSlots(
            logged = listOf(
                text(english, "62,5×8", "62.5×8"),
                text(english, "62,5×8", "62.5×8"),
            ),
            current = "3",
        ),
        draft = logDraft(values = SetValues(weightGrams = 65_000, reps = 8)),
        rest = RestTimer(nowAt + 72.seconds),
        workoutName = text(english, "Спина и ноги", "Back and legs"),
        startedAt = startedAt,
    )

    @Composable
    private fun StoreLogContent(english: Boolean) {
        val startedAt = Instant.parse("2026-12-24T18:00:00Z")
        val nowAt = startedAt + (34 * 60 + 12).seconds
        LogScreenshotContent(
            state = storeLogState(english, startedAt, nowAt),
            now = { nowAt },
        )
    }

    @Test
    fun storeLog() = renderBoth(1, "log") { english ->
        StoreLogContent(english)
    }

    @Test
    fun storeLogDark() = renderBoth(8, "log-dark", dark = true) { english ->
        StoreLogContent(english)
    }

    private fun storeHomeState(english: Boolean) = HomeState(
        today = today,
        running = null,
        programs = listOf(
            ProgramCard(
                id = "back-legs",
                name = text(english, "Спина и ноги", "Back and legs"),
                color = ProgramColor(0x1F3FD6),
                move = FigureMove.ROW,
                status = ProgramStatus.Planned(today, LocalTime(18, 0)),
                canStart = true,
            ),
            ProgramCard(
                id = "chest",
                name = text(english, "Грудь и плечи", "Chest and shoulders"),
                color = ProgramColor(0xC4232A),
                move = FigureMove.BENCH,
                status = ProgramStatus.Last(LocalDate(2026, 12, 20)),
                canStart = true,
            ),
            ProgramCard(
                id = "legs",
                name = text(english, "Ноги", "Legs"),
                color = ProgramColor(0xFFC61A),
                move = FigureMove.SQUAT,
                status = ProgramStatus.Last(LocalDate(2026, 12, 18)),
                canStart = true,
            ),
            ProgramCard(
                id = "arms",
                name = text(english, "Руки", "Arms"),
                color = ProgramColor(0x17181A),
                move = FigureMove.CURL,
                status = ProgramStatus.Last(LocalDate(2026, 12, 15)),
                canStart = true,
            ),
            ProgramCard(
                id = "shoulders",
                name = text(english, "Плечи и пресс", "Shoulders and abs"),
                color = ProgramColor(0x0B7A53),
                move = FigureMove.PRESS,
                status = ProgramStatus.Last(LocalDate(2026, 12, 13)),
                canStart = true,
            ),
            ProgramCard(
                id = "home",
                name = text(english, "Дома", "At home"),
                color = ProgramColor(0xE4E4E0),
                move = FigureMove.PLANK,
                status = ProgramStatus.Last(LocalDate(2026, 12, 10)),
                canStart = true,
            ),
        ),
    )

    @Test
    fun storeHome() = renderBoth(2, "home") { english ->
        HomeScreenshotContent(storeHomeState(english))
    }

    private fun storeFoodDay(english: Boolean): FoodDay {
        fun entry(
            id: String,
            meal: String,
            name: String,
            amountGrams: Int,
            kcal: Int,
            protein: Int,
            fat: Int,
            carbs: Int,
            position: Int,
        ) = foodEntry(
            id = id,
            day = today,
            meal = meal,
            name = name,
            amount = grams(amountGrams),
            kcalTenths = kcal,
            proteinTenths = protein,
            fatTenths = fat,
            carbsTenths = carbs,
            position = position,
        )
        val breakfast = text(english, "Завтрак", "Breakfast")
        val lunch = text(english, "Обед", "Lunch")
        val dinner = text(english, "Ужин", "Dinner")
        return FoodDay(
            day = today,
            entries = listOf(
                entry(
                    "b1", breakfast,
                    text(english, "Овсяная каша на молоке", "Oatmeal with milk"),
                    250, 1200, 42, 32, 180, 0,
                ),
                entry(
                    "b2", breakfast,
                    text(english, "Яйцо куриное", "Chicken egg"),
                    110, 1430, 126, 95, 7, 1,
                ),
                entry(
                    "b3", breakfast,
                    text(english, "Кофе с молоком", "Coffee with milk"),
                    200, 350, 75, 65, 50, 2,
                ),
                entry(
                    "l1", lunch,
                    text(english, "Куриная грудка запечённая", "Baked chicken breast"),
                    180, 1650, 300, 36, 0, 0,
                ),
                entry(
                    "l2", lunch,
                    text(english, "Гречка варёная", "Boiled buckwheat"),
                    180, 1000, 34, 6, 199, 1,
                ),
                entry(
                    "l3", lunch,
                    text(english, "Овощной салат", "Vegetable salad"),
                    200, 785, 26, 23, 46, 2,
                ),
                entry(
                    "d1", dinner,
                    text(english, "Лосось запечённый", "Baked salmon"),
                    150, 2000, 220, 100, 0, 0,
                ),
                entry(
                    "d2", dinner,
                    text(english, "Картофель запечённый", "Baked potato"),
                    200, 900, 20, 10, 190, 1,
                ),
            ),
            choice = null,
            meals = null,
            skippedMeals = emptyList(),
            saved = null,
        )
    }

    @Test
    fun storeFood() = renderBoth(3, "food") { english ->
        val norm = Norm(
            id = "norm",
            name = text(english, "Обычная", "Usual"),
            color = 0x1F3FD6,
            macros = Macros(150, 75, 240),
            mealListId = "main",
            days = NormDays.EveryDay,
            taken = 1L,
        )
        val mealList = MealList(
            id = "main",
            name = text(english, "Основной", "Main"),
            meals = if (english) {
                listOf("Breakfast", "Lunch", "Dinner")
            } else {
                listOf("Завтрак", "Обед", "Ужин")
            },
        )
        FoodDiaryScreenshotContent(
            mode = FoodMode.NORM,
            day = storeFoodDay(english),
            previous = null,
            today = today,
            language = if (english) "en" else "ru",
            norm = norm,
            mealLists = listOf(mealList),
        )
    }

    private fun storeExerciseCard(english: Boolean) = ExerciseCardState(
        name = text(english, "Тяга в наклоне", "Bent-over row"),
        move = FigureMove.ROW,
        muscles = text(english, "Спина", "Back"),
        equipment = text(english, "Штанга", "Barbell"),
        steps = emptyList(),
        action = CardAction.None,
        note = text(english, "Локти ближе к корпусу", "Elbows close to the body"),
        kind = SetKind.WEIGHT_REPS,
        bestSets = listOf(
            exerciseCardBest(28, 9, 50_000),
            exerciseCardBest(5, 10, 52_500),
            exerciseCardBest(12, 10, 55_000),
            exerciseCardBest(19, 10, 55_000),
            exerciseCardBest(26, 10, 57_500),
            exerciseCardBest(2, 11, 57_500),
            exerciseCardBest(9, 11, 60_000),
            exerciseCardBest(16, 11, 60_000),
            exerciseCardBest(23, 11, 62_500),
            exerciseCardBest(30, 11, 62_500),
            exerciseCardBest(7, 12, 65_000),
            exerciseCardBest(17, 12, 65_000),
        ),
    )

    @Test
    fun storeProgress() = renderBoth(4, "progress") { english ->
        ExerciseCardScreenshotContent(
            state = storeExerciseCard(english),
            backTitle = text(english, "Упражнения", "Exercises"),
            today = today,
        )
    }

    private fun storeWeightRecords() = listOf(
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 9, 24), 80_400),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 10, 8), 80_000),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 10, 22), 79_600),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 11, 5), 79_200),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 11, 19), 78_900),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 3), 78_600),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 10), 78_400),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 17), 78_300),
        bodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 24), 78_200),
    )

    @Test
    fun storeBody() = renderBoth(5, "body") { english ->
        BodyMetricScreenshotContent(
            metric = BodyMetric.WEIGHT,
            records = storeWeightRecords(),
            today = today,
            period = BodyPeriod.THREE_MONTHS,
            locale = if (english) "en" else "ru",
        )
    }

    private fun storeIntakeItems(english: Boolean) = listOf(
        intakeItem(
            id = "creatine",
            name = text(english, "Креатин", "Creatine"),
            unit = DoseUnit.G,
            meal = MealRelation.WITH,
            plans = listOf(
                intakePlan(
                    from = LocalDate(2026, 12, 1),
                    time = LocalTime(8, 0),
                    amountMilli = 5000,
                ),
            ),
        ),
        intakeItem(
            id = "vitamin-d",
            name = text(english, "Витамин D", "Vitamin D"),
            unit = DoseUnit.CAPSULE,
            meal = MealRelation.WITH,
            plans = listOf(
                intakePlan(
                    from = LocalDate(2026, 12, 1),
                    time = LocalTime(8, 0),
                    amountMilli = 1000,
                ),
            ),
        ),
        intakeItem(
            id = "omega-3",
            name = text(english, "Омега-3", "Omega-3"),
            unit = DoseUnit.CAPSULE,
            meal = MealRelation.AFTER,
            plans = listOf(
                intakePlan(
                    from = LocalDate(2026, 12, 1),
                    time = LocalTime(8, 0),
                    amountMilli = 2000,
                ),
            ),
        ),
        intakeItem(
            id = "magnesium",
            name = text(english, "Магний", "Magnesium"),
            unit = DoseUnit.TABLET,
            meal = MealRelation.AFTER,
            plans = listOf(
                intakePlan(
                    from = LocalDate(2026, 12, 1),
                    time = LocalTime(8, 0),
                    amountMilli = 2000,
                ),
            ),
        ),
    )

    private fun storeIntakeRecords() = listOf(
        IntakeRecord(
            itemId = "creatine",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 5000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        ),
        IntakeRecord(
            itemId = "vitamin-d",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        ),
    )

    @Test
    fun storeIntakes() = renderBoth(6, "intakes") { english ->
        IntakeDayScreenshotContent(
            items = storeIntakeItems(english),
            today = today,
            records = storeIntakeRecords(),
            language = if (english) "en" else "ru",
        )
    }

    private fun storeCalendarPrograms(english: Boolean) = listOf(
        historyProgram(
            id = "p-back",
            name = text(english, "Спина и ноги", "Back and legs"),
            color = ProgramColor(0x1F3FD6),
            days = mapOf(
                DayOfWeek.MONDAY to LocalTime(18, 0),
                DayOfWeek.THURSDAY to LocalTime(18, 0),
            ),
        ).copy(lastWorkout = LocalDate(2026, 12, 17)),
        historyProgram(
            id = "p-chest",
            name = text(english, "Грудь и плечи", "Chest and shoulders"),
            color = ProgramColor(0xC4232A),
            days = mapOf(DayOfWeek.SUNDAY to LocalTime(11, 0)),
        ).copy(lastWorkout = LocalDate(2026, 12, 20)),
        historyProgram(
            id = "p-legs",
            name = text(english, "Ноги", "Legs"),
            color = ProgramColor(0xFFC61A),
            days = mapOf(DayOfWeek.FRIDAY to LocalTime(18, 0)),
        ).copy(lastWorkout = LocalDate(2026, 12, 18)),
        historyProgram(
            id = "p-arms",
            name = text(english, "Руки", "Arms"),
            color = ProgramColor(0x17181A),
            days = mapOf(DayOfWeek.TUESDAY to LocalTime(18, 0)),
        ).copy(lastWorkout = LocalDate(2026, 12, 15)),
        historyProgram(
            id = "p-shoulders",
            name = text(english, "Плечи и пресс", "Shoulders and abs"),
            color = ProgramColor(0x0B7A53),
            days = mapOf(DayOfWeek.WEDNESDAY to LocalTime(18, 0)),
        ).copy(lastWorkout = LocalDate(2026, 12, 13)),
        historyProgram(
            id = "p-home",
            name = text(english, "Дома", "At home"),
            color = ProgramColor(0xE4E4E0),
            days = mapOf(DayOfWeek.SATURDAY to LocalTime(11, 0)),
        ).copy(lastWorkout = LocalDate(2026, 12, 10)),
    )

    private fun storeCalendarWorkouts(english: Boolean): List<HistoryWorkout> {
        fun workout(
            id: String,
            name: String,
            color: Int,
            day: Int,
            minutes: Int,
            hour: Int = 18,
        ) = historyWorkout(
            id = id,
            name = name,
            color = ProgramColor(color),
            date = LocalDate(2026, 12, day),
            minutes = minutes,
            hour = hour,
        )
        val backLegs = text(english, "Спина и ноги", "Back and legs")
        val chest = text(english, "Грудь и плечи", "Chest and shoulders")
        val legs = text(english, "Ноги", "Legs")
        val arms = text(english, "Руки", "Arms")
        val shoulders = text(english, "Плечи и пресс", "Shoulders and abs")
        val home = text(english, "Дома", "At home")
        return listOf(
            workout("w-1202", backLegs, 0x1F3FD6, 2, 55),
            workout("w-1203", legs, 0xFFC61A, 3, 50),
            workout("w-1205", chest, 0xC4232A, 5, 60),
            workout("w-1208a", arms, 0x17181A, 8, 45, hour = 12),
            workout("w-1208b", chest, 0xC4232A, 8, 50),
            workout("w-1210", home, 0xE4E4E0, 10, 45),
            workout("w-1212", backLegs, 0x1F3FD6, 12, 58),
            workout("w-1213", shoulders, 0x0B7A53, 13, 50),
            workout("w-1215", arms, 0x17181A, 15, 48),
            workout("w-1217", backLegs, 0x1F3FD6, 17, 62),
            workout("w-1218", legs, 0xFFC61A, 18, 55),
            workout("w-1220", chest, 0xC4232A, 20, 65),
        ) + listOf(
            historyWorkout(
                id = "w-1125",
                name = backLegs,
                color = ProgramColor(0x1F3FD6),
                date = LocalDate(2026, 11, 25),
                minutes = 55,
            ),
            historyWorkout(
                id = "w-1128",
                name = chest,
                color = ProgramColor(0xC4232A),
                date = LocalDate(2026, 11, 28),
                minutes = 60,
            ),
        )
    }

    @Test
    fun storeCalendar() = renderBoth(7, "calendar") { english ->
        HistoryScreenshotContent(
            history = storeCalendarWorkouts(english),
            month = YearMonth(2026, 12),
            today = today,
            programs = storeCalendarPrograms(english),
            selectedDay = LocalDate(2026, 12, 20),
            backTitle = text(english, "Тренировки", "Workouts"),
        )
    }
}
