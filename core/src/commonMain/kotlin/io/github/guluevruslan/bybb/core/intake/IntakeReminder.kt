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

/**
 * Reminder options of an item. [mode] null means the mode of the settings.
 * [nightRepeats] allows repeats at night, [showName] shows the name on the lock screen.
 */
data class IntakeReminder(
    val on: Boolean = false,
    val mode: ReminderMode? = null,
    val nightRepeats: Boolean = false,
    val showName: Boolean = false,
)
