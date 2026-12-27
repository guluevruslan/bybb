package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.ui.body.BodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.BodyMeasureDraft
import io.github.guluevruslan.bybb.ui.body.BodySheet
import io.github.guluevruslan.bybb.ui.body.BodySheetState
import io.github.guluevruslan.bybb.ui.body.bodyEntryDirty
import io.github.guluevruslan.bybb.ui.body.bodyPageTargetMetric
import io.github.guluevruslan.bybb.ui.backup.BackupBusy
import io.github.guluevruslan.bybb.ui.backup.BackupSheet
import io.github.guluevruslan.bybb.ui.backup.BackupState
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.moved
import io.github.guluevruslan.bybb.ui.food.FoodState
import io.github.guluevruslan.bybb.ui.intake.IntakePage
import io.github.guluevruslan.bybb.ui.intake.IntakeState
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.itemKind
import io.github.guluevruslan.bybb.ui.item.newItemDraft
import io.github.guluevruslan.bybb.ui.log.LogCorrection
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.log.preparedDraft
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.past.MinutesDraft
import io.github.guluevruslan.bybb.ui.past.PastEdit
import io.github.guluevruslan.bybb.ui.past.PastTarget
import io.github.guluevruslan.bybb.ui.past.newPastDraft
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.picker.pickerActivity
import io.github.guluevruslan.bybb.ui.picker.pickerSearching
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
import kotlinx.datetime.LocalDate

enum class AppScreen {
    Home,
    Menu,
    History,
    NewProgram,
    EditProgram,
    Program,
    Picker,
    Schedule,
    Card,
    OwnExercise,
    Workout,
    EditWorkout,
    Activity,
    Log,
    Summary,
    EditPast,
    Settings,
    SettingsExercises,
    SettingsData,
    SettingsApp,
    SettingsNotifications,
    Body,
    BodyBasics,
    BodyComposition,
    BodyGirths,
    BodyEntry,
    BodyMetric,
    Food,
    Intakes,
    SettingsBackup,
    Feedback,
}

/** The page of one part of My body. */
fun bodyPartScreen(part: BodyPart): AppScreen = when (part) {
    BodyPart.BASIC -> AppScreen.BodyBasics
    BodyPart.COMPOSITION -> AppScreen.BodyComposition
    BodyPart.GIRTH -> AppScreen.BodyGirths
}

enum class ProgramMenu {
    NONE,
    MAIN,
    ASK_DELETE,
}

@Stable
class AppState internal constructor(
    screens: List<AppScreen>,
    name: String,
    color: ProgramColor,
    colorSheet: Boolean,
    figure: String? = null,
    pictureOpen: Boolean = false,
    draftId: Int,
    notifyDuring: Boolean? = null,
    query: String,
    section: CatalogSection,
    group: PickerGroup,
    items: List<ItemDraft>,
    sheet: ItemDraft?,
    programId: String? = null,
    menu: ProgramMenu = ProgramMenu.NONE,
    sheetIsNew: Boolean = false,
    schedule: ScheduleDraft = ScheduleDraft(),
    scheduleEdit: ScheduleDraft = ScheduleDraft(),
    scheduleSheet: ScheduleSheetState = ScheduleSheetState.None,
    scheduleId: Int = 0,
    cardId: String? = null,
    cardFromSheet: Boolean = false,
    restSheet: Boolean = false,
    own: OwnDraft = OwnDraft(),
    ownId: Int = 0,
    workoutId: String? = null,
    log: LogDraft? = null,
    logId: Int = 0,
    prepDraft: Int? = null,
    activityItemId: String? = null,
    activityId: Int = 0,
    notificationsSheet: Boolean = false,
    notificationsReason: NotificationAsk? = null,
    notificationsAnswered: Boolean = false,
    notificationsAnswer: Boolean? = null,
    handledStartId: String? = null,
    editStartSheet: Boolean = false,
    editNoteOpen: Boolean = false,
    editNoteDraft: String = "",
    summaryWorkoutId: String? = null,
    summaryNoteOpen: Boolean = false,
    summaryNoteDraft: String = "",
    historyMonth: YearMonth? = null,
    historyDay: LocalDate? = null,
    pastEdit: PastEdit? = null,
    pastId: Int = 0,
    pastScrollId: Int = 0,
    cardNoteOpen: Boolean = false,
    cardNoteDraft: String = "",
    cardNoteExerciseId: String? = null,
    settingsDraft: SettingsDraft = SettingsDraft(),
    settingsAppSheet: SettingsAppSheet = SettingsAppSheet.NONE,
    notificationExpanded: Set<NotificationGroup> = emptySet(),
    repeatProgramId: String? = null,
    bodySheet: BodySheetState = BodySheetState(),
    bodyEntry: BodyEntryDraft? = null,
    bodyMetric: BodyMetric? = null,
    bodyPeriod: BodyPeriod = BodyPeriod.THREE_MONTHS,
    bodyDay: LocalDate? = null,
    bodyMeasure: BodyMeasureDraft? = null,
    food: FoodState = FoodState(),
    info: InfoTopic? = null,
    intake: IntakeState = IntakeState(),
) {
    constructor() : this(
        screens = listOf(AppScreen.Home),
        name = "",
        color = ProgramColor.MAIN.first(),
        colorSheet = false,
        draftId = 0,
        query = "",
        section = CatalogSection.EXERCISE,
        group = PickerGroup.ALL,
        items = emptyList(),
        sheet = null,
    )

    private val stack = mutableStateListOf<AppScreen>().apply { addAll(screens) }

    val screen: AppScreen get() = stack.last()

    val canGoBack: Boolean
        get() = backup.sheet != BackupSheet.NONE ||
            backup.busy != BackupBusy.NONE ||
            info != null || stack.size > 1 || notificationsSheet ||
            repeatProgramId != null ||
            bodySheet.sheet != BodySheet.NONE || bodyMeasure != null ||
            (screen == AppScreen.Food && food.canGoBack()) ||
            (screen == AppScreen.Intakes && intake.canGoBack())

    var draftId: Int = draftId

    var name by mutableStateOf(name)

    var color by mutableStateOf(color)

    var colorSheet by mutableStateOf(colorSheet)

    var figure by mutableStateOf(figure)

    var pictureOpen by mutableStateOf(pictureOpen)

    var notifyDuring: Boolean? by mutableStateOf(notifyDuring)

    var query by mutableStateOf(query)

    var section by mutableStateOf(section)

    var group by mutableStateOf(group)

    var items: List<ItemDraft> by mutableStateOf(items)
        private set

    var sheet: ItemDraft? by mutableStateOf(sheet)
        private set

    var sheetIsNew: Boolean by mutableStateOf(sheetIsNew)
        private set

    var programId: String? by mutableStateOf(programId)
        private set

    var menu: ProgramMenu by mutableStateOf(menu)
        private set

    var schedule by mutableStateOf(schedule)

    var scheduleEdit by mutableStateOf(scheduleEdit)

    var scheduleSheet by mutableStateOf(scheduleSheet)

    var scheduleId: Int = scheduleId

    var cardId: String? by mutableStateOf(cardId)
        private set

    var cardFromSheet: Boolean by mutableStateOf(cardFromSheet)
        private set

    var cardNoteOpen: Boolean by mutableStateOf(cardNoteOpen)
        private set

    var cardNoteDraft: String by mutableStateOf(cardNoteDraft)

    var cardNoteExerciseId: String? by mutableStateOf(cardNoteExerciseId)
        private set

    var restSheet: Boolean by mutableStateOf(restSheet)

    var own by mutableStateOf(own)

    var ownId: Int = ownId
        private set

    var workoutId: String? by mutableStateOf(workoutId)
        private set

    var log: LogDraft? by mutableStateOf(log)

    var logId: Int = logId
        private set

    var prepDraft: Int? by mutableStateOf(prepDraft)

    var activityItemId: String? by mutableStateOf(activityItemId)
        private set

    var activityId: Int = activityId
        private set

    var notificationsSheet: Boolean by mutableStateOf(notificationsSheet)
        private set

    var notificationsReason: NotificationAsk? by mutableStateOf(notificationsReason)
        private set

    var notificationsAnswered: Boolean by mutableStateOf(notificationsAnswered)
        private set

    var notificationsAnswer: Boolean? by mutableStateOf(notificationsAnswer)
        private set

    var handledStartId: String? by mutableStateOf(handledStartId)
        private set

    var editStartSheet: Boolean by mutableStateOf(editStartSheet)
        private set

    var editNoteOpen: Boolean by mutableStateOf(editNoteOpen)
        private set

    var editNoteDraft: String by mutableStateOf(editNoteDraft)

    var summaryWorkoutId: String? by mutableStateOf(summaryWorkoutId)
        private set

    var summaryNoteOpen: Boolean by mutableStateOf(summaryNoteOpen)
        private set

    var summaryNoteDraft: String by mutableStateOf(summaryNoteDraft)

    var historyMonth: YearMonth? by mutableStateOf(historyMonth)

    var historyDay: LocalDate? by mutableStateOf(historyDay)

    var pastEdit: PastEdit? by mutableStateOf(pastEdit)
        private set

    var pastId: Int = pastId
        private set

    var pastScrollId: Int by mutableStateOf(pastScrollId)
        private set

    var settingsDraft: SettingsDraft by mutableStateOf(settingsDraft)

    var settingsAppSheet: SettingsAppSheet by mutableStateOf(settingsAppSheet)
        private set

    var notificationExpanded: Set<NotificationGroup> by mutableStateOf(notificationExpanded)

    var repeatProgramId: String? by mutableStateOf(repeatProgramId)
        private set

    var bodySheet: BodySheetState by mutableStateOf(bodySheet)
        private set

    var bodyEntry: BodyEntryDraft? by mutableStateOf(bodyEntry)
        private set

    var bodyMetric: BodyMetric? by mutableStateOf(bodyMetric)
        private set

    var bodyPeriod: BodyPeriod by mutableStateOf(bodyPeriod)
        private set

    var bodyDay: LocalDate? by mutableStateOf(bodyDay)
        private set

    var bodyMeasure: BodyMeasureDraft? by mutableStateOf(bodyMeasure)
        private set

    var food: FoodState by mutableStateOf(food)

    var info: InfoTopic? by mutableStateOf(info)
        private set

    var intake: IntakeState by mutableStateOf(intake)

    val backup = BackupState()

    fun openInfo(topic: InfoTopic) {
        info = topic
    }

    fun closeInfo() {
        info = null
    }

    private val belowCard: List<AppScreen>
        get() = if (screen == AppScreen.Card && stack.size > 1) {
            stack.subList(0, stack.size - 1)
        } else {
            stack
        }

    private val pickerOwner: AppScreen?
        get() = if (belowCard.lastOrNull() == AppScreen.Picker) {
            belowCard.dropLast(1).lastOrNull()
        } else {
            null
        }

    val pickerForProgram: Boolean
        get() = pickerOwner == AppScreen.Program

    val pickerForWorkout: Boolean
        get() = pickerOwner == AppScreen.Workout || pickerOwner == AppScreen.EditWorkout

    val pickerForEditWorkout: Boolean
        get() = pickerOwner == AppScreen.EditWorkout

    val pickerForPast: Boolean
        get() {
            val index = stack.indexOfLast { it == AppScreen.Picker }
            if (index < 1 || stack[index - 1] != AppScreen.EditPast) return false
            return stack.drop(index + 1).all {
                it == AppScreen.Card || it == AppScreen.OwnExercise
            }
        }

    /** Whether the edit screen of a past workout is open, with or without screens above it. */
    internal val inPastEditFlow: Boolean
        get() {
            val index = stack.indexOfLast { it == AppScreen.EditPast }
            if (index < 0) return false
            val above = stack.drop(index + 1)
            if (above.firstOrNull()?.let { it != AppScreen.Picker } == true) return false
            return above.all {
                it == AppScreen.Picker || it == AppScreen.Card || it == AppScreen.OwnExercise
            }
        }

    val scheduleForProgram: Boolean
        get() = stack.lastOrNull() == AppScreen.Schedule &&
            stack.dropLast(1).lastOrNull() == AppScreen.Program

    val editsProgramDirectly: Boolean
        get() = screen == AppScreen.Program || pickerForProgram

    val summaryFromHistory: Boolean
        get() = screen == AppScreen.Summary &&
            stack.size >= 2 &&
            stack[stack.size - 2] == AppScreen.History

    internal val screens: List<AppScreen> get() = stack

    /**
     * The screen below the last occurrence of [screen] in the stack,
     * shown as its back label; Home when there is none.
     */
    fun originOf(screen: AppScreen): AppScreen {
        val index = stack.indexOfLast { it == screen }
        return if (index > 0) stack[index - 1] else AppScreen.Home
    }

    /**
     * The screen below the body entry or metric page in the stack, shown as its back label.
     * An old stack can have Body below them; the caller shows My body for it.
     */
    val bodyOrigin: AppScreen
        get() {
            val index = stack.indexOfLast {
                it == AppScreen.BodyEntry || it == AppScreen.BodyMetric
            }
            return if (index > 0) stack[index - 1] else AppScreen.Body
        }

    // Full path keys of the stack, one per screen from the bottom to the top.
    internal val screenPaths: List<String>
        get() {
            val tokens = stack.map { screen ->
                when (screen) {
                    AppScreen.Home -> "Home"
                    AppScreen.Menu -> "Menu"
                    AppScreen.History -> "History"
                    AppScreen.NewProgram -> "NewProgram:$draftId"
                    AppScreen.EditProgram -> "EditProgram:$draftId"
                    AppScreen.Program -> "Program:${programId.orEmpty()}"
                    AppScreen.Picker -> "Picker"
                    AppScreen.Schedule -> "Schedule:$scheduleId"
                    AppScreen.Card -> "Card:${cardId.orEmpty()}"
                    AppScreen.OwnExercise -> "Own:$ownId"
                    AppScreen.Workout -> "Workout:${workoutId.orEmpty()}"
                    AppScreen.EditWorkout -> "EditWorkout:${workoutId.orEmpty()}"
                    AppScreen.Activity -> "Activity:$activityId"
                    AppScreen.Log -> "Log:${log?.itemId.orEmpty()}"
                    AppScreen.Summary -> "Summary:${summaryWorkoutId.orEmpty()}"
                    AppScreen.EditPast -> "EditPast:${summaryWorkoutId.orEmpty()}"
                    AppScreen.Settings -> "Settings"
                    AppScreen.SettingsExercises -> "SettingsExercises"
                    AppScreen.SettingsData -> "SettingsData"
                    AppScreen.SettingsApp -> "SettingsApp"
                    AppScreen.SettingsNotifications -> "SettingsNotifications"
                    AppScreen.Body -> "Body"
                    AppScreen.BodyBasics -> "BodyBasics"
                    AppScreen.BodyComposition -> "BodyComposition"
                    AppScreen.BodyGirths -> "BodyGirths"
                    AppScreen.BodyEntry -> "BodyEntry"
                    AppScreen.BodyMetric -> "BodyMetric:${bodyMetric?.name.orEmpty()}"
                    AppScreen.Food -> "Food"
                    AppScreen.Intakes -> "Intakes"
                    AppScreen.SettingsBackup -> "SettingsBackup"
                    AppScreen.Feedback -> "Feedback"
                }
            }
            var path = ""
            return tokens.map { token ->
                path = if (path.isEmpty()) token else "$path/$token"
                path
            }
        }

    fun openNewProgram() {
        if (screen == AppScreen.NewProgram) return
        draftId += 1
        name = ""
        color = ProgramColor.MAIN.first()
        colorSheet = false
        figure = null
        pictureOpen = false
        notifyDuring = null
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        items = emptyList()
        sheet = null
        sheetIsNew = false
        restSheet = false
        menu = ProgramMenu.NONE
        schedule = ScheduleDraft()
        scheduleEdit = ScheduleDraft()
        scheduleSheet = ScheduleSheetState.None
        resetCard()
        stack.add(AppScreen.NewProgram)
    }

    fun openProgram(id: String) {
        if (screen != AppScreen.Home) return
        programId = id
        menu = ProgramMenu.NONE
        sheet = null
        sheetIsNew = false
        restSheet = false
        colorSheet = false
        stack.add(AppScreen.Program)
    }

    fun openEditProgram(
        name: String,
        color: ProgramColor,
        items: List<ItemDraft>,
        notifyDuring: Boolean? = null,
        figure: String? = null,
    ) {
        if (screen != AppScreen.Program || menu != ProgramMenu.NONE || sheet != null) return
        draftId += 1
        this.name = name
        this.color = color
        colorSheet = false
        this.figure = figure
        pictureOpen = false
        this.notifyDuring = notifyDuring
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        this.items = items
        sheet = null
        sheetIsNew = false
        restSheet = false
        stack.add(AppScreen.EditProgram)
    }

    fun moveItem(from: Int, to: Int) {
        items = items.moved(from, to)
    }

    fun openSchedule(draft: ScheduleDraft) {
        val allowed = screen == AppScreen.NewProgram ||
            (screen == AppScreen.Program && menu == ProgramMenu.NONE && sheet == null)
        if (!allowed) return
        scheduleEdit = draft
        scheduleSheet = ScheduleSheetState.None
        scheduleId += 1
        stack.add(AppScreen.Schedule)
    }

    fun saveSchedule() {
        if (screen != AppScreen.Schedule || scheduleForProgram) return
        if (scheduleEdit.problem != null) return
        schedule = scheduleEdit
        scheduleEdit = ScheduleDraft()
        scheduleSheet = ScheduleSheetState.None
        stack.removeAt(stack.lastIndex)
    }

    fun finishSchedule(token: Int) {
        if (screen != AppScreen.Schedule || !scheduleForProgram || scheduleId != token) return
        scheduleEdit = ScheduleDraft()
        scheduleSheet = ScheduleSheetState.None
        stack.removeAt(stack.lastIndex)
    }

    fun removeItem(exerciseId: String) {
        items = items.filterNot { it.exerciseId == exerciseId }
    }

    fun finishEditProgram(draftId: Int) {
        if (screen != AppScreen.EditProgram || this.draftId != draftId) return
        colorSheet = false
        figure = null
        pictureOpen = false
        sheet = null
        sheetIsNew = false
        restSheet = false
        menu = ProgramMenu.NONE
        items = emptyList()
        notifyDuring = null
        resetCard()
        stack.removeAt(stack.lastIndex)
    }

    fun openProgramMenu() {
        val allowed = screen == AppScreen.Program ||
            screen == AppScreen.Workout ||
            (summaryFromHistory && !summaryNoteOpen)
        if (!allowed) return
        menu = ProgramMenu.MAIN
    }

    fun askDelete() {
        val allowed = screen == AppScreen.Program ||
            screen == AppScreen.Workout ||
            (summaryFromHistory && !summaryNoteOpen)
        if (!allowed) return
        menu = ProgramMenu.ASK_DELETE
    }

    fun closeMenu() {
        menu = ProgramMenu.NONE
    }

    fun showNotifications(reason: NotificationAsk = NotificationAsk.WORKOUT) {
        if (notificationsSheet) return
        if (reason == NotificationAsk.WORKOUT && notificationsAnswered) return
        val allowed = when (reason) {
            NotificationAsk.WORKOUT -> screen == AppScreen.Workout && menu == ProgramMenu.NONE
            NotificationAsk.INTAKE -> screen == AppScreen.Intakes
            NotificationAsk.PROGRAM -> screen == AppScreen.Schedule
            NotificationAsk.DURING_WORKOUT ->
                screen == AppScreen.NewProgram || screen == AppScreen.EditProgram
        }
        if (!allowed) return
        notificationsReason = reason
        notificationsSheet = true
    }

    /** Asks what to do when the program was already finished today. */
    fun showRepeatWorkout(programId: String) {
        if (repeatProgramId == null) repeatProgramId = programId
    }

    fun closeRepeatWorkout() {
        repeatProgramId = null
    }

    fun markStartHandled(id: String) {
        handledStartId = id
    }

    fun clearStartHandled() {
        handledStartId = null
    }

    fun hideNotifications() {
        notificationsSheet = false
        notificationsReason = null
    }

    fun answerNotifications(enable: Boolean) {
        if (!notificationsSheet) return
        val reason = notificationsReason
        notificationsSheet = false
        if (reason == NotificationAsk.WORKOUT) notificationsAnswered = true
        notificationsAnswer = enable
    }

    fun consumeNotificationsAnswer() {
        notificationsAnswer = null
        notificationsReason = null
    }

    fun openPicker() {
        val allowed = when (screen) {
            AppScreen.NewProgram, AppScreen.Program, AppScreen.EditProgram, AppScreen.EditWorkout -> true
            AppScreen.Workout -> menu == ProgramMenu.NONE
            AppScreen.EditPast -> pastEdit == null
            else -> false
        }
        if (!allowed) return
        if (screen == AppScreen.EditPast) pastScrollId = 0
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        stack.add(AppScreen.Picker)
    }

    fun chooseSection(section: CatalogSection) {
        this.section = section
        group = PickerGroup.ALL
    }

    fun openOwn() {
        if (screen != AppScreen.Picker || sheet != null) return
        ownId += 1
        val activity = pickerActivity(section, query)
        val presetGroup = if (
            !activity &&
            section == CatalogSection.EXERCISE &&
            !pickerSearching(query)
        ) {
            group.muscle
        } else {
            null
        }
        own = OwnDraft(activity = activity, group = presetGroup)
        colorSheet = false
        stack.add(AppScreen.OwnExercise)
    }

    fun finishOwn(
        token: Int,
        id: String,
        settings: AppSettings = AppSettings(),
        decimalSeparator: Char = '.',
    ) {
        if (screen != AppScreen.OwnExercise || ownId != token) return
        val created = own.toNewExercise()
        if (pickerForPast) {
            choosePastExercise(
                PastTarget.New(id),
                newPastDraft(
                    id,
                    created.kind,
                    created.section == CatalogSection.ACTIVITY,
                    settings.weightUnit,
                ),
            )
            return
        }
        own = OwnDraft()
        colorSheet = false
        stack.removeAt(stack.lastIndex)
        query = ""
        group = PickerGroup.ALL
        section = created.section
        openSheet(
            draft = newItemDraft(
                exerciseId = id,
                kind = itemKind(created.section, created.kind),
                settings = settings,
                decimalSeparator = decimalSeparator,
            ),
            isNew = true,
        )
    }

    /** Closes the picker, card or own form above EditPast and opens the correction sheet. */
    fun choosePastExercise(target: PastTarget, draft: LogDraft) {
        if (screen == AppScreen.EditPast || !pickerForPast) return
        val index = stack.indexOfLast { it == AppScreen.EditPast }
        if (index < 0) return
        while (stack.size > index + 1) stack.removeAt(stack.lastIndex)
        resetCard()
        own = OwnDraft()
        colorSheet = false
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        openPastEdit(target, draft)
    }

    fun toggle(
        entry: CatalogExercise,
        settings: AppSettings = AppSettings(),
        decimalSeparator: Char = '.',
    ) {
        if (items.any { it.exerciseId == entry.id }) {
            items = items.filterNot { it.exerciseId == entry.id }
            return
        }
        openSheet(
            draft = newItemDraft(
                exerciseId = entry.id,
                kind = itemKind(entry.section, entry.kind),
                settings = settings,
                decimalSeparator = decimalSeparator,
            ),
            isNew = true,
        )
    }

    fun openItem(exerciseId: String) {
        val draft = items.firstOrNull { it.exerciseId == exerciseId } ?: return
        openSheet(draft, isNew = false)
    }

    fun openSheet(draft: ItemDraft, isNew: Boolean) {
        sheet = draft
        sheetIsNew = isNew
        restSheet = false
    }

    fun openCard(id: String) {
        if (screen != AppScreen.Picker || sheet != null) return
        cardId = id
        cardFromSheet = false
        resetCardNote()
        stack.add(AppScreen.Card)
    }

    fun openCardFromSheet() {
        if (screen == AppScreen.Card) return
        val current = sheet ?: return
        cardId = current.exerciseId
        cardFromSheet = true
        resetCardNote()
        stack.add(AppScreen.Card)
    }

    fun openCardNote(note: String) {
        if (screen != AppScreen.Card) return
        val id = cardId ?: return
        cardNoteExerciseId = id
        cardNoteDraft = note
        cardNoteOpen = true
    }

    fun closeCardNote() {
        if (screen != AppScreen.Card) return
        cardNoteOpen = false
    }

    fun changeSheet(draft: ItemDraft) {
        val current = sheet ?: return
        if (current.exerciseId != draft.exerciseId) return
        sheet = draft
    }

    fun takeSheet(): ItemDraft? {
        val current = sheet ?: return null
        if (!current.canSave) return null
        sheet = null
        sheetIsNew = false
        restSheet = false
        return current
    }

    fun saveSheet() {
        val current = sheet ?: return
        if (!current.canSave) return
        val index = items.indexOfFirst { it.exerciseId == current.exerciseId }
        items = if (index >= 0) {
            items.toMutableList().also { it[index] = current }
        } else {
            items + current
        }
        sheet = null
        sheetIsNew = false
        restSheet = false
    }

    fun removeSheetItem() {
        val current = sheet ?: return
        items = items.filterNot { it.exerciseId == current.exerciseId }
        sheet = null
        sheetIsNew = false
        restSheet = false
    }

    fun showCopy(from: String, id: String) {
        if (screen != AppScreen.Program || programId != from) return
        programId = id
        menu = ProgramMenu.NONE
    }

    fun goHome() {
        stack.clear()
        stack.add(AppScreen.Home)
        backup.reset()
        food.leaveFood()
        intake.leave()
        log = null
        prepDraft = null
        activityItemId = null
        historyMonth = null
        historyDay = null
        intake.resetCalendar()
        settingsDraft = SettingsDraft()
        settingsAppSheet = SettingsAppSheet.NONE
        notificationExpanded = emptySet()
        bodySheet = BodySheetState()
        bodyEntry = null
        bodyMetric = null
        bodyPeriod = BodyPeriod.THREE_MONTHS
        bodyDay = null
        bodyMeasure = null
        notificationExpanded = emptySet()
        repeatProgramId = null
        resetSummary()
        resetProgram()
    }

    /**
     * Drops every screen and draft that points to an id of the old database
     * after a backup was restored, and returns to Home.
     */
    fun resetAfterRestore() {
        goHome()
        workoutId = null
        log = null
        prepDraft = null
        activityItemId = null
        editStartSheet = false
        editNoteOpen = false
        editNoteDraft = ""
        pastEdit = null
        pastScrollId = 0
        historyMonth = null
        historyDay = null
        colorSheet = false
        sheet = null
        sheetIsNew = false
        restSheet = false
        menu = ProgramMenu.NONE
        info = null
        food = FoodState()
        intake = IntakeState()
    }

    /** Opens the calendar page on top of Home, Menu or a root board of Food. */
    fun openHistory() {
        val allowed = when (screen) {
            AppScreen.Home, AppScreen.Menu -> true
            AppScreen.Food -> food.canLeaveByBar()
            AppScreen.Intakes -> intake.canLeaveByBar()
            else -> false
        }
        if (!allowed) return
        historyMonth = null
        historyDay = null
        intake.resetCalendar()
        stack.add(AppScreen.History)
    }

    /** Opens the menu from Home or a root board of Food; the stack becomes [Home, Menu]. */
    fun openMenu() {
        val allowed = when (screen) {
            AppScreen.Home -> true
            AppScreen.Food -> food.canLeaveByBar()
            AppScreen.Intakes -> intake.canLeaveByBar()
            else -> false
        }
        if (!allowed) return
        if (screen == AppScreen.Food) food.leaveFood()
        if (screen == AppScreen.Intakes) intake.leave()
        stack.clear()
        stack.add(AppScreen.Home)
        stack.add(AppScreen.Menu)
    }

    /** Opens the Food tab from Home or the menu; the FoodState keeps its place across tab switches. */
    fun openFood() {
        when (screen) {
            AppScreen.Home -> stack.add(AppScreen.Food)
            AppScreen.Menu -> {
                stack.clear()
                stack.add(AppScreen.Home)
                stack.add(AppScreen.Food)
            }
            else -> Unit
        }
    }

    /** Opens the intake day screen from Home or the menu; from the menu Back returns to it. */
    fun openIntakes() {
        when (screen) {
            AppScreen.Home, AppScreen.Menu -> stack.add(AppScreen.Intakes)
            else -> Unit
        }
    }

    /** Opens the intakes of [day] from a notification, replacing the current screen. */
    fun openIntakes(day: LocalDate) {
        goHome()
        stack.add(AppScreen.Intakes)
        intake.openDay(day)
    }

    /** Opens the diary of [day] from the nutrition calendar; Back returns to the calendar. */
    fun openFoodDay(day: LocalDate, today: LocalDate) {
        if (screen != AppScreen.History) return
        if (day > today) return
        food.openDiaryFromCalendar(day, today)
        stack.add(AppScreen.Food)
    }

    /** Opens the totals of the month from the nutrition calendar; Back returns to the calendar. */
    fun openFoodTotals(kind: PeriodKind, anchor: LocalDate) {
        if (screen != AppScreen.History) return
        food.openStats(kind, anchor, fromCalendar = true)
        stack.add(AppScreen.Food)
    }

    /** Opens the intakes of [day] from the intakes calendar; Back returns to the calendar. */
    fun openIntakesDay(day: LocalDate, today: LocalDate) {
        if (screen != AppScreen.History) return
        if (day > today) return
        intake.openDayFromCalendar(day, today)
        stack.add(AppScreen.Intakes)
    }

    /** Opens the page of an item from the intakes calendar; Back returns to the calendar. */
    fun openIntakesItem(itemId: String) {
        if (screen != AppScreen.History) return
        if (itemId.isEmpty()) return
        intake.openItemFromCalendar(itemId)
        stack.add(AppScreen.Intakes)
    }

    fun selectHistoryDay(day: LocalDate) {
        if (screen != AppScreen.History) return
        historyDay = day
    }

    fun changeHistoryMonth(target: YearMonth, current: YearMonth) {
        if (screen != AppScreen.History) return
        historyMonth = if (target == current) null else target
        historyDay = null
    }

    /** Opens Settings from the menu; a double tap keeps one screen. */
    fun openSettings() {
        if (screen != AppScreen.Menu) return
        settingsDraft = SettingsDraft()
        settingsAppSheet = SettingsAppSheet.NONE
        stack.add(AppScreen.Settings)
    }

    /** Opens Feedback from the menu; a double tap keeps one screen. */
    fun openFeedback() {
        if (screen != AppScreen.Menu) return
        stack.add(AppScreen.Feedback)
    }

    fun openSettingsExercises() {
        if (screen != AppScreen.Settings) return
        settingsDraft = SettingsDraft()
        stack.add(AppScreen.SettingsExercises)
    }

    fun openSettingsData() {
        if (screen != AppScreen.Settings) return
        settingsDraft = SettingsDraft()
        stack.add(AppScreen.SettingsData)
    }

    /** Opens the backup page from Settings -> Data; a double tap keeps one page. */
    fun openSettingsBackup() {
        if (screen != AppScreen.SettingsData) return
        backup.reset()
        stack.add(AppScreen.SettingsBackup)
    }

    fun openSettingsApp() {
        if (screen != AppScreen.Settings) return
        settingsAppSheet = SettingsAppSheet.NONE
        stack.add(AppScreen.SettingsApp)
    }

    /** Opens the notifications page from the App settings or from a reminder note.
     * A double tap keeps one page. */
    fun openSettingsNotifications() {
        if (screen == AppScreen.SettingsNotifications) return
        notificationExpanded = emptySet()
        stack.add(AppScreen.SettingsNotifications)
    }

    fun toggleNotificationGroup(group: NotificationGroup) {
        if (screen != AppScreen.SettingsNotifications) return
        notificationExpanded = if (group in notificationExpanded) {
            notificationExpanded - group
        } else {
            notificationExpanded + group
        }
    }

    /** Opens My body from the menu; a double tap keeps one screen. */
    fun openBody() {
        if (screen != AppScreen.Menu) return
        bodySheet = BodySheetState()
        bodyEntry = null
        bodyMetric = null
        bodyPeriod = BodyPeriod.THREE_MONTHS
        bodyDay = null
        bodyMeasure = null
        stack.add(AppScreen.Body)
    }

    /** Opens the page of one part from My body; a double tap keeps one screen. */
    fun openBodyPart(part: BodyPart) {
        if (screen != AppScreen.Body || bodySheet.sheet != BodySheet.NONE) return
        if (bodyMeasure != null) return
        stack.add(bodyPartScreen(part))
    }

    /** Opens the entry screen of a part from My body (the pencil) or from its part page. */
    fun openBodyEntry(draft: BodyEntryDraft) {
        if (bodyEntry != null) return
        val allowed = when (draft.part) {
            BodyPart.COMPOSITION ->
                screen == AppScreen.Body || screen == AppScreen.BodyComposition
            BodyPart.GIRTH ->
                screen == AppScreen.Body || screen == AppScreen.BodyGirths
            BodyPart.BASIC -> false
        }
        if (!allowed) return
        bodyEntry = draft
        stack.add(AppScreen.BodyEntry)
    }

    fun changeBodyEntry(draft: BodyEntryDraft) {
        if (bodyEntry == null) return
        bodyEntry = draft
    }

    fun closeBodyEntry() {
        if (screen == AppScreen.BodyEntry) stack.removeAt(stack.lastIndex)
        bodyEntry = null
    }

    /** Opens the page of one metric or pair from a part page of My body. */
    fun openBodyMetric(metric: BodyMetric) {
        if (bodyMeasure != null || bodySheet.sheet != BodySheet.NONE) return
        val allowed = screen == AppScreen.BodyBasics ||
            screen == AppScreen.BodyComposition ||
            screen == AppScreen.BodyGirths
        if (!allowed) return
        val target = bodyPageTargetMetric(metric)
        bodyMetric = target
        bodyPeriod = BodyPeriod.THREE_MONTHS
        bodyDay = null
        stack.add(AppScreen.BodyMetric)
    }

    fun closeBodyMetric() {
        val index = stack.indexOfLast { it == AppScreen.BodyMetric }
        if (index >= 0) {
            while (stack.size > index) stack.removeAt(stack.lastIndex)
        }
        bodyMetric = null
        bodyPeriod = BodyPeriod.THREE_MONTHS
        bodyDay = null
    }

    fun chooseBodyPeriod(period: BodyPeriod) {
        if (screen != AppScreen.BodyMetric) return
        bodyPeriod = period
        bodyDay = null
    }

    fun selectBodyDay(day: LocalDate) {
        if (screen != AppScreen.BodyMetric) return
        bodyDay = day
    }

    /** Opens the measurement or correction sheet over a part page or a metric page. */
    fun openBodyMeasure(draft: BodyMeasureDraft) {
        if (bodyMeasure != null) return
        val allowed = screen == AppScreen.BodyBasics ||
            screen == AppScreen.BodyComposition ||
            screen == AppScreen.BodyGirths ||
            screen == AppScreen.BodyMetric
        if (!allowed) return
        bodyMeasure = draft
    }

    fun changeBodyMeasure(draft: BodyMeasureDraft) {
        if (bodyMeasure == null) return
        bodyMeasure = draft
    }

    fun closeBodyMeasure() {
        bodyMeasure = null
    }

    fun openBodySheet(sheet: BodySheetState) {
        if (screen != AppScreen.BodyBasics || bodySheet.sheet != BodySheet.NONE) return
        bodySheet = sheet
    }

    fun changeBodySheet(sheet: BodySheetState) {
        if (bodySheet.sheet == BodySheet.NONE) return
        bodySheet = sheet
    }

    fun closeBodySheet() {
        bodySheet = BodySheetState()
    }

    fun openSettingsAppSheet(sheet: SettingsAppSheet) {
        if (screen != AppScreen.SettingsApp || settingsAppSheet != SettingsAppSheet.NONE) return
        settingsAppSheet = sheet
    }

    fun closeSettingsAppSheet() {
        settingsAppSheet = SettingsAppSheet.NONE
    }

    fun openSettingsSheet(draft: SettingsDraft) {
        if (screen != AppScreen.SettingsExercises || settingsDraft.sheet != SettingsSheet.NONE) {
            return
        }
        settingsDraft = draft
    }

    fun changeSettingsDraft(draft: SettingsDraft) {
        if (settingsDraft.sheet == SettingsSheet.NONE) return
        settingsDraft = draft
    }

    fun openSettingsWheel() {
        if (screen != AppScreen.SettingsExercises) return
        if (settingsDraft.sheet != SettingsSheet.REST) return
        settingsDraft = settingsDraft.copy(wheel = true)
    }

    fun closeSettingsWheel() {
        settingsDraft = settingsDraft.copy(wheel = false)
    }

    fun closeSettingsSheet() {
        settingsDraft = SettingsDraft()
    }

    /** Opens a finished workout from History; back from it returns to History. */
    fun openPastWorkout(id: String) {
        if (screen != AppScreen.History) return
        resetProgram()
        log = null
        prepDraft = null
        activityItemId = null
        workoutId = null
        summaryWorkoutId = id
        summaryNoteOpen = false
        summaryNoteDraft = ""
        pastEdit = null
        stack.add(AppScreen.Summary)
    }

    /** Opens the edit screen of a past workout from its summary. */
    fun openEditPast() {
        if (screen != AppScreen.Summary || !summaryFromHistory) return
        if (menu != ProgramMenu.NONE || summaryNoteOpen) return
        pastEdit = null
        pastScrollId = 0
        stack.add(AppScreen.EditPast)
    }

    /** Opens the correction sheet on the edit screen of a past workout. */
    fun openPastEdit(target: PastTarget, draft: LogDraft) {
        if (screen != AppScreen.EditPast) return
        pastId += 1
        pastEdit = PastEdit(target, draft)
    }

    fun changePastDraft(draft: LogDraft) {
        val current = pastEdit ?: return
        pastEdit = current.copy(draft = draft)
    }

    fun closePastEdit() {
        if (pastEdit != null) pastEdit = null
    }

    /** Asks the edit screen to scroll to the newly added exercise. */
    fun scrollPastToNew() {
        pastScrollId += 1
    }

    /** Leaves the edit screen and the summary above History when the workout is gone. */
    fun leavePastEdit() {
        if (!inPastEditFlow) return
        val editIndex = stack.indexOfLast { it == AppScreen.EditPast }
        val start = if (editIndex > 0 && stack[editIndex - 1] == AppScreen.Summary) {
            editIndex - 1
        } else {
            editIndex
        }
        while (stack.size > start) stack.removeAt(stack.lastIndex)
        resetSummary()
        resetCard()
        own = OwnDraft()
        colorSheet = false
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
    }

    /** Leaves the summary for the screen below it: Home after finishing, History from the history. */
    fun leaveSummary() {
        if (screen != AppScreen.Summary) return
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
        resetSummary()
    }

    fun leaveProgram(id: String) {
        if (programId != id) return
        val index = stack.indexOfLast { it == AppScreen.Program }
        if (index >= 0) {
            while (stack.size > index) stack.removeAt(stack.lastIndex)
        }
        resetProgram()
    }

    fun openWorkout(id: String) {
        if (screen == AppScreen.Workout && workoutId == id) return
        resetProgram()
        resetSummary()
        log = null
        prepDraft = null
        activityItemId = null
        historyMonth = null
        historyDay = null
        workoutId = id
        stack.clear()
        stack.add(AppScreen.Home)
        stack.add(AppScreen.Workout)
    }

    /** Replaces the running workout with the summary of a finished one. */
    fun openSummary(id: String) {
        resetProgram()
        log = null
        prepDraft = null
        activityItemId = null
        workoutId = null
        historyMonth = null
        historyDay = null
        summaryWorkoutId = id
        summaryNoteOpen = false
        summaryNoteDraft = ""
        pastEdit = null
        stack.clear()
        stack.add(AppScreen.Home)
        stack.add(AppScreen.Summary)
    }

    fun openSummaryNote(note: String) {
        if (screen != AppScreen.Summary || menu != ProgramMenu.NONE) return
        summaryNoteDraft = note
        summaryNoteOpen = true
    }

    fun closeSummaryNote() {
        summaryNoteOpen = false
    }

    fun leaveWorkout(id: String) {
        if (workoutId != id) return
        val index = stack.indexOfLast { it == AppScreen.Workout }
        if (index >= 0) {
            while (stack.size > index) stack.removeAt(stack.lastIndex)
        }
        log = null
        prepDraft = null
        activityItemId = null
        editStartSheet = false
        editNoteOpen = false
        editNoteDraft = ""
        workoutId = null
        resetProgram()
    }

    fun openEditWorkout() {
        if (screen != AppScreen.Workout || menu != ProgramMenu.NONE) return
        editStartSheet = false
        editNoteOpen = false
        editNoteDraft = ""
        stack.add(AppScreen.EditWorkout)
    }

    fun openEditStart() {
        if (screen != AppScreen.EditWorkout) return
        editStartSheet = true
    }

    fun closeEditStart() {
        editStartSheet = false
    }

    fun openEditNote(note: String) {
        if (screen != AppScreen.EditWorkout) return
        editNoteDraft = note
        editNoteOpen = true
    }

    fun closeEditNote() {
        editNoteOpen = false
    }

    fun openActivity(itemId: String) {
        if (screen != AppScreen.Workout || menu != ProgramMenu.NONE) return
        activityId += 1
        activityItemId = itemId
        stack.add(AppScreen.Activity)
    }

    fun closeActivity() {
        if (screen != AppScreen.Activity) return
        activityItemId = null
        stack.removeAt(stack.lastIndex)
    }

    fun openCardFromActivity(exerciseId: String) {
        if (screen != AppScreen.Activity || activityItemId == null) return
        cardId = exerciseId
        cardFromSheet = true
        resetCardNote()
        stack.add(AppScreen.Card)
    }

    fun openLog(item: WorkoutItem, kind: SetKind, unit: WeightUnit = WeightUnit.KG) {
        if (screen != AppScreen.Workout || menu != ProgramMenu.NONE) return
        logId += 1
        log = preparedDraft(item, kind, unit)
        prepDraft = null
        stack.add(AppScreen.Log)
    }

    fun openCardFromLog(exerciseId: String) {
        if (screen != AppScreen.Log || log == null) return
        cardId = exerciseId
        cardFromSheet = true
        resetCardNote()
        stack.add(AppScreen.Card)
    }

    fun closeLog() {
        if (screen != AppScreen.Log) return
        log = null
        prepDraft = null
        stack.removeAt(stack.lastIndex)
    }

    private fun resetSummary() {
        summaryWorkoutId = null
        summaryNoteOpen = false
        summaryNoteDraft = ""
        pastEdit = null
        menu = ProgramMenu.NONE
    }

    private fun resetCardNote() {
        cardNoteOpen = false
        cardNoteDraft = ""
        cardNoteExerciseId = null
    }

    private fun resetCard() {
        cardId = null
        cardFromSheet = false
        resetCardNote()
    }

    private fun resetProgram() {
        programId = null
        menu = ProgramMenu.NONE
        sheet = null
        sheetIsNew = false
        restSheet = false
        colorSheet = false
        figure = null
        pictureOpen = false
        resetCard()
        own = OwnDraft()
        name = ""
        color = ProgramColor.MAIN.first()
        items = emptyList()
        schedule = ScheduleDraft()
        scheduleEdit = ScheduleDraft()
        scheduleSheet = ScheduleSheetState.None
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        notificationsSheet = false
        notificationsReason = null
        editStartSheet = false
        editNoteOpen = false
        editNoteDraft = ""
        repeatProgramId = null
    }

    fun back() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.NONE) {
            backup.closeSheet()
            return
        }
        when {
            info != null -> info = null
            notificationsSheet -> answerNotifications(false)
            repeatProgramId != null -> repeatProgramId = null
            screen == AppScreen.Food && food.back() -> Unit
            screen == AppScreen.Intakes && intake.back() -> Unit
            bodyMeasure?.calendarOpen == true ->
                bodyMeasure = bodyMeasure?.copy(calendarOpen = false)
            bodyMeasure != null -> bodyMeasure = null
            bodySheet.sheet != BodySheet.NONE -> bodySheet = BodySheetState()
            bodyEntry?.ask == true -> bodyEntry = bodyEntry?.copy(ask = false)
            bodyEntry?.calendarOpen == true -> bodyEntry = bodyEntry?.copy(calendarOpen = false)
            screen == AppScreen.BodyEntry -> {
                val draft = bodyEntry
                if (draft != null && bodyEntryDirty(draft)) {
                    bodyEntry = draft.copy(ask = true)
                } else {
                    closeBodyEntry()
                }
            }
            restSheet -> restSheet = false
            settingsAppSheet != SettingsAppSheet.NONE -> settingsAppSheet = SettingsAppSheet.NONE
            settingsDraft.wheel -> settingsDraft = settingsDraft.copy(wheel = false)
            settingsDraft.sheet != SettingsSheet.NONE -> settingsDraft = SettingsDraft()
            screen == AppScreen.EditWorkout && editNoteOpen -> editNoteOpen = false
            screen == AppScreen.EditWorkout && editStartSheet -> editStartSheet = false
            screen == AppScreen.Card && cardNoteOpen -> cardNoteOpen = false
            screen == AppScreen.Card && cardFromSheet -> {
                stack.removeAt(stack.lastIndex)
                resetCard()
            }
            sheet != null -> {
                sheet = null
                sheetIsNew = false
            }
            pictureOpen -> pictureOpen = false
            colorSheet -> colorSheet = false
            menu != ProgramMenu.NONE -> menu = ProgramMenu.NONE
            prepDraft != null -> prepDraft = null
            screen == AppScreen.EditPast -> {
                val edit = pastEdit
                when {
                    edit?.draft?.field != null ->
                        pastEdit = edit.copy(draft = edit.draft.copy(field = null, input = null))
                    edit != null -> pastEdit = null
                    else -> {
                        pastEdit = null
                        stack.removeAt(stack.lastIndex)
                    }
                }
            }
            screen == AppScreen.Log -> {
                val draft = log
                when {
                    draft?.field != null -> log = draft.copy(field = null, input = null)
                    draft?.correction != null && !draft.correction.afterStop ->
                        log = draft.cancelCorrection()
                    else -> {
                        log = null
                        prepDraft = null
                        stack.removeAt(stack.lastIndex)
                    }
                }
            }
            screen == AppScreen.Schedule -> {
                when (scheduleSheet.sheet) {
                    ScheduleSheet.NONE -> {
                        scheduleEdit = ScheduleDraft()
                        scheduleSheet = ScheduleSheetState.None
                        stack.removeAt(stack.lastIndex)
                    }
                    else -> scheduleSheet = ScheduleSheetState.None
                }
            }
            screen == AppScreen.Activity -> closeActivity()
            screen == AppScreen.Summary && summaryNoteOpen -> summaryNoteOpen = false
            stack.size > 1 -> {
                val leaving = stack.removeAt(stack.lastIndex)
                if (leaving == AppScreen.Program) {
                    programId = null
                    menu = ProgramMenu.NONE
                    sheet = null
                    sheetIsNew = false
                    restSheet = false
                    resetCard()
                } else if (leaving == AppScreen.EditProgram || leaving == AppScreen.NewProgram) {
                    name = ""
                    color = ProgramColor.MAIN.first()
                    colorSheet = false
                    figure = null
                    pictureOpen = false
                    notifyDuring = null
                    items = emptyList()
                    sheet = null
                    sheetIsNew = false
                    restSheet = false
                    menu = ProgramMenu.NONE
                    resetCard()
                } else if (leaving == AppScreen.Card) {
                    resetCard()
                } else if (leaving == AppScreen.OwnExercise) {
                    own = OwnDraft()
                    colorSheet = false
                } else if (leaving == AppScreen.Workout) {
                    workoutId = null
                    activityItemId = null
                    resetProgram()
                } else if (leaving == AppScreen.EditWorkout) {
                    editStartSheet = false
                    editNoteOpen = false
                    editNoteDraft = ""
                } else if (leaving == AppScreen.Summary) {
                    resetSummary()
                } else if (leaving == AppScreen.History) {
                    historyMonth = null
                    historyDay = null
                    intake.resetCalendar()
                } else if (
                    leaving == AppScreen.Settings ||
                    leaving == AppScreen.SettingsExercises ||
                    leaving == AppScreen.SettingsData ||
                    leaving == AppScreen.SettingsApp ||
                    leaving == AppScreen.SettingsNotifications
                ) {
                    settingsDraft = SettingsDraft()
                    settingsAppSheet = SettingsAppSheet.NONE
                    notificationExpanded = emptySet()
                } else if (leaving == AppScreen.SettingsBackup) {
                    backup.reset()
                } else if (leaving == AppScreen.BodyBasics) {
                    bodySheet = BodySheetState()
                } else if (leaving == AppScreen.BodyEntry) {
                    bodyEntry = null
                } else if (leaving == AppScreen.BodyMetric) {
                    bodyMetric = null
                    bodyPeriod = BodyPeriod.THREE_MONTHS
                    bodyDay = null
                } else if (leaving == AppScreen.Food) {
                    food.leaveFood()
                } else if (leaving == AppScreen.Intakes) {
                    intake.leaveToCalendar()
                }
            }
        }
    }

    fun finishNewProgram(draftId: Int, programId: String) {
        if (screen != AppScreen.NewProgram || this.draftId != draftId) return
        colorSheet = false
        figure = null
        pictureOpen = false
        sheet = null
        sheetIsNew = false
        restSheet = false
        menu = ProgramMenu.NONE
        items = emptyList()
        notifyDuring = null
        schedule = ScheduleDraft()
        scheduleEdit = ScheduleDraft()
        scheduleSheet = ScheduleSheetState.None
        resetCard()
        this.programId = programId
        stack[stack.lastIndex] = AppScreen.Program
    }

    companion object {
        val Saver: Saver<AppState, Any> = listSaver(
            save = { state ->
                val items = state.items
                val sheet = state.sheet
                val entry = state.bodyEntry
                val entryValues = entry?.values.orEmpty()
                val entryValueKeys = entryValues.keys.toList()
                val entrySaved = entry?.saved.orEmpty()
                val entrySavedKeys = entrySaved.keys.toList()
                val measure = state.bodyMeasure
                val measureValues = measure?.values.orEmpty()
                val measureValueKeys = measureValues.keys.toList()
                val measureSaved = measure?.saved.orEmpty()
                val measureSavedKeys = measureSaved.keys.toList()
                val entryOpened = entry?.opened.orEmpty()
                val entryOpenedKeys = entryOpened.keys.toList()
                val measureOpened = measure?.opened.orEmpty()
                val measureOpenedKeys = measureOpened.keys.toList()
                val measureOrigin = measure?.origin.orEmpty()
                val measureOriginKeys = measureOrigin.keys.toList()
                listOf(
                    state.screens.joinToString(",") { it.name },
                    state.name,
                    state.color.rgb,
                    state.colorSheet,
                    state.draftId,
                    state.query,
                    state.section.name,
                    state.group.name,
                    items.map { it.exerciseId },
                    items.map { it.kind.name },
                    items.map { it.restSeconds },
                    items.map { it.stepGrams },
                    items.map { it.ownStep != null },
                    items.map { it.ownStep ?: "" },
                    items.map { it.prepSeconds },
                    items.map { it.minutes },
                    sheet != null,
                    sheet?.exerciseId ?: "",
                    sheet?.kind?.name ?: "",
                    sheet?.restSeconds ?: 0,
                    sheet?.stepGrams ?: 0,
                    sheet?.ownStep != null,
                    sheet?.ownStep ?: "",
                    sheet?.prepSeconds ?: 0,
                    sheet?.minutes ?: 0,
                    state.programId ?: "",
                    state.menu.name,
                    state.sheetIsNew,
                ) +
                    draftValues(state.schedule) +
                    draftValues(state.scheduleEdit) +
                    listOf(
                        state.scheduleSheet.sheet.name,
                        state.scheduleSheet.timeDay?.let { dayIndex(it) } ?: -1,
                        state.scheduleId,
                        state.cardId ?: "",
                        state.cardFromSheet,
                        state.restSheet,
                        state.own.activity,
                        state.own.name,
                        state.own.move ?: "",
                        state.own.group?.name ?: "",
                        state.own.kind.name,
                        state.own.color.rgb,
                        state.ownId,
                        state.workoutId ?: "",
                    ) +
                    logValues(state.log) +
                    listOf(
                        state.logId,
                        state.prepDraft ?: -1,
                        state.log?.correction?.afterStop ?: false,
                        state.activityItemId ?: "",
                        state.activityId,
                        state.notificationsSheet,
                        state.notificationsAnswered,
                        state.notificationsAnswer?.let { if (it) 1 else 0 } ?: -1,
                        state.handledStartId ?: "",
                        state.editStartSheet,
                        state.editNoteOpen,
                        state.editNoteDraft,
                        state.summaryWorkoutId ?: "",
                        state.summaryNoteOpen,
                        state.summaryNoteDraft,
                        state.historyMonth?.let { "${it.year}-${it.month}" } ?: "",
                    ) +
                    pastValues(state.pastEdit, state.pastId) +
                    listOf(
                        state.cardNoteOpen,
                        state.cardNoteDraft,
                        state.cardNoteExerciseId ?: "",
                    ) +
                    listOf(
                        state.settingsDraft.sheet.name,
                        state.settingsDraft.wheel,
                        state.settingsDraft.restSeconds,
                        state.settingsDraft.restBeforeOff ?: -1,
                        state.settingsDraft.extendPreset ?: -1,
                        state.settingsDraft.extendOwn,
                        state.settingsDraft.stepGrams,
                        state.settingsDraft.ownStep != null,
                        state.settingsDraft.ownStep ?: "",
                        state.settingsDraft.prepSeconds,
                        state.settingsAppSheet.name,
                        state.historyDay?.toString() ?: "",
                        state.repeatProgramId ?: "",
                        state.bodySheet.sheet.name,
                        state.bodySheet.sex?.name ?: "",
                        state.bodySheet.input,
                        state.bodySheet.error,
                        entry != null,
                        entry?.part?.name ?: "",
                        entry?.day?.toString() ?: "",
                        entryValueKeys.map { it.name },
                        entryValueKeys.map { entryValues.getValue(it) },
                        entry?.touched?.map { it.name } ?: emptyList<String>(),
                        entrySavedKeys.map { it.name },
                        entrySavedKeys.map { entrySaved.getValue(it) },
                        entry?.ask ?: false,
                        entry?.calendarOpen ?: false,
                        entry?.calendarMonth?.let { "${it.year}-${it.month}" } ?: "",
                        state.bodyMetric?.name ?: "",
                        state.bodyPeriod.name,
                        state.bodyDay?.toString() ?: "",
                        measure != null,
                        measure?.metric?.name ?: "",
                        measure?.editing ?: false,
                        measure?.day?.toString() ?: "",
                        measureValueKeys.map { it.name },
                        measureValueKeys.map { measureValues.getValue(it) },
                        measure?.touched?.map { it.name } ?: emptyList<String>(),
                        measureSavedKeys.map { it.name },
                        measureSavedKeys.map { measureSaved.getValue(it) },
                        measure?.calendarOpen ?: false,
                        measure?.calendarMonth?.let { "${it.year}-${it.month}" } ?: "",
                        state.food.saveValues(),
                        state.info?.name ?: "",
                        state.intake.saveValues(),
                        ArrayList(state.notificationExpanded.map { it.name }),
                        state.log?.unit?.name ?: "",
                        ArrayList(items.map { it.unit.name }),
                        state.sheet?.unit?.name ?: "",
                        state.pastEdit?.draft?.unit?.name ?: "",
                        state.settingsDraft.unit.name,
                        ArrayList(items.map { it.storedStepGrams ?: -1 }),
                        sheet?.storedStepGrams ?: -1,
                        state.settingsDraft.storedStepGrams ?: -1,
                        entryOpenedKeys.map { it.name },
                        entryOpenedKeys.map { entryOpened.getValue(it) },
                        measureOpenedKeys.map { it.name },
                        measureOpenedKeys.map { measureOpened.getValue(it) },
                        measureOriginKeys.map { it.name },
                        measureOriginKeys.map { measureOrigin.getValue(it) },
                        state.notificationsReason?.name ?: "",
                        state.notifyDuring?.let { if (it) 1 else 0 } ?: -1,
                        state.figure ?: "",
                        state.pictureOpen,
                    )
            },
            restore = { values ->
                val screens = (values[0] as String)
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .mapNotNull { name -> storedEnum<AppScreen>(name) }
                    .ifEmpty { listOf(AppScreen.Home) }
                val ids = values[8] as List<*>
                val kinds = values[9] as List<*>
                val rests = values[10] as List<*>
                val steps = values[11] as List<*>
                val ownPresent = values[12] as List<*>
                val owns = values[13] as List<*>
                val preps = values[14] as List<*>
                val minutes = values[15] as List<*>
                val itemUnits = values.getOrNull(185) as? List<*> ?: emptyList<Any?>()
                val itemStoredSteps =
                    values.getOrNull(189) as? List<*> ?: emptyList<Any?>()
                val items = ids.indices.map { index ->
                    ItemDraft(
                        exerciseId = ids[index] as String,
                        kind = storedEnum<ItemKind>(kinds[index] as String) ?: ItemKind.WEIGHT,
                        restSeconds = rests[index] as Int,
                        stepGrams = steps[index] as Int,
                        ownStep = if (ownPresent[index] as Boolean) owns[index] as String else null,
                        prepSeconds = preps[index] as Int,
                        minutes = minutes[index] as Int,
                        unit = weightUnitOf(itemUnits.getOrNull(index) as? String),
                        storedStepGrams = (itemStoredSteps.getOrNull(index) as? Int)
                            ?.takeIf { it >= 0 },
                    )
                }
                val hasSheet = values[16] as Boolean
                val sheet = if (hasSheet) {
                    ItemDraft(
                        exerciseId = values[17] as String,
                        kind = storedEnum<ItemKind>(values[18] as String) ?: ItemKind.WEIGHT,
                        restSeconds = values[19] as Int,
                        stepGrams = values[20] as Int,
                        ownStep = if (values[21] as Boolean) values[22] as String else null,
                        prepSeconds = values[23] as Int,
                        minutes = values[24] as Int,
                        unit = weightUnitOf(values.getOrNull(186) as? String),
                        storedStepGrams = (values.getOrNull(190) as? Int)?.takeIf { it >= 0 },
                    )
                } else {
                    null
                }
                val savedProgramId = values[25] as String
                val savedLog = logAt(values, 68)?.let { draft ->
                    val restored = draft.copy(
                        unit = weightUnitOf(values.getOrNull(184) as? String),
                    )
                    val afterStop = values[92] as Boolean
                    if (afterStop && restored.correction != null) {
                        restored.copy(correction = restored.correction.copy(afterStop = true))
                    } else {
                        restored
                    }
                }
                val savedPastType = values.getOrNull(107) as? String ?: ""
                val savedPastTarget = when (savedPastType) {
                    "DURATION" -> PastTarget.Duration
                    "SET" -> PastTarget.Set(
                        itemId = values.getOrNull(108) as? String ?: "",
                        setId = (values.getOrNull(109) as? String)?.ifEmpty { null },
                    )
                    "ACTIVITY" -> PastTarget.Activity(
                        itemId = values.getOrNull(108) as? String ?: "",
                    )
                    "NEW" -> PastTarget.New(
                        exerciseId = values.getOrNull(108) as? String ?: "",
                    )
                    else -> null
                }
                val savedPastBase = if (values.getOrNull(106) as? Boolean == true) {
                    logAt(values, 113)?.copy(
                        unit = weightUnitOf(values.getOrNull(187) as? String),
                    )
                } else {
                    null
                }
                val savedPastDraft = if (
                    savedPastBase != null &&
                    values.getOrNull(110) as? Boolean == true
                ) {
                    val minutes = (values.getOrNull(111) as? Int)?.takeIf { it >= 0 }
                    savedPastBase.copy(minutes = MinutesDraft.of(minutes))
                } else {
                    savedPastBase
                }
                val savedPastEdit = if (savedPastTarget != null && savedPastDraft != null) {
                    PastEdit(savedPastTarget, savedPastDraft)
                } else {
                    null
                }
                val savedBodyEntry = if (values.getOrNull(155) as? Boolean == true) {
                    val part = (values.getOrNull(156) as? String)
                        ?.let { name -> BodyPart.entries.firstOrNull { it.name == name } }
                    val day = (values.getOrNull(157) as? String)
                        ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                    if (part != null && day != null) {
                        val valueNames = values.getOrNull(158) as? List<*> ?: emptyList<Any?>()
                        val valueTexts = values.getOrNull(159) as? List<*> ?: emptyList<Any?>()
                        val entryValues = valueNames.indices.mapNotNull { index ->
                            val metric = BodyMetric.entries.firstOrNull {
                                it.name == valueNames[index] as? String
                            } ?: return@mapNotNull null
                            metric to (valueTexts.getOrNull(index) as? String ?: "")
                        }.toMap()
                        val touchedNames = values.getOrNull(160) as? List<*> ?: emptyList<Any?>()
                        val touched = touchedNames.mapNotNull { name ->
                            BodyMetric.entries.firstOrNull { it.name == name as? String }
                        }.toSet()
                        val savedNames = values.getOrNull(161) as? List<*> ?: emptyList<Any?>()
                        val savedNumbers = values.getOrNull(162) as? List<*> ?: emptyList<Any?>()
                        val entrySaved = savedNames.indices.mapNotNull { index ->
                            val metric = BodyMetric.entries.firstOrNull {
                                it.name == savedNames[index] as? String
                            } ?: return@mapNotNull null
                            val number = savedNumbers.getOrNull(index) as? Int
                                ?: return@mapNotNull null
                            metric to number
                        }.toMap()
                        BodyEntryDraft(
                            part = part,
                            day = day,
                            values = entryValues,
                            touched = touched,
                            saved = entrySaved,
                            ask = values.getOrNull(163) as? Boolean ?: false,
                            calendarOpen = values.getOrNull(164) as? Boolean ?: false,
                            calendarMonth = yearMonthOf(values.getOrNull(165) as? String),
                            opened = restoredTextMap(
                                values.getOrNull(192) as? List<*>,
                                values.getOrNull(193) as? List<*>,
                            ),
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
                val savedBodyMetric = (values.getOrNull(166) as? String)
                    ?.let { name -> BodyMetric.entries.firstOrNull { it.name == name } }
                val savedBodyPeriod = (values.getOrNull(167) as? String)
                    ?.let { name -> BodyPeriod.entries.firstOrNull { it.name == name } }
                    ?: BodyPeriod.THREE_MONTHS
                val savedBodyDay = (values.getOrNull(168) as? String)
                    ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                val savedBodyMeasure = if (values.getOrNull(169) as? Boolean == true) {
                    val metric = (values.getOrNull(170) as? String)
                        ?.let { name -> BodyMetric.entries.firstOrNull { it.name == name } }
                    val day = (values.getOrNull(172) as? String)
                        ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                    if (metric != null && day != null) {
                        val valueNames = values.getOrNull(173) as? List<*> ?: emptyList<Any?>()
                        val valueTexts = values.getOrNull(174) as? List<*> ?: emptyList<Any?>()
                        val measureValues = valueNames.indices.mapNotNull { index ->
                            val key = BodyMetric.entries.firstOrNull {
                                it.name == valueNames[index] as? String
                            } ?: return@mapNotNull null
                            key to (valueTexts.getOrNull(index) as? String ?: "")
                        }.toMap()
                        val touchedNames = values.getOrNull(175) as? List<*> ?: emptyList<Any?>()
                        val touched = touchedNames.mapNotNull { name ->
                            BodyMetric.entries.firstOrNull { it.name == name as? String }
                        }.toSet()
                        val savedNames = values.getOrNull(176) as? List<*> ?: emptyList<Any?>()
                        val savedNumbers = values.getOrNull(177) as? List<*> ?: emptyList<Any?>()
                        val measureSaved = savedNames.indices.mapNotNull { index ->
                            val key = BodyMetric.entries.firstOrNull {
                                it.name == savedNames[index] as? String
                            } ?: return@mapNotNull null
                            val number = savedNumbers.getOrNull(index) as? Int
                                ?: return@mapNotNull null
                            key to number
                        }.toMap()
                        BodyMeasureDraft(
                            metric = metric,
                            editing = values.getOrNull(171) as? Boolean ?: false,
                            day = day,
                            values = measureValues,
                            touched = touched,
                            saved = measureSaved,
                            calendarOpen = values.getOrNull(178) as? Boolean ?: false,
                            calendarMonth = yearMonthOf(values.getOrNull(179) as? String),
                            opened = restoredTextMap(
                                values.getOrNull(194) as? List<*>,
                                values.getOrNull(195) as? List<*>,
                            ),
                            origin = restoredIntMap(
                                values.getOrNull(196) as? List<*>,
                                values.getOrNull(197) as? List<*>,
                            ),
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
                val restoredScreens = when {
                    savedBodyMetric == null && screens.lastOrNull() == AppScreen.BodyMetric ->
                        screens.dropLast(1).ifEmpty { listOf(AppScreen.Home) }
                    savedBodyEntry == null && screens.lastOrNull() == AppScreen.BodyEntry ->
                        screens.dropLast(1).ifEmpty { listOf(AppScreen.Home) }
                    else -> screens
                }
                AppState(
                    screens = restoredScreens,
                    name = values[1] as String,
                    color = ProgramColor(values[2] as Int),
                    colorSheet = values[3] as Boolean,
                    draftId = values[4] as Int,
                    notifyDuring = (values.getOrNull(199) as? Int)?.let { value ->
                        when (value) {
                            1 -> true
                            0 -> false
                            else -> null
                        }
                    },
                    query = values[5] as String,
                    section = storedEnum<CatalogSection>(values[6] as String) ?: CatalogSection.EXERCISE,
                    group = storedEnum<PickerGroup>(values[7] as String) ?: PickerGroup.ALL,
                    items = items,
                    sheet = sheet,
                    programId = savedProgramId.ifEmpty { null },
                    menu = storedEnum<ProgramMenu>(values[26] as String) ?: ProgramMenu.NONE,
                    sheetIsNew = values[27] as Boolean,
                    schedule = draftAt(values, 28),
                    scheduleEdit = draftAt(values, 41),
                    scheduleSheet = ScheduleSheetState(
                        sheet = storedEnum<ScheduleSheet>(values[54] as String) ?: ScheduleSheet.NONE,
                        timeDay = (values[55] as Int).let { index ->
                            if (index < 0) null else weekDays[index]
                        },
                    ),
                    scheduleId = values[56] as Int,
                    cardId = (values[57] as String).ifEmpty { null },
                    cardFromSheet = values[58] as Boolean,
                    restSheet = sheet != null && values[59] as Boolean,
                    own = OwnDraft(
                        activity = values[60] as Boolean,
                        name = values[61] as String,
                        move = (values[62] as String).ifEmpty { null },
                        group = (values[63] as String).ifEmpty { null }?.let { storedEnum<MuscleGroup>(it) },
                        kind = storedEnum<SetKind>(values[64] as String) ?: SetKind.WEIGHT_REPS,
                        color = ProgramColor(values[65] as Int),
                    ),
                    ownId = values[66] as Int,
                    workoutId = (values[67] as String).ifEmpty { null },
                    log = savedLog,
                    logId = values[90] as Int,
                    prepDraft = (values[91] as Int).takeIf { it >= 0 },
                    activityItemId = (values[93] as String).ifEmpty { null },
                    activityId = values[94] as Int,
                    notificationsSheet = values[95] as Boolean,
                    notificationsAnswered = values[96] as Boolean,
                    notificationsAnswer = (values[97] as Int).let { value ->
                        when (value) {
                            1 -> true
                            0 -> false
                            else -> null
                        }
                    },
                    handledStartId = (values.getOrNull(98) as? String)?.ifEmpty { null },
                    editStartSheet = values.getOrNull(99) as? Boolean ?: false,
                    editNoteOpen = values.getOrNull(100) as? Boolean ?: false,
                    editNoteDraft = values.getOrNull(101) as? String ?: "",
                    summaryWorkoutId = (values.getOrNull(102) as? String)?.ifEmpty { null },
                    summaryNoteOpen = values.getOrNull(103) as? Boolean ?: false,
                    summaryNoteDraft = values.getOrNull(104) as? String ?: "",
                    historyMonth = yearMonthOf(values.getOrNull(105) as? String),
                    pastEdit = savedPastEdit,
                    pastId = values.getOrNull(112) as? Int ?: 0,
                    cardNoteOpen = values.getOrNull(135) as? Boolean ?: false,
                    cardNoteDraft = values.getOrNull(136) as? String ?: "",
                    cardNoteExerciseId = (values.getOrNull(137) as? String)?.ifEmpty { null },
                    settingsDraft = SettingsDraft(
                        sheet = (values.getOrNull(138) as? String)
                            ?.let { name ->
                                SettingsSheet.entries.firstOrNull { it.name == name }
                            }
                            ?: SettingsSheet.NONE,
                        wheel = values.getOrNull(139) as? Boolean ?: false,
                        restSeconds = values.getOrNull(140) as? Int
                            ?: AppSettings.DEFAULT_REST_SECONDS,
                        restBeforeOff = (values.getOrNull(141) as? Int)?.takeIf { it >= 0 },
                        extendPreset = (values.getOrNull(142) as? Int)?.takeIf { it >= 0 },
                        extendOwn = values.getOrNull(143) as? String ?: "",
                        stepGrams = values.getOrNull(144) as? Int
                            ?: AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
                        ownStep = if (values.getOrNull(145) as? Boolean == true) {
                            values.getOrNull(146) as? String ?: ""
                        } else {
                            null
                        },
                        prepSeconds = values.getOrNull(147) as? Int
                            ?: AppSettings.DEFAULT_PREP_SECONDS,
                        unit = weightUnitOf(values.getOrNull(188) as? String),
                        storedStepGrams = (values.getOrNull(191) as? Int)?.takeIf { it >= 0 },
                    ),
                    settingsAppSheet = (values.getOrNull(148) as? String)
                        ?.let { name ->
                            SettingsAppSheet.entries.firstOrNull { it.name == name }
                        }
                        ?: SettingsAppSheet.NONE,
                    historyDay = (values.getOrNull(149) as? String)
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { value -> runCatching { LocalDate.parse(value) }.getOrNull() },
                    repeatProgramId = (values.getOrNull(150) as? String)?.ifEmpty { null },
                    bodySheet = BodySheetState(
                        sheet = (values.getOrNull(151) as? String)
                            ?.let { name ->
                                BodySheet.entries.firstOrNull { it.name == name }
                            }
                            ?: BodySheet.NONE,
                        sex = (values.getOrNull(152) as? String)?.ifEmpty { null }
                            ?.let { name -> Sex.entries.firstOrNull { it.name == name } },
                        input = values.getOrNull(153) as? String ?: "",
                        error = values.getOrNull(154) as? Boolean ?: false,
                    ),
                    bodyEntry = savedBodyEntry,
                    bodyMetric = savedBodyMetric,
                    bodyPeriod = savedBodyPeriod,
                    bodyDay = savedBodyDay,
                    bodyMeasure = savedBodyMeasure,
                    food = FoodState.restore(
                        (values.getOrNull(180) as? List<*>) ?: emptyList<Any?>(),
                    ),
                    info = (values.getOrNull(181) as? String)?.let { name ->
                        InfoTopic.entries.firstOrNull { it.name == name }
                    },
                    intake = IntakeState.restore(
                        (values.getOrNull(182) as? List<*>) ?: emptyList<Any?>(),
                    ),
                    notificationExpanded = (values.getOrNull(183) as? List<*>)
                        ?.mapNotNull { name ->
                            NotificationGroup.entries.firstOrNull { it.name == name as? String }
                        }
                        ?.toSet()
                        .orEmpty(),
                    notificationsReason = (values.getOrNull(198) as? String)
                        ?.let { name ->
                            NotificationAsk.entries.firstOrNull { it.name == name }
                        },
                    figure = (values.getOrNull(200) as? String)?.ifEmpty { null },
                    pictureOpen = values.getOrNull(201) as? Boolean ?: false,
                )
            },
        )

        private fun pastValues(edit: PastEdit?, id: Int): List<Any> {
            val target = edit?.target
            val type = when (target) {
                PastTarget.Duration -> "DURATION"
                is PastTarget.Set -> "SET"
                is PastTarget.Activity -> "ACTIVITY"
                is PastTarget.New -> "NEW"
                null -> ""
            }
            val itemId = when (target) {
                is PastTarget.Set -> target.itemId
                is PastTarget.Activity -> target.itemId
                is PastTarget.New -> target.exerciseId
                else -> ""
            }
            val setId = (target as? PastTarget.Set)?.setId ?: ""
            val draft = edit?.draft
            return listOf(
                edit != null,
                type,
                itemId,
                setId,
                draft?.minutes != null,
                draft?.minutes?.value ?: -1,
                id,
            ) + logValues(draft)
        }

        private fun weightUnitOf(name: String?): WeightUnit =
            WeightUnit.entries.firstOrNull { it.name == name } ?: WeightUnit.KG

        private fun restoredTextMap(names: List<*>?, texts: List<*>?): Map<BodyMetric, String> {
            if (names == null || texts == null) return emptyMap()
            return names.indices.mapNotNull { index ->
                val metric = BodyMetric.entries.firstOrNull {
                    it.name == names[index] as? String
                } ?: return@mapNotNull null
                metric to (texts.getOrNull(index) as? String ?: "")
            }.toMap()
        }

        private fun restoredIntMap(names: List<*>?, numbers: List<*>?): Map<BodyMetric, Int> {
            if (names == null || numbers == null) return emptyMap()
            return names.indices.mapNotNull { index ->
                val metric = BodyMetric.entries.firstOrNull {
                    it.name == names[index] as? String
                } ?: return@mapNotNull null
                val number = numbers.getOrNull(index) as? Int ?: return@mapNotNull null
                metric to number
            }.toMap()
        }

        private fun yearMonthOf(value: String?): YearMonth? {
            val parts = value?.split("-", limit = 2) ?: return null
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            if (month !in 1..12) return null
            return YearMonth(year, month)
        }

        private fun logValues(draft: LogDraft?): List<Any> {
            if (draft == null) {
                return listOf(false) + List(21) { "" }
            }
            val values = draft.values
            val correction = draft.correction
            return listOf(
                true,
                draft.itemId,
                draft.kind.name,
                draft.weightStepGrams ?: -1,
                values.weightGrams ?: -1,
                values.reps ?: -1,
                values.seconds ?: -1,
                values.meters ?: -1,
                draft.warmUp,
                draft.field?.name ?: "",
                correction != null,
                correction?.setId ?: "",
                correction?.savedValues?.weightGrams ?: -1,
                correction?.savedValues?.reps ?: -1,
                correction?.savedValues?.seconds ?: -1,
                correction?.savedValues?.meters ?: -1,
                correction?.savedWarmUp ?: false,
                correction?.originalValues?.weightGrams ?: -1,
                correction?.originalValues?.reps ?: -1,
                correction?.originalValues?.seconds ?: -1,
                correction?.originalValues?.meters ?: -1,
                correction?.originalWarmUp ?: false,
            )
        }

        private fun logAt(values: List<Any?>, start: Int): LogDraft? {
            if (values[start] as Boolean == false) return null
            val correction = if (values[start + 10] as Boolean) {
                LogCorrection(
                    setId = values[start + 11] as String,
                    savedValues = setValuesAt(values, start + 12),
                    savedWarmUp = values[start + 16] as Boolean,
                    originalValues = setValuesAt(values, start + 17),
                    originalWarmUp = values[start + 21] as Boolean,
                )
            } else {
                null
            }
            return LogDraft(
                itemId = values[start + 1] as String,
                kind = storedEnum<SetKind>(values[start + 2] as String) ?: SetKind.WEIGHT_REPS,
                weightStepGrams = (values[start + 3] as Int).takeIf { it >= 0 },
                values = setValuesAt(values, start + 4),
                warmUp = values[start + 8] as Boolean,
                field = (values[start + 9] as String).ifEmpty { null }
                    ?.let { storedEnum<LogField>(it) },
                input = null,
                correction = correction,
            )
        }

        private fun setValuesAt(values: List<Any?>, start: Int): SetValues = SetValues(
            weightGrams = (values[start] as Int).takeIf { it >= 0 },
            reps = (values[start + 1] as Int).takeIf { it >= 0 },
            seconds = (values[start + 2] as Int).takeIf { it >= 0 },
            meters = (values[start + 3] as Int).takeIf { it >= 0 },
        )

        private fun draftValues(draft: ScheduleDraft): List<Any> {
            val dayMinutes = draft.dayMinutes
            val minuteDays = dayMinutes.keys.sortedBy { dayIndex(it) }
            return listOf(
                draft.mode.name,
                draft.days.map { dayIndex(it) }.sorted(),
                draft.everyDays,
                draft.dates.sorted(),
                draft.timed,
                draft.minutes,
                draft.perDay,
                minuteDays.map { dayIndex(it) },
                minuteDays.map { dayMinutes.getValue(it) },
                draft.reminder.name,
                draft.ownLead,
                draft.ownTime,
                false,
            )
        }

        private fun draftAt(values: List<Any?>, start: Int): ScheduleDraft {
            val days = values[start + 1] as List<*>
            val dates = values[start + 3] as List<*>
            val minuteDays = values[start + 7] as List<*>
            val minuteValues = values[start + 8] as List<*>
            val dayMinutes = minuteDays.indices.associate { index ->
                weekDays[minuteDays[index] as Int] to (minuteValues[index] as Int)
            }
            return ScheduleDraft(
                mode = storedEnum<ScheduleMode>(values[start] as String) ?: ScheduleMode.NONE,
                days = days.map { weekDays[it as Int] }.toSet(),
                everyDays = values[start + 2] as Int,
                dates = dates.map { it as Int }.toSet(),
                timed = values[start + 4] as Boolean,
                minutes = values[start + 5] as Int,
                perDay = values[start + 6] as Boolean,
                dayMinutes = dayMinutes,
                reminder = storedEnum<ReminderChoice>(values[start + 9] as String) ?: ReminderChoice.OFF,
                ownLead = values[start + 10] as Int,
                ownTime = values[start + 11] as Int,
            )
        }
    }
}

@Composable
fun rememberAppState(): AppState = rememberSaveable(saver = AppState.Saver) { AppState() }

/** An enum read from saved state; an unknown or old name gives null instead of throwing. */
private inline fun <reified T : Enum<T>> storedEnum(name: String): T? =
    enumValues<T>().firstOrNull { it.name == name }
