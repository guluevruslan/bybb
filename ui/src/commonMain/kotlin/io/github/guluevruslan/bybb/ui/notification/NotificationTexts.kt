package io.github.guluevruslan.bybb.ui.notification

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeBeforeTime
import io.github.guluevruslan.bybb.core.intake.IntakeCourseNotification
import io.github.guluevruslan.bybb.core.intake.IntakeCourseTitle
import io.github.guluevruslan.bybb.core.intake.IntakeLineText
import io.github.guluevruslan.bybb.core.intake.IntakeSlotNotification
import io.github.guluevruslan.bybb.core.intake.IntakeSlotTitle
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.nextSet
import io.github.guluevruslan.bybb.data.reminder.PlannedNotification
import io.github.guluevruslan.bybb.data.reminder.ReminderTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_g
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_iu
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_mg
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_ml
import io.github.guluevruslan.bybb.ui.generated.resources.notification_activity_plan_done
import io.github.guluevruslan.bybb.ui.generated.resources.notification_activity_plan_title
import io.github.guluevruslan.bybb.ui.generated.resources.notification_exercises
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_at_time
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_at_time_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_capsule
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_course_last
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_course_last_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_course_public
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_course_resumes
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_course_resumes_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_drop
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_late
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_meal_after
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_meal_before
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_meal_with
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_tablet
import io.github.guluevruslan.bybb.ui.generated.resources.notification_intake_title
import io.github.guluevruslan.bybb.ui.generated.resources.notification_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_now
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_text
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_today
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_today_at
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reminder_tomorrow_at
import io.github.guluevruslan.bybb.ui.generated.resources.notification_reps
import io.github.guluevruslan.bybb.ui.generated.resources.notification_rest_over
import io.github.guluevruslan.bybb.ui.generated.resources.notification_set_distance_time
import io.github.guluevruslan.bybb.ui.generated.resources.notification_set_simple
import io.github.guluevruslan.bybb.ui.generated.resources.notification_set_weight_reps
import io.github.guluevruslan.bybb.ui.generated.resources.notification_time_for_set
import io.github.guluevruslan.bybb.ui.generated.resources.notification_timer_goal_reached
import io.github.guluevruslan.bybb.ui.generated.resources.notification_timer_goal_title
import io.github.guluevruslan.bybb.ui.generated.resources.unit_kilometers
import io.github.guluevruslan.bybb.ui.generated.resources.unit_meters
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_kg
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_lb
import io.github.guluevruslan.bybb.ui.intake.formatIntakeTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/** Which buttons a notification has. */
enum class NotificationButtons {
    /** Start the program or remind later. */
    WORKOUT_START,

    /** Only remind later: the workout is tomorrow or the program is empty. */
    WORKOUT_LATER,

    /** Taken, later, skip for one supplement. */
    INTAKE_ONE,

    /** The same for all supplements of the notification. */
    INTAKE_ALL,
}

/** A notification ready to be handed to the system for the moment [at]. */
data class NotificationContent(
    val id: String,
    val at: Instant,
    val title: String,
    val text: String,
    val buttons: NotificationButtons?,
    val target: NotificationTarget,
)

/**
 * The texts of a planned reminder in the language of the app. With [openPreviews] anyone
 * can read notifications on the locked screen, so the names of supplements are left out
 * unless the person allowed to show them. With [lockOn] the same is true for workouts.
 */
suspend fun reminderContent(
    planned: PlannedNotification,
    openPreviews: Boolean,
    lockOn: Boolean = false,
): NotificationContent =
    when (planned) {
        is PlannedNotification.Workout -> workoutContent(planned, hidden = openPreviews && lockOn)
        is PlannedNotification.Intake -> intakeContent(planned, hidden = openPreviews && !planned.slot.showNames)
        is PlannedNotification.Course -> courseContent(planned, hidden = openPreviews)
    }

private suspend fun workoutContent(
    planned: PlannedNotification.Workout,
    hidden: Boolean,
): NotificationContent {
    val reminder = planned.reminder
    val tomorrow = planned.title == ReminderTitle.TOMORROW ||
        planned.title == ReminderTitle.TOMORROW_AT_TIME
    val target = NotificationTarget.Workout(reminder.program.id, reminder.day)
    return NotificationContent(
        id = "${target.thread}|${planned.at.toEpochMilliseconds()}",
        at = planned.at,
        title = workoutTitle(planned.title, reminder.time),
        text = if (hidden) {
            getString(Res.string.notification_reminder_now)
        } else {
            programText(reminder.program)
        },
        buttons = if (reminder.program.items.isEmpty() || tomorrow) {
            NotificationButtons.WORKOUT_LATER
        } else {
            NotificationButtons.WORKOUT_START
        },
        target = target,
    )
}

private suspend fun workoutTitle(title: ReminderTitle, time: LocalTime?): String = when (title) {
    ReminderTitle.TODAY_AT_TIME -> if (time != null) {
        getString(Res.string.notification_reminder_today_at, formatIntakeTime(time))
    } else {
        getString(Res.string.notification_reminder_today)
    }
    ReminderTitle.TODAY -> getString(Res.string.notification_reminder_today)
    ReminderTitle.TOMORROW_AT_TIME -> if (time != null) {
        getString(Res.string.notification_reminder_tomorrow_at, formatIntakeTime(time))
    } else {
        getString(Res.string.notification_reminder_tomorrow)
    }
    ReminderTitle.TOMORROW -> getString(Res.string.notification_reminder_tomorrow)
    ReminderTitle.NOW -> getString(Res.string.notification_reminder_now)
}

private suspend fun programText(program: Program): String {
    val count = program.items.size
    if (count == 0) return program.name
    val exercises = getPluralString(Res.plurals.notification_exercises, count, count)
    return getString(Res.string.notification_reminder_text, program.name, exercises)
}

private suspend fun intakeContent(
    planned: PlannedNotification.Intake,
    hidden: Boolean,
): NotificationContent {
    val slot = planned.slot
    val target = NotificationTarget.Intake(slot.slot, slot.lines.map { it.itemId })
    val time = formatIntakeTime(slot.slot.time)
    return NotificationContent(
        id = "${target.thread}|${planned.at.toEpochMilliseconds()}",
        at = planned.at,
        title = when (slot.title) {
            IntakeSlotTitle.NORMAL -> getString(Res.string.notification_intake_title)
            IntakeSlotTitle.LATE -> getString(Res.string.notification_intake_late, time)
        },
        text = intakeText(slot, time, hidden),
        buttons = if (slot.takeAll) NotificationButtons.INTAKE_ALL else NotificationButtons.INTAKE_ONE,
        target = target,
    )
}

private suspend fun intakeText(slot: IntakeSlotNotification, time: String, hidden: Boolean): String {
    val before = when (slot.beforeTime) {
        IntakeBeforeTime.NONE -> null
        IntakeBeforeTime.TODAY -> getString(Res.string.notification_intake_at_time, time)
        IntakeBeforeTime.TOMORROW -> getString(Res.string.notification_intake_at_time_tomorrow, time)
    }
    if (hidden) return before.orEmpty()
    val lines = slot.lines.map { line -> lineText(line) }.joinToString("\n")
    return if (before == null) lines else "$before: $lines"
}

private suspend fun lineText(line: IntakeLineText): String =
    listOfNotNull(line.name, doseText(line), mealText(line.meal)).joinToString(", ")

private suspend fun doseText(line: IntakeLineText): String {
    val amount = line.amountText
    val unit = when (line.unit) {
        DoseUnit.CAPSULE ->
            return getPluralString(Res.plurals.notification_intake_capsule, line.quantity, amount)
        DoseUnit.TABLET ->
            return getPluralString(Res.plurals.notification_intake_tablet, line.quantity, amount)
        DoseUnit.DROP ->
            return getPluralString(Res.plurals.notification_intake_drop, line.quantity, amount)
        DoseUnit.MG -> Res.string.intake_unit_mg
        DoseUnit.G -> Res.string.intake_unit_g
        DoseUnit.ML -> Res.string.intake_unit_ml
        DoseUnit.IU -> Res.string.intake_unit_iu
    }
    return "$amount\u00A0${getString(unit)}"
}

private suspend fun mealText(meal: MealRelation): String? = when (meal) {
    MealRelation.ANY -> null
    MealRelation.BEFORE -> getString(Res.string.notification_intake_meal_before)
    MealRelation.WITH -> getString(Res.string.notification_intake_meal_with)
    MealRelation.AFTER -> getString(Res.string.notification_intake_meal_after)
}

private suspend fun courseContent(
    planned: PlannedNotification.Course,
    hidden: Boolean,
): NotificationContent {
    val notice = planned.notice
    val target = NotificationTarget.Course(notice.itemId, notice.day)
    return NotificationContent(
        id = "${target.thread}|${notice.day}",
        at = planned.at,
        title = if (hidden) getString(Res.string.notification_intake_course_public) else courseTitle(notice),
        text = if (hidden) "" else notice.itemName,
        buttons = null,
        target = target,
    )
}

private suspend fun courseTitle(notice: IntakeCourseNotification): String = getString(
    when (notice.kind) {
        IntakeCourseTitle.LAST_DAY -> if (notice.tomorrow) {
            Res.string.notification_intake_course_last_tomorrow
        } else {
            Res.string.notification_intake_course_last
        }
        IntakeCourseTitle.RESUMES -> if (notice.tomorrow) {
            Res.string.notification_intake_course_resumes_tomorrow
        } else {
            Res.string.notification_intake_course_resumes
        }
    },
)

/**
 * The texts of a [signal] of a running [workout]: the end of rest, a timer or an activity.
 * [hidden] leaves out the exercise and the set.
 */
suspend fun signalContent(
    workout: Workout,
    signal: WorkoutSignal,
    library: ExerciseLibrary,
    weightUnit: WeightUnit,
    language: String,
    hidden: Boolean = false,
): NotificationContent {
    val item = workout.items.firstOrNull { it.id == signal.itemId }
    val entry = if (hidden) null else item?.let { library.byId(it.exerciseId) }
    val title: String
    var text = ""
    when (signal.kind) {
        SignalKind.REST_END -> {
            val next = if (item != null && !item.done && entry != null) {
                workout.nextSet(item.id, entry.kind)
            } else {
                null
            }
            if (entry != null && next != null) {
                title = getString(Res.string.notification_time_for_set, next.number)
                text = setText(entry, next.values, weightUnit, language)
            } else {
                title = getString(Res.string.notification_rest_over)
            }
        }
        SignalKind.TIMER_GOAL -> {
            title = entry?.name(language) ?: getString(Res.string.notification_timer_goal_title)
            item?.timer?.goalSeconds?.let { goal ->
                text = getString(Res.string.notification_timer_goal_reached, Format.duration(goal))
            }
        }
        SignalKind.ACTIVITY_PLAN -> {
            title = entry?.name(language) ?: getString(Res.string.notification_activity_plan_title)
            item?.plannedMinutes?.let { minutes ->
                text = getString(
                    Res.string.notification_activity_plan_done,
                    getPluralString(Res.plurals.notification_minutes, minutes, minutes),
                )
            }
        }
    }
    return NotificationContent(
        id = listOf("signal", signal.kind.name, signal.itemId.orEmpty(), signal.at.toEpochMilliseconds())
            .joinToString("|"),
        at = signal.at,
        title = title,
        text = text,
        buttons = null,
        target = NotificationTarget.Signal,
    )
}

private suspend fun setText(
    entry: CatalogExercise,
    values: SetValues,
    weightUnit: WeightUnit,
    language: String,
): String {
    val name = entry.name(language)
    val separator = getString(Res.string.decimal_separator).first()
    return when (entry.kind) {
        SetKind.WEIGHT_REPS -> {
            val unit = when (weightUnit) {
                WeightUnit.KG -> Res.string.weight_unit_kg
                WeightUnit.LB -> Res.string.weight_unit_lb
            }
            val weight = Format.weight(values.weightGrams ?: 0, separator, weightUnit)
            getString(
                Res.string.notification_set_weight_reps,
                name,
                "$weight\u00A0${getString(unit)}",
                values.reps ?: 0,
            )
        }
        SetKind.REPS -> {
            val reps = values.reps ?: 0
            getString(
                Res.string.notification_set_simple,
                name,
                getPluralString(Res.plurals.notification_reps, reps, reps),
            )
        }
        SetKind.TIME -> getString(
            Res.string.notification_set_simple,
            name,
            Format.duration(values.seconds ?: 0),
        )
        SetKind.DISTANCE_TIME -> getString(
            Res.string.notification_set_distance_time,
            name,
            distanceText(values.meters ?: 0, separator),
            Format.duration(values.seconds ?: 0),
        )
    }
}

private suspend fun distanceText(meters: Int, separator: Char): String = if (meters < 1000) {
    getString(Res.string.unit_meters, meters)
} else {
    getString(Res.string.unit_kilometers, Format.thousandths(meters, separator))
}
