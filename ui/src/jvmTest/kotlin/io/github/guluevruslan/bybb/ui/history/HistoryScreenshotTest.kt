package io.github.guluevruslan.bybb.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_note
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_question
import io.github.guluevruslan.bybb.ui.generated.resources.menu_finished_workout_title
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.summary.SummaryScreen
import io.github.guluevruslan.bybb.ui.summary.summaryState
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import java.util.Locale as JavaLocale
import kotlin.test.Test
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HistoryScreenshotTest {
    private val today = LocalDate(2026, 12, 24)
    private val blue = ProgramColor(0x1F3FD6)
    private val red = ProgramColor(0xC4232A)
    private val yellow = ProgramColor(0xFFC61A)
    private val green = ProgramColor(0x0B7A53)
    private val ink = ProgramColor(0x17181A)

    private fun workout(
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

    private fun decemberHistory(language: String): List<HistoryWorkout> {
        val en = language == "en"
        fun name(ru: String, eng: String) = if (en) eng else ru
        return listOf(
            workout("d24", name("Спина", "Back"), blue, LocalDate(2026, 12, 24), 58),
            workout(
                "d22",
                name(
                    "Спина, ноги и пресс: длинная тренировка на всю неделю",
                    "Back, legs and abs: a long workout for the whole week",
                ),
                red,
                LocalDate(2026, 12, 22),
                64,
            ),
            workout("d20", name("Ноги", "Legs"), yellow, LocalDate(2026, 12, 20), 55),
            workout("d17", name("Грудь и плечи", "Chest and shoulders"), red, LocalDate(2026, 12, 17), 61),
            workout("d15", name("Руки", "Arms"), ink, LocalDate(2026, 12, 15), 48),
            workout("d13", name("Спина", "Back"), blue, LocalDate(2026, 12, 13), 66),
            workout("d10", name("Ноги", "Legs"), yellow, LocalDate(2026, 12, 10), 57),
            workout("d8", name("Утро", "Morning"), green, LocalDate(2026, 12, 8), 52),
            workout("d5", name("Спина", "Back"), blue, LocalDate(2026, 12, 5), 60),
            workout("d3", name("Грудь и плечи", "Chest and shoulders"), red, LocalDate(2026, 12, 3), 59),
        )
    }

    private fun novemberHistory(language: String): List<HistoryWorkout> {
        val en = language == "en"
        fun name(ru: String, eng: String) = if (en) eng else ru
        return listOf(
            workout("n29", name("Ноги", "Legs"), yellow, LocalDate(2026, 11, 29), 58),
            workout("n26", name("Спина", "Back"), blue, LocalDate(2026, 11, 26), 60),
            workout("n24", name("Грудь и плечи", "Chest and shoulders"), red, LocalDate(2026, 11, 24), 50),
            workout("n22", name("Руки", "Arms"), ink, LocalDate(2026, 11, 22), 47),
            workout("n19", name("Спина", "Back"), blue, LocalDate(2026, 11, 19), 61),
            workout("n17", name("Ноги", "Legs"), yellow, LocalDate(2026, 11, 17), 55),
            workout("n12", name("Утро", "Morning"), green, LocalDate(2026, 11, 12), 53),
        )
    }

    private fun allHistory(language: String): List<HistoryWorkout> =
        decemberHistory(language) + novemberHistory(language)

    private val grey = ProgramColor(0xE4E4E0)

    private fun scheduledPrograms(language: String): List<Program> {
        val en = language == "en"
        fun name(ru: String, eng: String) = if (en) eng else ru
        fun program(id: String, name: String, color: ProgramColor, vararg days: DayOfWeek) =
            Program(
                id = id,
                name = name,
                color = color,
                schedule = Schedule(Repeat.Weekly(days.associateWith { null })),
                items = emptyList(),
                lastWorkout = null,
            )
        return listOf(
            program("p-blue", name("Спина", "Back"), blue, DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            program("p-grey", name("Грудь", "Chest"), grey, DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
            program("p-ink", name("Ноги", "Legs"), ink, DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY),
            program("p-yellow", name("Руки", "Arms"), yellow, DayOfWeek.FRIDAY),
        )
    }

    @Composable
    private fun HistoryContent(
        history: List<HistoryWorkout>?,
        month: YearMonth,
        programs: List<Program> = emptyList(),
        selectedDay: LocalDate? = null,
    ) {
        HistoryScreen(
            state = historyState(
                history = history,
                month = month,
                today = today,
                programs = programs,
                selectedDay = selectedDay,
            ),
            backTitle = "Тренировки",
            onBack = {},
            onPrevious = {},
            onNext = {},
            onWorkout = {},
        )
    }

    private fun ringHistory(language: String): List<HistoryWorkout> {
        val en = language == "en"
        fun name(ru: String, eng: String) = if (en) eng else ru
        val list = mutableListOf<HistoryWorkout>()
        // Days with 1, 2, 3, 4 and 5 finished workouts, using every program color.
        list += workout("d1", name("Спина", "Back"), blue, LocalDate(2026, 12, 1), 55, hour = 8)
        list += workout("d2-b", name("Ноги", "Legs"), red, LocalDate(2026, 12, 2), 60, hour = 18)
        list += workout("d2-a", name("Спина", "Back"), blue, LocalDate(2026, 12, 2), 52, hour = 8)
        list += workout("d3-c", name("Спина", "Back"), ink, LocalDate(2026, 12, 3), 48, hour = 18)
        list += workout("d3-b", name("Утро", "Morning"), green, LocalDate(2026, 12, 3), 40, hour = 13)
        list += workout("d3-a", name("Руки", "Arms"), yellow, LocalDate(2026, 12, 3), 50, hour = 8)
        list += workout("d4-d", name("Утро", "Morning"), green, LocalDate(2026, 12, 4), 45, hour = 19)
        list += workout("d4-c", name("Ноги", "Legs"), yellow, LocalDate(2026, 12, 4), 51, hour = 14)
        list += workout("d4-b", name("Грудь и плечи", "Chest and shoulders"), red, LocalDate(2026, 12, 4), 58, hour = 11)
        list += workout("d4-a", name("Спина", "Back"), blue, LocalDate(2026, 12, 4), 49, hour = 8)
        list += workout("d5-e", name("Кардио", "Cardio"), yellow, LocalDate(2026, 12, 5), 35, hour = 20)
        list += workout("d5-d", name("Руки", "Arms"), red, LocalDate(2026, 12, 5), 44, hour = 16)
        list += workout("d5-c", name("Ноги", "Legs"), blue, LocalDate(2026, 12, 5), 53, hour = 13)
        list += workout("d5-b", name("Грудь", "Chest"), grey, LocalDate(2026, 12, 5), 47, hour = 10)
        list += workout("d5-a", name("Спина", "Back"), ink, LocalDate(2026, 12, 5), 61, hour = 7)
        // Single days across the rest of the month.
        val singleDays = listOf(
            8 to blue,
            9 to red,
            10 to yellow,
            11 to green,
            12 to ink,
            14 to grey,
            15 to blue,
            16 to red,
            17 to yellow,
            18 to green,
            19 to ink,
            20 to grey,
            21 to blue,
            22 to red,
            23 to yellow,
        )
        singleDays.forEachIndexed { index, (day, color) ->
            val date = LocalDate(2026, 12, day)
            list += workout(
                id = "s$day",
                name = name("Спина", "Back"),
                color = color,
                date = date,
                minutes = 45 + index,
                hour = 18,
            )
        }
        // A mixed today: one finished workout plus three planned programs.
        list += workout("d24", name("Грудь и бицепс", "Chest and biceps"), blue, LocalDate(2026, 12, 24), 62, hour = 17)
        return list.sortedByDescending { it.startedAt }
    }

    private fun ringPrograms(language: String): List<Program> {
        val en = language == "en"
        fun name(ru: String, eng: String) = if (en) eng else ru
        fun program(id: String, name: String, color: ProgramColor, vararg days: DayOfWeek) =
            Program(
                id = id,
                name = name,
                color = color,
                schedule = Schedule(Repeat.Weekly(days.associateWith { null })),
                items = emptyList(),
                lastWorkout = null,
            )
        return listOf(
            program("p-red", name("Спина", "Back"), red, DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            program("p-yellow", name("Ноги", "Legs"), yellow, DayOfWeek.THURSDAY),
            program("p-green", name("Руки", "Arms"), green, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
            program("p-blue", name("Грудь", "Chest"), blue, DayOfWeek.MONDAY),
            program("p-grey", name("Кардио", "Cardio"), grey, DayOfWeek.TUESDAY),
            program("p-ink", name("Утро", "Morning"), ink, DayOfWeek.WEDNESDAY),
        )
    }

    @Test
    fun historyRu() = screenshots("history-ru") {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2026, 12),
        )
    }

    @Test
    fun historyMonthRu() = screenshots(
        name = "history-month-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2026, 11),
        )
    }

    @Test
    fun historyEmptyRu() = screenshots(
        name = "history-empty-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = emptyList(),
            month = YearMonth(2026, 12),
        )
    }

    @Test
    fun historyEn() = screenshots(
        name = "history-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = allHistory("en"),
            month = YearMonth(2026, 12),
        )
    }

    @Test
    fun historyPlannedRu() = screenshots("history-planned-ru") {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2026, 12),
            programs = scheduledPrograms("ru"),
        )
    }

    @Test
    fun historyPlannedEn() = screenshots(
        name = "history-planned-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = allHistory("en"),
            month = YearMonth(2026, 12),
            programs = scheduledPrograms("en"),
        )
    }

    @Test
    fun historyPlannedNextRu() = screenshots(
        name = "history-planned-next-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2027, 1),
            programs = scheduledPrograms("ru"),
        )
    }

    @Test
    fun historyRingsRu() = screenshots("history-rings-ru") {
        HistoryContent(
            history = ringHistory("ru"),
            month = YearMonth(2026, 12),
            programs = ringPrograms("ru"),
        )
    }

    @Test
    fun historyRingsEn() = screenshots(
        name = "history-rings-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = ringHistory("en"),
            month = YearMonth(2026, 12),
            programs = ringPrograms("en"),
        )
    }

    @Test
    fun calendarDayRu() = screenshots("calendar-day-ru") {
        HistoryContent(
            history = ringHistory("ru"),
            month = YearMonth(2026, 12),
            programs = ringPrograms("ru"),
            selectedDay = LocalDate(2026, 12, 24),
        )
    }

    @Test
    fun calendarPlannedEn() = screenshots(
        name = "calendar-planned-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = allHistory("en"),
            month = YearMonth(2026, 12),
            programs = scheduledPrograms("en"),
            selectedDay = LocalDate(2026, 12, 31),
        )
    }

    private fun removedProgram(language: String): Program = Program(
        id = "p1",
        name = if (language == "en") "Upper body" else "Верх тела",
        color = blue,
        schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(18, 30))),
        ),
        items = emptyList(),
        lastWorkout = null,
        skippedDays = setOf(today),
    )

    @Test
    fun calendarRemovedRu() = screenshots(
        name = "calendar-removed-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NARROW,
            TestScreen.PHONE360,
            TestScreen.BIG_FONT,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        HistoryContent(
            history = emptyList(),
            month = YearMonth(2026, 12),
            programs = listOf(removedProgram("ru")),
            selectedDay = today,
        )
    }

    @Test
    fun calendarRemovedEn() = screenshots(
        name = "calendar-removed-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HistoryContent(
            history = emptyList(),
            month = YearMonth(2026, 12),
            programs = listOf(removedProgram("en")),
            selectedDay = today,
        )
    }

    @Test
    fun calendarTwoRu() = screenshots(
        name = "calendar-two-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        val planned = Program(
            id = "p1",
            name = "Верх тела",
            color = blue,
            schedule = Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            ),
            items = emptyList(),
            lastWorkout = null,
        )
        val removed = Program(
            id = "p2",
            name = "Ноги",
            color = red,
            schedule = Schedule(
                Repeat.Weekly(mapOf<DayOfWeek, LocalTime?>(DayOfWeek.THURSDAY to LocalTime(18, 30))),
            ),
            items = emptyList(),
            lastWorkout = null,
            skippedDays = setOf(today),
        )
        HistoryContent(
            history = emptyList(),
            month = YearMonth(2026, 12),
            programs = listOf(planned, removed),
            selectedDay = today,
        )
    }

    private fun finishedPastWorkout(): FinishedWorkout {
        val startedAt = Instant.parse("2026-12-24T18:00:00Z")
        fun set(
            id: String,
            weightGrams: Int? = null,
            reps: Int? = null,
            seconds: Int? = null,
        ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds), false)
        fun item(id: String, exerciseId: String, sets: List<WorkoutSet>) = WorkoutItem(
            id = id,
            exerciseId = exerciseId,
            restSeconds = null,
            weightStepGrams = null,
            prepSeconds = null,
            plannedMinutes = null,
            done = true,
            sets = sets,
            last = null,
        )
        return FinishedWorkout(
            id = "past",
            programId = "p1",
            name = "Спина и ноги",
            color = blue,
            startedAt = startedAt,
            finishedAt = startedAt + 58.minutes,
            offset = UtcOffset(seconds = 0),
            note = "Хорошо прошло.\nСпина чувствуется.",
            items = listOf(
                item(
                    "i-row",
                    "row",
                    listOf(
                        set("s1", weightGrams = 60_000, reps = 8),
                        set("s2", weightGrams = 62_500, reps = 5),
                    ),
                ),
                item("i-plank", "plank", listOf(set("s3", seconds = 80))),
                item("i-yoga", "yoga", listOf(set("s4", seconds = 1800))),
            ),
        )
    }

    @Composable
    private fun PastWorkoutContent() {
        val state = summaryState(
            workout = finishedPastWorkout(),
            best = mapOf("row" to 60_000, "plank" to 75),
            library = ExerciseLibrary(),
            language = Locale.current.language,
            today = today,
            fromHistory = true,
        )
        SummaryScreen(
            state = state,
            onDone = {},
            onNote = {},
            onBack = {},
            onMenu = {},
            onEdit = {},
        )
    }

    @Composable
    private fun PastWorkoutDeleteContent() {
        val state = summaryState(
            workout = finishedPastWorkout(),
            best = mapOf("row" to 60_000, "plank" to 75),
            library = ExerciseLibrary(),
            language = Locale.current.language,
            today = today,
            fromHistory = true,
        )
        Box {
            SummaryScreen(
                state = state,
                onDone = {},
                onNote = {},
                onBack = {},
                onMenu = {},
            )
            MenuSheet(
                title = stringResource(
                    Res.string.menu_finished_workout_title,
                    "Спина и ноги",
                    formatDate(LocalDate(2026, 12, 24), today),
                ),
                actions = emptyList(),
                danger = stringResource(Res.string.delete_workout),
                question = stringResource(Res.string.delete_workout_question),
                note = stringResource(Res.string.delete_workout_note),
                confirm = stringResource(Res.string.delete_confirm),
                asking = true,
                onAsk = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun pastWorkoutRu() = screenshots(
        name = "past-workout-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        PastWorkoutContent()
    }

    @Test
    fun pastWorkoutDeleteRu() = screenshots(
        name = "past-workout-delete-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        PastWorkoutDeleteContent()
    }
}
