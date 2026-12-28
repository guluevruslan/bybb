package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val clockAt = startedAt + 34.minutesAndSeconds()

    private fun Int.minutesAndSeconds() = (this * 60 + 12).seconds

    private fun sampleState(
        name: String = "Спина и ноги",
        backTitle: String = "Тренировки",
        rows: List<WorkoutRow> = listOf(
            WorkoutRow(
                id = "row",
                name = "Тяга штанги в наклоне",
                details = "60×8, 60×10",
                move = FigureMove.ROW,
                status = WorkoutRowStatus.DONE,
            ),
            WorkoutRow(
                id = "squat",
                name = "Приседание со штангой",
                details = "80×5, 80×5, идёт подход 3",
                move = FigureMove.SQUAT,
                status = WorkoutRowStatus.CURRENT,
            ),
            WorkoutRow(
                id = "bench",
                name = "Жим лёжа",
                details = "Прошлый раз 60×8",
                move = FigureMove.BENCH,
                status = WorkoutRowStatus.PENDING,
            ),
            WorkoutRow(
                id = "yoga",
                name = "Йога",
                details = "План: 30 минут",
                move = FigureMove.YOGA,
                status = WorkoutRowStatus.PENDING,
            ),
        ),
        done: Int = 1,
        total: Int = 4,
        canFinish: Boolean = true,
    ) = WorkoutState(
        backTitle = backTitle,
        name = name,
        startedAt = startedAt,
        done = done,
        total = total,
        rows = rows,
        canFinish = canFinish,
    )

    private fun newState() = WorkoutState(
        backTitle = "Тренировки",
        name = "Спина и ноги",
        startedAt = startedAt,
        done = 0,
        total = 4,
        rows = listOf(
            WorkoutRow("row", "Тяга штанги в наклоне", "Ещё не было", FigureMove.ROW, WorkoutRowStatus.PENDING),
            WorkoutRow("squat", "Приседание со штангой", "Ещё не было", FigureMove.SQUAT, WorkoutRowStatus.PENDING),
            WorkoutRow("bench", "Жим лёжа", "Ещё не было", FigureMove.BENCH, WorkoutRowStatus.PENDING),
            WorkoutRow("yoga", "Йога", "План: 30 минут", FigureMove.YOGA, WorkoutRowStatus.PENDING),
        ),
        canFinish = false,
    )

    private fun englishState() = WorkoutState(
        backTitle = "Workouts",
        name = "Back and legs",
        startedAt = startedAt,
        done = 1,
        total = 4,
        rows = listOf(
            WorkoutRow("row", "Bent-over barbell row", "60×8, 60×10", FigureMove.ROW, WorkoutRowStatus.DONE),
            WorkoutRow(
                "squat",
                "Barbell squat",
                "80×5, 80×5, set 3 in progress",
                FigureMove.SQUAT,
                WorkoutRowStatus.CURRENT,
            ),
            WorkoutRow("bench", "Barbell bench press", "Last time 60×8", FigureMove.BENCH, WorkoutRowStatus.PENDING),
            WorkoutRow("yoga", "Yoga", "Plan: 30 minutes", FigureMove.YOGA, WorkoutRowStatus.PENDING),
        ),
        canFinish = true,
    )

    private fun englishNewState() = WorkoutState(
        backTitle = "Workouts",
        name = "Back and legs",
        startedAt = startedAt,
        done = 0,
        total = 4,
        rows = listOf(
            WorkoutRow("row", "Bent-over barbell row", "Not done yet", FigureMove.ROW, WorkoutRowStatus.PENDING),
            WorkoutRow("squat", "Barbell squat", "Not done yet", FigureMove.SQUAT, WorkoutRowStatus.PENDING),
            WorkoutRow("bench", "Barbell bench press", "Not done yet", FigureMove.BENCH, WorkoutRowStatus.PENDING),
            WorkoutRow("yoga", "Yoga", "Plan: 30 minutes", FigureMove.YOGA, WorkoutRowStatus.PENDING),
        ),
        canFinish = false,
    )

    @Composable
    private fun WorkoutContent(state: WorkoutState, at: Instant = clockAt) {
        WorkoutScreen(
            state = state,
            onBack = {},
            onMenu = {},
            onEdit = {},
            onRow = {},
            onAdd = {},
            onFinish = {},
            onCancel = {},
            now = { at },
        )
    }

    @Test
    fun workoutRu() = screenshots("workout-ru") {
        WorkoutContent(sampleState())
    }

    @Test
    fun workoutLongRu() = screenshots(
        name = "workout-long-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.NORMAL),
    ) {
        WorkoutContent(sampleState(), at = startedAt + 3725.seconds)
    }

    @Test
    fun workoutStartedRu() = screenshots("workout-started-ru") {
        WorkoutContent(newState())
    }

    @Test
    fun workoutStartedEn() = screenshots(
        name = "workout-started-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        WorkoutContent(englishNewState())
    }

    @Test
    fun workoutEn() = screenshots(
        name = "workout-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        WorkoutContent(englishState())
    }

    @Test
    fun workoutTimerRu() = screenshots(
        name = "workout-timer-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        WorkoutContent(
            sampleState(
                rows = listOf(
                    WorkoutRow(
                        id = "plank",
                        name = "Планка",
                        details = "Идёт таймер",
                        move = FigureMove.PLANK,
                        status = WorkoutRowStatus.CURRENT,
                    ),
                    WorkoutRow(
                        id = "bench",
                        name = "Жим лёжа",
                        details = "Прошлый раз 60×8",
                        move = FigureMove.BENCH,
                        status = WorkoutRowStatus.PENDING,
                    ),
                ),
                done = 0,
                total = 2,
                canFinish = true,
            ),
        )
    }

    @Test
    fun workoutActivityRu() = screenshots(
        name = "workout-activity-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        WorkoutContent(
            sampleState(
                rows = listOf(
                    WorkoutRow(
                        id = "yoga",
                        name = "Йога",
                        details = "На паузе, 12:34",
                        move = FigureMove.YOGA,
                        status = WorkoutRowStatus.CURRENT,
                    ),
                    WorkoutRow(
                        id = "meditation",
                        name = "Медитация",
                        details = "30 минут",
                        move = FigureMove.MEDITATION,
                        status = WorkoutRowStatus.DONE,
                    ),
                ),
                done = 1,
                total = 2,
                canFinish = true,
            ),
        )
    }

    @Test
    fun workoutCancelRu() = screenshot(
        fileName = "workout-cancel-ru-normal.png",
        width = TestScreen.NORMAL.width,
        height = TestScreen.NORMAL.height,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WorkoutContent(sampleState())
            MenuSheet(
                title = "Тренировка «Спина и ноги»",
                actions = emptyList(),
                danger = "Отменить тренировку",
                question = "Отменить тренировку?",
                note = "Все записанные подходы этой тренировки удалятся. Чтобы сохранить их, завершите тренировку.",
                confirm = "Удалить подходы и выйти",
                asking = true,
                onAsk = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun clockBaselineMatchesNameInOneRow() = withLocale(Locale.forLanguageTag("ru")) {
        val state = sampleState(name = "Ноги")
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                WorkoutContent(state)
            }
        }
        try {
            scene.frame(1_000_000_000L)
            scene.frame(1_016_000_000L)
            var nameBounds: androidx.compose.ui.geometry.Rect? = null
            var clockBounds: androidx.compose.ui.geometry.Rect? = null
            var nameLayout: TextLayoutResult? = null
            var clockLayout: TextLayoutResult? = null
            scene.semanticsOwners.forEach { owner ->
                fun visit(node: androidx.compose.ui.semantics.SemanticsNode) {
                    val value = if (SemanticsProperties.Text in node.config) {
                        node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
                    } else {
                        ""
                    }
                    if (value == state.name || value == "34:12") {
                        val results = mutableListOf<TextLayoutResult>()
                        val gotLayout = node.config[SemanticsActions.GetTextLayoutResult]
                            .action?.invoke(results) == true
                        assertTrue(gotLayout, "Text layout for '$value' was not available")
                        val layout = results.firstOrNull()
                        if (value == state.name) {
                            nameBounds = node.boundsInRoot
                            nameLayout = layout
                        } else {
                            clockBounds = node.boundsInRoot
                            clockLayout = layout
                        }
                    }
                    node.children.forEach(::visit)
                }
                visit(owner.rootSemanticsNode)
            }
            val name = requireNotNull(nameBounds) { "Name was not found" }
            val clock = requireNotNull(clockBounds) { "Clock was not found" }
            val nameLine = requireNotNull(nameLayout) { "Name layout was not found" }
            val clockLine = requireNotNull(clockLayout) { "Clock layout was not found" }
            assertTrue(
                clock.top < name.bottom,
                "Clock should be in the same row as the name: name=$name clock=$clock",
            )
            val nameBaseline = name.top + nameLine.getLineBaseline(0)
            val clockBaseline = clock.top + clockLine.getLineBaseline(0)
            assertTrue(
                kotlin.math.abs(nameBaseline - clockBaseline) < 0.5f,
                "Baselines differ: name=$nameBaseline clock=$clockBaseline",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doneRowKeepsItsDescription(): Unit = withLocale(Locale.forLanguageTag("ru")) {
        val state = sampleState()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                WorkoutContent(state)
            }
        }
        try {
            scene.frame(1_000_000_000L)
            scene.frame(1_016_000_000L)
            val doneRow = scene.nodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.StateDescription) == "Готово" &&
                    "Тяга штанги в наклоне" in node.text()
            }
            assertNotNull(doneRow, "The done workout row lost its description")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun clockShowsHours() = withLocale(Locale.forLanguageTag("ru")) {
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                WorkoutContent(sampleState(), at = startedAt + 3725.seconds)
            }
        }
        try {
            scene.frame(1_000_000_000L)
            scene.frame(1_016_000_000L)
            val texts = scene.semanticsOwners.flatMap { owner ->
                val result = mutableListOf<String>()
                fun visit(node: androidx.compose.ui.semantics.SemanticsNode) {
                    val value = if (SemanticsProperties.Text in node.config) {
                        node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
                    } else {
                        ""
                    }
                    if (value.isNotEmpty()) result += value
                    node.children.forEach(::visit)
                }
                visit(owner.rootSemanticsNode)
                result
            }
            assertTrue("1:02:05" in texts, "Expected an hours clock, got $texts")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun clockGoesUnderTheNameOnNarrowScreenWithBigFont() = withLocale(Locale.forLanguageTag("ru")) {
        val state = sampleState(name = "Спина и ноги длинное название")
        val scene = testScene(width = 320, height = 640, density = Density(1f, 1.5f)) {
            BybbTheme(dark = false) {
                WorkoutContent(state)
            }
        }
        try {
            scene.frame(1_000_000_000L)
            scene.frame(1_016_000_000L)
            var nameBounds: androidx.compose.ui.geometry.Rect? = null
            var clockBounds: androidx.compose.ui.geometry.Rect? = null
            scene.semanticsOwners.forEach { owner ->
                fun visit(node: androidx.compose.ui.semantics.SemanticsNode) {
                    val value = if (SemanticsProperties.Text in node.config) {
                        node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
                    } else {
                        ""
                    }
                    if (value == state.name) nameBounds = node.boundsInRoot
                    if (value == "34:12") clockBounds = node.boundsInRoot
                    node.children.forEach(::visit)
                }
                visit(owner.rootSemanticsNode)
            }
            val name = requireNotNull(nameBounds) { "Name was not found" }
            val clock = requireNotNull(clockBounds) { "Clock was not found" }
            assertTrue(
                clock.top >= name.bottom,
                "Clock should be under the name: name=$name clock=$clock",
            )
        } finally {
            scene.closeFrames()
        }
    }
}
