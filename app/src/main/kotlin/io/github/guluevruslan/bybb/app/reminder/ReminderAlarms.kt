package io.github.guluevruslan.bybb.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Ordinary alarms for the next reminder check and for snoozed reminders. */
object ReminderAlarms {
    private const val REQUEST_CHECK = 1
    private const val REQUEST_SNOOZE = 2
    private const val REQUEST_INTAKE_CHECK = 21
    private const val REQUEST_INTAKE_BACKUP = 22

    fun setCheck(context: Context, at: Instant) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            at.toEpochMilliseconds(),
            checkIntent(context),
        )
    }

    fun cancelCheck(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(checkIntent(context))
    }

    fun setIntakeCheck(context: Context, at: Instant, exact: Boolean) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val plan = intakeAlarmPlan(at, exact)
        if (plan.exactAt != null) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    plan.exactAt.toEpochMilliseconds(),
                    intakeCheckIntent(context, REQUEST_INTAKE_CHECK),
                )
                plan.backupAt?.let { backup ->
                    manager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        backup.toEpochMilliseconds(),
                        intakeCheckIntent(context, REQUEST_INTAKE_BACKUP),
                    )
                }
                return
            } catch (_: SecurityException) {
                // The permission was taken away between the check and this call.
            }
        }
        manager.cancel(intakeCheckIntent(context, REQUEST_INTAKE_BACKUP))
        val ordinaryAt = plan.ordinaryAt ?: at
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            ordinaryAt.toEpochMilliseconds(),
            intakeCheckIntent(context, REQUEST_INTAKE_CHECK),
        )
    }

    fun cancelIntakeCheck(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(intakeCheckIntent(context, REQUEST_INTAKE_CHECK))
        manager.cancel(intakeCheckIntent(context, REQUEST_INTAKE_BACKUP))
    }

    fun setSnooze(context: Context, programId: String, day: LocalDate, at: Instant) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            at.toEpochMilliseconds(),
            snoozeIntent(context, programId, day),
        )
    }

    private fun checkIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderNotifications.ACTION_CHECK)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CHECK,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun intakeCheckIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, IntakeReminderReceiver::class.java)
            .setAction(IntakeNotifications.ACTION_CHECK)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun snoozeIntent(context: Context, programId: String, day: LocalDate): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderNotifications.ACTION_SNOOZED)
            .setData(ReminderNotifications.reminderUri(programId))
            .putExtra(ReminderNotifications.EXTRA_PROGRAM_ID, programId)
            .putExtra(ReminderNotifications.EXTRA_DAY, day.toString())
        return PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
