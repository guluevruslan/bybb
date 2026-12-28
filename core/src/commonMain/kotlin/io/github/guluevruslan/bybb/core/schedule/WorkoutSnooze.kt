package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A snoozed workout reminder: the planned [day] of the program and the time it is due. */
data class WorkoutSnooze(val programId: String, val day: LocalDate, val until: Instant)
