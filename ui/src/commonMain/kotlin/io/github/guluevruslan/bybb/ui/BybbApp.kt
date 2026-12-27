package io.github.guluevruslan.bybb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.cleanBirthDate
import io.github.guluevruslan.bybb.core.body.isValidHeight
import io.github.guluevruslan.bybb.core.body.parseBirthDate
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.catalog.ExerciseGuides
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.core.settings.NotificationKind
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.SetEditor
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.core.workout.correctedStart
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.StartWorkoutDecision
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.data.backup.BackupFormat
import io.github.guluevruslan.bybb.data.latestWorkoutToday
import io.github.guluevruslan.bybb.data.startWorkoutDecision
import io.github.guluevruslan.bybb.data.workoutsToday
import io.github.guluevruslan.bybb.ui.activity.ActivityScreen
import io.github.guluevruslan.bybb.ui.activity.activityState
import io.github.guluevruslan.bybb.ui.activity.activityUnloggedSeconds
import io.github.guluevruslan.bybb.ui.backup.BackupActions
import io.github.guluevruslan.bybb.ui.backup.BackupBusy
import io.github.guluevruslan.bybb.ui.backup.BackupFlow
import io.github.guluevruslan.bybb.ui.backup.BackupMessages
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import io.github.guluevruslan.bybb.ui.backup.BackupPasswordSheet
import io.github.guluevruslan.bybb.ui.backup.BackupPreviewSheet
import io.github.guluevruslan.bybb.ui.backup.BackupScreen
import io.github.guluevruslan.bybb.ui.backup.BackupSheet
import io.github.guluevruslan.bybb.ui.backup.NoBackupActions
import io.github.guluevruslan.bybb.ui.card.CardAction
import io.github.guluevruslan.bybb.ui.card.ExerciseCardScreen
import io.github.guluevruslan.bybb.ui.card.ExerciseCardState
import io.github.guluevruslan.bybb.ui.body.BodyActions
import io.github.guluevruslan.bybb.ui.body.BodyEntryAskSheet
import io.github.guluevruslan.bybb.ui.body.BodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.BodyEntryScreen
import io.github.guluevruslan.bybb.ui.body.BodyMeasureDraft
import io.github.guluevruslan.bybb.ui.body.BodyMeasureSheet
import io.github.guluevruslan.bybb.ui.body.BodyMetricScreen
import io.github.guluevruslan.bybb.ui.body.BodyNumberSheet
import io.github.guluevruslan.bybb.ui.body.BodyPartScreen
import io.github.guluevruslan.bybb.ui.body.BodyScreen
import io.github.guluevruslan.bybb.ui.body.BodySexSheet
import io.github.guluevruslan.bybb.ui.body.BodySheet
import io.github.guluevruslan.bybb.ui.body.BodySheetState
import io.github.guluevruslan.bybb.ui.body.NoBodyActions
import io.github.guluevruslan.bybb.ui.body.bodyEntryHasErrors
import io.github.guluevruslan.bybb.ui.body.bodyEntrySaveValues
import io.github.guluevruslan.bybb.ui.body.bodyEntrySetText
import io.github.guluevruslan.bybb.ui.body.bodyMarkedDays
import io.github.guluevruslan.bybb.ui.body.bodyMeasureFilledTexts
import io.github.guluevruslan.bybb.ui.body.bodyMeasureHasErrors
import io.github.guluevruslan.bybb.ui.body.bodyMeasureMarkedDays
import io.github.guluevruslan.bybb.ui.body.bodyMeasureSaveValues
import io.github.guluevruslan.bybb.ui.body.bodyMetricHasRecords
import io.github.guluevruslan.bybb.ui.body.bodyState
import io.github.guluevruslan.bybb.ui.body.changeBodyEntryDay
import io.github.guluevruslan.bybb.ui.body.changeBodyMeasureDay
import io.github.guluevruslan.bybb.ui.body.cleanHeightText
import io.github.guluevruslan.bybb.ui.body.newBodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.newBodyMeasureDraft
import io.github.guluevruslan.bybb.ui.body.newBodyMeasureEdit
import io.github.guluevruslan.bybb.ui.body.parseHeightMillimetres
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.components.InfoSheet
import io.github.guluevruslan.bybb.ui.components.MenuAction
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_to_program
import io.github.guluevruslan.bybb.ui.generated.resources.add_to_workout
import io.github.guluevruslan.bybb.ui.generated.resources.backup_damaged
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_warning
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_wrong
import io.github.guluevruslan.bybb.ui.generated.resources.backup_restored
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save_failed
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save_file
import io.github.guluevruslan.bybb.ui.generated.resources.backup_saved
import io.github.guluevruslan.bybb.ui.generated.resources.backup_too_new
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth_why
import io.github.guluevruslan.bybb.ui.generated.resources.body_check_marked
import io.github.guluevruslan.bybb.ui.generated.resources.body_enter_number
import io.github.guluevruslan.bybb.ui.generated.resources.body_error_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_error_height
import io.github.guluevruslan.bybb.ui.generated.resources.body_height
import io.github.guluevruslan.bybb.ui.generated.resources.body_measurement_deleted
import io.github.guluevruslan.bybb.ui.generated.resources.body_saved
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_title
import io.github.guluevruslan.bybb.ui.generated.resources.body_unit_cm
import io.github.guluevruslan.bybb.ui.generated.resources.body_value_check
import io.github.guluevruslan.bybb.ui.generated.resources.body_value_number
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_note
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_question
import io.github.guluevruslan.bybb.ui.generated.resources.card_activities
import io.github.guluevruslan.bybb.ui.generated.resources.card_exercises
import io.github.guluevruslan.bybb.ui.generated.resources.card_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.copy_name
import io.github.guluevruslan.bybb.ui.generated.resources.daily_workout_limit
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program_note
import io.github.guluevruslan.bybb.ui.generated.resources.delete_program_question
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_note
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_question
import io.github.guluevruslan.bybb.ui.generated.resources.edit_program
import io.github.guluevruslan.bybb.ui.generated.resources.edit_workout
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_ab_wheel
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_barbell
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_bodyweight
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_cable
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_dumbbells
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_kettlebell
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_machine
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_pullup_bar
import io.github.guluevruslan.bybb.ui.generated.resources.exercise_has_sets
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_copied
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_link_failed
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_no_mail
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.log_note
import io.github.guluevruslan.bybb.ui.generated.resources.make_copy
import io.github.guluevruslan.bybb.ui.generated.resources.menu
import io.github.guluevruslan.bybb.ui.generated.resources.menu_program_title
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.menu_finished_workout_title
import io.github.guluevruslan.bybb.ui.generated.resources.menu_workout_title
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.past_last_entry
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_new_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_workout
import io.github.guluevruslan.bybb.ui.generated.resources.picker_in_workout
import io.github.guluevruslan.bybb.ui.generated.resources.remove_from_program
import io.github.guluevruslan.bybb.ui.generated.resources.rest_between_sets
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.save_activity_failed
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.save_exercise_failed
import io.github.guluevruslan.bybb.ui.generated.resources.save_program_failed
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.generated.resources.settings_app
import io.github.guluevruslan.bybb.ui.generated.resources.settings_backup
import io.github.guluevruslan.bybb.ui.generated.resources.settings_data
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock_no_screen_lock
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_unit
import io.github.guluevruslan.bybb.ui.generated.resources.start_workout_failed
import io.github.guluevruslan.bybb.ui.generated.resources.summary_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.workout_cancelled
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_title
import io.github.guluevruslan.bybb.ui.components.AppSection
import io.github.guluevruslan.bybb.ui.components.BottomNavigation
import io.github.guluevruslan.bybb.ui.components.DEFAULT_QUICK_SECTIONS
import io.github.guluevruslan.bybb.ui.components.LocalBottomNavigation
import io.github.guluevruslan.bybb.ui.feedback.FEEDBACK_ADDRESS
import io.github.guluevruslan.bybb.ui.feedback.FEEDBACK_GITHUB_URL
import io.github.guluevruslan.bybb.ui.feedback.FeedbackActions
import io.github.guluevruslan.bybb.ui.feedback.FeedbackScreen
import io.github.guluevruslan.bybb.ui.feedback.NoFeedbackActions
import io.github.guluevruslan.bybb.ui.feedback.feedbackBody
import io.github.guluevruslan.bybb.ui.feedback.feedbackSubject
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.food.FoodCalendarHost
import io.github.guluevruslan.bybb.ui.food.FoodHost
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.foodActionsFor
import io.github.guluevruslan.bybb.ui.food.rememberCalendarKind
import io.github.guluevruslan.bybb.ui.home.HomeScreen
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.home.homeState
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.intake.IntakeCalendarHost
import io.github.guluevruslan.bybb.ui.intake.IntakeHost
import io.github.guluevruslan.bybb.ui.intake.IntakePage
import io.github.guluevruslan.bybb.ui.intake.IntakeSource
import io.github.guluevruslan.bybb.ui.menu.MenuHost
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemSheet
import io.github.guluevruslan.bybb.ui.item.catalogDetails
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.item.itemKind
import io.github.guluevruslan.bybb.ui.item.muscleGroupLabel
import io.github.guluevruslan.bybb.ui.item.newItemDraft
import io.github.guluevruslan.bybb.ui.item.toDraft
import io.github.guluevruslan.bybb.ui.item.toDraftOrUnknown
import io.github.guluevruslan.bybb.ui.item.toProgramItem
import io.github.guluevruslan.bybb.ui.item.withDraft
import io.github.guluevruslan.bybb.ui.item.withDrafts
import io.github.guluevruslan.bybb.ui.item.without
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogHeader
import io.github.guluevruslan.bybb.ui.log.LogScreen
import io.github.guluevruslan.bybb.ui.log.LogState
import io.github.guluevruslan.bybb.ui.log.LoggedSlotItem
import io.github.guluevruslan.bybb.ui.log.PrepSheet
import io.github.guluevruslan.bybb.ui.log.buildLogSlots
import io.github.guluevruslan.bybb.ui.log.effectiveSetsOf
import io.github.guluevruslan.bybb.ui.log.logLastText
import io.github.guluevruslan.bybb.ui.lock.LockActions
import io.github.guluevruslan.bybb.ui.lock.LockScreen
import io.github.guluevruslan.bybb.ui.lock.NoLockActions
import io.github.guluevruslan.bybb.ui.log.nextWorkingSetNumber
import io.github.guluevruslan.bybb.ui.log.showWarmUpButton
import io.github.guluevruslan.bybb.ui.past.EditPastScreen
import io.github.guluevruslan.bybb.ui.past.MinutesDraft
import io.github.guluevruslan.bybb.ui.past.PastTarget
import io.github.guluevruslan.bybb.ui.past.activityMinutes
import io.github.guluevruslan.bybb.ui.past.editPastState
import io.github.guluevruslan.bybb.ui.past.newPastDraft
import io.github.guluevruslan.bybb.ui.past.pastSheetState
import io.github.guluevruslan.bybb.ui.picker.PickerItem
import io.github.guluevruslan.bybb.ui.picker.PickerScreen
import io.github.guluevruslan.bybb.ui.picker.PickerState
import io.github.guluevruslan.bybb.ui.picker.pickerIds
import io.github.guluevruslan.bybb.ui.own.OwnExerciseScreen
import io.github.guluevruslan.bybb.ui.program.EditProgramScreen
import io.github.guluevruslan.bybb.ui.program.EditProgramState
import io.github.guluevruslan.bybb.ui.program.NewProgramItem
import io.github.guluevruslan.bybb.ui.program.NewProgramScreen
import io.github.guluevruslan.bybb.ui.program.NewProgramState
import io.github.guluevruslan.bybb.ui.program.ProgramScreen
import io.github.guluevruslan.bybb.ui.program.ProgramStart
import io.github.guluevruslan.bybb.ui.program.ProgramState
import io.github.guluevruslan.bybb.ui.program.countText
import io.github.guluevruslan.bybb.ui.program.scheduleText
import io.github.guluevruslan.bybb.ui.schedule.ReminderChoice
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleScreen
import io.github.guluevruslan.bybb.ui.schedule.toDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsAppScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsChoiceSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDataScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsExercisesScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsExtendSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsLockSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsNotificationsScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsPrepSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsRestSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsStepSheet
import io.github.guluevruslan.bybb.ui.settings.languageChoiceText
import io.github.guluevruslan.bybb.ui.settings.themeChoiceText
import io.github.guluevruslan.bybb.ui.settings.weightUnitChoiceText
import io.github.guluevruslan.bybb.ui.summary.SummaryScreen
import io.github.guluevruslan.bybb.ui.summary.summaryState
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.AskNotificationsSheet
import io.github.guluevruslan.bybb.ui.workout.EditWorkoutScreen
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import io.github.guluevruslan.bybb.ui.workout.RepeatWorkoutSheet
import io.github.guluevruslan.bybb.ui.workout.WorkoutScreen
import io.github.guluevruslan.bybb.ui.workout.editWorkoutState
import io.github.guluevruslan.bybb.ui.workout.setText
import io.github.guluevruslan.bybb.ui.workout.toItemDraft
import io.github.guluevruslan.bybb.ui.workout.workoutState
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

private const val MessageDurationNanos = 3_000_000_000L
private const val LayerSettleNanos = 250_000_000L
private const val NoteSaveNanos = 500_000_000L

private class PendingAdd(val draft: ItemDraft) {
    val result = CompletableDeferred<String?>()
    var itemId: String? = null
}

@Composable
fun BybbApp(
    state: AppState,
    programs: Flow<List<Program>>,
    ownExercises: Flow<List<CatalogExercise>>,
    workout: Flow<Workout?>,
    exerciseNotes: Flow<Map<String, String>>,
    actions: ProgramActions,
    createExercise: suspend (NewExercise) -> String,
    workoutActions: WorkoutActions,
    today: LocalDate,
    dark: Boolean,
    language: LanguageChoice = LanguageChoice.SYSTEM,
    notificationsEnabled: Boolean = false,
    onNotificationSettings: () -> Unit = {},
    onSystemNotificationSettings: () -> Unit = {},
    now: () -> Instant,
    onTimerGoal: () -> Unit = {},
    onKeepScreenOn: (Boolean) -> Unit = {},
    askNotifications: Boolean = false,
    onNotificationsAnswer: (Boolean) -> Unit = {},
    onEnableNotifications: () -> Unit = {},
    startProgramId: String? = null,
    onStartProgramHandled: () -> Unit = {},
    openIntakesDay: LocalDate? = null,
    onOpenIntakesHandled: () -> Unit = {},
    zone: TimeZone = TimeZone.currentSystemDefault(),
    finishedWorkout: (String) -> Flow<FinishedWorkout?> = { flowOf(null) },
    bestBefore: (String) -> Flow<Map<String, Int>> = { flowOf(emptyMap()) },
    bestSets: (String) -> Flow<List<BestSet>> = { flowOf(emptyList()) },
    history: Flow<List<HistoryWorkout>> = flowOf(emptyList()),
    settings: Flow<AppSettings> = flowOf(AppSettings()),
    notifications: Flow<NotificationSettings> = flowOf(NotificationSettings()),
    settingActions: SettingActions = NoSettingActions,
    bodyProfile: Flow<BodyProfile> = flowOf(BodyProfile()),
    bodyRecords: Flow<List<BodyRecord>> = flowOf(emptyList()),
    bodyActions: BodyActions = NoBodyActions,
    foodSource: FoodSource = FoodSource(),
    intakeSource: IntakeSource = IntakeSource(),
    backupActions: BackupActions = NoBackupActions,
    feedbackActions: FeedbackActions = NoFeedbackActions,
    lock: LockActions = NoLockActions,
) {
    var message by remember { mutableStateOf<String?>(null) }
    var messageToken by remember { mutableStateOf(0) }

    val showMessage: (String) -> Unit = { text ->
        message = text
        messageToken += 1
    }

    val navigation = remember(state) {
        BottomNavigation(
            quick = DEFAULT_QUICK_SECTIONS,
            onMenu = state::openMenu,
            onSection = { section ->
                when (section) {
                    AppSection.WORKOUTS -> state.goHome()
                    AppSection.FOOD -> {
                        if (state.screen != AppScreen.Home && state.screen != AppScreen.Menu) {
                            state.goHome()
                        }
                        state.openFood()
                    }
                    AppSection.CALENDAR -> state.openHistory()
                    AppSection.BODY -> {
                        if (state.screen != AppScreen.Menu) state.openMenu()
                        state.openBody()
                    }
                    AppSection.INTAKES -> {
                        if (state.screen != AppScreen.Home && state.screen != AppScreen.Menu) {
                            state.goHome()
                        }
                        state.openIntakes()
                    }
                }
            },
        )
    }
    // The settings may arrive after the first frame: until then the
    // standard values apply and nothing waits for them.
    val settingsState = remember(settings) { mutableStateOf(AppSettings()) }
    LaunchedEffect(settings) {
        settings.collect { settingsState.value = it }
    }
    val appSettings = settingsState.value
    val locked = lock.locked

    BybbTheme(dark = dark) {
        CompositionLocalProvider(
            LocalBottomNavigation provides navigation,
            LocalWeightUnit provides appSettings.weightUnit,
        ) {
        val colors = BybbTheme.colors
        val typography = BybbTheme.typography
        val weightUnit = LocalWeightUnit.current
        // Leaving the current screen closes the explanation sheet with it.
        val infoScreen = state.screen to state.food.screen
        var lastInfoScreen by remember { mutableStateOf(infoScreen) }
        LaunchedEffect(infoScreen) {
            if (lastInfoScreen != infoScreen) {
                lastInfoScreen = infoScreen
                state.closeInfo()
            }
        }
        val saveFailed = stringResource(Res.string.save_program_failed)
        val saveChangesFailed = stringResource(Res.string.save_changes_failed)
        val saveExerciseFailed = stringResource(Res.string.save_exercise_failed)
        val saveActivityFailed = stringResource(Res.string.save_activity_failed)
        val enterNumber = stringResource(Res.string.body_enter_number)
        val checkMarked = stringResource(Res.string.body_check_marked)
        val measurementSaved = stringResource(Res.string.body_saved)
        val measurementDeleted = stringResource(Res.string.body_measurement_deleted)
        val measureNumberNeeded = stringResource(Res.string.body_value_number)
        val measureNumberInvalid = stringResource(Res.string.body_value_check)
        val exerciseHasSets = stringResource(Res.string.exercise_has_sets)
        val startFailed = stringResource(Res.string.start_workout_failed)
        val dailyLimitReached = stringResource(Res.string.daily_workout_limit)
        val workoutCancelled = stringResource(Res.string.workout_cancelled)
        val titleWorkouts = stringResource(Res.string.title_workouts)
        val feedbackNoMail = stringResource(Res.string.feedback_no_mail)
        val feedbackLinkFailed = stringResource(Res.string.feedback_link_failed)
        val feedbackCopied = stringResource(Res.string.feedback_copied)
        val lockNoScreenLock = stringResource(Res.string.settings_lock_no_screen_lock)
        val localeLanguage = Locale.current.language
        val separator = stringResource(Res.string.decimal_separator).first()
        val backupMessages = BackupMessages(
            saved = stringResource(Res.string.backup_saved),
            saveFailed = stringResource(Res.string.backup_save_failed),
            damaged = stringResource(Res.string.backup_damaged),
            tooNew = stringResource(Res.string.backup_too_new),
            restored = stringResource(Res.string.backup_restored),
        )

        val saveableStates = rememberSaveableStateHolder()
        val screenPaths = state.screenPaths
        val screenKey = screenPaths.last()
        var knownPaths by rememberSaveable { mutableStateOf(emptyList<String>()) }
        SideEffect {
            val keep = screenPaths.toSet()
            val stale = knownPaths.filterNot { it in keep }
            if (stale.isNotEmpty()) {
                stale.forEach(saveableStates::removeState)
                knownPaths = knownPaths.filter { it in keep }
            }
            if (screenPaths.any { it !in knownPaths }) {
                knownPaths = (knownPaths + screenPaths).distinct()
            }
        }

        val foodActions = remember(foodSource) { foodActionsFor(foodSource) }
        val calendarKindController = rememberCalendarKind(foodSource, showMessage)
        LaunchedEffect(foodSource, today) {
            try {
                foodActions.freezePastDays()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                showMessage(saveChangesFailed)
            }
        }

        LaunchedEffect(messageToken) {
            if (message != null) {
                var start: Long? = null
                while (true) {
                    val now = withFrameNanos { it }
                    if (start == null) start = now
                    if (now - start >= MessageDurationNanos) {
                        message = null
                        break
                    }
                }
            }
        }

        val layer = listOf<Any?>(
            state.screen,
            state.programId,
            state.menu,
            state.sheet?.exerciseId,
            state.restSheet,
            state.colorSheet,
            state.pictureOpen,
            state.scheduleSheet,
            state.cardId,
            state.ownId,
            state.log?.itemId,
            state.activityItemId,
            state.prepDraft != null,
            state.notificationsSheet,
            state.summaryNoteOpen,
            state.pastEdit?.target,
            state.cardNoteOpen,
            state.settingsDraft.sheet,
            state.settingsDraft.wheel,
            state.settingsAppSheet,
            state.bodySheet.sheet,
            state.bodyEntry?.calendarOpen,
            state.bodyEntry?.ask,
            state.bodyMetric,
            state.bodyMeasure != null,
            state.bodyMeasure?.calendarOpen,
            state.food.screen,
            state.food.mealSheetOpen,
            state.food.normUi.editor?.scheduleSheet,
            state.food.normUi.editor?.deleteAsk,
            state.food.normUi.editor?.unsavedAsk,
            state.food.normUi.mealEditor?.deleteAsk,
            state.food.normUi.mealEditor?.unsavedAsk,
            state.intake.sheet?.itemId,
            state.intake.sheet?.timeOpen,
            state.backup.sheet,
            state.info,
        )
        var settledLayer by remember { mutableStateOf(layer) }
        val blocked = settledLayer != layer
        LaunchedEffect(layer) {
            var start: Long? = null
            while (true) {
                val now = withFrameNanos { it }
                if (start == null) start = now
                if (now - start >= LayerSettleNanos) {
                    settledLayer = layer
                    break
                }
            }
        }

        val programsState = remember(programs) { mutableStateOf<List<Program>?>(null) }
        LaunchedEffect(programs) {
            programs.collect { programsState.value = it }
        }
        val programList = programsState.value

        val ownState = remember(ownExercises) { mutableStateOf<List<CatalogExercise>?>(null) }
        LaunchedEffect(ownExercises) {
            ownExercises.collect { ownState.value = it }
        }
        val ownList = ownState.value
        val library = remember(ownList) { ownList?.let { ExerciseLibrary(it) } }

        val workoutLoaded = remember(workout) { mutableStateOf(false) }
        val workoutValue = remember(workout) { mutableStateOf<Workout?>(null) }
        val lastWorkout = remember { mutableStateOf<Workout?>(null) }
        LaunchedEffect(workout) {
            workout.collect {
                if (it != null) lastWorkout.value = it
                workoutValue.value = it
                workoutLoaded.value = true
            }
        }
        val workoutReady = workoutLoaded.value
        val currentWorkout = workoutValue.value

        val notificationConfirmedState = remember(notifications) {
            mutableStateOf(NotificationSettings())
        }
        val notificationShownState = remember(notifications) {
            mutableStateOf(NotificationSettings())
        }
        LaunchedEffect(notifications) {
            notifications.collect {
                notificationConfirmedState.value = it
                notificationShownState.value = it
            }
        }
        val shownNotifications = notificationShownState.value

        val bodyProfileState = remember(bodyProfile) { mutableStateOf(BodyProfile()) }
        LaunchedEffect(bodyProfile) {
            bodyProfile.collect { bodyProfileState.value = it }
        }
        val bodyRecordsState = remember(bodyRecords) { mutableStateOf<List<BodyRecord>>(emptyList()) }
        LaunchedEffect(bodyRecords) {
            bodyRecords.collect { bodyRecordsState.value = it }
        }

        // While finish() is in flight the running workout may leave the flow
        // before the summary opens: keep showing the last known workout and do
        // not leave it just because the workout is gone.
        var finishingWorkout by remember { mutableStateOf(false) }
        var finishingWorkoutId by remember { mutableStateOf<String?>(null) }

        val summaryId = state.summaryWorkoutId
        val summaryLoaded = remember(summaryId) { mutableStateOf(false) }
        val summaryValue = remember(summaryId) { mutableStateOf<FinishedWorkout?>(null) }
        val lastSummary = remember(summaryId) { mutableStateOf<FinishedWorkout?>(null) }
        LaunchedEffect(summaryId, finishedWorkout) {
            val id = summaryId ?: return@LaunchedEffect
            finishedWorkout(id).collect {
                if (it != null) lastSummary.value = it
                summaryValue.value = it
                summaryLoaded.value = true
            }
        }
        val summaryBest = remember(summaryId) { mutableStateOf<Map<String, Int>?>(null) }
        LaunchedEffect(summaryId, bestBefore) {
            val id = summaryId ?: return@LaunchedEffect
            bestBefore(id).collect { summaryBest.value = it }
        }

        val historyLoaded = remember(history) { CompletableDeferred<Unit>() }
        val historyFlowState = remember(history) { mutableStateOf<List<HistoryWorkout>?>(null) }
        LaunchedEffect(history) {
            history.collect {
                historyFlowState.value = it
                historyLoaded.complete(Unit)
            }
        }
        // A deleted workout is hidden from History until the history flow drops it,
        // so it cannot flash back between the deletion and the new list.
        val deletedWorkouts = remember { mutableStateMapOf<String, Boolean>() }
        LaunchedEffect(historyFlowState.value) {
            val ids = historyFlowState.value?.map { it.id }?.toSet() ?: return@LaunchedEffect
            deletedWorkouts.keys.filterNot { it in ids }.forEach(deletedWorkouts::remove)
        }

        val repeatId = state.repeatProgramId
        val repeatProgram = repeatId?.let { id -> programList?.firstOrNull { it.id == id } }
        val todayHistory = historyFlowState.value?.let { list ->
            workoutsToday(list, today, deletedWorkouts.keys)
        }
        val repeatWorkout = repeatId?.let { id ->
            historyFlowState.value?.let { list ->
                latestWorkoutToday(list, today, id, deletedWorkouts.keys)
            }
        }
        LaunchedEffect(repeatId, programList, todayHistory) {
            if (repeatId == null) return@LaunchedEffect
            if (programList != null && programList.none { it.id == repeatId }) {
                state.closeRepeatWorkout()
                return@LaunchedEffect
            }
            if (programList == null || todayHistory == null) return@LaunchedEffect
            if (todayHistory.none { it.programId == repeatId }) state.closeRepeatWorkout()
        }

        val workoutNotificationsContext = state.screen == AppScreen.Workout &&
            state.menu == ProgramMenu.NONE &&
            currentWorkout != null &&
            currentWorkout.id == state.workoutId
        val workoutQuestionNeeded = askNotifications && !state.notificationsAnswered &&
            currentWorkout?.notifyDuring != false &&
            (!shownNotifications.workouts || !notificationsEnabled)
        LaunchedEffect(
            workoutNotificationsContext,
            workoutQuestionNeeded,
            state.notificationsReason,
        ) {
            when {
                state.notificationsReason == NotificationAsk.WORKOUT &&
                    (!workoutNotificationsContext || !workoutQuestionNeeded) ->
                    state.hideNotifications()
                workoutNotificationsContext && workoutQuestionNeeded ->
                    state.showNotifications(NotificationAsk.WORKOUT)
            }
        }
        val currentOnOpenIntakesHandled by rememberUpdatedState(onOpenIntakesHandled)
        LaunchedEffect(openIntakesDay, locked) {
            if (locked) return@LaunchedEffect
            val day = openIntakesDay ?: return@LaunchedEffect
            state.openIntakes(day)
            currentOnOpenIntakesHandled()
        }

        val activeTimers = currentWorkout?.items.orEmpty().mapNotNull { item ->
            item.timer?.let { item.id to it }
        }
        for ((timerItemId, timer) in activeTimers) {
            key(timerItemId, timer) {
                TimerGoalEffect(timer = timer, now = now, onTimerGoal = onTimerGoal)
            }
        }

        val activeActivityGoals = currentWorkout?.items.orEmpty().mapNotNull { item ->
            val planned = item.plannedMinutes ?: return@mapNotNull null
            val timer = item.activity
            if (!timer.isRunning) return@mapNotNull null
            Triple(item.id, timer, planned)
        }
        for ((activityItemId, timer, planned) in activeActivityGoals) {
            key("activity", activityItemId, timer, planned) {
                ActivityGoalEffect(
                    timer = timer,
                    plannedSeconds = planned * 60,
                    now = now,
                    onTimerGoal = onTimerGoal,
                )
            }
        }

        val notesState = remember(exerciseNotes) { mutableStateOf<Map<String, String>>(emptyMap()) }
        LaunchedEffect(exerciseNotes) {
            exerciseNotes.collect { notesState.value = it }
        }
        val exerciseNotesValue = notesState.value

        // Sets logged or corrected in this session but not delivered by the
        // workout flow yet: new sets are added, corrected sets override the
        // delivered ones until the flow carries the same values.
        val pendingSets = remember { mutableStateMapOf<String, List<WorkoutSet>>() }
        val hiddenSets = remember { mutableStateMapOf<String, Boolean>() }
        val pendingAdds = remember(currentWorkout?.id) { mutableStateMapOf<String, PendingAdd>() }
        val pendingRemoves = remember(currentWorkout?.id) { mutableStateMapOf<String, Boolean>() }
        LaunchedEffect(currentWorkout) {
            val running = currentWorkout
            if (running == null) {
                pendingSets.clear()
                hiddenSets.clear()
                pendingAdds.clear()
                pendingRemoves.clear()
            } else {
                val itemIds = running.items.map { it.id }.toSet()
                pendingSets.keys.filterNot { it in itemIds }.forEach(pendingSets::remove)
                pendingAdds.keys.toList().forEach { exerciseId ->
                    val add = pendingAdds[exerciseId] ?: return@forEach
                    val id = add.itemId
                    if (add.result.isCompleted && id != null && id in itemIds) {
                        pendingAdds.remove(exerciseId)
                    }
                }
                val exerciseIds = running.items.map { it.exerciseId }.toSet()
                pendingRemoves.keys.toList().forEach { exerciseId ->
                    if (exerciseId !in exerciseIds) pendingRemoves.remove(exerciseId)
                }
                val deliveredIds = running.items
                    .flatMap { item -> item.sets.map { it.id } }
                    .toSet()
                hiddenSets.keys.filterNot { it in deliveredIds }.forEach(hiddenSets::remove)
                val present = running.items.associate { item ->
                    item.id to item.sets.associateBy { it.id }
                }
                pendingSets.keys.toList().forEach { itemId ->
                    val delivered = present[itemId].orEmpty()
                    val left = pendingSets[itemId].orEmpty().filterNot { pending ->
                        val set = delivered[pending.id]
                        set != null && set.values == pending.values && set.warmUp == pending.warmUp
                    }
                    if (left.isEmpty()) pendingSets.remove(itemId) else pendingSets[itemId] = left
                }
            }
        }
        val logWorkoutItem = state.log?.let { draft ->
            currentWorkout
                ?.takeIf { it.id == state.workoutId }
                ?.items
                ?.firstOrNull { it.id == draft.itemId }
        }
        val logExerciseId = logWorkoutItem?.exerciseId
        val logToken = state.logId
        val keepScreenOn = state.screen == AppScreen.Log && logWorkoutItem?.timer != null
        val currentKeepScreenOn by rememberUpdatedState(onKeepScreenOn)
        var screenOn by remember { mutableStateOf(false) }
        LaunchedEffect(keepScreenOn) {
            if (screenOn != keepScreenOn) {
                screenOn = keepScreenOn
                currentKeepScreenOn(keepScreenOn)
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                if (screenOn) currentKeepScreenOn(false)
            }
        }

        var stopDirty by remember(logToken) { mutableStateOf(false) }
        var stopDraft by remember(logToken) { mutableStateOf<LogDraft?>(null) }
        var noteText by remember(logToken) {
            mutableStateOf(logExerciseId?.let { exerciseNotesValue[it] } ?: "")
        }
        var noteDirty by remember(logToken) { mutableStateOf(false) }
        var noteEdited by remember(logToken) { mutableStateOf(false) }
        var lastNoteScreen by remember(logToken) { mutableStateOf(state.screen) }
        LaunchedEffect(state.screen, logToken) {
            if (lastNoteScreen == AppScreen.Card && state.screen == AppScreen.Log) {
                // Back from the card: drop the draft flags of the set screen so it
                // shows the note from the card and does not write its old text again.
                noteEdited = false
                noteDirty = false
                noteText = logExerciseId?.let { exerciseNotesValue[it] } ?: ""
            }
            lastNoteScreen = state.screen
        }
        LaunchedEffect(logToken, logExerciseId, exerciseNotesValue, noteEdited) {
            if (!noteEdited && logExerciseId != null) {
                noteText = exerciseNotesValue[logExerciseId] ?: ""
            }
        }

        var pendingWorkoutId by remember { mutableStateOf<String?>(null) }
        var pendingWorkoutSeen by remember { mutableStateOf(false) }
        val markWorkoutPending: (String) -> Unit = { id ->
            pendingWorkoutId = id
            pendingWorkoutSeen = false
        }

        var pendingId by remember { mutableStateOf<String?>(null) }
        var pendingSeen by remember { mutableStateOf(false) }

        val markPending: (String) -> Unit = { id ->
            pendingId = id
            pendingSeen = false
        }

        val programId = state.programId
        val program = programId?.let { id -> programList?.firstOrNull { it.id == id } }

        // While the program list is late, a card or picker can still show "Add" for an
        // exercise that was just added; reopening its sheet must keep the saved values.
        val pendingDrafts = remember { mutableStateMapOf<String, ItemDraft>() }
        LaunchedEffect(programList, programId) {
            val items = program?.items
            if (programId == null || items == null) {
                pendingDrafts.clear()
            } else {
                pendingDrafts.keys.toList().forEach { exerciseId ->
                    if (items.any { it.exerciseId == exerciseId }) {
                        pendingDrafts.remove(exerciseId)
                    }
                }
            }
        }

        LaunchedEffect(programList, programId, pendingId) {
            if (programId == null) {
                if (pendingId != null) {
                    pendingId = null
                    pendingSeen = false
                }
                return@LaunchedEffect
            }
            val found = programList?.any { it.id == programId } == true
            if (found) {
                if (pendingId == programId) {
                    pendingSeen = true
                } else if (pendingId != null) {
                    pendingId = null
                    pendingSeen = false
                }
                return@LaunchedEffect
            }
            if (programList == null) return@LaunchedEffect
            if (pendingId == programId && !pendingSeen) return@LaunchedEffect
            state.leaveProgram(programId)
            if (pendingId == programId) {
                pendingId = null
                pendingSeen = false
            }
        }

        val openWorkoutId = state.workoutId
        LaunchedEffect(workoutReady, currentWorkout, openWorkoutId, pendingWorkoutId, finishingWorkoutId) {
            if (openWorkoutId == null) {
                if (pendingWorkoutId != null) {
                    pendingWorkoutId = null
                    pendingWorkoutSeen = false
                }
                return@LaunchedEffect
            }
            val found = currentWorkout?.id == openWorkoutId
            if (found) {
                if (pendingWorkoutId == openWorkoutId) {
                    pendingWorkoutSeen = true
                } else if (pendingWorkoutId != null) {
                    pendingWorkoutId = null
                    pendingWorkoutSeen = false
                }
                return@LaunchedEffect
            }
            if (!workoutReady) return@LaunchedEffect
            if (finishingWorkoutId == openWorkoutId) return@LaunchedEffect
            if (pendingWorkoutId == openWorkoutId && !pendingWorkoutSeen) return@LaunchedEffect
            state.leaveWorkout(openWorkoutId)
            if (pendingWorkoutId == openWorkoutId) {
                pendingWorkoutId = null
                pendingWorkoutSeen = false
            }
        }

        LaunchedEffect(
            state.screen,
            summaryId,
            summaryLoaded.value,
            summaryValue.value,
        ) {
            if (summaryId == null) return@LaunchedEffect
            if (!summaryLoaded.value) return@LaunchedEffect
            val missing = summaryValue.value?.id != summaryId
            when {
                !missing -> Unit
                state.screen == AppScreen.Summary -> state.leaveSummary()
                state.inPastEditFlow -> state.leavePastEdit()
            }
        }

        LaunchedEffect(
            state.screen,
            state.activityItemId,
            state.workoutId,
            workoutReady,
            currentWorkout,
            library,
        ) {
            if (state.screen != AppScreen.Activity) return@LaunchedEffect
            val itemId = state.activityItemId ?: return@LaunchedEffect
            val running = currentWorkout ?: return@LaunchedEffect
            if (!workoutReady || running.id != state.workoutId) return@LaunchedEffect
            val loaded = library ?: return@LaunchedEffect
            val item = running.items.firstOrNull { it.id == itemId }
            val entry = item?.let { loaded.byId(it.exerciseId) }
            if (item == null || entry == null || entry.section != CatalogSection.ACTIVITY) {
                state.closeActivity()
            }
        }

        val scope = rememberCoroutineScope()
        val backupShowMessage by rememberUpdatedState(showMessage)
        val backupWorkoutRunning by rememberUpdatedState(currentWorkout != null)
        val backupFlow = remember(state, backupActions, backupMessages, today) {
            BackupFlow(
                state = state,
                actions = backupActions,
                messages = backupMessages,
                showMessage = { text -> backupShowMessage(text) },
                today = { today },
                workoutRunning = { backupWorkoutRunning },
            )
        }
        val backupMessagesNow by rememberUpdatedState(backupMessages)
        LaunchedEffect(backupActions) {
            backupActions.orphans.collect { orphan ->
                when (orphan) {
                    BackupOrphan.SaveFailed -> {
                        backupShowMessage(backupMessagesNow.saveFailed)
                    }
                    is BackupOrphan.PickResult -> backupFlow.resumePick(orphan.result)
                }
            }
        }
        val backupDiscardToken = state.backup.discardToken
        LaunchedEffect(backupDiscardToken) {
            while (state.backup.discardQueue.isNotEmpty()) {
                val handle = state.backup.discardQueue.removeAt(0)
                try {
                    backupActions.discard(handle)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // The private snapshot folder is cleaned up on the next run.
                }
            }
        }
        val focusManager = LocalFocusManager.current
        LaunchedEffect(locked) {
            if (locked) focusManager.clearFocus(force = true)
        }
        var creating by remember { mutableStateOf(false) }
        var creatingOwn by remember { mutableStateOf(false) }
        var savingEdit by remember { mutableStateOf(false) }
        var savingSchedule by remember { mutableStateOf(false) }
        var startingWorkout by remember { mutableStateOf(false) }
        var logBusy by remember { mutableStateOf(false) }
        var activityLogBusy by remember { mutableStateOf(false) }
        var restBusy by remember { mutableStateOf(false) }
        var deletingSummary by remember { mutableStateOf(false) }
        var settingsBusy by remember { mutableStateOf(false) }
        var notificationsBusy by remember { mutableStateOf(false) }
        var intervalPending by remember { mutableStateOf<Int?>(null) }
        var intervalRunning by remember { mutableStateOf(false) }
        var bodyBusy by remember { mutableStateOf(false) }
        val writes = remember { Mutex() }

        // The draft and the exercise id survive the card itself: when the card
        // disappears with its note sheet open, the draft is still saved once.
        var cardNoteWasOpen by remember { mutableStateOf(false) }
        var cardNoteSaveId by remember { mutableStateOf<String?>(null) }
        var cardNoteSaveText by remember { mutableStateOf("") }
        LaunchedEffect(state.cardNoteOpen, state.cardNoteDraft, state.cardNoteExerciseId) {
            if (state.cardNoteOpen) {
                val id = state.cardNoteExerciseId ?: return@LaunchedEffect
                cardNoteWasOpen = true
                cardNoteSaveId = id
                cardNoteSaveText = state.cardNoteDraft
            }
        }
        LaunchedEffect(state.cardNoteOpen) {
            if (!state.cardNoteOpen && cardNoteWasOpen) {
                cardNoteWasOpen = false
                val id = cardNoteSaveId
                val draft = cardNoteSaveText.trim()
                cardNoteSaveId = null
                cardNoteSaveText = ""
                if (id != null && draft != exerciseNotesValue[id].orEmpty()) {
                    scope.launch {
                        try {
                            writes.withLock {
                                withContext(NonCancellable) {
                                    workoutActions.setExerciseNote(id, draft)
                                }
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            showMessage(saveChangesFailed)
                        }
                    }
                }
            }
        }

        fun writeSetting(write: suspend () -> Unit, close: () -> Unit) {
            if (settingsBusy) return
            settingsBusy = true
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            write()
                        }
                    }
                    close()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    settingsBusy = false
                }
            }
        }

        fun changeLock(next: AppLockChoice) {
            if (settingsBusy) return
            settingsBusy = true
            scope.launch {
                try {
                    val changed = lock.change(next)
                    if (changed) state.closeSettingsAppSheet()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    settingsBusy = false
                }
            }
        }

        fun writeNotification(next: NotificationSettings, write: suspend () -> Unit) {
            if (notificationsBusy) return
            notificationsBusy = true
            notificationShownState.value = next
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            write()
                        }
                    }
                } catch (error: CancellationException) {
                    notificationShownState.value = notificationConfirmedState.value
                    throw error
                } catch (_: Exception) {
                    notificationShownState.value = notificationConfirmedState.value
                    showMessage(saveChangesFailed)
                } finally {
                    notificationsBusy = false
                }
            }
        }

        suspend fun writeNotificationDiff(
            before: NotificationSettings,
            next: NotificationSettings,
        ) {
            if (before.workouts != next.workouts) {
                settingActions.setNotifyWorkouts(next.workouts)
            }
            if (before.workoutReminders != next.workoutReminders) {
                settingActions.setNotifyWorkoutReminders(next.workoutReminders)
            }
            if (before.duringWorkout != next.duringWorkout) {
                settingActions.setNotifyDuringWorkout(next.duringWorkout)
            }
            if (before.intakes != next.intakes) {
                settingActions.setNotifyIntakes(next.intakes)
            }
            if (before.takeOn != next.takeOn) {
                settingActions.setIntakeRemindersOn(next.takeOn)
            }
            if (before.course != next.course) {
                settingActions.setCourseNoticesOn(next.course)
            }
            if (before.mode != next.mode) {
                settingActions.setIntakeReminderMode(next.mode)
            }
        }

        fun notificationsChange(next: NotificationSettings) {
            val before = notificationShownState.value
            if (next == before) return
            writeNotification(next) { writeNotificationDiff(before, next) }
        }

        val pendingNotificationsAnswer = state.notificationsAnswer
        val pendingNotificationsReason = state.notificationsReason
        val currentOnNotificationsAnswer by rememberUpdatedState(onNotificationsAnswer)
        val currentOnEnableNotifications by rememberUpdatedState(onEnableNotifications)
        LaunchedEffect(pendingNotificationsAnswer, pendingNotificationsReason) {
            val answer = pendingNotificationsAnswer ?: return@LaunchedEffect
            val reason = pendingNotificationsReason ?: NotificationAsk.WORKOUT
            state.consumeNotificationsAnswer()
            if (!answer) {
                if (reason == NotificationAsk.WORKOUT) currentOnNotificationsAnswer(false)
                return@LaunchedEffect
            }
            notificationsBusy = true
            scope.launch {
                try {
                    writes.withLock {
                        val before = notificationConfirmedState.value
                        val next = when (reason) {
                            NotificationAsk.INTAKE ->
                                before.withKind(NotificationKind.TIME_TO_TAKE, true)
                            NotificationAsk.PROGRAM ->
                                before.withKind(NotificationKind.WORKOUT_REMINDERS, true)
                            NotificationAsk.WORKOUT -> before
                                .withGroup(NotificationGroup.WORKOUTS, true)
                                .withKind(NotificationKind.WORKOUT_REMINDERS, true)
                                .withKind(NotificationKind.DURING_WORKOUT, true)
                            NotificationAsk.DURING_WORKOUT ->
                                before.withKind(NotificationKind.DURING_WORKOUT, true)
                        }
                        if (next != before) {
                            notificationShownState.value = next
                            withContext(NonCancellable) {
                                writeNotificationDiff(before, next)
                            }
                        }
                    }
                    if (reason == NotificationAsk.WORKOUT) currentOnNotificationsAnswer(true)
                    else currentOnEnableNotifications()
                } catch (error: CancellationException) {
                    notificationShownState.value = notificationConfirmedState.value
                    throw error
                } catch (_: Exception) {
                    notificationShownState.value = notificationConfirmedState.value
                    showMessage(saveChangesFailed)
                } finally {
                    notificationsBusy = false
                }
            }
        }

        fun askForIntakeNotifications() {
            if (!shownNotifications.takeOnEffective || !notificationsEnabled) {
                state.showNotifications(NotificationAsk.INTAKE)
            }
        }

        fun askForScheduleNotifications() {
            if (!shownNotifications.workoutRemindersOn || !notificationsEnabled) {
                state.showNotifications(NotificationAsk.PROGRAM)
            }
        }

        fun changeNotifyDuring(value: Boolean) {
            state.notifyDuring = value
            if (value && (!shownNotifications.duringWorkoutOn || !notificationsEnabled)) {
                state.showNotifications(NotificationAsk.DURING_WORKOUT)
            }
        }

        fun changeScheduleDraft(next: ScheduleDraft) {
            val before = state.scheduleEdit.reminder
            state.scheduleEdit = next
            if (before == ReminderChoice.OFF && next.reminder != ReminderChoice.OFF) {
                askForScheduleNotifications()
            }
        }

        fun queueNotificationInterval(minutes: Int) {
            notificationShownState.value =
                notificationShownState.value.copy(mode = ReminderMode.Repeat(minutes))
            intervalPending = minutes
            if (intervalRunning) return
            intervalRunning = true
            scope.launch {
                try {
                    while (true) {
                        var start: Long? = null
                        var elapsed = false
                        while (!elapsed) {
                            val frame = withFrameNanos { it }
                            if (start == null) start = frame
                            if (frame - start >= 300_000_000L) elapsed = true
                        }
                        val next = intervalPending ?: break
                        intervalPending = null
                        try {
                            writes.withLock {
                                withContext(NonCancellable) {
                                    settingActions.setIntakeReminderMode(
                                        ReminderMode.Repeat(next),
                                    )
                                }
                            }
                        } catch (error: CancellationException) {
                            notificationShownState.value = notificationConfirmedState.value
                            throw error
                        } catch (_: Exception) {
                            notificationShownState.value = notificationConfirmedState.value
                            intervalPending = null
                            showMessage(saveChangesFailed)
                            break
                        }
                        if (intervalPending == null) break
                    }
                } finally {
                    intervalRunning = false
                }
            }
        }

        fun saveBodyEntry(draft: BodyEntryDraft) {
            if (bodyBusy) return
            if (bodyEntryHasErrors(draft, weightUnit)) {
                showMessage(checkMarked)
                return
            }
            val values = bodyEntrySaveValues(draft, weightUnit)
            if (values.isEmpty()) {
                showMessage(enterNumber)
                return
            }
            bodyBusy = true
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            bodyActions.save(draft.day, values, today)
                        }
                    }
                    if (state.screen == AppScreen.BodyEntry && state.bodyEntry != null) {
                        state.closeBodyEntry()
                    }
                    showMessage(measurementSaved)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    bodyBusy = false
                }
            }
        }

        fun saveBodyMeasure(draft: BodyMeasureDraft) {
            if (bodyBusy) return
            if (bodyMeasureFilledTexts(draft).isEmpty()) {
                showMessage(measureNumberNeeded)
                return
            }
            if (bodyMeasureHasErrors(draft, weightUnit)) {
                showMessage(measureNumberInvalid)
                return
            }
            val values = bodyMeasureSaveValues(draft, weightUnit)
            if (values.isEmpty()) {
                showMessage(measureNumberInvalid)
                return
            }
            bodyBusy = true
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            bodyActions.save(draft.day, values, today)
                        }
                    }
                    val current = state.bodyMeasure
                    if (
                        current != null &&
                        current.metric == draft.metric &&
                        current.editing == draft.editing &&
                        current.day == draft.day
                    ) {
                        state.closeBodyMeasure()
                    }
                    showMessage(measurementSaved)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    bodyBusy = false
                }
            }
        }

        fun deleteBodyMeasure(draft: BodyMeasureDraft) {
            if (bodyBusy) return
            if (!draft.editing) return
            val metric = draft.metric
            val day = draft.day
            bodyBusy = true
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            bodyActions.delete(metric, day)
                        }
                    }
                    val current = state.bodyMeasure
                    if (
                        current != null &&
                        current.metric == metric &&
                        current.editing &&
                        current.day == day
                    ) {
                        state.closeBodyMeasure()
                    }
                    val pageMetric = state.bodyMetric
                    if (state.screen == AppScreen.BodyMetric && pageMetric != null) {
                        val remaining = bodyRecordsState.value.filterNot {
                            it.metric == metric && it.day == day
                        }
                        if (!bodyMetricHasRecords(remaining, pageMetric)) {
                            state.closeBodyMetric()
                        }
                    }
                    showMessage(measurementDeleted)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    bodyBusy = false
                }
            }
        }

        fun workoutSelectedIds(workout: Workout): Set<String> =
            (workout.items.map { it.exerciseId } + pendingAdds.keys).toSet() - pendingRemoves.keys

        fun addWorkoutItem(draft: ItemDraft) {
            val workoutId = state.workoutId ?: return
            val exerciseId = draft.exerciseId
            val pending = PendingAdd(draft)
            pendingAdds[exerciseId] = pending
            pendingRemoves.remove(exerciseId)
            val item = draft.toProgramItem()
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    val id = writes.withLock {
                        val id = withContext(NonCancellable) {
                            workoutActions.addItem(
                                workoutId = workoutId,
                                exerciseId = exerciseId,
                                restSeconds = item.restSeconds,
                                weightStepGrams = item.weightStepGrams,
                                prepSeconds = item.prepSeconds,
                                plannedMinutes = item.plannedMinutes,
                            )
                        }
                        pending.itemId = id
                        id
                    }
                    pending.result.complete(id)
                    val delivered = workoutValue.value
                        ?.takeIf { it.id == workoutId }
                        ?.items
                        ?.any { it.id == id } == true
                    if (delivered && pendingAdds[exerciseId] === pending) {
                        pendingAdds.remove(exerciseId)
                    }
                } catch (error: CancellationException) {
                    pending.result.complete(null)
                    if (pendingAdds[exerciseId] === pending) pendingAdds.remove(exerciseId)
                    throw error
                } catch (_: Exception) {
                    pending.result.complete(null)
                    if (pendingAdds[exerciseId] === pending) pendingAdds.remove(exerciseId)
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun removeWorkoutExercise(exerciseId: String) {
            val workout = currentWorkout?.takeIf { it.id == state.workoutId } ?: return
            val item = workout.items.firstOrNull { it.exerciseId == exerciseId }
            val pending = pendingAdds[exerciseId]
            if (item == null && pending == null) return
            if (item != null) {
                val sets = effectiveSetsOf(item, pendingSets[item.id].orEmpty(), emptySet())
                if (sets.isNotEmpty()) {
                    showMessage(exerciseHasSets)
                    return
                }
            }
            pendingRemoves[exerciseId] = true
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    var removedPending = false
                    writes.withLock {
                        val itemId = item?.id ?: pending?.itemId
                        if (itemId != null) {
                            withContext(NonCancellable) {
                                workoutActions.removeItem(itemId)
                            }
                            if (item == null) removedPending = true
                        }
                    }
                    if (removedPending && pending != null) {
                        if (pendingAdds[exerciseId] === pending) pendingAdds.remove(exerciseId)
                    } else if (item == null) {
                        pendingRemoves.remove(exerciseId)
                    }
                } catch (error: CancellationException) {
                    pendingRemoves.remove(exerciseId)
                    throw error
                } catch (_: Exception) {
                    pendingRemoves.remove(exerciseId)
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun launchStart(programId: String, checkDay: Boolean) {
            if (!startingWorkout) {
                startingWorkout = true
                scope.launch {
                    try {
                        if (checkDay) {
                            val running = workoutValue.value
                            if (running != null) {
                                state.openWorkout(running.id)
                                return@launch
                            }
                            historyLoaded.await()
                            val loaded = historyFlowState.value.orEmpty()
                            val deleted = deletedWorkouts.keys.toSet()
                            when (startWorkoutDecision(loaded, today, programId, deleted)) {
                                StartWorkoutDecision.LIMIT_REACHED -> {
                                    showMessage(dailyLimitReached)
                                    return@launch
                                }
                                StartWorkoutDecision.REPEAT_PROGRAM -> {
                                    state.showRepeatWorkout(programId)
                                    return@launch
                                }
                                StartWorkoutDecision.START -> Unit
                            }
                        }
                        val newId = workoutActions.start(programId)
                        state.openWorkout(newId)
                        markWorkoutPending(newId)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        showMessage(startFailed)
                    } finally {
                        startingWorkout = false
                    }
                }
            }
        }

        fun startWorkout(programId: String) {
            launchStart(programId, checkDay = true)
        }

        fun startAnotherWorkout(programId: String) {
            launchStart(programId, checkDay = false)
        }

        val currentOnStartProgramHandled by rememberUpdatedState(onStartProgramHandled)
        LaunchedEffect(startProgramId, workoutReady, locked) {
            if (locked) return@LaunchedEffect
            if (startProgramId == null) {
                if (state.handledStartId != null) state.clearStartHandled()
                return@LaunchedEffect
            }
            if (state.handledStartId == startProgramId) return@LaunchedEffect
            if (!workoutReady) return@LaunchedEffect
            state.markStartHandled(startProgramId)
            val running = workoutValue.value
            if (running != null) {
                state.openWorkout(running.id)
                state.closeMenu()
                state.hideNotifications()
            } else {
                state.goHome()
                startWorkout(startProgramId)
            }
            currentOnStartProgramHandled()
        }

        fun changeItems(change: (List<ProgramItem>) -> List<ProgramItem>) {
            val id = state.programId ?: return
            scope.launch {
                try {
                    writes.withLock {
                        actions.changeItems(id, change)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun removeItem(exerciseId: String) {
            changeItems { it.without(exerciseId) }
        }

        // Cancels the workout under the writes mutex. When guardSets is set, it
        // checks once more that no set exists (a pending or writing one counts),
        // and then cancels nothing.
        fun cancelWorkout(id: String, guardSets: Boolean) {
            if (finishingWorkout) return
            finishingWorkout = true
            scope.launch {
                try {
                    var cancelled = false
                    writes.withLock {
                        val deliveredWorkout = workoutValue.value?.takeIf { it.id == id }
                        val delivered = deliveredWorkout
                            ?.items
                            ?.any { it.sets.isNotEmpty() } == true
                        val timerCounted = deliveredWorkout
                            ?.items
                            ?.any { item ->
                                val timer = item.timer
                                timer != null && timer.elapsedSeconds(now()) >= 1
                            } == true
                        val activityCounted = deliveredWorkout
                            ?.items
                            ?.any { item ->
                                val entry = library?.byId(item.exerciseId) ?: return@any false
                                if (entry.section != CatalogSection.ACTIVITY) return@any false
                                val sets = effectiveSetsOf(
                                    item = item,
                                    pending = pendingSets[item.id].orEmpty(),
                                    hidden = hiddenSets.keys,
                                )
                                activityUnloggedSeconds(item, sets, now()) >= 1
                            } == true
                        val pending = pendingSets.values.any { it.isNotEmpty() }
                        if (
                            !guardSets ||
                            !(delivered || pending || logBusy || activityLogBusy || timerCounted || activityCounted)
                        ) {
                            workoutActions.cancel(id)
                            cancelled = true
                        }
                    }
                    if (cancelled) {
                        state.leaveWorkout(id)
                        showMessage(workoutCancelled)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    finishingWorkout = false
                }
            }
        }

        fun deleteFinishedWorkout(id: String) {
            if (deletingSummary) return
            deletingSummary = true
            deletedWorkouts[id] = true
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            workoutActions.deleteFinished(id)
                        }
                    }
                    if (state.screen == AppScreen.Summary && state.summaryWorkoutId == id) {
                        state.closeMenu()
                        state.leaveSummary()
                    }
                } catch (error: CancellationException) {
                    deletedWorkouts.remove(id)
                    throw error
                } catch (_: Exception) {
                    deletedWorkouts.remove(id)
                    if (state.screen == AppScreen.Summary && state.summaryWorkoutId == id) {
                        state.closeMenu()
                    }
                    showMessage(saveChangesFailed)
                } finally {
                    deletingSummary = false
                }
            }
        }

        fun startActivity(itemId: String) {
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            workoutActions.startActivity(itemId)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun pauseActivity(itemId: String) {
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            workoutActions.pauseActivity(itemId)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun addActivityMinutes(itemId: String, minutes: Int) {
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            workoutActions.addActivityMinutes(itemId, minutes)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                }
            }
        }

        fun logActivity(itemId: String) {
            if (activityLogBusy) return
            activityLogBusy = true
            scope.launch {
                try {
                    var logged: WorkoutSet? = null
                    writes.withLock {
                        val set = withContext(NonCancellable) {
                            workoutActions.logActivity(itemId)
                        }
                        logged = set
                        if (set != null) {
                            pendingSets[itemId] = listOf(set)
                        }
                    }
                    if (logged != null) {
                        if (state.screen == AppScreen.Activity && state.activityItemId == itemId) {
                            state.closeActivity()
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    activityLogBusy = false
                }
            }
        }

        fun chooseFromPastPicker(exerciseId: String) {
            val finished = summaryValue.value?.takeIf { it.id == summaryId } ?: return
            val loaded = library ?: return
            val entry = loaded.byId(exerciseId) ?: return
            val activity = entry.section == CatalogSection.ACTIVITY
            val item = finished.items.firstOrNull { it.exerciseId == exerciseId }
            if (item == null) {
                state.choosePastExercise(
                    PastTarget.New(exerciseId),
                    newPastDraft(exerciseId, entry.kind, activity, weightUnit),
                )
            } else if (activity) {
                val existing = item.sets.lastOrNull()?.values?.seconds
                val minutes = if (existing != null) {
                    activityMinutes(existing)
                } else {
                    item.plannedMinutes ?: 30
                }
                state.choosePastExercise(
                    PastTarget.Activity(item.id),
                    LogDraft(
                        itemId = item.id,
                        kind = entry.kind,
                        weightStepGrams = null,
                        values = SetValues(),
                        minutes = MinutesDraft.of(minutes),
                        unit = weightUnit,
                    ),
                )
            } else {
                val prepared = SetEditor.preparedValues(
                    entry.kind,
                    item.sets.map { LoggedSet(it.values, it.warmUp) },
                    emptyList(),
                )
                state.choosePastExercise(
                    PastTarget.Set(item.id, null),
                    LogDraft(
                        itemId = item.id,
                        kind = entry.kind,
                        weightStepGrams = item.weightStepGrams,
                        values = prepared,
                        warmUp = false,
                        unit = weightUnit,
                    ),
                )
            }
        }

        val sheetDraft = state.sheet
        val sheetShown = sheetDraft != null &&
            !state.restSheet &&
            !(state.screen == AppScreen.Card && state.cardFromSheet)

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .then(
                        if (locked) {
                            Modifier
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        // Unplaced while locked: nothing is drawn or hit.
                                    }
                                }
                                .clearAndSetSemantics {}
                                .focusProperties { canFocus = false }
                        } else {
                            Modifier
                        },
                    ),
            ) {
            if (programList != null && library != null && workoutReady) {
                Box(
                    modifier = if (state.info != null) {
                        Modifier.fillMaxSize().clearAndSetSemantics {}
                    } else {
                        Modifier.fillMaxSize()
                    },
                ) {
                saveableStates.SaveableStateProvider(screenKey) {
                when (state.screen) {
                    AppScreen.Home -> {
                        val runningMinutes = rememberRunningMinutes(currentWorkout?.startedAt, now)
                        val home = remember(programList, today, library, currentWorkout, runningMinutes) {
                            homeState(programList, today, library, currentWorkout, runningMinutes)
                        }
                        HomeScreen(
                            state = home,
                            onResume = {
                                val id = currentWorkout?.id
                                if (id != null) state.openWorkout(id)
                            },
                            onCreate = state::openNewProgram,
                            onRestore = { scope.launch { backupFlow.startRestore() } },
                            onProgram = state::openProgram,
                            onStart = ::startWorkout,
                            restoreBusy = state.backup.busy == BackupBusy.OPENING,
                            onHistory = {
                                calendarKindController.select(CalendarKind.WORKOUTS)
                                state.openHistory()
                            },
                            modifier = if (
                                state.notificationsSheet || state.repeatProgramId != null ||
                                    state.backup.sheet != BackupSheet.NONE
                            ) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.Menu -> {
                        MenuHost(
                            onCalendar = state::openHistory,
                            onBody = state::openBody,
                            onWorkouts = state::goHome,
                            onNutrition = state::openFood,
                            onSupplements = state::openIntakes,
                            onSettings = state::openSettings,
                            onFeedback = state::openFeedback,
                            programs = programs,
                            ownExercises = ownExercises,
                            workout = workout,
                            foodSource = foodSource,
                            intakeSource = intakeSource,
                            today = today,
                            language = localeLanguage,
                            now = now,
                        )
                    }

                    AppScreen.Feedback -> {
                        FeedbackScreen(
                            backTitle = originTitle(state.originOf(AppScreen.Feedback)),
                            info = feedbackActions.appInfo,
                            onBack = state::back,
                            onWriteLetter = {
                                val sent = feedbackActions.sendMail(
                                    to = FEEDBACK_ADDRESS,
                                    subject = feedbackSubject(localeLanguage),
                                    body = feedbackBody(feedbackActions.appInfo, localeLanguage),
                                )
                                if (!sent) showMessage(feedbackNoMail)
                                sent
                            },
                            onGitHub = {
                                val opened = feedbackActions.openLink(FEEDBACK_GITHUB_URL)
                                if (!opened) showMessage(feedbackLinkFailed)
                                opened
                            },
                            onCopy = {
                                if (feedbackActions.copy(FEEDBACK_ADDRESS)) {
                                    showMessage(feedbackCopied)
                                }
                                true
                            },
                        )
                    }

                    AppScreen.Settings -> {
                        SettingsScreen(
                            backTitle = originTitle(state.originOf(AppScreen.Settings)),
                            onBack = state::back,
                            onExercises = state::openSettingsExercises,
                            onData = state::openSettingsData,
                            onApp = state::openSettingsApp,
                        )
                    }

                    AppScreen.Body -> {
                        val records = bodyRecordsState.value
                        BodyScreen(
                            backTitle = originTitle(state.originOf(AppScreen.Body)),
                            onBack = state::back,
                            onPart = state::openBodyPart,
                            onRecord = { part ->
                                state.openBodyEntry(
                                    newBodyEntryDraft(part, today, records, separator, weightUnit),
                                )
                            },
                        )
                    }

                    AppScreen.BodyBasics,
                    AppScreen.BodyComposition,
                    AppScreen.BodyGirths -> {
                        val part = BodyPart.entries.first { bodyPartScreen(it) == state.screen }
                        val profile = bodyProfileState.value
                        val records = bodyRecordsState.value
                        BodyPartScreen(
                            part = part,
                            state = bodyState(profile, records, today, separator, weightUnit),
                            backTitle = stringResource(Res.string.body_title),
                            onBack = state::back,
                            onSex = {
                                state.openBodySheet(BodySheetState.sex(profile))
                            },
                            onBirthDate = {
                                state.openBodySheet(BodySheetState.birth(profile))
                            },
                            onHeight = {
                                state.openBodySheet(BodySheetState.height(profile, separator))
                            },
                            onMetric = { metric ->
                                if (bodyMetricHasRecords(records, metric)) {
                                    state.openBodyMetric(metric)
                                } else {
                                    state.openBodyMeasure(
                                        newBodyMeasureDraft(metric, today, records, separator, weightUnit),
                                    )
                                }
                            },
                            onRecord = if (part == BodyPart.BASIC) {
                                null
                            } else {
                                {
                                    state.openBodyEntry(
                                        newBodyEntryDraft(part, today, records, separator, weightUnit),
                                    )
                                }
                            },
                            modifier = if (
                                state.bodySheet.sheet != BodySheet.NONE ||
                                state.bodyMeasure != null
                            ) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.BodyEntry -> {
                        val draft = state.bodyEntry
                        val records = bodyRecordsState.value
                        if (draft != null) {
                            BodyEntryScreen(
                                draft = draft,
                                records = records,
                                today = today,
                                decimalSeparator = separator,
                                backTitle = bodyBackTitle(state.bodyOrigin),
                                onBack = state::back,
                                onOpenDate = {
                                    state.bodyEntry?.let { current ->
                                        state.changeBodyEntry(
                                            current.copy(
                                                calendarOpen = true,
                                                calendarMonth = YearMonth.of(current.day),
                                            ),
                                        )
                                    }
                                },
                                onField = { metric, text ->
                                    state.bodyEntry?.let { current ->
                                        state.changeBodyEntry(
                                            bodyEntrySetText(current, metric, text),
                                        )
                                    }
                                },
                                onSave = {
                                    state.bodyEntry?.let { current -> saveBodyEntry(current) }
                                },
                                modifier = if (draft.ask || draft.calendarOpen) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                                unit = weightUnit,
                            )
                        }
                    }

                    AppScreen.BodyMetric -> {
                        val metric = state.bodyMetric
                        val records = bodyRecordsState.value
                        if (metric != null) {
                            BodyMetricScreen(
                                metric = metric,
                                records = records,
                                today = today,
                                period = state.bodyPeriod,
                                selectedDay = state.bodyDay,
                                decimalSeparator = separator,
                                backTitle = bodyBackTitle(state.bodyOrigin),
                                onBack = state::back,
                                onPeriod = state::chooseBodyPeriod,
                                onSelectDay = state::selectBodyDay,
                                onAdd = {
                                    state.openBodyMeasure(
                                        newBodyMeasureDraft(metric, today, records, separator, weightUnit),
                                    )
                                },
                                onEdit = { rowMetric, day ->
                                    state.openBodyMeasure(
                                        newBodyMeasureEdit(rowMetric, day, records, separator, weightUnit),
                                    )
                                },
                                modifier = if (
                                    state.bodyMeasure != null ||
                                    state.bodySheet.sheet != BodySheet.NONE
                                ) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                                unit = weightUnit,
                            )
                        }
                    }

                    AppScreen.SettingsExercises -> {
                        SettingsExercisesScreen(
                            settings = appSettings,
                            backTitle = stringResource(Res.string.settings),
                            onBack = state::back,
                            onRest = {
                                state.openSettingsSheet(SettingsDraft.forRest(appSettings))
                            },
                            onExtend = {
                                state.openSettingsSheet(SettingsDraft.forExtend(appSettings))
                            },
                            onStep = {
                                state.openSettingsSheet(
                                    SettingsDraft.forStep(appSettings, separator),
                                )
                            },
                            onPrep = {
                                state.openSettingsSheet(SettingsDraft.forPrep(appSettings))
                            },
                            modifier = if (state.settingsDraft.sheet != SettingsSheet.NONE) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.SettingsData -> {
                        SettingsDataScreen(
                            backTitle = stringResource(Res.string.settings),
                            onBack = state::back,
                            onBackup = state::openSettingsBackup,
                        )
                    }

                    AppScreen.SettingsBackup -> {
                        BackupScreen(
                            backTitle = originTitle(state.originOf(AppScreen.SettingsBackup)),
                            protect = state.backup.protect,
                            busy = state.backup.busy,
                            workoutRunning = currentWorkout != null,
                            onBack = state::back,
                            onProtect = backupFlow::setProtect,
                            onSave = { scope.launch { backupFlow.saveFromPage() } },
                            onRestore = { scope.launch { backupFlow.startRestore() } },
                            modifier = if (state.backup.sheet != BackupSheet.NONE) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.SettingsApp -> {
                        SettingsAppScreen(
                            backTitle = stringResource(Res.string.settings),
                            language = language,
                            theme = appSettings.theme,
                            notificationsEnabled = notificationsEnabled,
                            notifications = shownNotifications,
                            onBack = state::back,
                            onNotifications = state::openSettingsNotifications,
                            onLanguage = {
                                state.openSettingsAppSheet(SettingsAppSheet.LANGUAGE)
                            },
                            onWeightUnit = {
                                state.openSettingsAppSheet(SettingsAppSheet.WEIGHT_UNIT)
                            },
                            onTheme = {
                                state.openSettingsAppSheet(SettingsAppSheet.THEME)
                            },
                            weightUnit = appSettings.weightUnit,
                            lockChoice = lock.choice,
                            onLock = {
                                state.openSettingsAppSheet(SettingsAppSheet.LOCK)
                            },
                            modifier = if (state.settingsAppSheet != SettingsAppSheet.NONE) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.SettingsNotifications -> {
                        SettingsNotificationsScreen(
                            backTitle = originTitle(
                                state.originOf(AppScreen.SettingsNotifications),
                            ),
                            notifications = shownNotifications,
                            notificationsEnabled = notificationsEnabled,
                            expanded = state.notificationExpanded,
                            onToggleExpanded = state::toggleNotificationGroup,
                            onBack = state::back,
                            onTurnOn = onNotificationSettings,
                            onSoundVibration = onSystemNotificationSettings,
                            onNotifyWorkouts = { on ->
                                notificationsChange(
                                    shownNotifications.withGroup(
                                        NotificationGroup.WORKOUTS,
                                        on,
                                    ),
                                )
                            },
                            onWorkoutReminders = { on ->
                                notificationsChange(
                                    shownNotifications.withKind(
                                        NotificationKind.WORKOUT_REMINDERS,
                                        on,
                                    ),
                                )
                            },
                            onDuringWorkout = { on ->
                                notificationsChange(
                                    shownNotifications.withKind(
                                        NotificationKind.DURING_WORKOUT,
                                        on,
                                    ),
                                )
                            },
                            onNotifyIntakes = { on ->
                                notificationsChange(
                                    shownNotifications.withGroup(
                                        NotificationGroup.INTAKES,
                                        on,
                                    ),
                                )
                            },
                            onTakeOn = { on ->
                                notificationsChange(
                                    shownNotifications.withKind(
                                        NotificationKind.TIME_TO_TAKE,
                                        on,
                                    ),
                                )
                            },
                            onCourse = { on ->
                                notificationsChange(
                                    shownNotifications.withKind(
                                        NotificationKind.COURSE,
                                        on,
                                    ),
                                )
                            },
                            onMode = { mode ->
                                when (mode) {
                                    ReminderMode.Once -> {
                                        intervalPending = null
                                        notificationsChange(
                                            shownNotifications.copy(mode = ReminderMode.Once),
                                        )
                                    }
                                    is ReminderMode.Repeat -> queueNotificationInterval(
                                        mode.minutes,
                                    )
                                }
                            },
                        )
                    }

                    AppScreen.History -> {
                        val currentMonth = YearMonth.of(today)
                        val shownMonth = state.historyMonth ?: currentMonth
                        val historyScreenState = historyState(
                            history = historyFlowState.value?.filterNot { it.id in deletedWorkouts },
                            month = shownMonth,
                            today = today,
                            programs = programList.orEmpty(),
                            selectedDay = state.historyDay,
                        )
                        HistoryScreen(
                            state = historyScreenState,
                            backTitle = originTitle(state.originOf(AppScreen.History)),
                            onBack = state::back,
                            onPrevious = {
                                state.changeHistoryMonth(shownMonth.previous(), currentMonth)
                            },
                            onNext = {
                                state.changeHistoryMonth(shownMonth.next(), currentMonth)
                            },
                            onWorkout = state::openPastWorkout,
                            onSelectDay = state::selectHistoryDay,
                            onSkipProgram = { programId, day ->
                                scope.launch {
                                    try {
                                        actions.skipDay(programId, day, today)
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        showMessage(saveChangesFailed)
                                    }
                                }
                            },
                            onRestoreProgram = { programId, day ->
                                scope.launch {
                                    try {
                                        actions.restoreDay(programId, day)
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        showMessage(saveChangesFailed)
                                    }
                                }
                            },
                            calendarKind = calendarKindController.kind,
                            onCalendarKind = calendarKindController.select,
                            nutrition = {
                                FoodCalendarHost(
                                    state = state.food,
                                    source = foodSource,
                                    language = localeLanguage,
                                    today = today,
                                    onMessage = showMessage,
                                    onOpenDay = { day -> state.openFoodDay(day, today) },
                                    onOpenTotals = { month ->
                                        state.openFoodTotals(
                                            PeriodKind.MONTH,
                                            LocalDate(month.year, month.month, 1),
                                        )
                                    },
                                )
                            },
                            intakes = {
                                IntakeCalendarHost(
                                    state = state.intake,
                                    source = intakeSource,
                                    language = localeLanguage,
                                    today = today,
                                    onMessage = showMessage,
                                    onOpenDay = { day -> state.openIntakesDay(day, today) },
                                    onOpenItem = { itemId -> state.openIntakesItem(itemId) },
                                )
                            },
                        )
                    }

                    AppScreen.Food -> {
                        FoodHost(
                            state = state.food,
                            source = foodSource,
                            actions = foodActions,
                            language = localeLanguage,
                            today = today,
                            onMessage = showMessage,
                            onCalendar = {
                                calendarKindController.select(CalendarKind.NUTRITION)
                                state.openHistory()
                            },
                            programs = programs,
                            workoutHistoryFlow = history,
                            programActions = actions,
                            onExit = state::back,
                            onInfo = state::openInfo,
                        )
                    }

                    AppScreen.Intakes -> {
                        IntakeHost(
                            state = state.intake,
                            source = intakeSource,
                            language = localeLanguage,
                            today = today,
                            currentTime = {
                                val time = now().toLocalDateTime(zone).time
                                LocalTime(time.hour, time.minute)
                            },
                            onMessage = showMessage,
                            onCalendar = {
                                calendarKindController.select(CalendarKind.INTAKES)
                                state.openHistory()
                            },
                            onBackToCalendar = {
                                if (state.screen == AppScreen.Intakes) state.back()
                            },
                            notifications = shownNotifications,
                            notificationsEnabled = notificationsEnabled,
                            onOpenNotificationSettings = state::openSettingsNotifications,
                            onReminderChosen = ::askForIntakeNotifications,
                            modifier = if (state.notificationsSheet) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.NewProgram -> {
                        val chosenSchedule = state.schedule.toSchedule()
                        val unknownName = stringResource(Res.string.unknown_exercise)
                        val formState = NewProgramState(
                            name = state.name,
                            color = state.color,
                            scheduleText = if (chosenSchedule != null) scheduleText(chosenSchedule) else null,
                            items = state.items.map { draft ->
                                val entry = library.display(draft.exerciseId, localeLanguage, unknownName)
                                NewProgramItem(
                                    id = draft.exerciseId,
                                    name = entry.name,
                                    details = itemDetails(draft),
                                    move = figureMove(entry.move),
                                )
                            },
                            colorSheet = state.colorSheet,
                            figure = state.figure,
                            pictureOpen = state.pictureOpen,
                        )
                        NewProgramScreen(
                            state = formState,
                            onBack = state::back,
                            onName = { state.name = it },
                            onColor = { state.color = it },
                            onColorSheet = { open ->
                                if (open) focusManager.clearFocus()
                                state.colorSheet = open
                            },
                            onPictureOpen = { open ->
                                if (open) focusManager.clearFocus()
                                state.pictureOpen = open
                            },
                            onFigure = { state.figure = it },
                            onSchedule = {
                                focusManager.clearFocus()
                                state.openSchedule(state.schedule)
                            },
                            onMove = state::moveItem,
                            onAddItem = {
                                focusManager.clearFocus()
                                state.openPicker()
                            },
                            onItem = { exerciseId ->
                                focusManager.clearFocus()
                                state.openItem(exerciseId)
                            },
                            onCreate = {
                                focusManager.clearFocus()
                                if (!creating) {
                                    creating = true
                                    val draftId = state.draftId
                                    val draft = NewProgram(
                                        name = state.name.trim(),
                                        color = state.color,
                                        schedule = state.schedule.toSchedule(),
                                        items = state.items.map { it.toProgramItem() },
                                        notifyDuring = state.notifyDuring,
                                        figure = state.figure,
                                    )
                                    scope.launch {
                                        try {
                                            val newId = actions.create(draft)
                                            state.finishNewProgram(draftId, newId)
                                            if (state.programId == newId) markPending(newId)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveFailed)
                                        } finally {
                                            creating = false
                                        }
                                    }
                                }
                            },
                            notifyDuring = state.notifyDuring,
                            notifications = shownNotifications,
                            notificationsEnabled = notificationsEnabled,
                            onNotifyDuring = ::changeNotifyDuring,
                            onOpenNotificationSettings = state::openSettingsNotifications,
                            modifier = if (state.sheet != null || state.notificationsSheet) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        )
                    }

                    AppScreen.EditProgram -> {
                        if (program != null) {
                            val unknownName = stringResource(Res.string.unknown_exercise)
                            val editState = EditProgramState(
                                name = state.name,
                                color = state.color,
                                move = programFigure(
                                    null,
                                    state.items.map { draft ->
                                        library.display(draft.exerciseId, localeLanguage, unknownName)
                                            .let { figureMove(it.move) }
                                    },
                                    whenEmpty = FigureMove.PRESS,
                                ),
                                items = state.items.map { draft ->
                                    val entry = library.display(draft.exerciseId, localeLanguage, unknownName)
                                    ReorderItem(
                                        id = draft.exerciseId,
                                        name = entry.name,
                                        removable = entry.known,
                                    )
                                },
                                colorSheet = state.colorSheet,
                                notifyDuring = state.notifyDuring,
                                figure = state.figure,
                                pictureOpen = state.pictureOpen,
                            )
                            EditProgramScreen(
                                state = editState,
                                backTitle = program.name,
                                onBack = state::back,
                                onName = { state.name = it },
                                onColor = { state.color = it },
                                onColorSheet = { open ->
                                    if (open) focusManager.clearFocus()
                                    state.colorSheet = open
                                },
                                onPictureOpen = { open ->
                                    if (open) focusManager.clearFocus()
                                    state.pictureOpen = open
                                },
                                onFigure = { state.figure = it },
                                onMove = state::moveItem,
                                onRemove = state::removeItem,
                                onAddItem = {
                                    focusManager.clearFocus()
                                    state.openPicker()
                                },
                                onSave = {
                                    focusManager.clearFocus()
                                    if (!savingEdit) {
                                        savingEdit = true
                                        val draftId = state.draftId
                                        val id = program.id
                                        val name = state.name.trim()
                                        val color = state.color
                                        val drafts = state.items
                                        val notifyDuring = state.notifyDuring
                                        val figure = state.figure
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    actions.change(id, name, color) { it.withDrafts(drafts, library) }
                                                    actions.setFigure(id, figure)
                                                    actions.setNotifyDuring(id, notifyDuring)
                                                }
                                                state.finishEditProgram(draftId)
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            } finally {
                                                savingEdit = false
                                            }
                                        }
                                    }
                                },
                                notifications = shownNotifications,
                                notificationsEnabled = notificationsEnabled,
                                onNotifyDuring = ::changeNotifyDuring,
                                onOpenNotificationSettings = state::openSettingsNotifications,
                                modifier = if (state.sheet != null || state.notificationsSheet) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }

                    AppScreen.Program -> {
                        if (program != null) {
                            val separator = stringResource(Res.string.decimal_separator).first()
                            AppProgram(
                                state = state,
                                program = program,
                                actions = actions,
                                library = library,
                                localeLanguage = localeLanguage,
                                saveChangesFailed = saveChangesFailed,
                                onPending = markPending,
                                onEdit = {
                                    state.openEditProgram(
                                        name = program.name,
                                        color = program.color,
                                        items = program.items.map {
                                            it.toDraftOrUnknown(library, separator, weightUnit)
                                        },
                                        notifyDuring = program.notifyDuring,
                                        figure = program.figure,
                                    )
                                },
                                onSchedule = { state.openSchedule(program.schedule.toDraft()) },
                                onStart = { startWorkout(program.id) },
                                onResume = {
                                    val running = currentWorkout
                                    if (running != null) state.openWorkout(running.id)
                                },
                                onRemoveItem = ::removeItem,
                                onMessage = showMessage,
                                focusManager = focusManager,
                                scope = scope,
                                workout = currentWorkout,
                            )
                        }
                    }

                    AppScreen.Workout -> {
                        val liveWorkout = currentWorkout?.takeIf { it.id == state.workoutId }
                        val workout = liveWorkout ?: lastWorkout.value?.takeIf {
                            it.id == state.workoutId && finishingWorkoutId == state.workoutId
                        }
                        if (workout != null) {
                            val screenState = workoutState(
                                workout = workout,
                                backTitle = titleWorkouts,
                                library = library,
                                language = localeLanguage,
                                pendingSets = pendingSets,
                                writing = logBusy,
                                hiddenSetIds = hiddenSets.keys,
                                now = now,
                            )
                            WorkoutScreen(
                                state = screenState,
                                onBack = state::back,
                                onMenu = state::openProgramMenu,
                                onEdit = state::openEditWorkout,
                                onRow = row@{ itemId ->
                                    val item = workout.items.firstOrNull { it.id == itemId } ?: return@row
                                    val entry = library.byId(item.exerciseId) ?: return@row
                                    if (entry.section == CatalogSection.ACTIVITY) {
                                        state.openActivity(item.id)
                                    } else {
                                        state.openLog(item, entry.kind, weightUnit)
                                    }
                                },
                                onAdd = {
                                    focusManager.clearFocus()
                                    state.openPicker()
                                },
                                onFinish = {
                                    if (!finishingWorkout) {
                                        finishingWorkout = true
                                        val id = workout.id
                                        finishingWorkoutId = id
                                        scope.launch {
                                            try {
                                                workoutActions.finish(id)
                                                state.openSummary(id)
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            } finally {
                                                finishingWorkout = false
                                                finishingWorkoutId = null
                                            }
                                        }
                                    }
                                },
                                onCancel = { cancelWorkout(workout.id, guardSets = true) },
                                now = now,
                                modifier = if (
                                    state.menu != ProgramMenu.NONE || state.notificationsSheet
                                ) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            )
                            if (state.menu != ProgramMenu.NONE) {
                                val menuTitle = stringResource(Res.string.menu_workout_title, workout.name)
                                val dangerText = stringResource(Res.string.cancel_workout)
                                val question = stringResource(Res.string.cancel_workout_question)
                                val note = stringResource(Res.string.cancel_workout_note)
                                val confirm = stringResource(Res.string.cancel_workout_confirm)
                                MenuSheet(
                                    title = menuTitle,
                                    actions = emptyList(),
                                    danger = dangerText,
                                    question = question,
                                    note = note,
                                    confirm = confirm,
                                    asking = state.menu == ProgramMenu.ASK_DELETE,
                                    onAsk = {
                                        if (screenState.canFinish) {
                                            state.askDelete()
                                        } else {
                                            cancelWorkout(workout.id, guardSets = true)
                                        }
                                    },
                                    onConfirm = {
                                        cancelWorkout(workout.id, guardSets = false)
                                    },
                                    onClose = state::closeMenu,
                                )
                            }
                        }
                    }

                    AppScreen.EditWorkout -> {
                        val workout = currentWorkout?.takeIf { it.id == state.workoutId }
                        if (workout != null) {
                            val storedIds = workout.items.map { it.id }
                            var order by remember(workout.id) { mutableStateOf<List<String>?>(null) }
                            val removedLocally = remember(workout.id) { mutableStateMapOf<String, Boolean>() }
                            LaunchedEffect(storedIds) {
                                removedLocally.keys
                                    .filterNot { it in storedIds }
                                    .forEach(removedLocally::remove)
                            }
                            var startError by remember(workout.id) { mutableStateOf(false) }
                            var noteWasOpen by remember(workout.id) {
                                mutableStateOf(state.editNoteOpen)
                            }
                            fun currentOrder(): List<String> {
                                val base = order ?: storedIds
                                val known = base.filter { it in storedIds }
                                val knownIds = known.toSet()
                                val appended = storedIds.filterNot {
                                    it in knownIds || it in removedLocally
                                }
                                return (known + appended).filterNot { it in removedLocally }
                            }
                            val itemIds = currentOrder()
                            val visibleWorkout = workout.copy(
                                items = workout.items.filterNot { it.id in removedLocally },
                            )
                            val baseState = editWorkoutState(
                                workout = visibleWorkout,
                                library = library,
                                language = localeLanguage,
                                pendingSets = pendingSets,
                                hiddenSetIds = hiddenSets.keys,
                                order = itemIds,
                                zone = zone,
                            )
                            val editState = baseState.copy(
                                startSheet = state.editStartSheet,
                                startError = startError,
                                noteOpen = state.editNoteOpen,
                                noteDraft = state.editNoteDraft,
                            )
                            LaunchedEffect(state.editNoteOpen) {
                                if (state.editNoteOpen) {
                                    noteWasOpen = true
                                } else if (noteWasOpen) {
                                    noteWasOpen = false
                                    val draft = state.editNoteDraft.trim()
                                    if (draft != workout.note) {
                                        val workoutId = workout.id
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.setNote(workoutId, draft)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            }
                                        }
                                    }
                                }
                            }
                            EditWorkoutScreen(
                                state = editState,
                                onBack = state::back,
                                onStart = {
                                    startError = false
                                    state.openEditStart()
                                },
                                onStartDone = { hour, minute ->
                                    val at = correctedStart(LocalTime(hour, minute), now(), zone)
                                    if (at == null) {
                                        startError = true
                                    } else {
                                        startError = false
                                        state.closeEditStart()
                                        val workoutId = workout.id
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.setStart(workoutId, at)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            }
                                        }
                                    }
                                },
                                onStartCancel = state::closeEditStart,
                                onNote = {
                                    noteWasOpen = true
                                    state.openEditNote(workout.note)
                                },
                                onNoteDraft = { state.editNoteDraft = it },
                                onNoteClose = state::closeEditNote,
                                onMoveItem = { itemId, delta ->
                                    val ids = currentOrder()
                                    val current = ids.indexOf(itemId)
                                    if (current >= 0) {
                                        val target = (current + delta).coerceIn(0, ids.lastIndex)
                                        if (target != current) {
                                            val moved = ids.toMutableList().also {
                                                it.removeAt(current)
                                                it.add(target, itemId)
                                            }
                                            order = moved
                                            scope.launch {
                                                try {
                                                    writes.withLock {
                                                        withContext(NonCancellable) {
                                                            workoutActions.moveItem(itemId, target)
                                                        }
                                                    }
                                                } catch (error: CancellationException) {
                                                    throw error
                                                } catch (_: Exception) {
                                                    order = null
                                                    showMessage(saveChangesFailed)
                                                }
                                            }
                                        }
                                    }
                                },
                                onRemove = { itemId ->
                                    val ids = currentOrder()
                                    if (itemId in ids) {
                                        order = ids.filterNot { it == itemId }
                                        removedLocally[itemId] = true
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.removeItem(itemId)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                order = null
                                                removedLocally.remove(itemId)
                                                showMessage(saveChangesFailed)
                                            }
                                        }
                                    }
                                },
                                onAdd = {
                                    focusManager.clearFocus()
                                    state.openPicker()
                                },
                            )
                        }
                    }

                    AppScreen.Summary -> {
                        // While a deletion is in flight the missing workout must not leave the
                        // summary blank before the screen moves to History.
                        val finished = summaryValue.value?.takeIf { it.id == summaryId }
                            ?: lastSummary.value?.takeIf { it.id == summaryId && deletingSummary }
                        val best = summaryBest.value
                        if (finished != null && best != null) {
                            var summaryNoteWasOpen by remember(finished.id) {
                                mutableStateOf(state.summaryNoteOpen)
                            }
                            LaunchedEffect(state.summaryNoteOpen, finished.id) {
                                if (state.summaryNoteOpen) {
                                    summaryNoteWasOpen = true
                                } else if (summaryNoteWasOpen) {
                                    summaryNoteWasOpen = false
                                    val draft = state.summaryNoteDraft.trim()
                                    if (draft != finished.note) {
                                        val workoutId = finished.id
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.setNote(workoutId, draft)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            }
                                        }
                                    }
                                }
                            }
                            val fromHistory = state.summaryFromHistory
                            val menuOpen = state.menu != ProgramMenu.NONE
                            val summaryProgram = finished.programId?.let { id ->
                                programList?.firstOrNull { it.id == id }
                            }
                            val summaryProgramMove = summaryProgram?.let { source ->
                                programFigure(
                                    source.figure,
                                    source.items.map { item ->
                                        library.byId(item.exerciseId)?.let { figureMove(it.move) }
                                    },
                                )
                            }
                            SummaryScreen(
                                state = summaryState(
                                    workout = finished,
                                    best = best,
                                    library = library,
                                    language = localeLanguage,
                                    today = today,
                                    fromHistory = fromHistory,
                                    programMove = summaryProgramMove,
                                ),
                                onDone = state::goHome,
                                onNote = { state.openSummaryNote(finished.note) },
                                modifier = if (state.summaryNoteOpen || menuOpen) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                                onBack = if (fromHistory) state::back else null,
                                onMenu = if (fromHistory) state::openProgramMenu else null,
                                onEdit = if (fromHistory) state::openEditPast else null,
                            )
                            if (state.summaryNoteOpen) {
                                TextSheet(
                                    title = stringResource(Res.string.workout_note_title),
                                    placeholder = stringResource(Res.string.summary_note_placeholder),
                                    text = state.summaryNoteDraft,
                                    limit = 1000,
                                    onText = { state.summaryNoteDraft = it },
                                    onClose = state::closeSummaryNote,
                                    onSave = state::closeSummaryNote,
                                )
                            }
                            if (fromHistory && menuOpen) {
                                val menuTitle = stringResource(
                                    Res.string.menu_finished_workout_title,
                                    finished.name,
                                    formatDate(finished.date, today),
                                )
                                val dangerText = stringResource(Res.string.delete_workout)
                                val question = stringResource(Res.string.delete_workout_question)
                                val note = stringResource(Res.string.delete_workout_note)
                                val confirm = stringResource(Res.string.delete_confirm)
                                MenuSheet(
                                    title = menuTitle,
                                    actions = emptyList(),
                                    danger = dangerText,
                                    question = question,
                                    note = note,
                                    confirm = confirm,
                                    asking = state.menu == ProgramMenu.ASK_DELETE,
                                    onAsk = state::askDelete,
                                    onConfirm = { deleteFinishedWorkout(finished.id) },
                                    onClose = state::closeMenu,
                                )
                            }
                        }
                    }

                    AppScreen.EditPast -> {
                        val finished = summaryValue.value?.takeIf { it.id == summaryId }
                        if (finished != null) {
                            val editState = editPastState(
                                workout = finished,
                                library = library,
                                language = localeLanguage,
                                today = today,
                            )
                            val edit = state.pastEdit
                            val sheetState = edit?.let {
                                pastSheetState(finished, library, localeLanguage, it.target, it.draft)
                            }
                            var pastBusyToken by remember { mutableStateOf<Int?>(null) }
                            val lastEntryMessage = stringResource(Res.string.past_last_entry)
                            fun writePast(
                                token: Int,
                                scrollToNew: Boolean = false,
                                write: suspend () -> Unit,
                            ) {
                                if (pastBusyToken == token) return
                                pastBusyToken = token
                                scope.launch {
                                    try {
                                        writes.withLock {
                                            withContext(NonCancellable) { write() }
                                        }
                                        if (state.pastId == token) {
                                            state.closePastEdit()
                                            if (scrollToNew) state.scrollPastToNew()
                                        }
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        showMessage(saveChangesFailed)
                                    } finally {
                                        if (pastBusyToken == token) pastBusyToken = null
                                    }
                                }
                            }
                            EditPastScreen(
                                state = editState,
                                sheet = edit,
                                sheetState = sheetState,
                                onBack = state::back,
                                onAddExercise = state::openPicker,
                                scrollToEnd = state.pastScrollId,
                                onDuration = {
                                    state.openPastEdit(
                                        PastTarget.Duration,
                                        LogDraft(
                                            itemId = finished.id,
                                            kind = SetKind.REPS,
                                            weightStepGrams = null,
                                            values = SetValues(),
                                            minutes = MinutesDraft.of(finished.minutes),
                                            unit = weightUnit,
                                        ),
                                    )
                                },
                                onSet = setClick@{ itemId, setId ->
                                    val item = finished.items.firstOrNull { it.id == itemId }
                                        ?: return@setClick
                                    val entry = library.byId(item.exerciseId) ?: return@setClick
                                    val set = item.sets.firstOrNull { it.id == setId }
                                        ?: return@setClick
                                    if (entry.section == CatalogSection.ACTIVITY) {
                                        state.openPastEdit(
                                            PastTarget.Activity(item.id),
                                            LogDraft(
                                                itemId = item.id,
                                                kind = entry.kind,
                                                weightStepGrams = null,
                                                values = SetValues(),
                                                minutes = MinutesDraft.of(
                                                    activityMinutes(set.values.seconds ?: 0),
                                                ),
                                                unit = weightUnit,
                                            ),
                                        )
                                    } else {
                                        state.openPastEdit(
                                            PastTarget.Set(item.id, set.id),
                                            LogDraft(
                                                itemId = item.id,
                                                kind = entry.kind,
                                                weightStepGrams = item.weightStepGrams,
                                                values = set.values,
                                                warmUp = set.warmUp,
                                                unit = weightUnit,
                                            ),
                                        )
                                    }
                                },
                                onAdd = addClick@{ row ->
                                    val item = finished.items.firstOrNull { it.id == row.itemId }
                                        ?: return@addClick
                                    val entry = library.byId(item.exerciseId) ?: return@addClick
                                    if (entry.section == CatalogSection.ACTIVITY) {
                                        val planned = item.plannedMinutes ?: 30
                                        state.openPastEdit(
                                            PastTarget.Activity(item.id),
                                            LogDraft(
                                                itemId = item.id,
                                                kind = entry.kind,
                                                weightStepGrams = null,
                                                values = SetValues(),
                                                minutes = MinutesDraft.of(planned),
                                                unit = weightUnit,
                                            ),
                                        )
                                    } else {
                                        val prepared = SetEditor.preparedValues(
                                            entry.kind,
                                            item.sets.map { LoggedSet(it.values, it.warmUp) },
                                            emptyList(),
                                        )
                                        state.openPastEdit(
                                            PastTarget.Set(item.id, null),
                                            LogDraft(
                                                itemId = item.id,
                                                kind = entry.kind,
                                                weightStepGrams = item.weightStepGrams,
                                                values = prepared,
                                                warmUp = false,
                                                unit = weightUnit,
                                            ),
                                        )
                                    }
                                },
                                onDraft = state::changePastDraft,
                                onSave = saveClick@{
                                    val current = state.pastEdit ?: return@saveClick
                                    val token = state.pastId
                                    if (pastBusyToken == token) return@saveClick
                                    val target = current.target
                                    val draft = current.draft
                                    if (draft.problem != null) return@saveClick
                                    when (target) {
                                        PastTarget.Duration -> {
                                            val minutes = draft.minutes?.value
                                                ?: return@saveClick
                                            if (minutes == finished.minutes) {
                                                if (state.pastId == token) state.closePastEdit()
                                                return@saveClick
                                            }
                                            writePast(token) {
                                                workoutActions.setFinishedMinutes(
                                                    finished.id,
                                                    minutes,
                                                )
                                            }
                                        }

                                        is PastTarget.New -> {
                                            val entry = library.byId(target.exerciseId)
                                                ?: return@saveClick
                                            if (entry.section == CatalogSection.ACTIVITY) {
                                                val minutes = draft.minutes?.value
                                                    ?: return@saveClick
                                                writePast(token, scrollToNew = true) {
                                                    val itemId = workoutActions.addFinishedItem(
                                                        finished.id,
                                                        target.exerciseId,
                                                    )
                                                    workoutActions.setFinishedActivity(
                                                        itemId,
                                                        minutes * 60,
                                                    )
                                                }
                                            } else {
                                                val values = normalizedSetValues(
                                                    entry.kind,
                                                    draft.values,
                                                )
                                                writePast(token, scrollToNew = true) {
                                                    val itemId = workoutActions.addFinishedItem(
                                                        finished.id,
                                                        target.exerciseId,
                                                    )
                                                    workoutActions.addFinishedSet(
                                                        itemId,
                                                        entry.kind,
                                                        values,
                                                        draft.warmUp,
                                                    )
                                                }
                                            }
                                        }

                                        is PastTarget.Set -> {
                                            val item = finished.items
                                                .firstOrNull { it.id == target.itemId }
                                                ?: return@saveClick
                                            val entry = library.byId(item.exerciseId)
                                                ?: return@saveClick
                                            val values = normalizedSetValues(entry.kind, draft.values)
                                            val setId = target.setId
                                            if (setId == null) {
                                                writePast(token) {
                                                    workoutActions.addFinishedSet(
                                                        item.id,
                                                        entry.kind,
                                                        values,
                                                        draft.warmUp,
                                                    )
                                                }
                                            } else {
                                                val stored = item.sets
                                                    .firstOrNull { it.id == setId }
                                                    ?: return@saveClick
                                                if (
                                                    stored.values == values &&
                                                    stored.warmUp == draft.warmUp
                                                ) {
                                                    if (state.pastId == token) {
                                                        state.closePastEdit()
                                                    }
                                                    return@saveClick
                                                }
                                                writePast(token) {
                                                    workoutActions.correctFinishedSet(
                                                        setId,
                                                        entry.kind,
                                                        values,
                                                        draft.warmUp,
                                                    )
                                                }
                                            }
                                        }

                                        is PastTarget.Activity -> {
                                            val item = finished.items
                                                .firstOrNull { it.id == target.itemId }
                                                ?: return@saveClick
                                            val minutes = draft.minutes?.value
                                                ?: return@saveClick
                                            val existing = item.sets.lastOrNull()
                                                ?.values?.seconds
                                            if (
                                                existing != null &&
                                                activityMinutes(existing) == minutes
                                            ) {
                                                if (state.pastId == token) state.closePastEdit()
                                                return@saveClick
                                            }
                                            writePast(token) {
                                                workoutActions.setFinishedActivity(
                                                    item.id,
                                                    minutes * 60,
                                                )
                                            }
                                        }
                                    }
                                },
                                onDelete = deleteClick@{
                                    val current = state.pastEdit ?: return@deleteClick
                                    val token = state.pastId
                                    if (pastBusyToken == token) return@deleteClick
                                    val setId = when (val target = current.target) {
                                        is PastTarget.Set -> target.setId
                                            ?: return@deleteClick

                                        is PastTarget.Activity -> {
                                            val item = finished.items
                                                .firstOrNull { it.id == target.itemId }
                                                ?: return@deleteClick
                                            item.sets.lastOrNull()?.id
                                                ?: return@deleteClick
                                        }

                                        PastTarget.Duration -> return@deleteClick
                                        is PastTarget.New -> return@deleteClick
                                    }
                                    pastBusyToken = token
                                    scope.launch {
                                        try {
                                            var deleted = false
                                            writes.withLock {
                                                deleted = withContext(NonCancellable) {
                                                    workoutActions.deleteFinishedSet(setId)
                                                }
                                            }
                                            if (state.pastId == token) state.closePastEdit()
                                            if (!deleted) showMessage(lastEntryMessage)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            if (pastBusyToken == token) pastBusyToken = null
                                        }
                                    }
                                },
                                onCloseSheet = state::closePastEdit,
                            )
                        }
                    }

                    AppScreen.Activity -> {
                        val itemId = state.activityItemId
                        val workout = currentWorkout?.takeIf { it.id == state.workoutId }
                        val item = itemId?.let { id -> workout?.items?.firstOrNull { it.id == id } }
                        val entry = item?.let { library.byId(it.exerciseId) }
                            ?.takeIf { it.section == CatalogSection.ACTIVITY }
                        if (item != null && workout != null && entry != null) {
                            val screenState = activityState(
                                workout = workout,
                                item = item,
                                entry = entry,
                                today = today,
                                language = localeLanguage,
                            )
                            ActivityScreen(
                                state = screenState,
                                onBack = state::back,
                                onCard = { state.openCardFromActivity(item.exerciseId) },
                                onStart = { startActivity(item.id) },
                                onPause = { pauseActivity(item.id) },
                                onAddMinutes = { minutes -> addActivityMinutes(item.id, minutes) },
                                onLog = { logActivity(item.id) },
                                now = now,
                            )
                        }
                    }

                    AppScreen.Log -> {
                        val draft = state.log
                        val workout = currentWorkout?.takeIf { it.id == state.workoutId }
                        val item = draft?.let { d -> workout?.items?.firstOrNull { it.id == d.itemId } }
                        val entry = item?.let { library.byId(it.exerciseId) }
                        if (draft != null && workout != null && item != null && entry != null) {
                            val itemId = item.id
                            val exerciseId = item.exerciseId
                            val kind = entry.kind
                            val effectiveSets = effectiveSetsOf(
                                item = item,
                                pending = pendingSets[itemId].orEmpty(),
                                hidden = hiddenSets.keys,
                            )
                            val slots = buildLogSlots(
                                logged = effectiveSets.map { set ->
                                    LoggedSlotItem(
                                        setId = set.id,
                                        text = setText(kind, set.values, unit = draft.unit),
                                        warmUp = set.warmUp,
                                    )
                                },
                                nextWorkingNumber = nextWorkingSetNumber(effectiveSets),
                                correctingSetId = draft.correction?.setId,
                            )
                            val screenState = LogState(
                                name = entry.name(localeLanguage),
                                move = figureMove(entry.move),
                                last = logLastText(kind, item.last, today, draft.unit),
                                header = LogHeader(workout.name, workout.startedAt),
                                slots = slots,
                                draft = draft,
                                canCorrect = effectiveSets.isNotEmpty(),
                                note = noteText,
                                rest = workout.rest,
                                canFinish = effectiveSets.any { !it.warmUp },
                                timer = item.timer,
                                prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
                                extendSeconds = appSettings.extendSeconds,
                                showWarmUp = showWarmUpButton(effectiveSets, draft),
                            )
                            val lastSets = item.last?.sets.orEmpty()
                            val stopCorrectionDirty = draft.correction?.afterStop == true && draft.changed
                            SideEffect {
                                stopDirty = stopCorrectionDirty
                                stopDraft = if (stopCorrectionDirty) draft else null
                            }

                            suspend fun saveStoppedCorrection(target: LogDraft) {
                                val correction = target.correction ?: return
                                if (!correction.afterStop || !target.changed) return
                                val corrected = WorkoutSet(
                                    id = correction.setId,
                                    values = normalizedSetValues(kind, target.values),
                                    warmUp = target.warmUp,
                                )
                                writes.withLock {
                                    withContext(NonCancellable) {
                                        workoutActions.correctSet(
                                            correction.setId,
                                            kind,
                                            target.values,
                                            target.warmUp,
                                        )
                                    }
                                    val others = pendingSets[itemId].orEmpty()
                                        .filterNot { it.id == correction.setId }
                                    pendingSets[itemId] = others + corrected
                                }
                            }

                            LaunchedEffect(logToken, noteDirty, noteText, exerciseId) {
                                if (!noteDirty) return@LaunchedEffect
                                val text = noteText
                                var start: Long? = null
                                while (true) {
                                    val time = withFrameNanos { it }
                                    if (start == null) start = time
                                    if (time - start >= NoteSaveNanos) break
                                }
                                try {
                                    writes.withLock {
                                        withContext(NonCancellable) {
                                            workoutActions.setExerciseNote(exerciseId, text)
                                        }
                                    }
                                    if (state.logId == logToken && noteText == text) noteDirty = false
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    showMessage(saveChangesFailed)
                                }
                            }

                            DisposableEffect(logToken, exerciseId) {
                                onDispose {
                                    if (noteDirty) {
                                        val text = noteText
                                        noteDirty = false
                                        CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.setExerciseNote(exerciseId, text)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                if (state.logId == logToken && noteText == text) {
                                                    noteDirty = true
                                                }
                                                showMessage(saveChangesFailed)
                                            }
                                        }
                                    }
                                }
                            }

                            DisposableEffect(logToken, exerciseId) {
                                onDispose {
                                    val savedDraft = stopDraft
                                    if (stopDirty && savedDraft != null) {
                                        val left = state.logId != logToken ||
                                            AppScreen.Log !in state.screens
                                        if (left) {
                                            stopDirty = false
                                            stopDraft = null
                                            CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                                                try {
                                                    saveStoppedCorrection(savedDraft)
                                                } catch (error: CancellationException) {
                                                    throw error
                                                } catch (_: Exception) {
                                                    showMessage(saveChangesFailed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LogScreen(
                                state = screenState,
                                onBack = state::back,
                                onCard = { state.openCardFromLog(exerciseId) },
                                onDraft = { next ->
                                    if (state.log?.itemId == itemId) state.log = next
                                },
                                onLog = logClick@{
                                    val latest = state.log ?: return@logClick
                                    if (logBusy || latest.itemId != itemId || latest.problem != null) {
                                        return@logClick
                                    }
                                    val correction = latest.correction
                                    val values = latest.values
                                    val warmUp = latest.warmUp
                                    val knownNow = effectiveSets
                                    if (correction != null && correction.afterStop && !latest.changed) {
                                        val current = state.log
                                        if (
                                            current != null &&
                                            current.itemId == itemId &&
                                            current.correction?.setId == correction.setId
                                        ) {
                                            state.log = current.afterLog(knownNow, lastSets)
                                        }
                                        return@logClick
                                    }
                                    logBusy = true
                                    scope.launch {
                                        try {
                                            if (correction != null) {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.correctSet(
                                                            correction.setId,
                                                            kind,
                                                            values,
                                                            warmUp,
                                                        )
                                                    }
                                                }
                                                val corrected = WorkoutSet(
                                                    id = correction.setId,
                                                    values = normalizedSetValues(kind, values),
                                                    warmUp = warmUp,
                                                )
                                                val correctedNow = knownNow.map { set ->
                                                    if (set.id == correction.setId) corrected else set
                                                }
                                                val others = pendingSets[itemId].orEmpty()
                                                    .filterNot { it.id == correction.setId }
                                                pendingSets[itemId] = others + corrected
                                                val current = state.log
                                                if (
                                                    current != null &&
                                                    current.itemId == itemId &&
                                                    current.correction?.setId == correction.setId
                                                ) {
                                                    state.log = current.afterLog(correctedNow, lastSets)
                                                }
                                            } else {
                                                val setId = writes.withLock {
                                                    val id = withContext(NonCancellable) {
                                                        workoutActions.logSet(
                                                            itemId,
                                                            kind,
                                                            values,
                                                            warmUp,
                                                        )
                                                    }
                                                    if (knownNow.none { it.id == id }) {
                                                        val added = WorkoutSet(
                                                            id = id,
                                                            values = normalizedSetValues(kind, values),
                                                            warmUp = warmUp,
                                                        )
                                                        pendingSets[itemId] =
                                                            pendingSets[itemId].orEmpty() + added
                                                    }
                                                    id
                                                }
                                                val newSet = WorkoutSet(
                                                    id = setId,
                                                    values = normalizedSetValues(kind, values),
                                                    warmUp = warmUp,
                                                )
                                                val merged = if (knownNow.any { it.id == setId }) {
                                                    knownNow
                                                } else {
                                                    knownNow + newSet
                                                }
                                                val current = state.log
                                                if (
                                                    current != null &&
                                                    current.itemId == itemId &&
                                                    current.correction == null
                                                ) {
                                                    state.log = current.afterLog(merged, lastSets)
                                                }
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onCorrect = correctClick@{
                                    val current = state.log ?: return@correctClick
                                    if (
                                        logBusy ||
                                        current.itemId != itemId ||
                                        current.correction != null
                                    ) {
                                        return@correctClick
                                    }
                                    val previous = effectiveSets.lastOrNull() ?: return@correctClick
                                    state.log = current.startCorrection(previous)
                                },
                                onCorrectSet = correctSetClick@{ setId ->
                                    val current = state.log ?: return@correctSetClick
                                    if (
                                        logBusy ||
                                        current.itemId != itemId ||
                                        current.correction?.afterStop == true ||
                                        item.timer != null
                                    ) {
                                        return@correctSetClick
                                    }
                                    if (current.correction?.setId == setId) {
                                        state.log = current.cancelCorrection()
                                        return@correctSetClick
                                    }
                                    val target = effectiveSets.firstOrNull { it.id == setId }
                                        ?: return@correctSetClick
                                    val base = if (current.correction != null) {
                                        current.cancelCorrection()
                                    } else {
                                        current
                                    }
                                    state.log = base.startCorrection(target)
                                },
                                onNote = { text ->
                                    if (state.log?.itemId == itemId) {
                                        noteText = text
                                        noteEdited = true
                                        noteDirty = true
                                    }
                                },
                                onExtend = {
                                    if (!restBusy) {
                                        restBusy = true
                                        val workoutId = workout.id
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.extendRest(workoutId)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            } finally {
                                                restBusy = false
                                            }
                                        }
                                    }
                                },
                                onSkip = {
                                    if (!restBusy) {
                                        restBusy = true
                                        val workoutId = workout.id
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.skipRest(workoutId)
                                                    }
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            } finally {
                                                restBusy = false
                                            }
                                        }
                                    }
                                },
                                onFinish = finishClick@{
                                    val current = state.log ?: return@finishClick
                                    if (logBusy || current.itemId != itemId) return@finishClick
                                    logBusy = true
                                    val correction = current.correction
                                        ?.takeIf { it.afterStop && current.changed }
                                    val values = current.values
                                    val warmUp = current.warmUp
                                    scope.launch {
                                        try {
                                            writes.withLock {
                                                withContext(NonCancellable) {
                                                    if (correction != null) {
                                                        workoutActions.correctSet(
                                                            correction.setId,
                                                            kind,
                                                            values,
                                                            warmUp,
                                                        )
                                                    }
                                                    workoutActions.setDone(itemId, true)
                                                }
                                                if (correction != null) {
                                                    val corrected = WorkoutSet(
                                                        id = correction.setId,
                                                        values = normalizedSetValues(kind, values),
                                                        warmUp = warmUp,
                                                    )
                                                    val others = pendingSets[itemId].orEmpty()
                                                        .filterNot { it.id == correction.setId }
                                                    pendingSets[itemId] = others + corrected
                                                }
                                            }
                                            if (state.log?.itemId == itemId) {
                                                stopDirty = false
                                                stopDraft = null
                                                state.closeLog()
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onStartTimer = startTimerClick@{
                                    val latest = state.log ?: return@startTimerClick
                                    if (
                                        logBusy ||
                                        latest.itemId != itemId ||
                                        latest.problem != null ||
                                        latest.correction != null
                                    ) {
                                        return@startTimerClick
                                    }
                                    val goal = latest.values.seconds ?: return@startTimerClick
                                    val meters = if (latest.kind == SetKind.DISTANCE_TIME) {
                                        latest.values.meters
                                    } else {
                                        null
                                    }
                                    val warmUp = latest.warmUp
                                    logBusy = true
                                    scope.launch {
                                        try {
                                            writes.withLock {
                                                withContext(NonCancellable) {
                                                    workoutActions.startTimer(
                                                        itemId,
                                                        goal,
                                                        meters,
                                                        warmUp,
                                                    )
                                                }
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onStopTimer = stopTimerClick@{
                                    val latest = state.log ?: return@stopTimerClick
                                    if (logBusy || latest.itemId != itemId) return@stopTimerClick
                                    logBusy = true
                                    val knownNow = effectiveSets
                                    scope.launch {
                                        try {
                                            var stopped: WorkoutSet? = null
                                            writes.withLock {
                                                val set = withContext(NonCancellable) {
                                                    workoutActions.stopTimer(itemId)
                                                }
                                                if (set != null) {
                                                    stopped = set
                                                    val others = pendingSets[itemId].orEmpty()
                                                        .filterNot { it.id == set.id }
                                                    if (knownNow.none { it.id == set.id }) {
                                                        pendingSets[itemId] = others + set
                                                    }
                                                }
                                            }
                                            val set = stopped
                                            if (set != null) {
                                                val current = state.log
                                                if (
                                                    current != null &&
                                                    current.itemId == itemId &&
                                                    current.correction == null
                                                ) {
                                                    val merged = if (knownNow.any { it.id == set.id }) {
                                                        knownNow.map { if (it.id == set.id) set else it }
                                                    } else {
                                                        knownNow + set
                                                    }
                                                    state.log = current.afterStop(set, merged, lastSets)
                                                }
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onSkipPrep = skipPrepClick@{
                                    val latest = state.log ?: return@skipPrepClick
                                    if (logBusy || latest.itemId != itemId) return@skipPrepClick
                                    logBusy = true
                                    scope.launch {
                                        try {
                                            writes.withLock {
                                                withContext(NonCancellable) {
                                                    workoutActions.skipTimerPrep(itemId)
                                                }
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onCancelTimer = cancelTimerClick@{
                                    val latest = state.log ?: return@cancelTimerClick
                                    if (logBusy || latest.itemId != itemId) return@cancelTimerClick
                                    logBusy = true
                                    scope.launch {
                                        try {
                                            writes.withLock {
                                                withContext(NonCancellable) {
                                                    workoutActions.cancelTimer(itemId)
                                                }
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                onPrep = prepClick@{
                                    val latest = state.log ?: return@prepClick
                                    if (logBusy || latest.itemId != itemId || state.prepDraft != null) {
                                        return@prepClick
                                    }
                                    state.prepDraft = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS
                                },
                                onDeleteStopped = deleteClick@{
                                    val current = state.log ?: return@deleteClick
                                    val correction = current.correction ?: return@deleteClick
                                    if (
                                        logBusy ||
                                        current.itemId != itemId ||
                                        !correction.afterStop
                                    ) {
                                        return@deleteClick
                                    }
                                    logBusy = true
                                    val setId = correction.setId
                                    val workoutId = workout.id
                                    val knownNow = effectiveSets
                                    scope.launch {
                                        try {
                                            writes.withLock {
                                                withContext(NonCancellable) {
                                                    workoutActions.deleteSet(setId)
                                                    workoutActions.skipRest(workoutId)
                                                }
                                            }
                                            hiddenSets[setId] = true
                                            pendingSets[itemId] = pendingSets[itemId].orEmpty()
                                                .filterNot { it.id == setId }
                                            val remaining = knownNow.filterNot { it.id == setId }
                                            val latest = state.log
                                            if (
                                                latest != null &&
                                                latest.itemId == itemId &&
                                                latest.correction?.setId == setId
                                            ) {
                                                val next = latest.copy(
                                                    correction = null,
                                                    field = null,
                                                    input = null,
                                                )
                                                state.log = next.afterLog(remaining, lastSets)
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(saveChangesFailed)
                                        } finally {
                                            logBusy = false
                                        }
                                    }
                                },
                                now = now,
                                modifier = if (state.prepDraft != null) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            )
                            val prepSeconds = state.prepDraft
                            if (prepSeconds != null) {
                                PrepSheet(
                                    name = entry.name(localeLanguage),
                                    seconds = prepSeconds,
                                    onSeconds = { next ->
                                        if (state.log?.itemId == itemId && state.prepDraft != null) {
                                            state.prepDraft = next
                                        }
                                    },
                                    onDone = doneClick@{
                                        val seconds = state.prepDraft ?: return@doneClick
                                        if (logBusy) return@doneClick
                                        logBusy = true
                                        scope.launch {
                                            try {
                                                writes.withLock {
                                                    withContext(NonCancellable) {
                                                        workoutActions.setPrep(itemId, seconds)
                                                    }
                                                }
                                                if (
                                                    state.log?.itemId == itemId &&
                                                    state.prepDraft == seconds
                                                ) {
                                                    state.prepDraft = null
                                                }
                                            } catch (error: CancellationException) {
                                                throw error
                                            } catch (_: Exception) {
                                                showMessage(saveChangesFailed)
                                            } finally {
                                                logBusy = false
                                            }
                                        }
                                    },
                                    onClose = state::back,
                                )
                            }
                        } else if (draft != null && workout != null && (item == null || entry == null)) {
                            LaunchedEffect(draft.itemId, workout.id) { state.closeLog() }
                        }
                    }

                    AppScreen.Schedule -> {
                        if (state.scheduleForProgram) {
                            if (program != null) {
                                ScheduleScreen(
                                    draft = state.scheduleEdit,
                                    sheet = state.scheduleSheet,
                                    backTitle = program.name,
                                    programName = program.name,
                                    onBack = state::back,
                                    onDraft = ::changeScheduleDraft,
                                    onSheet = { state.scheduleSheet = it },
                                    showNotificationsNote =
                                        !shownNotifications.workoutRemindersOn ||
                                            !notificationsEnabled,
                                    onOpenNotificationSettings =
                                        state::openSettingsNotifications,
                                    modifier = if (state.notificationsSheet) {
                                        Modifier.clearAndSetSemantics {}
                                    } else {
                                        Modifier
                                    },
                                    onSave = {
                                        focusManager.clearFocus()
                                        if (!savingSchedule) {
                                            savingSchedule = true
                                            val token = state.scheduleId
                                            val id = program.id
                                            val schedule = state.scheduleEdit.toSchedule()
                                            scope.launch {
                                                try {
                                                    writes.withLock {
                                                        actions.setSchedule(id, schedule)
                                                    }
                                                    state.finishSchedule(token)
                                                } catch (error: CancellationException) {
                                                    throw error
                                                } catch (_: Exception) {
                                                    showMessage(saveChangesFailed)
                                                } finally {
                                                    savingSchedule = false
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        } else {
                            ScheduleScreen(
                                draft = state.scheduleEdit,
                                sheet = state.scheduleSheet,
                                backTitle = stringResource(Res.string.new_program),
                                programName = state.name,
                                onBack = state::back,
                                onDraft = ::changeScheduleDraft,
                                onSheet = { state.scheduleSheet = it },
                                showNotificationsNote =
                                    !shownNotifications.workoutRemindersOn ||
                                        !notificationsEnabled,
                                onOpenNotificationSettings = state::openSettingsNotifications,
                                modifier = if (state.notificationsSheet) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                                onSave = state::saveSchedule,
                            )
                        }
                    }

                    AppScreen.Card -> {
                        val entry = state.cardId?.let { library.byId(it) }
                        val workout = currentWorkout?.takeIf { it.id == state.workoutId }
                        val finished = summaryValue.value?.takeIf { it.id == summaryId }
                        if (
                            entry != null &&
                            (!state.pickerForProgram || program != null) &&
                            (!state.pickerForWorkout || workout != null) &&
                            (!state.pickerForPast || finished != null)
                        ) {
                            val activity = entry.section == CatalogSection.ACTIVITY
                            val guide = ExerciseGuides.byId(entry.id)
                            val muscles = when {
                                activity -> null
                                guide != null -> guide.muscles(localeLanguage)
                                else -> entry.group?.let { muscleGroupLabel(it) }
                            }
                            val equipment = if (activity) null else equipmentLabel(entry.equipment)
                            val steps = if (activity) emptyList() else guide?.steps(localeLanguage).orEmpty()
                            val separator = stringResource(Res.string.decimal_separator).first()
                            var action: CardAction = CardAction.None
                            var onAdd: () -> Unit = {}
                            var onEdit: () -> Unit = {}
                            if (!state.cardFromSheet) {
                                if (state.pickerForProgram) {
                                    val item = program?.items?.firstOrNull { it.exerciseId == entry.id }
                                    val draft = item?.toDraft(library, separator, weightUnit)
                                    if (draft != null) {
                                        action = CardAction.Added(itemDetails(draft))
                                        onEdit = {
                                            focusManager.clearFocus()
                                            state.openSheet(draft, isNew = false)
                                        }
                                    } else {
                                        action = CardAction.Add(stringResource(Res.string.add_to_program))
                                        val fresh = newItemDraft(
                                            exerciseId = entry.id,
                                            kind = itemKind(entry.section, entry.kind),
                                            settings = appSettings,
                                            decimalSeparator = separator,
                                        )
                                        onAdd = {
                                            focusManager.clearFocus()
                                            state.openSheet(
                                                draft = pendingDrafts[entry.id] ?: fresh,
                                                isNew = true,
                                            )
                                        }
                                    }
                                } else if (state.pickerForWorkout) {
                                    val selected = workout?.let { workoutSelectedIds(it) }.orEmpty()
                                    if (entry.id in selected) {
                                        val draft = workout?.items
                                            ?.firstOrNull { it.exerciseId == entry.id }
                                            ?.toItemDraft(library, separator, weightUnit)
                                            ?: pendingAdds[entry.id]?.draft
                                        action = CardAction.Added(
                                            draft?.let { itemDetails(it) }.orEmpty(),
                                        )
                                        onEdit = state::back
                                    } else {
                                        action = CardAction.Add(stringResource(Res.string.add_to_workout))
                                        val fresh = newItemDraft(
                                            exerciseId = entry.id,
                                            kind = itemKind(entry.section, entry.kind),
                                            settings = appSettings,
                                            decimalSeparator = separator,
                                        )
                                        onAdd = {
                                            focusManager.clearFocus()
                                            state.openSheet(fresh, isNew = true)
                                        }
                                    }
                                } else if (state.pickerForPast) {
                                    action = CardAction.Add(stringResource(Res.string.add_to_workout))
                                    onAdd = {
                                        focusManager.clearFocus()
                                        chooseFromPastPicker(entry.id)
                                    }
                                } else {
                                    val saved = state.items.firstOrNull { it.exerciseId == entry.id }
                                    if (saved != null) {
                                        action = CardAction.Added(itemDetails(saved))
                                        onEdit = {
                                            focusManager.clearFocus()
                                            state.openItem(entry.id)
                                        }
                                    } else {
                                        action = CardAction.Add(stringResource(Res.string.add_to_program))
                                        onAdd = {
                                            focusManager.clearFocus()
                                            state.toggle(entry, appSettings, separator)
                                        }
                                    }
                                }
                            }
                            val sectionTitle = stringResource(
                                if (activity) Res.string.card_activities else Res.string.card_exercises,
                            )
                            val below = state.screens.dropLast(1).lastOrNull()
                            val backTitle = when (below) {
                                AppScreen.Picker -> sectionTitle
                                AppScreen.Program -> program?.name ?: ""
                                AppScreen.NewProgram -> stringResource(Res.string.new_program)
                                AppScreen.EditProgram -> stringResource(Res.string.edit_program)
                                AppScreen.Log -> entry.name(localeLanguage)
                                AppScreen.Activity -> entry.name(localeLanguage)
                                else -> sectionTitle
                            }
                            val cardNote = exerciseNotesValue[entry.id].orEmpty()
                            val supportsBestSets = !activity && entry.kind != SetKind.DISTANCE_TIME
                            val cardBestSets = remember(entry.id) {
                                mutableStateOf<List<BestSet>?>(null)
                            }
                            LaunchedEffect(entry.id, supportsBestSets, bestSets) {
                                if (!supportsBestSets) return@LaunchedEffect
                                bestSets(entry.id).collect { cardBestSets.value = it }
                            }
                            ExerciseCardScreen(
                                state = ExerciseCardState(
                                    name = entry.name(localeLanguage),
                                    move = figureMove(entry.move),
                                    muscles = muscles,
                                    equipment = equipment,
                                    steps = steps,
                                    action = action,
                                    note = cardNote,
                                    kind = entry.kind,
                                    bestSets = cardBestSets.value.orEmpty(),
                                ),
                                backTitle = backTitle,
                                onBack = state::back,
                                onAdd = onAdd,
                                onEdit = onEdit,
                                onDone = state::back,
                                today = today,
                                modifier = if (sheetShown || state.cardNoteOpen) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                                onNote = {
                                    cardNoteWasOpen = true
                                    cardNoteSaveId = entry.id
                                    cardNoteSaveText = cardNote
                                    state.openCardNote(cardNote)
                                },
                            )
                        }
                        if (state.cardNoteOpen) {
                            TextSheet(
                                title = stringResource(Res.string.log_note),
                                placeholder = stringResource(Res.string.card_note_placeholder),
                                text = state.cardNoteDraft,
                                limit = 0,
                                onText = { next ->
                                    state.cardNoteDraft = next
                                    if (state.cardNoteExerciseId != null) {
                                        cardNoteWasOpen = true
                                        cardNoteSaveId = state.cardNoteExerciseId
                                        cardNoteSaveText = next
                                    }
                                },
                                onClose = state::closeCardNote,
                                onSave = state::closeCardNote,
                            )
                        }
                    }

                    AppScreen.OwnExercise -> {
                        OwnExerciseScreen(
                            draft = state.own,
                            colorSheet = state.colorSheet,
                            onBack = state::back,
                            onName = { state.own = state.own.copy(name = it) },
                            onMove = { state.own = state.own.copy(move = it) },
                            onGroup = { state.own = state.own.copy(group = it) },
                            onKind = { state.own = state.own.copy(kind = it) },
                            onColor = { state.own = state.own.copy(color = it) },
                            onColorSheet = { open ->
                                if (open) focusManager.clearFocus()
                                state.colorSheet = open
                            },
                            onCreate = {
                                focusManager.clearFocus()
                                if (!creatingOwn) {
                                    creatingOwn = true
                                    val token = state.ownId
                                    val draft = state.own
                                    val activity = draft.activity
                                    scope.launch {
                                        try {
                                            val newId = createExercise(draft.toNewExercise())
                                            state.finishOwn(token, newId, appSettings, separator)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            showMessage(
                                                if (activity) saveActivityFailed else saveExerciseFailed,
                                            )
                                        } finally {
                                            creatingOwn = false
                                        }
                                    }
                                }
                            },
                        )
                    }

                    AppScreen.Picker -> {
                        val ids = remember(library, state.query, state.section, state.group) {
                            pickerIds(library, state.query, state.section, state.group)
                        }
                        if (state.pickerForWorkout) {
                            val workout = currentWorkout?.takeIf { it.id == state.workoutId }
                            if (workout != null) {
                                val selected = workoutSelectedIds(workout)
                                val pickerState = PickerState(
                                    backTitle = if (state.pickerForEditWorkout) {
                                        stringResource(Res.string.edit_workout)
                                    } else {
                                        workout.name
                                    },
                                    purpose = stringResource(Res.string.picker_for_workout, workout.name),
                                    query = state.query,
                                    section = state.section,
                                    group = state.group,
                                    items = ids.mapNotNull { id ->
                                        val entry = library.byId(id) ?: return@mapNotNull null
                                        PickerItem(
                                            id = entry.id,
                                            name = entry.name(localeLanguage),
                                            details = catalogDetails(entry, state.query, localeLanguage),
                                            move = figureMove(entry.move),
                                            chosen = entry.id in selected,
                                            activityGroup = entry.activityGroup,
                                        )
                                    },
                                    chosenCount = selected.size,
                                )
                                PickerScreen(
                                    state = pickerState,
                                    onBack = state::back,
                                    onQuery = { state.query = it },
                                    onSection = state::chooseSection,
                                    onGroup = { state.group = it },
                                    onOpen = { exerciseId ->
                                        focusManager.clearFocus()
                                        state.openCard(exerciseId)
                                    },
                                    onToggle = { exerciseId ->
                                        focusManager.clearFocus()
                                        if (exerciseId in selected) {
                                            removeWorkoutExercise(exerciseId)
                                        } else {
                                            val entry = library.byId(exerciseId)
                                            if (entry != null) {
                                                state.openSheet(
                                                    draft = newItemDraft(
                                                        exerciseId = exerciseId,
                                                        kind = itemKind(entry.section, entry.kind),
                                                        settings = appSettings,
                                                        decimalSeparator = separator,
                                                    ),
                                                    isNew = true,
                                                )
                                            }
                                        }
                                    },
                                    onCreateOwn = {
                                        focusManager.clearFocus()
                                        state.openOwn()
                                    },
                                    modifier = if (state.sheet != null) {
                                        Modifier.clearAndSetSemantics {}
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        } else if (state.pickerForPast) {
                            val finished = summaryValue.value?.takeIf { it.id == summaryId }
                            if (finished != null) {
                                val pickerState = PickerState(
                                    backTitle = stringResource(Res.string.edit_workout),
                                    purpose = stringResource(
                                        Res.string.picker_for_workout,
                                        finished.name,
                                    ),
                                    query = state.query,
                                    section = state.section,
                                    group = state.group,
                                    items = ids.mapNotNull { id ->
                                        val entry = library.byId(id) ?: return@mapNotNull null
                                        val inWorkout = finished.items.any {
                                            it.exerciseId == entry.id
                                        }
                                        PickerItem(
                                            id = entry.id,
                                            name = entry.name(localeLanguage),
                                            details = if (inWorkout) {
                                                stringResource(Res.string.picker_in_workout)
                                            } else {
                                                catalogDetails(entry, state.query, localeLanguage)
                                            },
                                            move = figureMove(entry.move),
                                            chosen = false,
                                            activityGroup = entry.activityGroup,
                                        )
                                    },
                                    chosenCount = 0,
                                )
                                PickerScreen(
                                    state = pickerState,
                                    onBack = state::back,
                                    onQuery = { state.query = it },
                                    onSection = state::chooseSection,
                                    onGroup = { state.group = it },
                                    onOpen = { exerciseId ->
                                        focusManager.clearFocus()
                                        state.openCard(exerciseId)
                                    },
                                    onToggle = { exerciseId ->
                                        focusManager.clearFocus()
                                        chooseFromPastPicker(exerciseId)
                                    },
                                    onCreateOwn = {
                                        focusManager.clearFocus()
                                        state.openOwn()
                                    },
                                )
                            }
                        } else if (state.pickerForProgram) {
                            if (program != null) {
                                val pickerState = PickerState(
                                    backTitle = program.name,
                                    purpose = stringResource(Res.string.picker_for_program, program.name),
                                    query = state.query,
                                    section = state.section,
                                    group = state.group,
                                    items = ids.mapNotNull { id ->
                                        val entry = library.byId(id) ?: return@mapNotNull null
                                        PickerItem(
                                            id = entry.id,
                                            name = entry.name(localeLanguage),
                                            details = catalogDetails(entry, state.query, localeLanguage),
                                            move = figureMove(entry.move),
                                            chosen = program.items.any { it.exerciseId == entry.id },
                                            activityGroup = entry.activityGroup,
                                        )
                                    },
                                    chosenCount = program.items.size,
                                )
                                PickerScreen(
                                    state = pickerState,
                                    onBack = state::back,
                                    onQuery = { state.query = it },
                                    onSection = state::chooseSection,
                                    onGroup = { state.group = it },
                                    onOpen = { exerciseId ->
                                        focusManager.clearFocus()
                                        state.openCard(exerciseId)
                                    },
                                    onToggle = { exerciseId ->
                                        focusManager.clearFocus()
                                        if (program.items.any { it.exerciseId == exerciseId }) {
                                            removeItem(exerciseId)
                                        } else {
                                            val entry = library.byId(exerciseId)
                                            if (entry != null) {
                                                state.openSheet(
                                                    draft = newItemDraft(
                                                        exerciseId = exerciseId,
                                                        kind = itemKind(entry.section, entry.kind),
                                                        settings = appSettings,
                                                        decimalSeparator = separator,
                                                    ),
                                                    isNew = true,
                                                )
                                            }
                                        }
                                    },
                                    onCreateOwn = {
                                        focusManager.clearFocus()
                                        state.openOwn()
                                    },
                                    modifier = if (state.sheet != null) {
                                        Modifier.clearAndSetSemantics {}
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        } else {
                            val editing = state.screens.dropLast(1).lastOrNull() == AppScreen.EditProgram
                            val savedName = program?.name ?: ""
                            val draftName = state.name.ifBlank { savedName }
                            val pickerState = PickerState(
                                backTitle = if (editing) {
                                    stringResource(Res.string.edit_program)
                                } else {
                                    stringResource(Res.string.new_program)
                                },
                                purpose = if (editing) {
                                    stringResource(Res.string.picker_for_program, draftName)
                                } else {
                                    stringResource(Res.string.picker_for_new_program)
                                },
                                query = state.query,
                                section = state.section,
                                group = state.group,
                                items = ids.mapNotNull { id ->
                                    val entry = library.byId(id) ?: return@mapNotNull null
                                    PickerItem(
                                        id = entry.id,
                                        name = entry.name(localeLanguage),
                                        details = catalogDetails(entry, state.query, localeLanguage),
                                        move = figureMove(entry.move),
                                        chosen = state.items.any { it.exerciseId == entry.id },
                                        activityGroup = entry.activityGroup,
                                    )
                                },
                                chosenCount = state.items.size,
                            )
                            PickerScreen(
                                state = pickerState,
                                onBack = state::back,
                                onQuery = { state.query = it },
                                onSection = state::chooseSection,
                                onGroup = { state.group = it },
                                onOpen = { exerciseId ->
                                    focusManager.clearFocus()
                                    state.openCard(exerciseId)
                                },
                                onToggle = { exerciseId ->
                                    focusManager.clearFocus()
                                    library.byId(exerciseId)?.let {
                                        state.toggle(it, appSettings, separator)
                                    }
                                },
                                onCreateOwn = {
                                    focusManager.clearFocus()
                                    state.openOwn()
                                },
                                modifier = if (state.sheet != null) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
                }
                }
            }

            val askReason = state.notificationsReason
            if (state.notificationsSheet && askReason != null) {
                AskNotificationsSheet(
                    reason = askReason,
                    onEnable = { state.answerNotifications(true) },
                    onLater = { state.answerNotifications(false) },
                )
            }

            if (repeatId != null && repeatProgram != null) {
                RepeatWorkoutSheet(
                    programName = repeatProgram.name,
                    onEdit = {
                        val workoutId = repeatWorkout?.id
                        state.closeRepeatWorkout()
                        if (workoutId != null) {
                            state.goHome()
                            state.openHistory()
                            state.openPastWorkout(workoutId)
                            state.openEditPast()
                        }
                    },
                    onStartAnother = {
                        state.closeRepeatWorkout()
                        startAnotherWorkout(repeatId)
                    },
                    onClose = state::closeRepeatWorkout,
                )
            }

            if (sheetShown && sheetDraft != null) {
                val entry = library?.byId(sheetDraft.exerciseId)
                if (entry != null) {
                    val sheetInProgram = state.editsProgramDirectly
                    val sheetInWorkout = state.pickerForWorkout
                    ItemSheet(
                        name = entry.name(localeLanguage),
                        move = figureMove(entry.move),
                        draft = sheetDraft,
                        saveText = stringResource(
                            when {
                                sheetInWorkout && state.sheetIsNew -> Res.string.add_to_workout
                                state.sheetIsNew -> Res.string.add_to_program
                                else -> Res.string.save
                            },
                        ),
                        onHow = if (
                            entry.section == CatalogSection.EXERCISE &&
                            ExerciseGuides.byId(entry.id) != null &&
                            state.screen != AppScreen.Card
                        ) {
                            state::openCardFromSheet
                        } else {
                            null
                        },
                        onDraft = state::changeSheet,
                        onRest = { state.restSheet = true },
                        defaultRestSeconds = appSettings.restSeconds,
                        onSave = {
                            if (sheetInWorkout) {
                                val draft = state.takeSheet()
                                if (draft != null) addWorkoutItem(draft)
                            } else if (sheetInProgram) {
                                val wasNew = state.sheetIsNew
                                val draft = state.takeSheet()
                                if (draft != null) {
                                    if (wasNew && state.programId != null) {
                                        pendingDrafts[draft.exerciseId] = draft
                                    }
                                    changeItems { it.withDraft(draft) }
                                }
                            } else {
                                state.saveSheet()
                            }
                        },
                        onClose = state::back,
                        removeText = if (state.sheetIsNew || sheetInWorkout) {
                            null
                        } else {
                            stringResource(Res.string.remove_from_program)
                        },
                        onRemove = {
                            if (sheetInProgram) {
                                val exerciseId = state.sheet?.exerciseId
                                state.back()
                                if (exerciseId != null) removeItem(exerciseId)
                            } else {
                                state.removeSheetItem()
                            }
                        },
                    )
                }
            }

            if (state.restSheet && sheetDraft != null) {
                TimeSheet(
                    title = stringResource(Res.string.rest_between_sets),
                    first = sheetDraft.restSeconds / 60,
                    second = sheetDraft.restSeconds % 60,
                    kind = TimeSheetKind.MINUTES,
                    onCancel = state::back,
                    onDone = { first, second ->
                        state.changeSheet(sheetDraft.withRest(first * 60 + second))
                        state.restSheet = false
                    },
                )
            }

            val settingsSheetDraft = state.settingsDraft
            if (
                state.screen == AppScreen.SettingsExercises &&
                settingsSheetDraft.sheet != SettingsSheet.NONE
            ) {
                when (settingsSheetDraft.sheet) {
                    SettingsSheet.REST -> {
                        if (settingsSheetDraft.wheel) {
                            TimeSheet(
                                title = stringResource(Res.string.rest_between_sets),
                                first = settingsSheetDraft.restSeconds / 60,
                                second = settingsSheetDraft.restSeconds % 60,
                                kind = TimeSheetKind.MINUTES,
                                onCancel = state::closeSettingsWheel,
                                onDone = { first, second ->
                                    state.changeSettingsDraft(
                                        state.settingsDraft
                                            .withRest(first * 60 + second)
                                            .copy(wheel = false),
                                    )
                                },
                            )
                        } else {
                            SettingsRestSheet(
                                draft = settingsSheetDraft,
                                onDraft = state::changeSettingsDraft,
                                onWheel = state::openSettingsWheel,
                                onSave = {
                                    val value = settingsSheetDraft.restSeconds
                                    writeSetting(
                                        write = { settingActions.setRestSeconds(value) },
                                        close = state::closeSettingsSheet,
                                    )
                                },
                                onClose = state::back,
                            )
                        }
                    }

                    SettingsSheet.EXTEND -> {
                        SettingsExtendSheet(
                            draft = settingsSheetDraft,
                            onDraft = state::changeSettingsDraft,
                            onSave = {
                                val value = settingsSheetDraft.extendValue
                                if (value != null) {
                                    writeSetting(
                                        write = { settingActions.setExtendSeconds(value) },
                                        close = state::closeSettingsSheet,
                                    )
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsSheet.STEP -> {
                        SettingsStepSheet(
                            draft = settingsSheetDraft,
                            onDraft = state::changeSettingsDraft,
                            onSave = {
                                val value = settingsSheetDraft.stepValue
                                if (value != null) {
                                    writeSetting(
                                        write = { settingActions.setWeightStepGrams(value) },
                                        close = state::closeSettingsSheet,
                                    )
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsSheet.PREP -> {
                        SettingsPrepSheet(
                            draft = settingsSheetDraft,
                            onDraft = state::changeSettingsDraft,
                            onSave = {
                                val value = settingsSheetDraft.prepSeconds
                                writeSetting(
                                    write = { settingActions.setPrepSeconds(value) },
                                    close = state::closeSettingsSheet,
                                )
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsSheet.NONE -> Unit
                }
            }

            if (state.screen == AppScreen.SettingsApp) {
                when (state.settingsAppSheet) {
                    SettingsAppSheet.LOCK -> {
                        SettingsLockSheet(
                            choice = lock.choice,
                            onSelect = { next ->
                                when {
                                    next == lock.choice -> state.closeSettingsAppSheet()
                                    next != AppLockChoice.OFF && !lock.deviceSecure ->
                                        showMessage(lockNoScreenLock)
                                    else -> changeLock(next)
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsAppSheet.LANGUAGE -> {
                        val choices = LanguageChoice.entries
                        SettingsChoiceSheet(
                            title = stringResource(Res.string.settings_language),
                            options = choices.map { languageChoiceText(it) },
                            selectedIndex = choices.indexOf(language),
                            onSelect = { index ->
                                val choice = choices[index]
                                writeSetting(
                                    write = { settingActions.setLanguage(choice) },
                                    close = state::closeSettingsAppSheet,
                                )
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsAppSheet.WEIGHT_UNIT -> {
                        val choices = WeightUnit.entries
                        SettingsChoiceSheet(
                            title = stringResource(Res.string.settings_weight_unit),
                            options = choices.map { weightUnitChoiceText(it) },
                            selectedIndex = choices.indexOf(appSettings.weightUnit),
                            onSelect = { index ->
                                val choice = choices[index]
                                writeSetting(
                                    write = { settingActions.setWeightUnit(choice) },
                                    close = state::closeSettingsAppSheet,
                                )
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsAppSheet.THEME -> {
                        val choices = ThemeChoice.entries
                        SettingsChoiceSheet(
                            title = stringResource(Res.string.settings_theme),
                            options = choices.map { themeChoiceText(it) },
                            selectedIndex = choices.indexOf(appSettings.theme),
                            onSelect = { index ->
                                val choice = choices[index]
                                writeSetting(
                                    write = { settingActions.setTheme(choice) },
                                    close = state::closeSettingsAppSheet,
                                )
                            },
                            onClose = state::back,
                        )
                    }

                    SettingsAppSheet.NONE -> Unit
                }
            }

            val bodySheetDraft = state.bodySheet
            if (
                state.screen == AppScreen.BodyBasics &&
                bodySheetDraft.sheet != BodySheet.NONE
            ) {
                when (bodySheetDraft.sheet) {
                    BodySheet.SEX -> {
                        BodySexSheet(
                            draft = bodySheetDraft,
                            onSelect = { chosen ->
                                if (chosen == bodySheetDraft.sex) {
                                    if (!settingsBusy) state.closeBodySheet()
                                } else {
                                    writeSetting(
                                        write = { bodyActions.setSex(chosen) },
                                        close = state::closeBodySheet,
                                    )
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    BodySheet.HEIGHT -> {
                        BodyNumberSheet(
                            title = stringResource(Res.string.body_height),
                            text = bodySheetDraft.input,
                            unit = stringResource(Res.string.body_unit_cm),
                            hint = null,
                            error = if (bodySheetDraft.error) {
                                stringResource(Res.string.body_error_height)
                            } else {
                                null
                            },
                            fieldWidth = 140.dp,
                            keyboardType = KeyboardType.Decimal,
                            clean = ::cleanHeightText,
                            onText = { raw ->
                                state.changeBodySheet(
                                    bodySheetDraft.copy(
                                        input = raw,
                                        error = false,
                                    ),
                                )
                            },
                            onSave = {
                                val value = if (bodySheetDraft.input.isEmpty()) {
                                    null
                                } else {
                                    parseHeightMillimetres(bodySheetDraft.input)
                                        ?.takeIf(::isValidHeight)
                                }
                                if (bodySheetDraft.input.isNotEmpty() && value == null) {
                                    state.changeBodySheet(bodySheetDraft.copy(error = true))
                                } else {
                                    writeSetting(
                                        write = { bodyActions.setHeight(value) },
                                        close = state::closeBodySheet,
                                    )
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    BodySheet.BIRTH -> {
                        val currentToday = { today }
                        BodyNumberSheet(
                            title = stringResource(Res.string.body_birth),
                            text = bodySheetDraft.input,
                            unit = null,
                            hint = stringResource(Res.string.body_birth_why),
                            error = if (bodySheetDraft.error) {
                                stringResource(Res.string.body_error_birth)
                            } else {
                                null
                            },
                            fieldWidth = 230.dp,
                            keyboardType = KeyboardType.Number,
                            clean = ::cleanBirthDate,
                            onText = { raw ->
                                state.changeBodySheet(
                                    bodySheetDraft.copy(
                                        input = raw,
                                        error = false,
                                    ),
                                )
                            },
                            onSave = {
                                val value = if (bodySheetDraft.input.isEmpty()) {
                                    null
                                } else {
                                    parseBirthDate(bodySheetDraft.input, currentToday())
                                }
                                if (bodySheetDraft.input.isNotEmpty() && value == null) {
                                    state.changeBodySheet(bodySheetDraft.copy(error = true))
                                } else {
                                    writeSetting(
                                        write = { bodyActions.setBirthDate(value) },
                                        close = state::closeBodySheet,
                                    )
                                }
                            },
                            onClose = state::back,
                        )
                    }

                    BodySheet.NONE -> Unit
                }
            }

            val bodyMeasureDraft = state.bodyMeasure
            if (
                bodyMeasureDraft != null &&
                (
                    state.screen == AppScreen.BodyBasics ||
                        state.screen == AppScreen.BodyComposition ||
                        state.screen == AppScreen.BodyGirths ||
                        state.screen == AppScreen.BodyMetric
                    )
            ) {
                val records = bodyRecordsState.value
                BodyMeasureSheet(
                    draft = bodyMeasureDraft,
                    records = records,
                    today = today,
                    decimalSeparator = separator,
                    onDraft = state::changeBodyMeasure,
                    onOpenDate = {
                        state.bodyMeasure?.let { current ->
                            state.changeBodyMeasure(
                                current.copy(
                                    calendarOpen = true,
                                    calendarMonth = YearMonth.of(current.day),
                                ),
                            )
                        }
                    },
                    onSave = { saveBodyMeasure(bodyMeasureDraft) },
                    onDelete = { deleteBodyMeasure(bodyMeasureDraft) },
                    onClose = state::back,
                    modifier = if (bodyMeasureDraft.calendarOpen) {
                        Modifier.clearAndSetSemantics {}
                    } else {
                        Modifier
                    },
                    unit = weightUnit,
                )
            }

            if (bodyMeasureDraft != null && bodyMeasureDraft.calendarOpen) {
                val records = bodyRecordsState.value
                DateSheet(
                    today = today,
                    selected = bodyMeasureDraft.day,
                    marked = bodyMeasureMarkedDays(records, bodyMeasureDraft),
                    month = bodyMeasureDraft.calendarMonth ?: YearMonth.of(bodyMeasureDraft.day),
                    onMonth = { target ->
                        state.bodyMeasure?.let { current ->
                            state.changeBodyMeasure(current.copy(calendarMonth = target))
                        }
                    },
                    onSelect = { day ->
                        state.bodyMeasure?.let { current ->
                            state.changeBodyMeasure(
                                changeBodyMeasureDay(current, day, records, separator, weightUnit),
                            )
                        }
                    },
                    onClose = {
                        state.bodyMeasure?.let { current ->
                            state.changeBodyMeasure(current.copy(calendarOpen = false))
                        }
                    },
                )
            }

            val bodyEntryDraft = state.bodyEntry
            if (
                state.screen == AppScreen.BodyEntry &&
                bodyEntryDraft != null &&
                bodyEntryDraft.calendarOpen
            ) {
                val records = bodyRecordsState.value
                DateSheet(
                    today = today,
                    selected = bodyEntryDraft.day,
                    marked = bodyMarkedDays(records, bodyEntryDraft.part),
                    month = bodyEntryDraft.calendarMonth ?: YearMonth.of(bodyEntryDraft.day),
                    onMonth = { target ->
                        state.bodyEntry?.let { current ->
                            state.changeBodyEntry(current.copy(calendarMonth = target))
                        }
                    },
                    onSelect = { day ->
                        state.bodyEntry?.let { current ->
                            state.changeBodyEntry(
                                changeBodyEntryDay(current, day, records, separator, weightUnit),
                            )
                        }
                    },
                    onClose = {
                        state.bodyEntry?.let { current ->
                            state.changeBodyEntry(current.copy(calendarOpen = false))
                        }
                    },
                )
            }

            if (
                state.screen == AppScreen.BodyEntry &&
                bodyEntryDraft != null &&
                bodyEntryDraft.ask
            ) {
                BodyEntryAskSheet(
                    onSave = {
                        val current = state.bodyEntry
                        if (current != null) {
                            state.changeBodyEntry(current.copy(ask = false))
                            saveBodyEntry(current)
                        }
                    },
                    onDiscard = { state.closeBodyEntry() },
                    onClose = { state.back() },
                )
            }

            when (state.backup.sheet) {
                BackupSheet.SAVE_PASSWORD -> BackupPasswordSheet(
                    title = stringResource(Res.string.backup_password_title),
                    note = stringResource(Res.string.backup_password_warning),
                    password = state.backup.password,
                    error = null,
                    confirmText = stringResource(Res.string.backup_save_file),
                    confirmEnabled = state.backup.password.length >=
                        BackupFormat.MIN_PASSWORD_LENGTH,
                    loading = state.backup.busy == BackupBusy.SAVING ||
                        state.backup.busy == BackupBusy.SAVING_CURRENT,
                    onPassword = { text ->
                        if (state.backup.busy == BackupBusy.NONE) {
                            state.backup.updatePassword(text)
                        }
                    },
                    onConfirm = { scope.launch { backupFlow.confirmSavePassword() } },
                    onClose = {
                        if (state.backup.busy == BackupBusy.NONE) state.back()
                    },
                )

                BackupSheet.OPEN_PASSWORD -> BackupPasswordSheet(
                    title = stringResource(Res.string.backup_open_title),
                    note = null,
                    password = state.backup.password,
                    error = if (state.backup.error) {
                        stringResource(Res.string.backup_password_wrong)
                    } else {
                        null
                    },
                    confirmText = stringResource(Res.string.backup_open_confirm),
                    confirmEnabled = state.backup.password.isNotEmpty(),
                    loading = state.backup.busy == BackupBusy.OPENING,
                    onPassword = { text ->
                        if (state.backup.busy == BackupBusy.NONE) {
                            state.backup.updatePassword(text)
                        }
                    },
                    onConfirm = { scope.launch { backupFlow.confirmOpenPassword() } },
                    onClose = {
                        if (state.backup.busy == BackupBusy.NONE) state.back()
                    },
                )

                BackupSheet.PREVIEW -> {
                    val preview = state.backup.preview
                    if (preview != null) {
                        BackupPreviewSheet(
                            preview = preview,
                            current = state.backup.currentCounts,
                            busy = state.backup.busy != BackupBusy.NONE,
                            loadingReplace = state.backup.busy == BackupBusy.RESTORING,
                            loadingSaveFirst = state.backup.busy == BackupBusy.SAVING_CURRENT,
                            onReplace = { scope.launch { backupFlow.replace() } },
                            onSaveFirst = { scope.launch { backupFlow.saveCurrentFirst() } },
                            onClose = {
                                if (state.backup.busy == BackupBusy.NONE) state.back()
                            },
                            today = today,
                            zone = zone,
                        )
                    }
                }

                BackupSheet.NONE -> Unit
            }

            val infoTopic = state.info
            if (infoTopic != null) {
                InfoSheet(
                    topic = infoTopic,
                    onClose = state::closeInfo,
                )
            }

            if (blocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes
                                        .forEach { it.consume() }
                                }
                            }
                        },
                )
            }

            val currentMessage = message
            if (currentMessage != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.text)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = currentMessage,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.background,
                    )
                }
            }
        }
            if (locked) {
                LockScreen(
                    onOpen = lock::open,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        }
    }
}

@Composable
private fun TimerGoalEffect(
    timer: SetTimer,
    now: () -> Instant,
    onTimerGoal: () -> Unit,
) {
    val currentOnGoal by rememberUpdatedState(onTimerGoal)
    LaunchedEffect(timer) {
        val first = now()
        val goalAt = timer.goalAt
        if (first > goalAt) return@LaunchedEffect
        while (true) {
            val time = now()
            if (time >= goalAt) {
                if (time - goalAt <= 3.seconds) currentOnGoal()
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
    }
}

/** The title of the screen below a page, shown as its back label. */
@Composable
private fun originTitle(origin: AppScreen): String = when (origin) {
    AppScreen.Home -> stringResource(Res.string.title_workouts)
    AppScreen.Menu -> stringResource(Res.string.menu)
    AppScreen.Food -> stringResource(Res.string.food_title)
    AppScreen.History -> stringResource(Res.string.history)
    AppScreen.Settings -> stringResource(Res.string.settings)
    AppScreen.SettingsData -> stringResource(Res.string.settings_data)
    AppScreen.SettingsBackup -> stringResource(Res.string.settings_backup)
    AppScreen.SettingsApp -> stringResource(Res.string.settings_app)
    AppScreen.Body -> stringResource(Res.string.body_title)
    AppScreen.Intakes -> stringResource(Res.string.menu_supplements)
    else -> stringResource(Res.string.title_workouts)
}

/** The title of the screen below a body entry or metric page, shown as its back label. */
@Composable
private fun bodyBackTitle(origin: AppScreen): String {
    val body = stringResource(Res.string.body_title)
    val basic = stringResource(Res.string.body_basic)
    val composition = stringResource(Res.string.body_composition)
    val girth = stringResource(Res.string.body_girth)
    return when (origin) {
        AppScreen.BodyBasics -> basic
        AppScreen.BodyComposition -> composition
        AppScreen.BodyGirths -> girth
        else -> body
    }
}

@Composable
private fun ActivityGoalEffect(
    timer: ActivityTimer,
    plannedSeconds: Int,
    now: () -> Instant,
    onTimerGoal: () -> Unit,
) {
    val currentOnGoal by rememberUpdatedState(onTimerGoal)
    LaunchedEffect(timer, plannedSeconds) {
        val since = timer.runningSince ?: return@LaunchedEffect
        if (plannedSeconds <= 0) return@LaunchedEffect
        if (timer.accumulatedSeconds >= plannedSeconds) return@LaunchedEffect
        val remaining = plannedSeconds - timer.accumulatedSeconds
        val goalAt = since + remaining.seconds
        val first = now()
        if (first > goalAt) return@LaunchedEffect
        while (true) {
            val time = now()
            if (time >= goalAt) {
                if (time - goalAt <= 3.seconds) currentOnGoal()
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
    }
}

@Composable
internal fun rememberRunningMinutes(startedAt: Instant?, now: () -> Instant): Int {
    var minutes by remember(startedAt) {
        mutableStateOf(if (startedAt == null) 0 else minutesSince(startedAt, now()))
    }
    LaunchedEffect(startedAt) {
        val start = startedAt ?: return@LaunchedEffect
        while (true) {
            val current = now()
            minutes = minutesSince(start, current)
            val elapsedMs = (current - start).inWholeMilliseconds.coerceAtLeast(0)
            delay(60_000L - elapsedMs % 60_000L)
        }
    }
    return minutes
}

private fun minutesSince(startedAt: Instant, now: Instant): Int =
    (now - startedAt).inWholeMinutes.coerceAtLeast(0).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

private fun normalizedSetValues(kind: SetKind, values: SetValues): SetValues = when (kind) {
    SetKind.WEIGHT_REPS -> SetValues(weightGrams = values.weightGrams, reps = values.reps)
    SetKind.REPS -> SetValues(reps = values.reps)
    SetKind.TIME -> SetValues(seconds = values.seconds)
    SetKind.DISTANCE_TIME -> SetValues(seconds = values.seconds, meters = values.meters)
}

@Composable
private fun equipmentLabel(equipment: Equipment): String? = when (equipment) {
    Equipment.BARBELL -> stringResource(Res.string.equipment_barbell)
    Equipment.DUMBBELL -> stringResource(Res.string.equipment_dumbbells)
    Equipment.MACHINE -> stringResource(Res.string.equipment_machine)
    Equipment.BODYWEIGHT -> stringResource(Res.string.equipment_bodyweight)
    Equipment.CABLE -> stringResource(Res.string.equipment_cable)
    Equipment.KETTLEBELL -> stringResource(Res.string.equipment_kettlebell)
    Equipment.PULLUP_BAR -> stringResource(Res.string.equipment_pullup_bar)
    Equipment.AB_WHEEL -> stringResource(Res.string.equipment_ab_wheel)
    Equipment.NONE -> null
}

@Composable
private fun AppProgram(
    state: AppState,
    program: Program,
    actions: ProgramActions,
    library: ExerciseLibrary,
    localeLanguage: String,
    saveChangesFailed: String,
    onPending: (String) -> Unit,
    onEdit: () -> Unit,
    onSchedule: () -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onMessage: (String) -> Unit,
    focusManager: FocusManager,
    scope: CoroutineScope,
    workout: Workout?,
) {
    var busy by remember { mutableStateOf(false) }
    val separator = stringResource(Res.string.decimal_separator).first()
    val weightUnit = LocalWeightUnit.current
    val unknownName = stringResource(Res.string.unknown_exercise)
    val known = program.items.map { item ->
        library.display(item.exerciseId, localeLanguage, unknownName) to item
    }
    val exercises = known.count { it.first.section == CatalogSection.EXERCISE }
    val activities = known.count { it.first.section == CatalogSection.ACTIVITY }
    val screenItems = known.map { (entry, item) ->
        val draft = item.toDraftOrUnknown(library, separator, weightUnit)
        NewProgramItem(
            id = item.exerciseId,
            name = entry.name,
            details = itemDetails(draft),
            move = figureMove(entry.move),
        )
    }
    val start = when {
        workout == null -> if (screenItems.isEmpty()) ProgramStart.EMPTY else ProgramStart.READY
        workout.programId == program.id -> ProgramStart.RUNNING_THIS
        else -> ProgramStart.RUNNING_OTHER
    }
    val programState = ProgramState(
        name = program.name,
        color = program.color,
        countText = countText(exercises, activities),
        scheduleText = scheduleText(program.schedule),
        items = screenItems,
        start = start,
        runningName = workout?.name ?: "",
    )
    Box(modifier = Modifier.fillMaxSize()) {
        ProgramScreen(
            state = programState,
            onBack = state::back,
            onMenu = state::openProgramMenu,
            onEdit = onEdit,
            onSchedule = onSchedule,
            onItem = { exerciseId ->
                val item = program.items.firstOrNull { it.exerciseId == exerciseId }
                val draft = item?.toDraft(library, separator, weightUnit)
                if (draft != null) state.openSheet(draft, isNew = false)
            },
            onAddItem = {
                focusManager.clearFocus()
                state.openPicker()
            },
            onStart = onStart,
            onResume = onResume,
            modifier = if (
                state.sheet != null || state.menu != ProgramMenu.NONE ||
                    state.notificationsSheet || state.repeatProgramId != null
            ) {
                Modifier.clearAndSetSemantics {}
            } else {
                Modifier
            },
        )
        if (state.menu != ProgramMenu.NONE) {
            val menuTitle = stringResource(Res.string.menu_program_title, program.name)
            val copyText = stringResource(Res.string.make_copy)
            val copyName = stringResource(Res.string.copy_name, program.name)
            val dangerText = stringResource(Res.string.delete_program)
            val question = stringResource(Res.string.delete_program_question, program.name)
            val note = stringResource(Res.string.delete_program_note)
            val confirm = stringResource(Res.string.delete_confirm)
            MenuSheet(
                title = menuTitle,
                actions = listOf(
                    MenuAction(copyText) {
                        if (!busy) {
                            busy = true
                            val id = program.id
                            scope.launch {
                                try {
                                    val newId = actions.copy(id, copyName)
                                    state.showCopy(id, newId)
                                    if (state.programId == newId) onPending(newId)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    onMessage(saveChangesFailed)
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                ),
                danger = dangerText,
                question = question,
                note = note,
                confirm = confirm,
                asking = state.menu == ProgramMenu.ASK_DELETE,
                onAsk = state::askDelete,
                onConfirm = {
                    if (!busy) {
                        busy = true
                        val id = program.id
                        scope.launch {
                            try {
                                actions.delete(id)
                                state.leaveProgram(id)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                onMessage(saveChangesFailed)
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                onClose = state::closeMenu,
            )
        }
    }
}
