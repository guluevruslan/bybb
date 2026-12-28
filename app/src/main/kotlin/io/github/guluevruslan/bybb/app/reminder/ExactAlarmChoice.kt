package io.github.guluevruslan.bybb.app.reminder

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** API level from which exact alarms need the SCHEDULE_EXACT_ALARM permission. */
const val EXACT_ALARM_PERMISSION_SDK = 31

/** How much later the ordinary backup alarm of an exact intake check fires. */
const val INTAKE_ALARM_BACKUP_DELAY_MINUTES = 5

/** Which intake check alarms to set for one moment. */
data class IntakeAlarmPlan(
    val exactAt: Instant?,
    val ordinaryAt: Instant?,
    val backupAt: Instant?,
)

/**
 * Whether an intake alarm should be exact. Exact alarms need the setting on and, from
 * API 31, the permission of the phone; before API 31 they always work.
 */
fun intakeAlarmExact(exactTime: Boolean, sdkInt: Int, permission: Boolean): Boolean =
    exactTime && (sdkInt < EXACT_ALARM_PERMISSION_SDK || permission)

/**
 * The alarms to set at [at]: with [exact] an exact alarm and an ordinary backup alarm five
 * minutes later, because Android removes exact alarms without a broadcast when the access
 * to alarms is taken away. Without exactness one ordinary alarm at [at].
 */
fun intakeAlarmPlan(at: Instant, exact: Boolean): IntakeAlarmPlan =
    if (exact) {
        IntakeAlarmPlan(
            exactAt = at,
            ordinaryAt = null,
            backupAt = at + INTAKE_ALARM_BACKUP_DELAY_MINUTES.minutes,
        )
    } else {
        IntakeAlarmPlan(exactAt = null, ordinaryAt = at, backupAt = null)
    }
