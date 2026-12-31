package io.github.guluevruslan.bybb.ui.notification

import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What a notification is about. The system keeps it as text and gives it back after a tap. */
sealed interface NotificationTarget {
    data class Workout(val programId: String, val day: LocalDate) : NotificationTarget

    data class Intake(val slot: IntakeSlot, val itemIds: List<String>) : NotificationTarget

    data class Course(val itemId: String, val day: LocalDate) : NotificationTarget

    data object Signal : NotificationTarget

    /** Notifications of one thread belong together and are taken back together. */
    val thread: String
        get() = when (this) {
            is Workout -> "$WORKOUT$SEPARATOR$programId"
            is Intake -> "$INTAKE$SEPARATOR${slot.day}$SEPARATOR${slot.time}"
            is Course -> "$COURSE$SEPARATOR$itemId"
            Signal -> SIGNAL
        }

    fun encode(): String = when (this) {
        is Workout -> listOf(WORKOUT, day, programId)
        is Intake -> listOf(INTAKE, slot.day, slot.time) + itemIds
        is Course -> listOf(COURSE, day, itemId)
        Signal -> listOf(SIGNAL)
    }.joinToString(SEPARATOR)

    companion object {
        private const val SEPARATOR = "|"
        private const val WORKOUT = "workout"
        private const val INTAKE = "intake"
        private const val COURSE = "course"
        private const val SIGNAL = "signal"

        /** The target of [text], or null when it is damaged or from an unknown version. */
        fun decode(text: String?): NotificationTarget? {
            val parts = text?.split(SEPARATOR) ?: return null
            return try {
                when (parts[0]) {
                    WORKOUT -> Workout(programId = parts[2], day = LocalDate.parse(parts[1]))
                    INTAKE -> Intake(
                        slot = IntakeSlot(LocalDate.parse(parts[1]), LocalTime.parse(parts[2])),
                        itemIds = parts.drop(3),
                    )
                    COURSE -> Course(itemId = parts[2], day = LocalDate.parse(parts[1]))
                    SIGNAL -> Signal
                    else -> null
                }
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IndexOutOfBoundsException) {
                null
            }
        }
    }
}
