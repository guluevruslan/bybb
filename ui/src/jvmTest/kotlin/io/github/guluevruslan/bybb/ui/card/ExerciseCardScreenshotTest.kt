package io.github.guluevruslan.bybb.ui.card

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.card_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.log_note
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test

class ExerciseCardScreenshotTest {
    private val today = LocalDate(2026, 12, 17)

    private fun best(day: Int, month: Int, weightGrams: Int, reps: Int = 10) = BestSet(
        workoutId = "w-$month-$day",
        date = LocalDate(2026, month, day),
        values = SetValues(weightGrams = weightGrams, reps = reps),
    )

    private val chartSets = listOf(
        best(5, 11, 50_000),
        best(10, 11, 52_500),
        best(15, 11, 52_500),
        best(22, 11, 55_000),
        best(29, 11, 57_500),
        best(5, 12, 57_500),
        best(17, 12, 60_000),
    )

    private val manySets = (1..25).map { day ->
        best(day, 11, 40_000 + day * 1_000)
    }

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
            today = today,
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

    @Test
    fun cardChartRu() = screenshots("card-chart-ru") {
        Card(rowRu.copy(kind = SetKind.WEIGHT_REPS, bestSets = chartSets), "Упражнения")
    }

    @Test
    fun cardChartEn() = screenshots(
        name = "card-chart-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowEn.copy(kind = SetKind.WEIGHT_REPS, bestSets = chartSets), "Exercises")
    }

    @Test
    fun cardBestOneRu() = screenshots(
        name = "card-best-one-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowRu.copy(bestSets = listOf(best(17, 12, 60_000))), "Упражнения")
    }

    @Test
    fun cardChartManyRu() = screenshots(
        name = "card-chart-many-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Card(rowRu.copy(bestSets = manySets), "Упражнения")
    }

    @Test
    fun cardChartFullRu() = screenshot(
        fileName = "card-chart-full-ru.png",
        width = 390,
        height = 2400,
    ) {
        Card(rowRu.copy(kind = SetKind.WEIGHT_REPS, bestSets = chartSets), "Упражнения")
    }

    @Test
    fun cardChartFullFont2Ru() = screenshot(
        fileName = "card-chart-full-ru-font-2.png",
        width = 320,
        height = 2400,
        fontScale = 2f,
    ) {
        Card(rowRu.copy(kind = SetKind.WEIGHT_REPS, bestSets = chartSets), "Упражнения")
    }
}
