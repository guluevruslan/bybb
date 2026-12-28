package io.github.guluevruslan.bybb.core.intake

/** How often a reminder repeats until the intake is marked. */
sealed interface ReminderMode {
    data object Once : ReminderMode

    data class Repeat(val minutes: Int) : ReminderMode {
        init {
            require(minutes in 15..720) { "minutes must be between 15 and 720, was $minutes" }
            require(minutes % 15 == 0) { "minutes must be a multiple of 15, was $minutes" }
        }
    }
}

/** The allowed lead time in minutes before an intake. */
const val REMIND_BEFORE_MINUTES_MIN = 1
const val REMIND_BEFORE_MINUTES_MAX = 1440

/** Returns [minutes] when it is a valid lead time, otherwise null. */
fun validRemindBeforeMinutes(minutes: Int?): Int? =
    minutes?.takeIf { it in REMIND_BEFORE_MINUTES_MIN..REMIND_BEFORE_MINUTES_MAX }

/**
 * Reminder options of an item. [mode] null means the mode of the settings.
 * [nightRepeats] allows repeats at night, [showName] shows the name on the lock screen.
 * [beforeMinutes] null means a reminder at the time of the intake, otherwise the lead
 * time in minutes before it.
 */
data class IntakeReminder(
    val on: Boolean = false,
    val mode: ReminderMode? = null,
    val nightRepeats: Boolean = false,
    val showName: Boolean = false,
    val beforeMinutes: Int? = null,
) {
    init {
        require(beforeMinutes == validRemindBeforeMinutes(beforeMinutes)) {
            "beforeMinutes must be null or between $REMIND_BEFORE_MINUTES_MIN and " +
                "$REMIND_BEFORE_MINUTES_MAX, was $beforeMinutes"
        }
    }
}
