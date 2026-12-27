package io.github.guluevruslan.bybb.core.schedule

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/** A snoozed workout reminder: the planned [day] of the program and the time it is due. */
data class WorkoutSnooze(val programId: String, val day: LocalDate, val until: Instant)
