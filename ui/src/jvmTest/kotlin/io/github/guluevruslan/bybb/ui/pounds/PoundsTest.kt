package io.github.guluevruslan.bybb.ui.pounds

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.card.CardAction
import io.github.guluevruslan.bybb.ui.card.ExerciseCardScreen
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.stepFields
import io.github.guluevruslan.bybb.ui.item.toDraft
import io.github.guluevruslan.bybb.ui.item.toProgramItem
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.settings.SettingsAppScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsChoiceSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsStepSheet
import io.github.guluevruslan.bybb.ui.settings.weightUnitChoiceText
import io.github.guluevruslan.bybb.ui.summary.SummaryScreen
import io.github.guluevruslan.bybb.ui.summary.summaryState
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class PoundsTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 17)
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")

    @Test
    fun loggedSetInPoundsStoresGramsAndShowsTheSameNumber() {
        val draft = LogDraft(
            itemId = "item",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = 2500,
            values = SetValues(weightGrams = 60_000, reps = 8),
            unit = WeightUnit.LB,
        )
        val typed = draft.open(LogField.FIRST).digit('1').digit('3').digit('5')
        assertEquals(61_235, typed.values.weightGrams)
        assertEquals("135", typed.text(LogField.FIRST))

        val logged = typed.afterLog(
            listOf(WorkoutSet("s1", typed.values, warmUp = false)),
            emptyList(),
        )
        assertEquals(61_235, logged.values.weightGrams)
        assertEquals("135", logged.text(LogField.FIRST))
    }

    @Test
    fun poundsDraftStepsByThePartnerStepAndDoesNotSnap() {
        val draft = LogDraft(
            itemId = "item",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = 2500,
            values = SetValues(weightGrams = 60_000, reps = 8),
            unit = WeightUnit.LB,
        )
        assertEquals("132.28", draft.text(LogField.FIRST))
        val stepped = draft.plus(LogField.FIRST)
        assertEquals("137.28", stepped.text(LogField.FIRST))
        assertEquals(62_269, stepped.values.weightGrams)
    }

    @Test
    fun ownStepInPoundsParsesToGrams() {
        val own = ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT, unit = WeightUnit.LB)
            .withOwnStep("15")
        assertEquals(6804, own.weightStepGrams)
        assertEquals(49_895, own.withOwnStep("110").weightStepGrams)
        assertNull(own.withOwnStep("110.01").weightStepGrams)
        assertNull(own.withOwnStep("0.24").weightStepGrams)
        assertEquals(113, own.withOwnStep("0.25").weightStepGrams)

        val settings = AppSettings(weightStepGrams = 2500, weightUnit = WeightUnit.LB)
        val sheet = SettingsDraft.forStep(settings, '.', WeightUnit.LB)
        assertEquals(2268, sheet.stepGrams)
        assertNull(sheet.ownStep)
        // An untouched sheet keeps the stored step in grams.
        assertEquals(2500, sheet.stepValue)
        assertTrue(sheet.stepValid)
        assertEquals(4536, sheet.withStepPreset(4536).stepValue)
        assertEquals(49_895, sheet.withOwnStep("110").stepValue)
        assertFalse(sheet.withOwnStep("110.01").stepValid)
        assertFalse(sheet.withOwnStep("0.24").stepValid)
    }

    @Test
    fun stepFieldsConvertUnknownStepsToHundredths() {
        assertEquals(2268 to null, stepFields(2500, '.', WeightUnit.LB))
        assertEquals(11_340 to null, stepFields(11_340, '.', WeightUnit.LB))
        assertEquals(500 to null, stepFields(454, '.', WeightUnit.KG))
        assertEquals(2268 to "15.43", stepFields(7000, '.', WeightUnit.LB))
        assertEquals(2500 to "1.5", stepFields(1500, '.', WeightUnit.KG))
    }

    @Test
    fun itemDetailsShowPounds(): Unit = withLocale(ru) {
        var text = ""
        val scene = poundsScene {
            text = itemDetails(
                ItemDraft(
                    exerciseId = "row",
                    kind = ItemKind.WEIGHT,
                    restSeconds = 90,
                    stepGrams = 2268,
                    unit = WeightUnit.LB,
                ),
            )
        }
        try {
            renderUntil(scene) { _ -> text.isNotEmpty() }
            assertEquals("Отдых 1:30, шаг 5 lb", text)
        } finally {
            scene.closeFrames()
        }

        var storedText = ""
        val storedScene = poundsScene {
            storedText = itemDetails(
                ItemDraft(
                    exerciseId = "row",
                    kind = ItemKind.WEIGHT,
                    restSeconds = 90,
                    stepGrams = 1134,
                    unit = WeightUnit.LB,
                    storedStepGrams = 1000,
                ),
            )
        }
        try {
            renderUntil(storedScene) { _ -> storedText.isNotEmpty() }
            assertEquals("Отдых 1:30, шаг 2,5 lb", storedText)
        } finally {
            storedScene.closeFrames()
        }
    }

    @Test
    fun unchangedStepInPoundsKeepsTheStoredGrams() {
        val library = ExerciseLibrary()
        val item = ProgramItem("id", "row", 90, 1000, null, null)
        val draft = assertNotNull(item.toDraft(library, '.', WeightUnit.LB))
        assertEquals(1134, draft.stepGrams)
        assertNull(draft.ownStep)
        assertEquals(1000, draft.storedStepGrams)
        assertEquals(1000, draft.weightStepGrams)

        val edited = draft.restBy(10)
        assertEquals(100, edited.restSeconds)
        assertEquals(1000, edited.weightStepGrams)
        assertEquals(1000, edited.toProgramItem().weightStepGrams)

        val changed = edited.withStep(4536)
        assertNull(changed.storedStepGrams)
        assertEquals(4536, changed.weightStepGrams)
        assertEquals(4536, changed.toProgramItem().weightStepGrams)

        val own = edited.withOwnStep("15")
        assertNull(own.storedStepGrams)
        assertEquals(6804, own.toProgramItem().weightStepGrams)

        val back = assertNotNull(edited.toProgramItem().toDraft(library, ',', WeightUnit.KG))
        assertEquals(1000, back.stepGrams)
        assertNull(back.ownStep)
        assertEquals(1000, back.weightStepGrams)
        assertEquals(1000, back.toProgramItem().weightStepGrams)
    }

    @Test
    fun unchangedDefaultStepInPoundsKeepsTheStoredGrams() {
        val settings = AppSettings(weightStepGrams = 1000, weightUnit = WeightUnit.LB)
        val sheet = SettingsDraft.forStep(settings, '.', WeightUnit.LB)
        assertEquals(1134, sheet.stepGrams)
        assertNull(sheet.ownStep)
        assertEquals(1000, sheet.storedStepGrams)
        assertEquals(1000, sheet.stepValue)
        assertTrue(sheet.stepValid)

        val preset = sheet.withStepPreset(4536)
        assertNull(preset.storedStepGrams)
        assertEquals(4536, preset.stepValue)

        val own = sheet.withOwnStep("15")
        assertNull(own.storedStepGrams)
        assertEquals(6804, own.stepValue)

        val kg = SettingsDraft.forStep(settings.copy(weightStepGrams = 1000), ',', WeightUnit.KG)
        assertEquals(1000, kg.stepGrams)
        assertNull(kg.ownStep)
        assertEquals(1000, kg.storedStepGrams)
        assertEquals(1000, kg.stepValue)
    }

    private fun poundsScene(content: @Composable () -> Unit): ImageComposeScene =
        testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                content()
            }
        }

    private fun renderUntil(
        scene: ImageComposeScene,
        ready: (List<String>) -> Boolean,
    ): List<String> {
        var time = 0L
        var texts = scene.texts()
        repeat(60) {
            time += 16_000_000L
            scene.frame(time)
            texts = scene.texts()
            if (ready(texts)) return texts
        }
        return texts
    }

    private fun ImageComposeScene.texts(): List<String> {
        val result = mutableListOf<String>()
        fun visit(node: SemanticsNode) {
            if (SemanticsProperties.Text in node.config) {
                val text = node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
                if (text.isNotEmpty()) result += text
            }
            val description = node.config.valueOrNull(SemanticsProperties.ContentDescription)
                ?.joinToString(" ")
                .orEmpty()
            if (description.isNotEmpty()) result += description
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun nodes(scene: ImageComposeScene): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        scene.semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun finishedWorkout() = FinishedWorkout(
        id = "w1",
        programId = "p1",
        name = "Спина",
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
                    WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                ),
                last = null,
            ),
        ),
    )

    @Test
    fun summaryAndRecordsFollowTheWeightUnit(): Unit = withLocale(ru) {
        val kgScene = poundsScene {
            val state = summaryState(
                workout = finishedWorkout(),
                best = mapOf("row" to 50_000),
                library = ExerciseLibrary(),
                language = "ru",
                today = today,
            )
            SummaryScreen(state = state, onDone = {}, onNote = {})
        }
        try {
            val kgTexts = renderUntil(kgScene) {
                "кг поднято" in it &&
                    "Тяга штанги в наклоне: 60\u00A0кг, было 50" in it
            }
            assertTrue("кг поднято" in kgTexts, "Summary: $kgTexts")
            assertTrue("480" in kgTexts, "Volume: $kgTexts")
            assertTrue(
                "Тяга штанги в наклоне: 60\u00A0кг, было 50" in kgTexts,
                "Record text: $kgTexts",
            )
        } finally {
            kgScene.closeFrames()
        }

        val lbScene = poundsScene {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
                val state = summaryState(
                    workout = finishedWorkout(),
                    best = mapOf("row" to 50_000),
                    library = ExerciseLibrary(),
                    language = "ru",
                    today = today,
                )
                SummaryScreen(state = state, onDone = {}, onNote = {})
            }
        }
        try {
            val lbTexts = renderUntil(lbScene) {
                "lb поднято" in it &&
                    "Тяга штанги в наклоне: 132,28\u00A0lb, было 110,23" in it
            }
            assertTrue("lb поднято" in lbTexts, "Summary: $lbTexts")
            assertTrue("1\u00A0058" in lbTexts, "Volume was not grouped: $lbTexts")
            assertTrue(
                "Тяга штанги в наклоне: 132,28\u00A0lb, было 110,23" in lbTexts,
                "Record text was not converted: $lbTexts",
            )
            assertTrue(lbTexts.none { "кг" in it }, "Kilograms in summary: $lbTexts")
        } finally {
            lbScene.closeFrames()
        }
    }

    private val cardState = ExerciseCardState(
        name = "Тяга штанги в наклоне",
        move = FigureMove.ROW,
        muscles = "Широчайшие",
        equipment = "штанга",
        steps = emptyList(),
        action = CardAction.Add("Добавить в программу"),
        kind = SetKind.WEIGHT_REPS,
        bestSets = listOf(
            BestSet("w1", LocalDate(2026, 12, 5), SetValues(weightGrams = 45_000, reps = 8)),
            BestSet("w2", LocalDate(2026, 12, 17), SetValues(weightGrams = 60_000, reps = 8)),
        ),
    )

    @Test
    fun switchingTheUnitUpdatesSummaryAndExerciseCard(): Unit = withLocale(ru) {
        val unit = androidx.compose.runtime.mutableStateOf(WeightUnit.KG)
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                CompositionLocalProvider(LocalWeightUnit provides unit.value) {
                    val state = summaryState(
                        workout = finishedWorkout(),
                        best = mapOf("row" to 50_000),
                        library = ExerciseLibrary(),
                        language = "ru",
                        today = today,
                    )
                    SummaryScreen(state = state, onDone = {}, onNote = {})
                }
            }
        }
        try {
            var time = 0L
            repeat(4) {
                time += 16_000_000L
                scene.frame(time)
            }
            assertTrue("кг поднято" in scene.texts())
            unit.value = WeightUnit.LB
            repeat(4) {
                time += 16_000_000L
                scene.frame(time)
            }
            val switched = scene.texts()
            assertTrue("lb поднято" in switched, "Summary did not switch: $switched")
            assertTrue(switched.none { "кг" in it })
        } finally {
            scene.closeFrames()
        }

        val cardUnit = androidx.compose.runtime.mutableStateOf(WeightUnit.KG)
        val cardScene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                CompositionLocalProvider(LocalWeightUnit provides cardUnit.value) {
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
        try {
            var time = 0L
            repeat(4) {
                time += 16_000_000L
                cardScene.frame(time)
            }
            assertTrue("60 кг × 8" in cardScene.texts())
            cardUnit.value = WeightUnit.LB
            repeat(4) {
                time += 16_000_000L
                cardScene.frame(time)
            }
            val switched = cardScene.texts()
            assertTrue("132,28 lb × 8" in switched, "Best set did not switch: $switched")
            assertTrue(switched.none { "кг" in it })
        } finally {
            cardScene.closeFrames()
        }
    }

    @Test
    fun exerciseCardAndBestSetFollowTheWeightUnit(): Unit = withLocale(ru) {
        val kgScene = poundsScene {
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
        try {
            val kgTexts = renderUntil(kgScene) {
                "60 кг × 8" in it && it.any { text -> "с 45 кг" in text && "до 60 кг" in text }
            }
            assertTrue("60 кг × 8" in kgTexts, "Best set: $kgTexts")
            assertTrue(
                kgTexts.any { "с 45 кг" in it && "до 60 кг" in it },
                "Best set chart: $kgTexts",
            )
        } finally {
            kgScene.closeFrames()
        }

        val lbScene = poundsScene {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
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
        try {
            val lbTexts = renderUntil(lbScene) {
                "132,28 lb × 8" in it &&
                    it.any { text -> "с 99,21 lb" in text && "до 132,28 lb" in text }
            }
            assertTrue("132,28 lb × 8" in lbTexts, "Best set: $lbTexts")
            assertTrue(
                lbTexts.any { "с 99,21 lb" in it && "до 132,28 lb" in it },
                "Best set chart was not converted: $lbTexts",
            )
            assertTrue(lbTexts.none { "кг" in it }, "Kilograms in card: $lbTexts")
        } finally {
            lbScene.closeFrames()
        }
    }

    @Test
    fun settingRowAndSheetShowTheWeightUnit(): Unit = withLocale(ru) {
        val scene = poundsScene {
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
        try {
            val texts = renderUntil(scene) { "Единицы веса Фунты (lb)" in it }
            assertTrue(texts.any { it == "Единицы веса Фунты (lb)" }, "Rows: $texts")
        } finally {
            scene.closeFrames()
        }

        val sheetScene = poundsScene {
            SettingsChoiceSheet(
                title = "Единицы веса",
                options = listOf(
                    weightUnitChoiceText(WeightUnit.KG),
                    weightUnitChoiceText(WeightUnit.LB),
                ),
                selectedIndex = 1,
                onSelect = {},
                onClose = {},
            )
        }
        try {
            renderUntil(sheetScene) { it.any { text -> text == "Фунты (lb)" } }
            val pound = nodes(sheetScene).single {
                it.text() == "Фунты (lb)" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(true, pound.config.valueOrNull(SemanticsProperties.Selected))
            val kilogram = nodes(sheetScene).single {
                it.text() == "Килограммы (кг)" &&
                    it.config.valueOrNull(SemanticsProperties.Role) == Role.RadioButton
            }
            assertEquals(false, kilogram.config.valueOrNull(SemanticsProperties.Selected))
        } finally {
            sheetScene.closeFrames()
        }
    }

    @Test
    fun stepSheetInPoundsShowsPoundPresetsAndHint(): Unit = withLocale(ru) {
        val draft = SettingsDraft.forStep(
            AppSettings(weightStepGrams = 2500, weightUnit = WeightUnit.LB),
            ',',
            WeightUnit.LB,
        ).withOwnStep("15")
        val scene = poundsScene {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SettingsStepSheet(
                        draft = draft,
                        onDraft = {},
                        onSave = {},
                        onClose = {},
                    )
                }
            }
        }
        try {
            val texts = renderUntil(scene) {
                "Свой" in it && it.any { text -> "От 0,25 до 110 lb" in text }
            }
            assertTrue("Шаг веса, lb" in texts, "Step sheet texts: $texts")
            for (label in listOf("1", "2,5", "5", "10", "25", "Свой")) {
                assertTrue(
                    nodes(scene).any { it.text() == label },
                    "Missing step preset $label in $texts",
                )
            }
            assertTrue("От 0,25 до 110 lb" in texts, "Step hint: $texts")
            assertTrue(texts.any { "Свой шаг веса в lb" in it }, "Own description: $texts")
            assertTrue(
                texts.none { "килограмм" in it || " кг" in it },
                "Kilograms in step sheet: $texts",
            )
        } finally {
            scene.closeFrames()
        }
    }

    private fun <T> androidx.compose.ui.semantics.SemanticsConfiguration.valueOrNull(
        key: androidx.compose.ui.semantics.SemanticsPropertyKey<T>,
    ): T? = getOrElseNullable(key) { null }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    @Test
    fun savedStateKeepsTheDraftUnits() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(
            SettingsDraft.forStep(
                AppSettings(weightStepGrams = 2500, weightUnit = WeightUnit.LB),
                ',',
                WeightUnit.LB,
            ),
        )
        state.itemSheet.open(
            ItemDraft(
                exerciseId = "row",
                kind = ItemKind.WEIGHT,
                unit = WeightUnit.LB,
                stepGrams = 2268,
                storedStepGrams = 1000,
            ),
            isNew = true,
        )
        state.log = LogDraft(
            itemId = "i-row",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = 2500,
            values = SetValues(weightGrams = 61_235, reps = 8),
            unit = WeightUnit.LB,
        )

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(WeightUnit.LB, restored.settingsDraft.unit)
        assertEquals(2268, restored.settingsDraft.stepGrams)
        assertEquals(2500, restored.settingsDraft.storedStepGrams)
        assertEquals(2500, restored.settingsDraft.stepValue)
        assertEquals(WeightUnit.LB, restored.itemSheet.draft?.unit)
        assertEquals(1000, restored.itemSheet.draft?.storedStepGrams)
        assertEquals(1000, restored.itemSheet.draft?.weightStepGrams)
        assertEquals(WeightUnit.LB, restored.log?.unit)
        assertEquals("135", restored.log?.text(LogField.FIRST))
        assertEquals(AppScreen.SettingsExercises, restored.screen)

        state.openSettingsApp()
        state.openSettingsAppSheet(SettingsAppSheet.WEIGHT_UNIT)
        val appState = AppState()
        appState.openMenu()
        appState.openSettings()
        appState.openSettingsApp()
        appState.openSettingsAppSheet(SettingsAppSheet.WEIGHT_UNIT)
        val appRestored = assertNotNull(AppState.Saver.restore(assertNotNull(save(appState))))
        assertEquals(SettingsAppSheet.WEIGHT_UNIT, appRestored.settingsAppSheet)
    }
}
