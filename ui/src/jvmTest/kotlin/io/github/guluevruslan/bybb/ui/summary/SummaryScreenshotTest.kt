package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale as JavaLocale
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SummaryScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 26)

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
    ) = WorkoutItem(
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

    private fun finished(
        name: String,
        items: List<WorkoutItem>,
        note: String = "",
        minutes: Int = 30,
    ) = FinishedWorkout(
        id = "w1",
        programId = "p1",
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + minutes.minutes,
        offset = UtcOffset(seconds = 10_800),
        note = note,
        items = items,
    )

    @Composable
    private fun Content(workout: FinishedWorkout, best: Map<String, Int> = emptyMap()) {
        val state = summaryState(
            workout = workout,
            best = best,
            library = ExerciseLibrary(),
            language = Locale.current.language,
            today = today,
        )
        SummaryScreen(state = state, onDone = {}, onNote = {})
    }

    private val mainWorkout = finished(
        name = "Спина и ноги",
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
        note = "Хорошо прошло.\nСпина чувствуется.",
    )

    private val mainBest = mapOf("row" to 60_000, "plank" to 75)

    @Test
    fun summaryRu() = screenshots("summary-ru") {
        Content(mainWorkout, mainBest)
    }

    @Test
    fun summaryEn() = screenshots(
        name = "summary-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            mainWorkout.copy(name = "Back and legs", note = "Felt good."),
            mainBest,
        )
    }

    @Test
    fun summaryActivitiesRu() = screenshots(
        name = "summary-activities-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            finished(
                name = "Йога",
                items = listOf(item("i-yoga", "yoga", listOf(set("s1", seconds = 1800)))),
            ),
        )
    }

    @Test
    fun summaryLongRu() = screenshots(
        name = "summary-long-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        Content(
            finished(
                name = "Очень длинная программа со спиной, ногами и прессом на целую неделю",
                items = listOf(
                    item(
                        "i-row",
                        "row",
                        listOf(
                            set("s1", weightGrams = 1_000_000, reps = 1000),
                            set("s2", weightGrams = 1_000_000, reps = 234),
                            set("s3", weightGrams = 567, reps = 1000),
                        ),
                    ),
                    item(
                        "i-pullup",
                        "pullup",
                        listOf(set("s4", reps = 12), set("s5", reps = 10)),
                    ),
                ),
                note = "Тяжёлая тренировка, но всё получилось.",
                minutes = 95,
            ),
        )
    }
}
