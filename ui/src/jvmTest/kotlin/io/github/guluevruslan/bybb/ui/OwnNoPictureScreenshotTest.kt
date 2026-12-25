package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.ui.card.CardAction
import io.github.guluevruslan.bybb.ui.card.ExerciseCardScreen
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.home.HomeScreen
import io.github.guluevruslan.bybb.ui.home.HomeState
import io.github.guluevruslan.bybb.ui.home.ProgramCard
import io.github.guluevruslan.bybb.ui.home.ProgramStatus
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogHeader
import io.github.guluevruslan.bybb.ui.log.LogScreen
import io.github.guluevruslan.bybb.ui.log.LogSlot
import io.github.guluevruslan.bybb.ui.log.LogSlotKind
import io.github.guluevruslan.bybb.ui.log.LogState
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.picker.PickerItem
import io.github.guluevruslan.bybb.ui.picker.PickerScreen
import io.github.guluevruslan.bybb.ui.picker.PickerState
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlin.test.Test

class OwnNoPictureScreenshotTest {
    private val today = LocalDate(2026, 12, 24)
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")

    private val ownWithoutPicture = "Своё упражнение без картинки"

    private val pickerState = PickerState(
        backTitle = "Своя программа",
        purpose = "Выберите упражнения для своей программы",
        query = "",
        section = CatalogSection.EXERCISE,
        group = PickerGroup.ALL,
        items = listOf(
            PickerItem(
                id = "own:1",
                name = "Своя тяга с картинкой",
                details = "Спина, без оборудования",
                move = FigureMove.CURL,
                chosen = false,
            ),
            PickerItem(
                id = "own:2",
                name = ownWithoutPicture,
                details = "Спина, без оборудования",
                move = FigureMove.NONE,
                chosen = false,
            ),
        ),
        chosenCount = 0,
    )

    private val cardState = ExerciseCardState(
        name = ownWithoutPicture,
        move = FigureMove.NONE,
        muscles = "Спина",
        equipment = "без оборудования",
        steps = listOf(
            "Наклонитесь, спина прямая, колени чуть согнуты.",
            "Тяните вес к животу, локти идут назад.",
            "Опускайте медленно, спину не округляйте.",
        ),
        action = CardAction.Add("Добавить в программу"),
    )

    private val logState = LogState(
        name = ownWithoutPicture,
        move = FigureMove.NONE,
        last = "Прошлый раз: 60×8, 60×8",
        header = LogHeader("Свои упражнения", startedAt),
        slots = listOf(
            LogSlot("60×8", LogSlotKind.LOGGED, "s1"),
            LogSlot("2", LogSlotKind.CURRENT),
            LogSlot("3", LogSlotKind.NEXT),
            LogSlot("4", LogSlotKind.NEXT),
        ),
        draft = LogDraft(
            itemId = "item",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = 2500,
            values = SetValues(weightGrams = 60_000, reps = 8),
        ),
        canCorrect = true,
        note = "",
        rest = RestTimer(),
        canFinish = true,
        prepSeconds = 5,
    )

    private val homeState = HomeState(
        today = today,
        running = null,
        programs = listOf(
            ProgramCard(
                id = "own",
                name = "Свои упражнения",
                color = ProgramColor.MAIN.first(),
                move = FigureMove.NONE,
                status = ProgramStatus.Never,
                canStart = true,
            ),
        ),
    )

    @Composable
    private fun PickerContent() {
        PickerScreen(
            state = pickerState,
            onBack = {},
            onQuery = {},
            onSection = {},
            onGroup = {},
            onOpen = {},
            onToggle = {},
            onCreateOwn = {},
        )
    }

    @Composable
    private fun CardContent() {
        ExerciseCardScreen(
            state = cardState,
            backTitle = "Упражнения",
            onBack = {},
            onAdd = {},
            onEdit = {},
            onDone = {},
            today = today,
        )
    }

    @Composable
    private fun LogContent() {
        LogScreen(
            state = logState,
            onBack = {},
            onCard = {},
            onDraft = {},
            onLog = {},
            onCorrect = {},
            onCorrectSet = {},
            onNote = {},
            onExtend = {},
            onSkip = {},
            onFinish = {},
            onStartTimer = {},
            onStopTimer = {},
            onSkipPrep = {},
            onCancelTimer = {},
            onPrep = {},
            onDeleteStopped = {},
            now = { startedAt },
        )
    }

    @Composable
    private fun HomeContent() {
        HomeScreen(
            state = homeState,
            onSettings = {},
            onResume = {},
            onCreate = {},
            onRestore = {},
            onProgram = {},
            onStart = {},
            onHistory = {},
        )
    }

    @Test
    fun ownNoPictureRuPicker(): Unit = screenshots("own-no-picture-ru-picker") {
        PickerContent()
    }

    @Test
    fun ownNoPictureRuCard(): Unit = screenshots(
        name = "own-no-picture-ru-card",
        screens = listOf(TestScreen.NORMAL),
    ) {
        CardContent()
    }

    @Test
    fun ownNoPictureRuSet(): Unit = screenshots(
        name = "own-no-picture-ru-set",
        screens = listOf(TestScreen.NORMAL),
    ) {
        LogContent()
    }

    @Test
    fun ownNoPictureRuHome(): Unit = screenshots(
        name = "own-no-picture-ru-home",
        screens = listOf(TestScreen.NORMAL),
    ) {
        HomeContent()
    }
}
