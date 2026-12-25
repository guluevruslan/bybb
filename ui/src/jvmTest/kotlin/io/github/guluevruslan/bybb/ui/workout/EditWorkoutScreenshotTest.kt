package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test

class EditWorkoutScreenshotTest {
    private val ruItems = listOf(
        ReorderItem(
            id = "row",
            name = "Тяга штанги в наклоне",
            details = "2 подхода",
            move = FigureMove.ROW,
            removable = false,
        ),
        ReorderItem(
            id = "plank",
            name = "Планка",
            move = FigureMove.PLANK,
        ),
        ReorderItem(
            id = "yoga",
            name = "Йога",
            details = "25 минут",
            move = FigureMove.YOGA,
            removable = false,
        ),
    )

    private val enItems = listOf(
        ReorderItem(
            id = "row",
            name = "Bent-over barbell row",
            details = "2 sets",
            move = FigureMove.ROW,
            removable = false,
        ),
        ReorderItem(
            id = "plank",
            name = "Plank",
            move = FigureMove.PLANK,
        ),
        ReorderItem(
            id = "yoga",
            name = "Yoga",
            details = "25 minutes",
            move = FigureMove.YOGA,
            removable = false,
        ),
    )

    private val ruState = EditWorkoutState(
        name = "Спина",
        startTime = LocalTime(19, 0),
        note = "",
        items = ruItems,
    )

    private val enState = EditWorkoutState(
        name = "Back",
        startTime = LocalTime(19, 0),
        note = "",
        items = enItems,
    )

    @Composable
    private fun EditWorkoutContent(state: EditWorkoutState) {
        EditWorkoutScreen(
            state = state,
            onBack = {},
            onStart = {},
            onStartDone = { _, _ -> },
            onStartCancel = {},
            onNote = {},
            onNoteDraft = {},
            onNoteClose = {},
            onMoveItem = { _, _ -> },
            onRemove = {},
            onAdd = {},
        )
    }

    @Test
    fun editWorkoutRu() = screenshots("edit-workout-ru") {
        EditWorkoutContent(ruState)
    }

    @Test
    fun editWorkoutEn() = screenshots(
        name = "edit-workout-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        EditWorkoutContent(enState)
    }

    @Test
    fun workoutNoteRu() = screenshots(
        name = "workout-note-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.NORMAL, TestScreen.BIG_FONT),
    ) {
        EditWorkoutContent(ruState.copy(noteOpen = true, noteDraft = ""))
    }

    @Test
    fun startTimeRu() = screenshots(
        name = "start-time-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.LANDSCAPE),
    ) {
        EditWorkoutContent(ruState.copy(startSheet = true))
    }
}
