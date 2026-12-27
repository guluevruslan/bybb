package io.github.guluevruslan.bybb.app.reminder

/** API level from which exact alarms need the SCHEDULE_EXACT_ALARM permission. */
const val EXACT_ALARM_PERMISSION_SDK = 31

/**
 * Whether an intake alarm should be exact. Exact alarms need the setting on and, from
 * API 31, the permission of the phone; before API 31 they always work.
 */
fun intakeAlarmExact(exactTime: Boolean, sdkInt: Int, permission: Boolean): Boolean =
    exactTime && (sdkInt < EXACT_ALARM_PERMISSION_SDK || permission)
