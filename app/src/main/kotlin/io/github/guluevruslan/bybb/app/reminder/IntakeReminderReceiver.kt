package io.github.guluevruslan.bybb.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Receives the intake alarm and the notification actions. */
class IntakeReminderReceiver : BroadcastReceiver() {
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
        val ACTIONS = setOf(
            IntakeNotifications.ACTION_CHECK,
            IntakeNotifications.ACTION_TAKEN,
            IntakeNotifications.ACTION_SKIP,
            IntakeNotifications.ACTION_SNOOZE,
        )
    }
}
