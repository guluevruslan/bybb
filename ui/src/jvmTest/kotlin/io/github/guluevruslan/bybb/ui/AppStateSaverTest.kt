package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.ui.body.BodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.BodyMeasureDraft
import io.github.guluevruslan.bybb.ui.body.BodySheet
import io.github.guluevruslan.bybb.ui.body.BodySheetState
import io.github.guluevruslan.bybb.ui.body.BodyState
import io.github.guluevruslan.bybb.ui.card.CardState
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.log.LogCorrection
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.past.MinutesDraft
import io.github.guluevruslan.bybb.ui.past.PastEdit
import io.github.guluevruslan.bybb.ui.past.PastTarget
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.program.ItemSheetState
import io.github.guluevruslan.bybb.ui.program.ProgramDraftState
import io.github.guluevruslan.bybb.ui.program.ScheduleEditState
import io.github.guluevruslan.bybb.ui.schedule.ReminderChoice
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheet
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheetState
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class AppStateSaverTest {
    private val today = LocalDate(2026, 12, 22)
    private val pastTargets = listOf(
        PastTarget.Duration,
        PastTarget.Set(itemId = "item-1", setId = "set-1"),
        PastTarget.Set(itemId = "item-2", setId = null),
        PastTarget.Activity(itemId = "item-3"),
        PastTarget.New(exerciseId = "exercise-1"),
    )

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }

    private fun restore(value: Any): AppState = assertNotNull(AppState.Saver.restore(value))

    private fun richState(target: PastTarget): AppState {
        val state = AppState(
            screens = listOf(AppScreen.Home, AppScreen.Menu, AppScreen.Body, AppScreen.BodyEntry),
            colorSheet = true,
            query = "жим",
            section = CatalogSection.ACTIVITY,
            group = PickerGroup.LEGS,
            program = ProgramDraftState(
                id = 7,
                name = "Ноги",
                color = ProgramColor.MAIN[2],
                figure = "curl",
                pictureOpen = true,
                notifyDuring = true,
                items = listOf(
                    ItemDraft(
                        exerciseId = "i1",
                        kind = ItemKind.WEIGHT,
                        restSeconds = 45,
                        stepGrams = 2500,
                        ownStep = "1,5",
                        prepSeconds = 15,
                        minutes = 40,
                        unit = WeightUnit.LB,
                        storedStepGrams = 1250,
                    ),
                    ItemDraft(
                        exerciseId = "i2",
                        kind = ItemKind.WEIGHT,
                        restSeconds = 60,
                        stepGrams = 5000,
                        ownStep = "2,5",
                        prepSeconds = 20,
                        minutes = 50,
                        unit = WeightUnit.KG,
                        storedStepGrams = 2500,
                    ),
                ),
                schedule = ScheduleDraft(
                    mode = ScheduleMode.WEEK,
                    days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                    everyDays = 5,
                    dates = setOf(1, 15),
                    timed = true,
                    minutes = 600,
                    perDay = true,
                    dayMinutes = mapOf(DayOfWeek.MONDAY to 600, DayOfWeek.WEDNESDAY to 700),
                    reminder = ReminderChoice.AT,
                    ownLead = 15,
                    ownTime = 360,
                ),
            ),
            itemSheet = ItemSheetState(
                draft = ItemDraft(
                    exerciseId = "i3",
                    kind = ItemKind.REPS,
                    restSeconds = 30,
                    stepGrams = 1000,
                    ownStep = "1,25",
                    prepSeconds = 25,
                    minutes = 60,
                    restBeforeOff = 45,
                    unit = WeightUnit.LB,
                    storedStepGrams = 1500,
                ),
                isNew = true,
                restOpen = true,
            ),
            programId = "p1",
            menu = ProgramMenu.ASK_DELETE,
            scheduleEdit = ScheduleEditState(
                draft = ScheduleDraft(
                    mode = ScheduleMode.MONTH,
                    days = setOf(DayOfWeek.SATURDAY),
                    everyDays = 2,
                    dates = setOf(3),
                    timed = true,
                    minutes = 700,
                    perDay = false,
                    dayMinutes = mapOf(DayOfWeek.SATURDAY to 800),
                    reminder = ReminderChoice.LEAD,
                    ownLead = 30,
                    ownTime = 420,
                ),
                sheet = ScheduleSheetState(ScheduleSheet.TIME, DayOfWeek.FRIDAY),
                id = 13,
            ),
            card = CardState(
                id = "i2",
                fromSheet = true,
                noteOpen = true,
                noteDraft = "карточка",
                noteExerciseId = "i2",
            ),
            own = OwnDraft(
                activity = true,
                name = "Планка",
                move = "plank",
                group = MuscleGroup.ABS,
                kind = SetKind.TIME,
                color = ProgramColor.MAIN[3],
            ),
            ownId = 11,
            workoutId = "w1",
            log = LogDraft(
                itemId = "i1",
                kind = SetKind.WEIGHT_REPS,
                weightStepGrams = 2500,
                values = SetValues(weightGrams = 60000, reps = 8),
                warmUp = true,
                field = LogField.SECOND,
                correction = LogCorrection(
                    setId = "set-1",
                    savedValues = SetValues(weightGrams = 60000, reps = 10),
                    savedWarmUp = true,
                    originalValues = SetValues(weightGrams = 55000, reps = 8),
                    originalWarmUp = false,
                    afterStop = true,
                ),
                unit = WeightUnit.LB,
            ),
            logId = 17,
            prepDraft = 9,
            activityItemId = "i1",
            activityId = 23,
            notificationsSheet = true,
            notificationsReason = NotificationAsk.WORKOUT,
            notificationsAnswered = true,
            notificationsAnswer = true,
            handledStartId = "start-1",
            editStartSheet = true,
            editNoteOpen = true,
            editNoteDraft = "заметка",
            summaryWorkoutId = "w2",
            summaryNoteOpen = true,
            summaryNoteDraft = "итог",
            historyMonth = YearMonth(2026, 11),
            historyDay = LocalDate(2026, 11, 5),
            pastEdit = PastEdit(
                target = target,
                draft = LogDraft(
                    itemId = "past-item",
                    kind = SetKind.WEIGHT_REPS,
                    weightStepGrams = 5000,
                    values = SetValues(reps = 10),
                    warmUp = true,
                    field = LogField.FIRST,
                    minutes = MinutesDraft.of(45),
                    unit = WeightUnit.LB,
                ),
            ),
            pastId = 19,
            settingsDraft = SettingsDraft(
                sheet = SettingsSheet.STEP,
                wheel = true,
                restSeconds = 75,
                restBeforeOff = 60,
                extendPreset = 120,
                extendOwn = "45",
                stepGrams = 1500,
                ownStep = "1,25",
                prepSeconds = 20,
                unit = WeightUnit.LB,
                storedStepGrams = 1250,
            ),
            settingsAppSheet = SettingsAppSheet.THEME,
            notificationExpanded = setOf(NotificationGroup.WORKOUTS, NotificationGroup.INTAKES),
            repeatProgramId = "p2",
            body = BodyState(
                sheet = BodySheetState(
                    sheet = BodySheet.HEIGHT,
                    sex = Sex.MALE,
                    input = "176,4",
                    error = true,
                ),
                entry = BodyEntryDraft(
                    part = BodyPart.COMPOSITION,
                    day = LocalDate(2026, 12, 20),
                    values = mapOf(BodyMetric.WEIGHT to "80,5", BodyMetric.FAT to "15,2"),
                    touched = setOf(BodyMetric.WEIGHT, BodyMetric.FAT),
                    saved = mapOf(BodyMetric.WEIGHT to 80500, BodyMetric.FAT to 152),
                    ask = true,
                    calendarOpen = true,
                    calendarMonth = YearMonth(2026, 12),
                    opened = mapOf(BodyMetric.WEIGHT to "80,5", BodyMetric.FAT to "15,2"),
                ),
                metric = BodyMetric.MUSCLE,
                period = BodyPeriod.YEAR,
                day = LocalDate(2026, 12, 1),
                measure = BodyMeasureDraft(
                    metric = BodyMetric.WEIGHT,
                    editing = true,
                    day = LocalDate(2026, 12, 21),
                    values = mapOf(BodyMetric.WEIGHT to "81,0", BodyMetric.FAT to "16,0"),
                    touched = setOf(BodyMetric.WEIGHT),
                    saved = mapOf(BodyMetric.WEIGHT to 81000, BodyMetric.FAT to 160),
                    calendarOpen = true,
                    calendarMonth = YearMonth(2026, 12),
                    opened = mapOf(BodyMetric.WEIGHT to "81,0"),
                    origin = mapOf(BodyMetric.WEIGHT to 81000),
                ),
            ),
            info = InfoTopic.entries.first(),
        )
        state.food.openDiaryFromCalendar(LocalDate(2026, 12, 20), today)
        state.intake.openAdd()
        return state
    }

    private fun assertSameFields(expected: AppState, actual: AppState) {
        assertEquals(expected.screens.toList(), actual.screens.toList())
        assertEquals(expected.program.id, actual.program.id)
        assertEquals(expected.program.name, actual.program.name)
        assertEquals(expected.program.color, actual.program.color)
        assertEquals(expected.colorSheet, actual.colorSheet)
        assertEquals(expected.program.figure, actual.program.figure)
        assertEquals(expected.program.pictureOpen, actual.program.pictureOpen)
        assertEquals(expected.program.notifyDuring, actual.program.notifyDuring)
        assertEquals(expected.query, actual.query)
        assertEquals(expected.section, actual.section)
        assertEquals(expected.group, actual.group)
        assertEquals(expected.program.items, actual.program.items)
        assertEquals(expected.itemSheet.draft, actual.itemSheet.draft)
        assertEquals(expected.programId, actual.programId)
        assertEquals(expected.menu, actual.menu)
        assertEquals(expected.itemSheet.isNew, actual.itemSheet.isNew)
        assertEquals(expected.program.schedule, actual.program.schedule)
        assertEquals(expected.scheduleEdit.draft, actual.scheduleEdit.draft)
        assertEquals(expected.scheduleEdit.sheet, actual.scheduleEdit.sheet)
        assertEquals(expected.scheduleEdit.id, actual.scheduleEdit.id)
        assertEquals(expected.card.id, actual.card.id)
        assertEquals(expected.card.fromSheet, actual.card.fromSheet)
        assertEquals(expected.card.noteOpen, actual.card.noteOpen)
        assertEquals(expected.card.noteDraft, actual.card.noteDraft)
        assertEquals(expected.card.noteExerciseId, actual.card.noteExerciseId)
        assertEquals(expected.itemSheet.restOpen, actual.itemSheet.restOpen)
        assertEquals(expected.own, actual.own)
        assertEquals(expected.ownId, actual.ownId)
        assertEquals(expected.workoutId, actual.workoutId)
        assertEquals(expected.log, actual.log)
        assertEquals(expected.logId, actual.logId)
        assertEquals(expected.prepDraft, actual.prepDraft)
        assertEquals(expected.activityItemId, actual.activityItemId)
        assertEquals(expected.activityId, actual.activityId)
        assertEquals(expected.notificationsSheet, actual.notificationsSheet)
        assertEquals(expected.notificationsReason, actual.notificationsReason)
        assertEquals(expected.notificationsAnswered, actual.notificationsAnswered)
        assertEquals(expected.notificationsAnswer, actual.notificationsAnswer)
        assertEquals(expected.handledStartId, actual.handledStartId)
        assertEquals(expected.editStartSheet, actual.editStartSheet)
        assertEquals(expected.editNoteOpen, actual.editNoteOpen)
        assertEquals(expected.editNoteDraft, actual.editNoteDraft)
        assertEquals(expected.summaryWorkoutId, actual.summaryWorkoutId)
        assertEquals(expected.summaryNoteOpen, actual.summaryNoteOpen)
        assertEquals(expected.summaryNoteDraft, actual.summaryNoteDraft)
        assertEquals(expected.historyMonth, actual.historyMonth)
        assertEquals(expected.historyDay, actual.historyDay)
        assertEquals(expected.pastEdit, actual.pastEdit)
        assertEquals(expected.pastId, actual.pastId)
        assertEquals(expected.settingsDraft, actual.settingsDraft)
        assertEquals(expected.settingsAppSheet, actual.settingsAppSheet)
        assertEquals(expected.notificationExpanded, actual.notificationExpanded)
        assertEquals(expected.repeatProgramId, actual.repeatProgramId)
        assertEquals(expected.body.sheet, actual.body.sheet)
        assertEquals(expected.body.entry, actual.body.entry)
        assertEquals(expected.body.metric, actual.body.metric)
        assertEquals(expected.body.period, actual.body.period)
        assertEquals(expected.body.day, actual.body.day)
        assertEquals(expected.body.measure, actual.body.measure)
        assertEquals(expected.food.saveValues(), actual.food.saveValues())
        assertEquals(expected.info, actual.info)
        assertEquals(expected.intake.saveValues(), actual.intake.saveValues())
    }

    @Test
    fun everySavedFieldRoundTripsForEachPastTarget() {
        for (target in pastTargets) {
            val state = richState(target)
            val saved = assertNotNull(save(state))
            val restored = restore(saved)
            assertSameFields(state, restored)
            val savedAgain = assertNotNull(save(restored))
            assertEquals(saved, savedAgain)
            assertEquals(target, restored.pastEdit?.target)
        }
    }

    @Test
    fun missingOrWrongTypedTopLevelKeyDoesNotThrowAndKeepsOtherFields() {
        val state = richState(PastTarget.Set(itemId = "item-1", setId = "set-1"))
        val saved = assertNotNull(save(state)) as HashMap<String, Any>
        val keys = saved.keys.toList()
        assertTrue(keys.isNotEmpty())
        for (key in keys) {
            val missing = HashMap(saved).also { it.remove(key) }
            val restoredMissing = restore(missing)
            assertOtherKeysKept(saved, restoredMissing, key)

            val wrong = HashMap(saved).also { it[key] = wrongTypeFor(saved.getValue(key)) }
            val restoredWrong = restore(wrong)
            assertOtherKeysKept(saved, restoredWrong, key)
        }
    }

    private fun assertOtherKeysKept(
        original: Map<String, Any>,
        restored: AppState,
        brokenKey: String,
    ) {
        val resaved = assertNotNull(save(restored)) as Map<*, *>
        val derived = buildSet {
            add(brokenKey)
            if (brokenKey == "bodyEntry") add("screens")
            if (brokenKey == "itemSheet") add("programForm")
        }
        for ((key, value) in original) {
            if (key in derived) continue
            assertEquals(value, resaved[key], "key $key changed after breaking $brokenKey")
        }
    }

    private fun wrongTypeFor(value: Any): Any = when (value) {
        is String -> 42
        is Int -> "wrong"
        is Boolean -> 42
        is Map<*, *> -> "wrong"
        is List<*> -> "wrong"
        else -> 42
    }

    @Test
    fun savedValueContainsOnlyPlainAndroidTypes() {
        val state = richState(PastTarget.New("exercise-1"))
        val saved = requireNotNull(save(state))
        assertPlain(saved)
    }

    private fun assertPlain(value: Any?) {
        when (value) {
            is String, is Int, is Boolean -> Unit
            is Map<*, *> -> {
                assertTrue(value is HashMap<*, *>, "map is ${value::class}")
                for ((key, item) in value) {
                    assertTrue(key is String, "key is $key")
                    assertPlain(item)
                }
            }
            is List<*> -> {
                assertTrue(value is ArrayList<*>, "list is ${value::class}")
                for (item in value) assertPlain(item)
            }
            else -> fail("unexpected saved value: $value")
        }
    }

    @Test
    fun oldListShapeGivesDefaultState() {
        val oldList = listOf("Home", "Old name", 1, false)
        val restored = restore(oldList)
        assertEquals(AppScreen.Home, restored.screen)
        assertEquals(listOf("Home"), restored.screenPaths)
        assertFalse(restored.canGoBack)
        assertEquals("", restored.program.name)
        assertTrue(restored.program.items.isEmpty())
        assertEquals(AppState().food.saveValues(), restored.food.saveValues())
        assertEquals(AppState().intake.saveValues(), restored.intake.saveValues())
    }

    @Test
    fun erasedMinutesDraftStaysPresentWithNullValue() {
        val state = AppState(
            screens = listOf(AppScreen.Home),
            colorSheet = false,
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            pastEdit = PastEdit(
                target = PastTarget.Duration,
                draft = LogDraft(
                    itemId = "past-item",
                    kind = SetKind.WEIGHT_REPS,
                    weightStepGrams = null,
                    values = SetValues(),
                    minutes = MinutesDraft.of(null),
                ),
            ),
        )
        val restored = restore(assertNotNull(save(state)))
        val minutes = assertNotNull(restored.pastEdit).draft.minutes
        assertNotNull(minutes)
        assertNull(minutes.value)
    }

    @Test
    fun savedTopLevelKeysAreTheFullNamedSet() {
        val saved = assertNotNull(save(richState(PastTarget.Duration))) as Map<*, *>
        assertEquals(
            setOf(
                "screens", "programForm", "items", "itemSheet", "picker", "own",
                "schedule", "scheduleEdit", "scheduleSheet", "log", "logId",
                "past", "activity", "workout", "edit", "summary", "history",
                "card", "settings", "notifications", "bodySheet", "bodyEntry",
                "bodyMetricPage", "bodyMeasure", "food", "intake", "info",
            ),
            saved.keys,
        )
    }

    @Test
    fun itemRestBeforeOffRoundTrips() {
        val state = AppState(
            screens = listOf(AppScreen.Home),
            colorSheet = false,
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            itemSheet = ItemSheetState(
                draft = ItemDraft(
                    exerciseId = "i1",
                    kind = ItemKind.WEIGHT,
                    restSeconds = 0,
                    restBeforeOff = 60,
                ),
                isNew = true,
                restOpen = false,
            ),
        )
        val restored = restore(assertNotNull(save(state)))
        val draft = assertNotNull(restored.itemSheet.draft)
        assertEquals(0, draft.restSeconds)
        assertEquals(60, draft.restBeforeOff)
    }

    @Test
    fun newProgramIdRoundTripsAndOldBundleGetsAFreshOne() {
        val state = AppState().apply {
            openNewProgram()
            program.name = "Ноги"
        }
        val id = state.program.newProgramId
        val saved = assertNotNull(save(state)) as HashMap<*, *>
        val restored = restore(saved)
        assertEquals(id, restored.program.newProgramId)
        assertEquals(AppScreen.NewProgram, restored.screen)

        @Suppress("UNCHECKED_CAST")
        val form = HashMap(assertNotNull(saved["programForm"]) as Map<String, Any>)
        form.remove("newProgramId")
        val older = HashMap(saved).also { it["programForm"] = form }
        val fromOld = restore(older)
        assertEquals(AppScreen.NewProgram, fromOld.screen)
        assertEquals("Ноги", fromOld.program.name)
        assertTrue(fromOld.program.newProgramId.isNotBlank())
        assertTrue(id != fromOld.program.newProgramId)
    }

    @Test
    fun defaultStateRoundTripsToTheSameDefaults() {
        val state = AppState()
        val restored = restore(assertNotNull(save(state)))
        assertSameFields(state, restored)
        assertEquals(save(state), save(restored))
    }
}
