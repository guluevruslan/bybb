package io.github.guluevruslan.bybb.ui.card

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.card_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.log_note
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test

class ExerciseCardScreenshotTest {
    private val rowRu = ExerciseCardState(
        name = "Тяга штанги в наклоне",
        move = FigureMove.ROW,
        muscles = "Широчайшие, середина спины",
        equipment = "штанга",
        steps = listOf(
            "Наклонитесь, спина прямая, колени чуть согнуты.",
            "Тяните штангу к животу, локти идут назад.",
            "Опускайте медленно, спину не округляйте.",
        ),
        action = CardAction.Add("Добавить в программу"),
    )

    private val rowEn = ExerciseCardState(
        name = "Bent-over barbell row",
        move = FigureMove.ROW,
        muscles = "Lats, mid back",
        equipment = "barbell",
        steps = listOf(
            "Bend forward, back straight, knees slightly bent.",
            "Pull the bar to your stomach, elbows go back.",
            "Lower slowly, do not round your back.",
        ),
        action = CardAction.Add("Add to the program"),
    )

    private val yogaRu = ExerciseCardState(
        name = "Йога",
        move = FigureMove.YOGA,
        muscles = null,
        equipment = null,
        steps = emptyList(),
        action = CardAction.Add("Добавить в программу"),
    )

    @Composable
    private fun Card(
        state: ExerciseCardState,
        backTitle: String,
    ) {
        // The testing harness renders every frame at the same time, so the figure stays
        // on one phase and the screenshot is stable.
        ExerciseCardScreen(
            state = state,
            backTitle = backTitle,
            onBack = {},
            onAdd = {},
            onEdit = {},
            onDone = {},
        )
    }

    @Test
    fun cardAddRu() = screenshots("card-add-ru") {
        Card(rowRu, "Упражнения")
    }

    @Test
    fun cardNoteRu() = screenshots("card-note-ru") {
        Card(
            rowRu.copy(note = "Локти ближе к корпусу,\nспина прямая, без рывков."),
            "Упражнения",
        )
    }

    @Test
    fun cardNoteSheetRu() = screenshots(
        name = "card-note-sheet-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Card(rowRu.copy(note = "Локти ближе к корпусу"), "Упражнения")
            TextSheet(
                title = stringResource(Res.string.log_note),
                placeholder = stringResource(Res.string.card_note_placeholder),
                text = "Локти ближе к корпусу",
                limit = 0,
                onText = {},
                onClose = {},
                onSave = {},
            )
        }
    }

    @Test
    fun cardNoNoteEn() = screenshots(
        name = "card-no-note-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowEn, "Exercises")
    }

    @Test
    fun cardAddedRu() = screenshots(
        name = "card-added-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowRu.copy(action = CardAction.Added("Отдых 1:30, шаг 2,5 кг")), "Упражнения")
    }

    @Test
    fun cardPlainRu() = screenshots(
        name = "card-plain-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowRu.copy(action = CardAction.None), "Спина")
    }

    @Test
    fun cardActivityRu() = screenshots(
        name = "card-activity-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(yogaRu, "Занятия")
    }

    @Test
    fun cardAddEn() = screenshots(
        name = "card-add-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowEn, "Exercises")
    }

    @Test
    fun cardDarkAddedRu() = screenshots(
        name = "card-dark-added-ru",
        screens = listOf(TestScreen.NORMAL_DARK),
    ) {
        Card(rowRu.copy(action = CardAction.Added("Отдых 1:30, шаг 2,5 кг")), "Упражнения")
    }
}
