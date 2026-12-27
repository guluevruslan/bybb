package io.github.guluevruslan.bybb.ui.pounds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.body.BodyEntryScreen
import io.github.guluevruslan.bybb.ui.body.BodyMetricScreen
import io.github.guluevruslan.bybb.ui.body.newBodyEntryDraft
import io.github.guluevruslan.bybb.ui.card.CardAction
import io.github.guluevruslan.bybb.ui.card.ExerciseCardScreen
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import io.github.guluevruslan.bybb.ui.food.CalcOrigin
import io.github.guluevruslan.bybb.ui.food.CalcSeed
import io.github.guluevruslan.bybb.ui.food.CalcSource
import io.github.guluevruslan.bybb.ui.food.FoodCalcHost
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.FoodState
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogHeader
import io.github.guluevruslan.bybb.ui.log.LogScreen
import io.github.guluevruslan.bybb.ui.log.LogSlot
import io.github.guluevruslan.bybb.ui.log.LogSlotKind
import io.github.guluevruslan.bybb.ui.log.LogState
import io.github.guluevruslan.bybb.ui.settings.SettingsAppScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsStepSheet
import io.github.guluevruslan.bybb.ui.summary.SummaryScreen
import io.github.guluevruslan.bybb.ui.summary.summaryState
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class PoundsScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 17)
    private val pounds = AppSettings(weightStepGrams = 2500, weightUnit = WeightUnit.LB)

    private val screenList = listOf(TestScreen.NORMAL, TestScreen.BIG_FONT)

    @Composable
    private fun WithPounds(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
            content()
        }
    }

    private val cardState = ExerciseCardState(
        name = "Тяга штанги в наклоне",
        move = FigureMove.ROW,
        muscles = "Широчайшие, середина спины",
        equipment = "штанга",
        steps = listOf(
            "Наклонитесь, спина прямая, колени чуть согнуты.",
            "Тяните штангу к животу, локти идут назад.",
        ),
        action = CardAction.Added("Отдых 1:30, шаг 5 lb"),
        kind = SetKind.WEIGHT_REPS,
        bestSets = listOf(
            BestSet("w1", LocalDate(2026, 12, 5), SetValues(weightGrams = 50_000, reps = 8)),
            BestSet("w2", LocalDate(2026, 12, 17), SetValues(weightGrams = 61_235, reps = 8)),
        ),
    )

    private val workout = FinishedWorkout(
        id = "w1",
        programId = "p1",
        name = "Спина и ноги",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + 30.minutes,
        offset = UtcOffset(seconds = 10_800),
        note = "",
        items = listOf(
            WorkoutItem(
                id = "i-row",
                exerciseId = "row",
                restSeconds = null,
                weightStepGrams = null,
                prepSeconds = null,
                plannedMinutes = null,
                done = true,
                sets = listOf(
                    WorkoutSet("s1", SetValues(weightGrams = 61_235, reps = 8), warmUp = false),
                    WorkoutSet("s2", SetValues(weightGrams = 61_235, reps = 8), warmUp = false),
                ),
                last = null,
            ),
        ),
    )

    @Composable
    private fun LogPounds() {
        val draft = LogDraft(
            itemId = "item",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = 2500,
            values = SetValues(weightGrams = 61_235, reps = 8),
            unit = WeightUnit.LB,
        )
        val slots = listOf(
            LogSlot("135×8", LogSlotKind.LOGGED, "s1"),
            LogSlot("135×8", LogSlotKind.LOGGED, "s2"),
            LogSlot("3", LogSlotKind.CURRENT),
            LogSlot("4", LogSlotKind.NEXT),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            LogScreen(
                state = LogState(
                    name = "Тяга штанги в наклоне",
                    move = FigureMove.ROW,
                    last = "Прошлый раз, 3 декабря: 132,28×8",
                    header = LogHeader("Спина и ноги", startedAt),
                    slots = slots,
                    draft = draft,
                    canCorrect = true,
                    note = "",
                    rest = RestTimer(),
                    canFinish = true,
                    timer = null,
                    prepSeconds = 5,
                    showWarmUp = true,
                ),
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
    }

    @Composable
    private fun SummaryPounds() {
        val state = summaryState(
            workout = workout,
            best = mapOf("row" to 50_000),
            library = ExerciseLibrary(),
            language = "ru",
            today = today,
        )
        SummaryScreen(state = state, onDone = {}, onNote = {})
    }

    @Test
    fun logPounds() = screenshots(
        name = "log-pounds-ru",
        screens = screenList,
    ) {
        WithPounds { LogPounds() }
    }

    @Test
    fun summaryPounds() = screenshots(
        name = "summary-pounds-ru",
        screens = screenList,
    ) {
        WithPounds { SummaryPounds() }
    }

    @Test
    fun cardPounds() = screenshots(
        name = "card-pounds-ru",
        screens = screenList,
    ) {
        WithPounds {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BybbTheme.colors.background),
            ) {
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
        }
    }

    @Test
    fun stepSheetPounds() = screenshots(
        name = "settings-step-pounds-ru",
        screens = screenList,
    ) {
        WithPounds {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BybbTheme.colors.background),
            ) {
                SettingsStepSheet(
                    draft = SettingsDraft.forStep(pounds, ',', WeightUnit.LB),
                    onDraft = {},
                    onSave = {},
                    onClose = {},
                )
            }
        }
    }

    @Test
    fun settingsAppPounds() = screenshots(
        name = "settings-app-pounds-ru",
        screens = screenList,
    ) {
        WithPounds {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BybbTheme.colors.background),
            ) {
                SettingsAppScreen(
                    backTitle = "Настройки",
                    language = LanguageChoice.SYSTEM,
                    theme = ThemeChoice.SYSTEM,
                    notificationsEnabled = false,
                    onBack = {},
                    onNotifications = {},
                    onLanguage = {},
                    onTheme = {},
                    weightUnit = WeightUnit.LB,
                )
            }
        }
    }

    private val bodyRecords = listOf(
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 15), 68_000),
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 10), 68_400),
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 11, 20), 71_400),
        BodyRecord(BodyMetric.FAT, today, 250),
        BodyRecord(BodyMetric.WATER, today, 520),
        BodyRecord(BodyMetric.MUSCLE, today, 27_400),
    )

    private val sampleProfile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 1, 19),
        heightMillimetres = 1680,
    )

    @Test
    fun bodyWeightPounds() = screenshots(
        name = "body-weight-pounds-ru",
        screens = screenList,
    ) {
        WithPounds {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BybbTheme.colors.background),
            ) {
                BodyMetricScreen(
                    metric = BodyMetric.WEIGHT,
                    records = bodyRecords,
                    today = today,
                    period = BodyPeriod.THREE_MONTHS,
                    selectedDay = null,
                    decimalSeparator = ',',
                    backTitle = "Основное",
                    onBack = {},
                    onPeriod = {},
                    onSelectDay = {},
                    onAdd = {},
                    onEdit = { _, _ -> },
                    unit = WeightUnit.LB,
                )
            }
        }
    }

    @Test
    fun bodyEntryPounds() = screenshots(
        name = "body-entry-pounds-ru",
        screens = screenList,
    ) {
        WithPounds {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BybbTheme.colors.background),
            ) {
                BodyEntryScreen(
                    draft = newBodyEntryDraft(
                        BodyPart.COMPOSITION,
                        today,
                        bodyRecords,
                        ',',
                        WeightUnit.LB,
                    ),
                    records = bodyRecords,
                    today = today,
                    decimalSeparator = ',',
                    backTitle = "Состояние тела",
                    onBack = {},
                    onOpenDate = {},
                    onField = { _, _ -> },
                    onSave = {},
                    unit = WeightUnit.LB,
                )
            }
        }
    }

    @Test
    fun foodCalcPounds() = screenshots(
        name = "food-calc-pounds-ru",
        screens = screenList,
    ) {
        WithPounds { CalcPounds() }
    }

    @Composable
    private fun CalcPounds() {
        val state = remember {
            FoodState(screen = FoodScreen.SETUP).apply {
                openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "149,9"))
                calc.selectSource(CalcSource.HAND)
                calc.changeGoal("136,7")
            }
        }
        FoodCalcHost(
            state = state,
            source = FoodSource(),
            language = "ru",
            today = today,
            profile = sampleProfile,
            records = bodyRecords.filter { it.metric == BodyMetric.WEIGHT },
            loaded = true,
            norms = emptyList(),
            mealLists = emptyList(),
            ready = true,
            onMessage = {},
        )
    }
}
