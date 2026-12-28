package io.github.guluevruslan.bybb.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import kotlinx.coroutines.CancellationException

/** Checks reminders after a reboot, an app update or a change of the clock or time zone. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ACTIONS) return
        val app = context.applicationContext as BybbApplication
        val pending = goAsync()
        app.scope.launchReceiverWork(
            timeoutMillis = RECEIVER_TIMEOUT_MILLIS,
            onFinished = { pending.finish() },
        ) {
            if (!app.awaitDatabase()) return@launchReceiverWork
            try {
                app.reminders.check()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The intake check still runs.
            }
            app.intakeReminders.check()
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            ACTION_EXACT_ALARM_PERMISSION,
        )

        const val ACTION_EXACT_ALARM_PERMISSION =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
