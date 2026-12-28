package io.github.guluevruslan.bybb.ui

/** Why the app asks the person to turn notifications on. */
enum class NotificationAsk {
    /** The person switched on the reminder of a supplement. */
    INTAKE,

    /** The person chose a reminder in the schedule of a program. */
    PROGRAM,

    /** The first workout starts and notifications are off. */
    WORKOUT,

    /** The person switched on notifications during a workout in a program. */
    DURING_WORKOUT,

    /** A restore brought reminders that are on, but notifications are not allowed. */
    RESTORE,
}
