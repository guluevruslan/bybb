package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.ui.body.BodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.BodyMeasureDraft
import io.github.guluevruslan.bybb.ui.body.BodySheet
import io.github.guluevruslan.bybb.ui.body.BodySheetState
import io.github.guluevruslan.bybb.ui.body.BodyState
import io.github.guluevruslan.bybb.ui.card.CardState
import io.github.guluevruslan.bybb.ui.common.SavedValues
import io.github.guluevruslan.bybb.ui.common.savedMap
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.food.FoodState
import io.github.guluevruslan.bybb.ui.intake.IntakeState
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
import io.github.guluevruslan.bybb.ui.schedule.dayIndex
import io.github.guluevruslan.bybb.ui.schedule.weekDays
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
import kotlin.uuid.Uuid

/**
 * Saves the screen state as named maps instead of a positional list, so a new
 * field cannot shift the values of another feature.
 */
internal object AppStateSaver : Saver<AppState, Any> {
    override fun SaverScope.save(value: AppState): Any? = saveAppState(value)

    override fun restore(value: Any): AppState? {
        // An old positional list (or any other shape) gives a fresh state.
        val map = value as? Map<*, *> ?: return AppState()
        return restoreAppState(SavedValues(map))
    }
}

private fun saveAppState(state: AppState): HashMap<String, Any> = savedMap(
    "screens" to state.screens.joinToString(",") { it.name },
    "programForm" to saveProgramForm(state),
    "items" to state.program.items.map(::saveItem),
    "itemSheet" to state.itemSheet.draft?.let(::saveItem),
    "picker" to savePicker(state),
    "own" to saveOwn(state),
    "schedule" to saveSchedule(state.program.schedule),
    "scheduleEdit" to saveSchedule(state.scheduleEdit.draft),
    "scheduleSheet" to saveScheduleSheet(state),
    "log" to state.log?.let(::saveLogDraft),
    "logId" to state.logId,
    "past" to savePast(state),
    "activity" to saveActivity(state),
    "workout" to saveWorkout(state),
    "edit" to saveEdit(state),
    "summary" to saveSummary(state),
    "history" to saveHistory(state),
    "card" to saveCard(state),
    "settings" to saveSettings(state),
    "notifications" to saveNotifications(state),
    "bodySheet" to saveBodySheet(state),
    "bodyEntry" to state.body.entry?.let(::saveBodyEntry),
    "bodyMetricPage" to saveBodyMetricPage(state),
    "bodyMeasure" to state.body.measure?.let(::saveBodyMeasure),
    "food" to state.food.saveValues(),
    "intake" to state.intake.saveValues(),
    "info" to state.info?.name,
)

private fun saveProgramForm(state: AppState): HashMap<String, Any> = savedMap(
    "draftId" to state.program.id,
    "newProgramId" to state.program.newProgramId,
    "name" to state.program.name,
    "color" to state.program.color.rgb,
    "colorSheet" to state.colorSheet,
    "figure" to state.program.figure,
    "pictureOpen" to state.program.pictureOpen,
    "notifyDuring" to state.program.notifyDuring,
    "programId" to state.programId,
    "menu" to state.menu.name,
    "sheetIsNew" to state.itemSheet.isNew,
    "restSheet" to state.itemSheet.restOpen,
)

private fun saveItem(item: ItemDraft): HashMap<String, Any> = savedMap(
    "exerciseId" to item.exerciseId,
    "kind" to item.kind.name,
    "restSeconds" to item.restSeconds,
    "stepGrams" to item.stepGrams,
    "ownStep" to item.ownStep,
    "prepSeconds" to item.prepSeconds,
    "minutes" to item.minutes,
    "restBeforeOff" to item.restBeforeOff,
    "unit" to item.unit.name,
    "storedStepGrams" to item.storedStepGrams,
)

private fun savePicker(state: AppState): HashMap<String, Any> = savedMap(
    "query" to state.query,
    "section" to state.section.name,
    "group" to state.group.name,
)

private fun saveOwn(state: AppState): HashMap<String, Any> = savedMap(
    "activity" to state.own.activity,
    "name" to state.own.name,
    "move" to state.own.move,
    "group" to state.own.group?.name,
    "kind" to state.own.kind.name,
    "color" to state.own.color.rgb,
    "id" to state.ownId,
)

private fun saveSchedule(draft: ScheduleDraft): HashMap<String, Any> = savedMap(
    "mode" to draft.mode.name,
    "days" to draft.days.map { dayIndex(it) }.sorted(),
    "everyDays" to draft.everyDays,
    "dates" to draft.dates.sorted(),
    "timed" to draft.timed,
    "minutes" to draft.minutes,
    "perDay" to draft.perDay,
    "dayMinutes" to draft.dayMinutes.entries
        .sortedBy { dayIndex(it.key) }
        .associate { it.key.name to it.value },
    "reminder" to draft.reminder.name,
    "ownLead" to draft.ownLead,
    "ownTime" to draft.ownTime,
)

private fun saveScheduleSheet(state: AppState): HashMap<String, Any> = savedMap(
    "sheet" to state.scheduleEdit.sheet.sheet.name,
    "timeDay" to state.scheduleEdit.sheet.timeDay?.let { dayIndex(it) },
    "id" to state.scheduleEdit.id,
)

private fun saveLogDraft(draft: LogDraft): HashMap<String, Any> = savedMap(
    "itemId" to draft.itemId,
    "kind" to draft.kind.name,
    "weightStepGrams" to draft.weightStepGrams,
    "values" to saveSetValues(draft.values),
    "warmUp" to draft.warmUp,
    "field" to draft.field?.name,
    "correction" to draft.correction?.let(::saveCorrection),
    // A child map keeps a non-null draft whose value was erased (null) apart from no draft.
    "minutes" to draft.minutes?.let { savedMap("value" to it.value) },
    "unit" to draft.unit.name,
)

private fun saveSetValues(values: SetValues): HashMap<String, Any> = savedMap(
    "weightGrams" to values.weightGrams,
    "reps" to values.reps,
    "seconds" to values.seconds,
    "meters" to values.meters,
)

private fun saveCorrection(correction: LogCorrection): HashMap<String, Any> = savedMap(
    "setId" to correction.setId,
    "savedValues" to saveSetValues(correction.savedValues),
    "savedWarmUp" to correction.savedWarmUp,
    "originalValues" to saveSetValues(correction.originalValues),
    "originalWarmUp" to correction.originalWarmUp,
    "afterStop" to correction.afterStop,
)

private fun savePast(state: AppState): HashMap<String, Any> = savedMap(
    "id" to state.pastId,
    "edit" to state.pastEdit?.let { edit ->
        savedMap(
            "target" to savePastTarget(edit.target),
            "draft" to saveLogDraft(edit.draft),
        )
    },
)

private fun savePastTarget(target: PastTarget): HashMap<String, Any> = when (target) {
    PastTarget.Duration -> savedMap("type" to "DURATION")
    is PastTarget.Set -> savedMap(
        "type" to "SET",
        "itemId" to target.itemId,
        "setId" to target.setId,
    )
    is PastTarget.Activity -> savedMap(
        "type" to "ACTIVITY",
        "itemId" to target.itemId,
    )
    is PastTarget.New -> savedMap(
        "type" to "NEW",
        "exerciseId" to target.exerciseId,
    )
}

private fun saveActivity(state: AppState): HashMap<String, Any> = savedMap(
    "itemId" to state.activityItemId,
    "id" to state.activityId,
)

private fun saveWorkout(state: AppState): HashMap<String, Any> = savedMap(
    "id" to state.workoutId,
    "prepDraft" to state.prepDraft,
    "handledStartId" to state.handledStartId,
    "repeatProgramId" to state.repeatProgramId,
)

private fun saveEdit(state: AppState): HashMap<String, Any> = savedMap(
    "startSheet" to state.editStartSheet,
    "noteOpen" to state.editNoteOpen,
    "noteDraft" to state.editNoteDraft,
)

private fun saveSummary(state: AppState): HashMap<String, Any> = savedMap(
    "workoutId" to state.summaryWorkoutId,
    "noteOpen" to state.summaryNoteOpen,
    "noteDraft" to state.summaryNoteDraft,
)

private fun saveHistory(state: AppState): HashMap<String, Any> = savedMap(
    "month" to state.historyMonth?.let { "${it.year}-${it.month}" },
    "day" to state.historyDay?.toString(),
)

private fun saveCard(state: AppState): HashMap<String, Any> = savedMap(
    "id" to state.card.id,
    "fromSheet" to state.card.fromSheet,
    "noteOpen" to state.card.noteOpen,
    "noteDraft" to state.card.noteDraft,
    "noteExerciseId" to state.card.noteExerciseId,
)

private fun saveSettings(state: AppState): HashMap<String, Any> = savedMap(
    "sheet" to state.settingsDraft.sheet.name,
    "wheel" to state.settingsDraft.wheel,
    "restSeconds" to state.settingsDraft.restSeconds,
    "restBeforeOff" to state.settingsDraft.restBeforeOff,
    "extendPreset" to state.settingsDraft.extendPreset,
    "extendOwn" to state.settingsDraft.extendOwn,
    "stepGrams" to state.settingsDraft.stepGrams,
    "ownStep" to state.settingsDraft.ownStep,
    "prepSeconds" to state.settingsDraft.prepSeconds,
    "unit" to state.settingsDraft.unit.name,
    "storedStepGrams" to state.settingsDraft.storedStepGrams,
    "appSheet" to state.settingsAppSheet.name,
)

private fun saveNotifications(state: AppState): HashMap<String, Any> = savedMap(
    "sheet" to state.notificationsSheet,
    "reason" to state.notificationsReason?.name,
    "answered" to state.notificationsAnswered,
    "answer" to state.notificationsAnswer,
    "expanded" to state.notificationExpanded.map { it.name }.sorted(),
)

private fun saveBodySheet(state: AppState): HashMap<String, Any> = savedMap(
    "sheet" to state.body.sheet.sheet.name,
    "sex" to state.body.sheet.sex?.name,
    "input" to state.body.sheet.input,
    "error" to state.body.sheet.error,
)

private fun saveBodyEntry(draft: BodyEntryDraft): HashMap<String, Any> = savedMap(
    "part" to draft.part.name,
    "day" to draft.day.toString(),
    "values" to draft.values.entries.associate { it.key.name to it.value },
    "touched" to draft.touched.map { it.name },
    "saved" to draft.saved.entries.associate { it.key.name to it.value },
    "ask" to draft.ask,
    "calendarOpen" to draft.calendarOpen,
    "calendarMonth" to draft.calendarMonth?.let { "${it.year}-${it.month}" },
    "opened" to draft.opened.entries.associate { it.key.name to it.value },
)

private fun saveBodyMetricPage(state: AppState): HashMap<String, Any> = savedMap(
    "metric" to state.body.metric?.name,
    "period" to state.body.period.name,
    "day" to state.body.day?.toString(),
)

private fun saveBodyMeasure(draft: BodyMeasureDraft): HashMap<String, Any> = savedMap(
    "metric" to draft.metric.name,
    "editing" to draft.editing,
    "day" to draft.day.toString(),
    "values" to draft.values.entries.associate { it.key.name to it.value },
    "touched" to draft.touched.map { it.name },
    "saved" to draft.saved.entries.associate { it.key.name to it.value },
    "calendarOpen" to draft.calendarOpen,
    "calendarMonth" to draft.calendarMonth?.let { "${it.year}-${it.month}" },
    "opened" to draft.opened.entries.associate { it.key.name to it.value },
    "origin" to draft.origin.entries.associate { it.key.name to it.value },
)

private fun restoreAppState(root: SavedValues): AppState {
    val form = root.child("programForm")
    val picker = root.child("picker")
    val own = root.child("own")
    val sheet = root.childOrNull("itemSheet")?.let(::restoreItem)
    val log = root.childOrNull("log")?.let(::restoreLogDraft)
    val past = root.child("past")
    val pastEdit = restorePastEdit(past)
    val workout = root.child("workout")
    val activity = root.child("activity")
    val notifications = root.child("notifications")
    val edit = root.child("edit")
    val summary = root.child("summary")
    val history = root.child("history")
    val card = root.child("card")
    val settings = root.child("settings")
    val bodySheet = root.child("bodySheet")
    val bodyEntry = root.childOrNull("bodyEntry")?.let(::restoreBodyEntry)
    val bodyMetricPage = root.child("bodyMetricPage")
    val bodyMeasure = root.childOrNull("bodyMeasure")?.let(::restoreBodyMeasure)
    val bodyMetric = bodyMetricPage.enumOf<BodyMetric>("metric")
    val screens = restoreScreens(root)
    val restoredScreens = when {
        bodyMetric == null && screens.lastOrNull() == AppScreen.BodyMetric ->
            screens.dropLast(1).ifEmpty { listOf(AppScreen.Home) }
        bodyEntry == null && screens.lastOrNull() == AppScreen.BodyEntry ->
            screens.dropLast(1).ifEmpty { listOf(AppScreen.Home) }
        else -> screens
    }
    val scheduleSheetValues = root.child("scheduleSheet")
    val scheduleSheet = ScheduleSheetState(
        sheet = scheduleSheetValues.enumOf<ScheduleSheet>("sheet") ?: ScheduleSheet.NONE,
        timeDay = scheduleSheetValues.int("timeDay")?.let { index -> weekDays.getOrNull(index) },
    )
    return AppState(
        screens = restoredScreens,
        colorSheet = form.boolean("colorSheet") ?: false,
        query = picker.string("query") ?: "",
        section = picker.enumOf<CatalogSection>("section") ?: CatalogSection.EXERCISE,
        group = picker.enumOf<PickerGroup>("group") ?: PickerGroup.ALL,
        program = ProgramDraftState(
            id = form.int("draftId") ?: 0,
            newProgramId = form.string("newProgramId")?.ifEmpty { null }
                ?: Uuid.random().toString(),
            name = form.string("name") ?: "",
            color = ProgramColor(form.int("color") ?: ProgramColor.MAIN.first().rgb),
            figure = form.string("figure")?.ifEmpty { null },
            pictureOpen = form.boolean("pictureOpen") ?: false,
            notifyDuring = form.boolean("notifyDuring"),
            items = restoreItems(root.list("items")),
            schedule = restoreSchedule(root.child("schedule")),
        ),
        itemSheet = ItemSheetState(
            draft = sheet,
            isNew = form.boolean("sheetIsNew") ?: false,
            restOpen = sheet != null && (form.boolean("restSheet") ?: false),
        ),
        programId = form.string("programId")?.ifEmpty { null },
        menu = form.enumOf<ProgramMenu>("menu") ?: ProgramMenu.NONE,
        scheduleEdit = ScheduleEditState(
            draft = restoreSchedule(root.child("scheduleEdit")),
            sheet = scheduleSheet,
            id = scheduleSheetValues.int("id") ?: 0,
        ),
        card = CardState(
            id = card.string("id")?.ifEmpty { null },
            fromSheet = card.boolean("fromSheet") ?: false,
            noteOpen = card.boolean("noteOpen") ?: false,
            noteDraft = card.string("noteDraft") ?: "",
            noteExerciseId = card.string("noteExerciseId")?.ifEmpty { null },
        ),
        own = OwnDraft(
            activity = own.boolean("activity") ?: false,
            name = own.string("name") ?: "",
            move = own.string("move")?.ifEmpty { null },
            group = own.enumOf<MuscleGroup>("group"),
            kind = own.enumOf<SetKind>("kind") ?: SetKind.WEIGHT_REPS,
            color = ProgramColor(own.int("color") ?: ProgramColor.MAIN.first().rgb),
        ),
        ownId = own.int("id") ?: 0,
        workoutId = workout.string("id")?.ifEmpty { null },
        log = log,
        logId = root.int("logId") ?: 0,
        prepDraft = workout.int("prepDraft")?.takeIf { it >= 0 },
        activityItemId = activity.string("itemId")?.ifEmpty { null },
        activityId = activity.int("id") ?: 0,
        notificationsSheet = notifications.boolean("sheet") ?: false,
        notificationsReason = notifications.enumOf<NotificationAsk>("reason"),
        notificationsAnswered = notifications.boolean("answered") ?: false,
        notificationsAnswer = notifications.boolean("answer"),
        handledStartId = workout.string("handledStartId")?.ifEmpty { null },
        editStartSheet = edit.boolean("startSheet") ?: false,
        editNoteOpen = edit.boolean("noteOpen") ?: false,
        editNoteDraft = edit.string("noteDraft") ?: "",
        summaryWorkoutId = summary.string("workoutId")?.ifEmpty { null },
        summaryNoteOpen = summary.boolean("noteOpen") ?: false,
        summaryNoteDraft = summary.string("noteDraft") ?: "",
        historyMonth = history.yearMonth("month"),
        historyDay = history.date("day"),
        pastEdit = pastEdit,
        pastId = past.int("id") ?: 0,
        settingsDraft = restoreSettings(settings),
        settingsAppSheet = settings.enumOf<SettingsAppSheet>("appSheet")
            ?: SettingsAppSheet.NONE,
        notificationExpanded = notifications.list("expanded")
            ?.mapNotNull { name ->
                (name as? String)?.let { text ->
                    NotificationGroup.entries.firstOrNull { it.name == text }
                }
            }
            ?.toSet()
            .orEmpty(),
        repeatProgramId = workout.string("repeatProgramId")?.ifEmpty { null },
        body = BodyState(
            sheet = restoreBodySheet(bodySheet),
            entry = bodyEntry,
            metric = bodyMetric,
            period = bodyMetricPage.enumOf<BodyPeriod>("period") ?: BodyPeriod.THREE_MONTHS,
            day = bodyMetricPage.date("day"),
            measure = bodyMeasure,
        ),
        food = FoodState.restore(root.map("food")),
        info = root.enumOf<InfoTopic>("info"),
        intake = IntakeState.restore(root.map("intake")),
    )
}

private fun restoreScreens(root: SavedValues): List<AppScreen> =
    root.string("screens")
        ?.split(",")
        ?.filter { it.isNotEmpty() }
        ?.mapNotNull { name -> AppScreen.entries.firstOrNull { it.name == name } }
        ?.ifEmpty { listOf(AppScreen.Home) }
        ?: listOf(AppScreen.Home)

private fun restoreItems(raw: List<*>?): List<ItemDraft> =
    raw?.mapNotNull { element -> (element as? Map<*, *>)?.let { restoreItem(SavedValues(it)) } }
        .orEmpty()

private fun restoreItem(values: SavedValues): ItemDraft = ItemDraft(
    exerciseId = values.string("exerciseId") ?: "",
    kind = values.enumOf<ItemKind>("kind") ?: ItemKind.WEIGHT,
    restSeconds = values.int("restSeconds") ?: AppSettings.DEFAULT_REST_SECONDS,
    stepGrams = values.int("stepGrams") ?: AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
    ownStep = values.string("ownStep"),
    prepSeconds = values.int("prepSeconds") ?: AppSettings.DEFAULT_PREP_SECONDS,
    minutes = values.int("minutes") ?: 30,
    restBeforeOff = values.int("restBeforeOff")?.takeIf { it >= 0 },
    unit = weightUnitOf(values.string("unit")),
    storedStepGrams = values.int("storedStepGrams"),
)

private fun restoreSchedule(values: SavedValues): ScheduleDraft {
    val defaults = ScheduleDraft()
    val days = values.list("days")
        ?.mapNotNull { index -> (index as? Int)?.let { weekDays.getOrNull(it) } }
        ?.toSet()
        ?: emptySet()
    val dates = values.list("dates")
        ?.mapNotNull { it as? Int }
        ?.toSet()
        ?: emptySet()
    val dayMinutes = values.intValues("dayMinutes")
        .mapNotNull { (name, minutes) ->
            weekDays.firstOrNull { it.name == name }?.let { it to minutes }
        }
        .toMap()
    return ScheduleDraft(
        mode = values.enumOf<ScheduleMode>("mode") ?: ScheduleMode.NONE,
        days = days,
        everyDays = values.int("everyDays") ?: defaults.everyDays,
        dates = dates,
        timed = values.boolean("timed") ?: false,
        minutes = values.int("minutes") ?: defaults.minutes,
        perDay = values.boolean("perDay") ?: false,
        dayMinutes = dayMinutes,
        reminder = values.enumOf<ReminderChoice>("reminder") ?: ReminderChoice.OFF,
        ownLead = values.int("ownLead") ?: defaults.ownLead,
        ownTime = values.int("ownTime") ?: defaults.ownTime,
    )
}

private fun restoreLogDraft(values: SavedValues): LogDraft = LogDraft(
    itemId = values.string("itemId") ?: "",
    kind = values.enumOf<SetKind>("kind") ?: SetKind.WEIGHT_REPS,
    weightStepGrams = values.int("weightStepGrams")?.takeIf { it >= 0 },
    values = restoreSetValues(values.child("values")),
    warmUp = values.boolean("warmUp") ?: false,
    field = values.enumOf<LogField>("field"),
    input = null,
    correction = values.childOrNull("correction")?.let(::restoreCorrection),
    minutes = values.childOrNull("minutes")?.let { minutes ->
        MinutesDraft.of(minutes.int("value")?.takeIf { value -> value >= 0 })
    },
    unit = weightUnitOf(values.string("unit")),
)

private fun restoreSetValues(values: SavedValues): SetValues = SetValues(
    weightGrams = values.int("weightGrams")?.takeIf { it >= 0 },
    reps = values.int("reps")?.takeIf { it >= 0 },
    seconds = values.int("seconds")?.takeIf { it >= 0 },
    meters = values.int("meters")?.takeIf { it >= 0 },
)

private fun restoreCorrection(values: SavedValues): LogCorrection = LogCorrection(
    setId = values.string("setId") ?: "",
    savedValues = restoreSetValues(values.child("savedValues")),
    savedWarmUp = values.boolean("savedWarmUp") ?: false,
    originalValues = restoreSetValues(values.child("originalValues")),
    originalWarmUp = values.boolean("originalWarmUp") ?: false,
    afterStop = values.boolean("afterStop") ?: false,
)

private fun restorePastEdit(values: SavedValues): PastEdit? {
    val edit = values.childOrNull("edit") ?: return null
    val target = edit.childOrNull("target")?.let(::restorePastTarget) ?: return null
    val draft = edit.childOrNull("draft")?.let(::restoreLogDraft) ?: return null
    return PastEdit(target, draft)
}

private fun restorePastTarget(values: SavedValues): PastTarget? = when (values.string("type")) {
    "DURATION" -> PastTarget.Duration
    "SET" -> PastTarget.Set(
        itemId = values.string("itemId") ?: "",
        setId = values.string("setId")?.ifEmpty { null },
    )
    "ACTIVITY" -> PastTarget.Activity(itemId = values.string("itemId") ?: "")
    "NEW" -> PastTarget.New(exerciseId = values.string("exerciseId") ?: "")
    else -> null
}

private fun restoreSettings(values: SavedValues): SettingsDraft = SettingsDraft(
    sheet = values.enumOf<SettingsSheet>("sheet") ?: SettingsSheet.NONE,
    wheel = values.boolean("wheel") ?: false,
    restSeconds = values.int("restSeconds") ?: AppSettings.DEFAULT_REST_SECONDS,
    restBeforeOff = values.int("restBeforeOff")?.takeIf { it >= 0 },
    extendPreset = values.int("extendPreset")?.takeIf { it >= 0 },
    extendOwn = values.string("extendOwn") ?: "",
    stepGrams = values.int("stepGrams") ?: AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
    ownStep = values.string("ownStep"),
    prepSeconds = values.int("prepSeconds") ?: AppSettings.DEFAULT_PREP_SECONDS,
    unit = weightUnitOf(values.string("unit")),
    storedStepGrams = values.int("storedStepGrams")?.takeIf { it >= 0 },
)

private fun restoreBodySheet(values: SavedValues): BodySheetState = BodySheetState(
    sheet = values.enumOf<BodySheet>("sheet") ?: BodySheet.NONE,
    sex = values.enumOf<Sex>("sex"),
    input = values.string("input") ?: "",
    error = values.boolean("error") ?: false,
)

private fun restoreBodyEntry(values: SavedValues): BodyEntryDraft? {
    val part = values.enumOf<BodyPart>("part") ?: return null
    val day = values.date("day") ?: return null
    return BodyEntryDraft(
        part = part,
        day = day,
        values = metricTextMap(values, "values"),
        touched = metricSet(values.list("touched")),
        saved = metricIntMap(values, "saved"),
        ask = values.boolean("ask") ?: false,
        calendarOpen = values.boolean("calendarOpen") ?: false,
        calendarMonth = values.yearMonth("calendarMonth"),
        opened = metricTextMap(values, "opened"),
    )
}

private fun restoreBodyMeasure(values: SavedValues): BodyMeasureDraft? {
    val metric = values.enumOf<BodyMetric>("metric") ?: return null
    val day = values.date("day") ?: return null
    return BodyMeasureDraft(
        metric = metric,
        editing = values.boolean("editing") ?: false,
        day = day,
        values = metricTextMap(values, "values"),
        touched = metricSet(values.list("touched")),
        saved = metricIntMap(values, "saved"),
        calendarOpen = values.boolean("calendarOpen") ?: false,
        calendarMonth = values.yearMonth("calendarMonth"),
        opened = metricTextMap(values, "opened"),
        origin = metricIntMap(values, "origin"),
    )
}

private fun metricOf(name: String): BodyMetric? =
    BodyMetric.entries.firstOrNull { it.name == name }

private fun metricTextMap(values: SavedValues, name: String): Map<BodyMetric, String> =
    values.stringValues(name)
        .mapNotNull { (key, text) -> metricOf(key)?.let { it to text } }
        .toMap()

private fun metricIntMap(values: SavedValues, name: String): Map<BodyMetric, Int> =
    values.intValues(name)
        .mapNotNull { (key, number) -> metricOf(key)?.let { it to number } }
        .toMap()

private fun metricSet(raw: List<*>?): Set<BodyMetric> =
    raw?.mapNotNull { name -> (name as? String)?.let(::metricOf) }?.toSet().orEmpty()

private fun weightUnitOf(name: String?): WeightUnit =
    WeightUnit.entries.firstOrNull { it.name == name } ?: WeightUnit.KG
