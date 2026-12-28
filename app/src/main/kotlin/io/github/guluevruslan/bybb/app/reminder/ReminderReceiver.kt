package io.github.guluevruslan.bybb.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import kotlinx.datetime.LocalDate

/** Receives the reminder alarm and the notification actions. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != ReminderNotifications.ACTION_CHECK &&
            action != ReminderNotifications.ACTION_SNOOZE &&
            action != ReminderNotifications.ACTION_SNOOZED
        ) {
            return
        }
        val app = context.applicationContext as BybbApplication
        val pending = goAsync()
        app.scope.launchReceiverWork(
            timeoutMillis = RECEIVER_TIMEOUT_MILLIS,
            onFinished = { pending.finish() },
        ) {
            if (!app.awaitDatabase()) return@launchReceiverWork
            val reminders = app.reminders
            when (action) {
                ReminderNotifications.ACTION_CHECK -> reminders.check()
                ReminderNotifications.ACTION_SNOOZE -> {
                    val programId = intent.getStringExtra(ReminderNotifications.EXTRA_PROGRAM_ID)
                    val day = intent.getStringExtra(ReminderNotifications.EXTRA_DAY)
                        ?.let { LocalDate.parse(it) }
                    if (programId != null && day != null) {
                        reminders.snooze(programId, day)
                    }
                }
                ReminderNotifications.ACTION_SNOOZED -> {
                    val programId = intent.getStringExtra(ReminderNotifications.EXTRA_PROGRAM_ID)
                    val day = intent.getStringExtra(ReminderNotifications.EXTRA_DAY)
                        ?.let { LocalDate.parse(it) }
                    if (programId != null && day != null) {
                        reminders.showSnoozed(programId, day)
                    }
                }
            }
        }
    }
}
