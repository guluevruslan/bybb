package io.github.guluevruslan.bybb.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Receives the intake alarm and the notification actions. */
class IntakeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ACTIONS) return
        val app = context.applicationContext as BybbApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                withTimeoutOrNull(TIMEOUT_MILLIS) {
                    val reminders = app.intakeReminders
                    when (action) {
                        IntakeNotifications.ACTION_CHECK -> reminders.check()
                        IntakeNotifications.ACTION_TAKEN -> {
                            val slot = slotOf(intent)
                            if (slot != null) {
                                reminders.take(slot, itemIdsOf(intent))
                            }
                        }
                        IntakeNotifications.ACTION_SKIP -> {
                            val slot = slotOf(intent)
                            if (slot != null) {
                                reminders.skip(slot, itemIdsOf(intent))
                            }
                        }
                        IntakeNotifications.ACTION_SNOOZE -> {
                            val slot = slotOf(intent)
                            if (slot != null) reminders.snooze(slot)
                        }
                    }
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

    private fun slotOf(intent: Intent): IntakeSlot? {
        val day = intent.getStringExtra(IntakeNotifications.EXTRA_SLOT_DAY) ?: return null
        val time = intent.getStringExtra(IntakeNotifications.EXTRA_SLOT_TIME) ?: return null
        return try {
            IntakeSlot(LocalDate.parse(day), LocalTime.parse(time))
        } catch (_: Exception) {
            null
        }
    }

    private fun itemIdsOf(intent: Intent): Set<String> =
        intent.getStringArrayExtra(IntakeNotifications.EXTRA_ITEM_IDS)?.toSet().orEmpty()

    private companion object {
        const val TIMEOUT_MILLIS = 8_000L
        val ACTIONS = setOf(
            IntakeNotifications.ACTION_CHECK,
            IntakeNotifications.ACTION_TAKEN,
            IntakeNotifications.ACTION_SKIP,
            IntakeNotifications.ACTION_SNOOZE,
        )
    }
}
