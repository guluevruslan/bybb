package io.github.guluevruslan.bybb.core.settings

import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.ReminderMode

/** A group of notifications on the Notifications settings page. */
enum class NotificationGroup {
    WORKOUTS,
    INTAKES,
}

/** One kind inside a notification group. */
enum class NotificationKind {
    WORKOUT_REMINDERS,
    DURING_WORKOUT,
    TIME_TO_TAKE,
    COURSE,
}

/**
 * Whether a workout may notify during the workout. A choice of the program is
 * null when the person did not choose; then the settings decide. A switched off
 * group or kind always wins over the choice of the program.
 */
fun duringWorkoutAllowed(settings: NotificationSettings, choice: Boolean?): Boolean = when {
    !settings.duringWorkoutOn -> false
    choice != null -> choice
    else -> true
}

/**
 * Notification settings of the app. [workouts] and [intakes] are the main switches of
 * their groups; a group that is off remembers its kinds. The effective values combine
 * the main switch with the kind.
 */
data class NotificationSettings(
    val workouts: Boolean = false,
    val workoutReminders: Boolean = true,
    val duringWorkout: Boolean = true,
    val intakes: Boolean = false,
    val takeOn: Boolean = true,
    val mode: ReminderMode = ReminderMode.Once,
    val course: Boolean = true,
    val exactTime: Boolean = false,
) {
    val workoutRemindersOn: Boolean get() = workouts && workoutReminders

    val duringWorkoutOn: Boolean get() = workouts && duringWorkout

    val takeOnEffective: Boolean get() = intakes && takeOn

    val courseEffective: Boolean get() = intakes && course

    /** The effective intake reminder settings of the repository. */
    val intakeReminders: IntakeReminderSettings
        get() = IntakeReminderSettings(
            on = takeOnEffective,
            mode = mode,
            course = courseEffective,
        )

    /** The kinds of [group], in the order they are shown. */
    fun kindsOf(group: NotificationGroup): List<NotificationKind> = when (group) {
        NotificationGroup.WORKOUTS -> listOf(
            NotificationKind.WORKOUT_REMINDERS,
            NotificationKind.DURING_WORKOUT,
        )
        NotificationGroup.INTAKES -> listOf(
            NotificationKind.TIME_TO_TAKE,
            NotificationKind.COURSE,
        )
    }

    /** The raw value of [kind], regardless of the main switch of its group. */
    fun isKindOn(kind: NotificationKind): Boolean = when (kind) {
        NotificationKind.WORKOUT_REMINDERS -> workoutReminders
        NotificationKind.DURING_WORKOUT -> duringWorkout
        NotificationKind.TIME_TO_TAKE -> takeOn
        NotificationKind.COURSE -> course
    }

    /** The raw main switch of [group]. */
    fun isGroupOn(group: NotificationGroup): Boolean = when (group) {
        NotificationGroup.WORKOUTS -> workouts
        NotificationGroup.INTAKES -> intakes
    }

    /** How many kinds of [group] are on. */
    fun onCount(group: NotificationGroup): Int = kindsOf(group).count { isKindOn(it) }

    /**
     * Switches one [kind]. Turning a kind on switches its group on; turning the last
     * kind of a group off switches the group off.
     */
    fun withKind(kind: NotificationKind, on: Boolean): NotificationSettings {
        val next = when (kind) {
            NotificationKind.WORKOUT_REMINDERS -> copy(workoutReminders = on)
            NotificationKind.DURING_WORKOUT -> copy(duringWorkout = on)
            NotificationKind.TIME_TO_TAKE -> copy(takeOn = on)
            NotificationKind.COURSE -> copy(course = on)
        }
        val group = groupOf(kind)
        return when {
            on -> next.withGroupSwitch(group, true)
            next.onCount(group) == 0 -> next.withGroupSwitch(group, false)
            else -> next
        }
    }

    /**
     * Switches the main switch of [group]. Switching it off keeps its kinds. Switching
     * it on keeps the kinds too; only when none of them is on it turns all of them on.
     */
    fun withGroup(group: NotificationGroup, on: Boolean): NotificationSettings {
        if (!on) return withGroupSwitch(group, false)
        if (onCount(group) > 0) return withGroupSwitch(group, true)
        return when (group) {
            NotificationGroup.WORKOUTS -> copy(
                workouts = true,
                workoutReminders = true,
                duringWorkout = true,
            )
            NotificationGroup.INTAKES -> copy(intakes = true, takeOn = true, course = true)
        }
    }

    private fun withGroupSwitch(group: NotificationGroup, on: Boolean): NotificationSettings =
        when (group) {
            NotificationGroup.WORKOUTS -> copy(workouts = on)
            NotificationGroup.INTAKES -> copy(intakes = on)
        }

    private fun groupOf(kind: NotificationKind): NotificationGroup = when (kind) {
        NotificationKind.WORKOUT_REMINDERS, NotificationKind.DURING_WORKOUT ->
            NotificationGroup.WORKOUTS
        NotificationKind.TIME_TO_TAKE, NotificationKind.COURSE -> NotificationGroup.INTAKES
    }
}
