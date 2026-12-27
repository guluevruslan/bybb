package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.NoSettingActions
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.assertTrue
import kotlin.time.Instant

internal val today = LocalDate(2026, 12, 24)
internal val ru = Locale.forLanguageTag("ru")
internal val noOwn = MutableStateFlow(emptyList<CatalogExercise>())
internal val noWorkout = MutableStateFlow<Workout?>(null)
internal val noNow: () -> Instant = { Instant.parse("2026-12-24T18:00:00Z") }
internal val noCreateExercise: suspend (NewExercise) -> String = { error("Not used") }

internal fun program(
    name: String,
    color: ProgramColor = ProgramColor.MAIN.first(),
    items: List<ProgramItem> = emptyList(),
) = Program(
    id = "id-$name",
    name = name,
    color = color,
    schedule = null,
    items = items,
    lastWorkout = null,
)

internal class Clock {
    var time = 0L
        private set

    fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS): Image {
        time += stepNanos
        return scene.frame(time)
    }

    fun renderSameTime(scene: ImageComposeScene): Image = scene.frame(time)

    fun click(scene: ImageComposeScene, x: Float, y: Float) {
        scene.click(x, y) { render(it) }
    }

    // Renders frames for 300 ms so that a layer change settles before the next tap.
    fun settle(scene: ImageComposeScene) {
        repeat(20) { render(scene) }
    }
}

internal fun appScene(
    state: AppState,
    flow: MutableStateFlow<List<Program>>,
    actions: FakeActions,
    exercises: FakeExercises,
    settings: Flow<AppSettings> = flowOf(AppSettings()),
    noWorkoutActions: FakeWorkoutActions = FakeWorkoutActions(),
): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
    BybbApp(
        state = state,
        programs = flow,
        ownExercises = exercises.flow,
        actions = actions,
        createExercise = exercises::create,
        today = today,
        dark = false,
        workout = noWorkout,
        exerciseNotes = noWorkoutActions.notesFlow,
        workoutActions = noWorkoutActions,
        now = noNow,
        settings = settings,
    )
}

internal val workoutNow = Instant.parse("2026-12-24T18:24:00Z")

internal fun fakeWorkout(
    id: String = "w1",
    programId: String? = null,
    name: String = "Ноги",
    items: List<WorkoutItem> = emptyList(),
    notifyDuring: Boolean? = null,
) = Workout(
    id = id,
    programId = programId,
    name = name,
    color = ProgramColor.MAIN.first(),
    startedAt = Instant.parse("2026-12-24T18:00:00Z"),
    note = "",
    rest = RestTimer(),
    items = items,
    notifyDuring = notifyDuring,
)

internal fun fakeFinished(
    id: String = "w1",
    programId: String? = null,
    name: String = "Ноги",
    note: String = "",
    items: List<WorkoutItem> = emptyList(),
    finishedAt: Instant = workoutNow,
) = FinishedWorkout(
    id = id,
    programId = programId,
    name = name,
    color = ProgramColor.MAIN.first(),
    startedAt = Instant.parse("2026-12-24T18:00:00Z"),
    finishedAt = finishedAt,
    offset = UtcOffset(seconds = 10_800),
    note = note,
    items = items,
)

internal fun fakeWorkoutItem(
    id: String,
    exerciseId: String,
    sets: List<WorkoutSet> = emptyList(),
    done: Boolean = false,
    restSeconds: Int? = null,
    weightStepGrams: Int? = null,
    last: LastResult? = null,
    prepSeconds: Int? = null,
    timer: SetTimer? = null,
    plannedMinutes: Int? = null,
    activity: ActivityTimer = ActivityTimer(),
) = WorkoutItem(
    id = id,
    exerciseId = exerciseId,
    restSeconds = restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = prepSeconds,
    plannedMinutes = plannedMinutes,
    done = done,
    sets = sets,
    last = last,
    timer = timer,
    activity = activity,
)

internal fun fakeWeightSet(id: String, grams: Int, reps: Int) = WorkoutSet(
    id = id,
    values = SetValues(weightGrams = grams, reps = reps),
    warmUp = false,
)

internal fun clickNode(scene: ImageComposeScene, clock: Clock, node: SemanticsNode) {
    val center = node.center()
    clock.click(scene, center.x, center.y)
}

internal fun clockClickStartFromHome(
    scene: ImageComposeScene,
    clock: Clock,
) {
    clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
}

internal fun waitUntil(clock: Clock, scene: ImageComposeScene, condition: () -> Boolean) {
    repeat(30) {
        if (condition()) return
        clock.render(scene)
    }
    assertTrue(condition(), "Condition did not become true")
}

internal fun openLogScene(
    state: AppState,
    workoutActions: FakeWorkoutActions,
    actions: FakeActions = FakeActions(MutableStateFlow(emptyList())),
    now: () -> Instant = { workoutNow },
    onTimerGoal: () -> Unit = {},
    onKeepScreenOn: (Boolean) -> Unit = {},
    settings: Flow<AppSettings> = flowOf(AppSettings()),
): Pair<ImageComposeScene, Clock> {
    val clock = Clock()
    val scene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbApp(
            state = state,
            programs = actions.flow,
            ownExercises = noOwn,
            workout = workoutActions.workoutFlow,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            workoutActions = workoutActions,
            today = today,
            dark = false,
            now = now,
            onTimerGoal = onTimerGoal,
            onKeepScreenOn = onKeepScreenOn,
            finishedWorkout = workoutActions::finishedWorkout,
            bestBefore = workoutActions::bestBefore,
            settings = settings,
        )
    }
    return scene to clock
}

internal fun openAskScene(
    state: AppState,
    workoutActions: FakeWorkoutActions,
    actions: FakeActions = FakeActions(MutableStateFlow(emptyList())),
    now: () -> Instant = { workoutNow },
    askNotifications: () -> Boolean = { false },
    onNotificationsAnswer: (Boolean) -> Unit = {},
    onEnableNotifications: () -> Unit = {},
    notifications: Flow<NotificationSettings> = flowOf(NotificationSettings()),
    notificationsEnabled: () -> Boolean = { false },
    settingActions: SettingActions = NoSettingActions,
    startProgramId: () -> String? = { null },
    onStartProgramHandled: () -> Unit = {},
): Pair<ImageComposeScene, Clock> {
    val clock = Clock()
    val scene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbApp(
            state = state,
            programs = actions.flow,
            ownExercises = noOwn,
            workout = workoutActions.workoutFlow,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            workoutActions = workoutActions,
            today = today,
            dark = false,
            now = now,
            askNotifications = askNotifications(),
            onNotificationsAnswer = onNotificationsAnswer,
            onEnableNotifications = onEnableNotifications,
            notifications = notifications,
            notificationsEnabled = notificationsEnabled(),
            settingActions = settingActions,
            startProgramId = startProgramId(),
            onStartProgramHandled = onStartProgramHandled,
        )
    }
    return scene to clock
}

internal fun ImageComposeScene.noteFieldText(): String {
    val node = nodeByDescription("Заметка к упражнению")
    return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
}

internal fun ImageComposeScene.setNoteText(text: String) {
    val node = nodeByDescription("Заметка к упражнению")
    val action = node.config[SemanticsActions.SetText]
    val result = action.action?.invoke(AnnotatedString(text))
    assertTrue(result == true, "Could not set the note text")
}

internal fun waitForContent(scene: ImageComposeScene, clock: Clock) {
    var content = false
    repeat(20) {
        val image = clock.render(scene)
        if (!isBackgroundOnly(image)) content = true
        if (content) return
    }
    assertTrue(content, "Content did not appear")
}

internal fun ImageComposeScene.scrollUntilText(clock: Clock, text: String): SemanticsNode {
    repeat(60) {
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }?.let { return it }
        sendPointerEvent(
            eventType = PointerEventType.Scroll,
            position = Offset(195f, 500f),
            scrollDelta = Offset(0f, 10f),
        )
        clock.render(this)
    }
    return nodeByText(text)
}

internal fun SemanticsNode.runAction(label: String) {
    val action = config[SemanticsActions.CustomActions].first { it.label == label }
    assertTrue(action.action())
}

internal fun Image.hasMessageBar(): Boolean =
    hasColor(MessageBarColor, 0..width, (height - 145)..(height - 90), step = 1)

internal fun Image.hasColor(
    color: Int,
    xRange: IntRange,
    yRange: IntRange,
    step: Int = 2,
): Boolean = Bitmap.makeFromImage(this).use { bitmap ->
    var y = yRange.first
    while (y <= yRange.last) {
        var x = xRange.first
        while (x <= xRange.last) {
            if (bitmap.getColor(x, y) == color) return@use true
            x += step
        }
        y += step
    }
    false
}

internal fun isBackgroundOnly(image: Image): Boolean {
    val colors = sampledColors(image)
    return colors.size == 1 && BackgroundColor in colors
}

internal fun sampledColors(image: Image): Set<Int> =
    Bitmap.makeFromImage(image).use { bitmap ->
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                x += 2
            }
            y += 2
        }
        colors
    }

internal val screenshotItems = listOf(
    ProgramItem("i-pullup", "pullup", 120, null, null, null),
    ProgramItem("i-row", "row", 120, 2500, null, null),
    ProgramItem("i-plank", "plank", 60, null, 5, null),
    ProgramItem("i-yoga", "yoga", null, null, null, 30),
)

internal val TileBlue = 0xFF1F3FD6.toInt()

internal fun ownExercise(
    id: String = "own:1",
    name: String = "Своя тяга",
    section: CatalogSection = CatalogSection.EXERCISE,
    group: MuscleGroup? = MuscleGroup.BACK,
    move: String = if (section == CatalogSection.ACTIVITY) "yoga" else "row",
) = CatalogExercise(
    id = id,
    section = section,
    group = group,
    kind = if (section == CatalogSection.ACTIVITY) SetKind.TIME else SetKind.WEIGHT_REPS,
    equipment = Equipment.NONE,
    move = move,
    nameEn = name,
    nameRu = name,
    synonyms = emptyList(),
    own = true,
)

private const val FRAME_NANOS = 16_000_000L
private val BackgroundColor = LightBybbColors.background.toArgb()
private val MessageBarColor = LightBybbColors.text.toArgb()
