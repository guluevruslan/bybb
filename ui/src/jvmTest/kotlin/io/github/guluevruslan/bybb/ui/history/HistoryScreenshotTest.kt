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
    ): HistoryWorkout {
        val month = (date.month.ordinal + 1).toString().padStart(2, '0')
        val day = date.day.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date.year}-$month-${day}T18:00:00Z")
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
    ) {
        HistoryScreen(
            state = historyState(history = history, month = month, today = today, programs = programs),
            onBack = {},
            onExport = {},
            onPrevious = {},
            onNext = {},
            onWorkout = {},
            onHome = {},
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
        screens = listOf(TestScreen.NORMAL),
    ) {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2026, 11),
        )
    }

    @Test
    fun historyEmptyRu() = screenshots(
        name = "history-empty-ru",
        screens = listOf(TestScreen.NORMAL),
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
        screens = listOf(TestScreen.NORMAL),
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
        screens = listOf(TestScreen.NORMAL),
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
        screens = listOf(TestScreen.NORMAL),
    ) {
        HistoryContent(
            history = allHistory("ru"),
            month = YearMonth(2027, 1),
            programs = scheduledPrograms("ru"),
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
        screens = listOf(TestScreen.NORMAL),
    ) {
        PastWorkoutDeleteContent()
    }
}
