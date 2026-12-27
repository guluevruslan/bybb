package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SummaryMappingTest {
    private val ru = Locale.forLanguageTag("ru")
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 26)
    private val library = ExerciseLibrary()

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), false)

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

    private class Box<T>(val value: T)

    private fun <T> collect(content: @Composable () -> T): T {
        var box: Box<T>? = null
        withLocale(ru) {
            val scene = testScene(width = 1, height = 1) {
                box = Box(content())
            }
            try {
                scene.frame()
            } finally {
                scene.closeFrames()
            }
        }
        return requireNotNull(box).value
    }

    @Test
    fun unknownExerciseKindFollowsItsSetsInSummary() {
        val workout = FinishedWorkout(
            id = "w1",
            programId = null,
            name = "Спина",
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 30.minutes,
            offset = UtcOffset(seconds = 10_800),
            note = "",
            items = listOf(
                item("i-weight", "missing-weight", listOf(set("sw", weightGrams = 60_000, reps = 8))),
                item("i-reps", "missing-reps", listOf(set("sr", reps = 12))),
                item("i-time", "missing-time", listOf(set("st", seconds = 75))),
                item("i-dist", "missing-dist", listOf(set("sd", meters = 500, seconds = 130))),
                item("i-empty", "missing-empty"),
            ),
        )
        val state = collect {
            summaryState(
                workout = workout,
                best = emptyMap(),
                library = library,
                language = "ru",
                today = today,
            )
        }
        assertEquals(
            listOf("i-weight", "i-reps", "i-time", "i-dist"),
            state.rows.map { it.id },
        )
        assertEquals(
            listOf("60×8", "12 повторов", "1:15", "500 м за 2:10"),
            state.rows.map { it.result },
        )
        assertEquals(
            listOf("Неизвестное упражнение"),
            state.rows.map { it.name }.distinct(),
        )
    }
}
