package io.github.guluevruslan.bybb.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Checks reminders after a reboot, an app update or a change of the clock or time zone. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ACTIONS) return
        val app = context.applicationContext as BybbApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                withTimeoutOrNull(TIMEOUT_MILLIS) {
                    app.reminders.check()
                    app.intakeReminders.check()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // A broadcast must never crash the process.
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 8_000L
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
