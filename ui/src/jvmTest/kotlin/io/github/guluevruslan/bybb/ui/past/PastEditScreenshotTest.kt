package io.github.guluevruslan.bybb.ui.past

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale as JavaLocale
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class PastEditScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 26)

    private val library = ExerciseLibrary(
        listOf(
            CatalogExercise(
                id = "own:dist",
                section = CatalogSection.EXERCISE,
                group = MuscleGroup.CARDIO,
                kind = SetKind.DISTANCE_TIME,
                equipment = Equipment.NONE,
                move = "walk",
                nameEn = "Sprint",
                nameRu = "Спринт",
                synonyms = emptyList(),
                own = true,
            ),
        ),
    )

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), warmUp)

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

    private val workout = FinishedWorkout(
        id = "w1",
        programId = null,
        name = "Спина и ноги",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + 61.minutes,
        offset = UtcOffset(seconds = 10_800),
        note = "",
        items = listOf(
            item(
                "i-row",
                "row",
                listOf(
                    set("s0", weightGrams = 20_000, reps = 10, warmUp = true),
                    set("s1", weightGrams = 60_000, reps = 8),
                    set("s2", weightGrams = 62_500, reps = 5),
                ),
            ),
            item("i-pullup", "pullup", listOf(set("s3", reps = 12), set("s4", reps = 10))),
            item(
                "i-dist",
                "own:dist",
                listOf(set("s5", seconds = 120, meters = 500)),
            ),
            item("i-yoga", "yoga", listOf(set("s6", seconds = 1800))),
            item("i-squat", "squat"),
        ),
    )

    private val weightDraft = LogDraft(
        itemId = "i-row",
        kind = SetKind.WEIGHT_REPS,
        weightStepGrams = null,
        values = SetValues(weightGrams = 60_000, reps = 8),
    )

    @Composable
    private fun ScreenContent(
        language: String = Locale.current.language,
        sheetTarget: PastTarget? = null,
        sheetDraft: LogDraft? = null,
    ) {
        val state = editPastState(
            workout = workout,
            library = library,
            language = language,
            today = today,
        )
        val sheet = if (sheetTarget != null && sheetDraft != null) {
            PastEdit(sheetTarget, sheetDraft)
        } else {
            null
        }
        val sheetState = if (sheet != null) {
            pastSheetState(workout, library, language, sheet.target, sheet.draft)
        } else {
            null
        }
        EditPastScreen(
            state = state,
            sheet = sheet,
            sheetState = sheetState,
            onBack = {},
            onDuration = {},
            onSet = { _, _ -> },
            onAdd = {},
            onDraft = {},
            onSave = {},
            onDelete = {},
            onCloseSheet = {},
        )
    }

    @Test
    fun editPastRu() = screenshots("edit-past-ru") {
        ScreenContent(language = "ru")
    }

    @Test
    fun editPastEn() = screenshots(
        name = "edit-past-en",
        locale = JavaLocale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        ScreenContent(language = "en")
    }

    @Test
    fun editPastSetRu() = screenshots(
        name = "edit-past-set-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        ScreenContent(
            language = "ru",
            sheetTarget = PastTarget.Set("i-row", "s1"),
            sheetDraft = weightDraft,
        )
    }

    @Test
    fun editPastKeypadRu() = screenshots(
        name = "edit-past-keypad-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        ScreenContent(
            language = "ru",
            sheetTarget = PastTarget.Set("i-row", "s1"),
            sheetDraft = weightDraft.copy(field = LogField.FIRST),
        )
    }

    @Test
    fun editPastDurationRu() = screenshots(
        name = "edit-past-duration-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        ScreenContent(
            language = "ru",
            sheetTarget = PastTarget.Duration,
            sheetDraft = LogDraft(
                itemId = "w1",
                kind = SetKind.REPS,
                weightStepGrams = null,
                values = SetValues(),
                minutes = MinutesDraft.of(61),
            ),
        )
    }
}
