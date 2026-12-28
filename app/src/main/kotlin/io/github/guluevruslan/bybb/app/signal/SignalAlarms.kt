package io.github.guluevruslan.bybb.app.signal

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.WorkoutSignal
import kotlin.time.Instant

/** Ordinary alarms for the signals of a running workout, one for every signal. */
object SignalAlarms {
    const val ACTION_ALARM = "io.github.guluevruslan.bybb.action.SIGNAL_ALARM"

    private const val REQUEST_ALARM = 31
    private const val EXTRA_KIND = "kind"
    private const val EXTRA_ITEM_ID = "item_id"
    private const val EXTRA_AT = "at"

    private val scheduled = mutableSetOf<WorkoutSignal>()

    @Synchronized
    fun replace(context: Context, signals: List<WorkoutSignal>, now: Instant) {
        val planned = signalAlarms(signals.distinct(), now)
        val wanted = planned.map { it.signal }.toSet()
        for (old in scheduled - wanted) cancel(context, old)
        for (alarm in planned) {
            // An alarm already due is left as it is; the service handles a
            // signal within its own minute, and a stale one is not re-armed.
            if (alarm.at >= now) set(context, alarm.signal, alarm.at)
        }
        scheduled.clear()
        scheduled.addAll(wanted)
    }

    @Synchronized
    fun cancelAll(context: Context) {
        for (signal in scheduled.toList()) cancel(context, signal)
        scheduled.clear()
    }

    internal fun signalOf(intent: Intent): WorkoutSignal? {
        if (intent.action != ACTION_ALARM) return null
        val kindName = intent.getStringExtra(EXTRA_KIND) ?: return null
        val kind = SignalKind.entries.firstOrNull { it.name == kindName } ?: return null
        val millis = intent.getLongExtra(EXTRA_AT, Long.MIN_VALUE)
        if (millis == Long.MIN_VALUE) return null
        val at = try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return WorkoutSignal(
            kind = kind,
            itemId = intent.getStringExtra(EXTRA_ITEM_ID),
            at = at,
        )
    }

    private fun set(context: Context, signal: WorkoutSignal, at: Instant) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            at.toEpochMilliseconds(),
            pendingIntent(context, signal),
        )
    }

    private fun cancel(context: Context, signal: WorkoutSignal) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context, signal))
    }

    private fun pendingIntent(context: Context, signal: WorkoutSignal): PendingIntent {
        val intent = Intent(context, SignalAlarmReceiver::class.java)
            .setAction(ACTION_ALARM)
            .setData(signalUri(signal))
            .putExtra(EXTRA_KIND, signal.kind.name)
            .putExtra(EXTRA_ITEM_ID, signal.itemId)
            .putExtra(EXTRA_AT, signal.at.toEpochMilliseconds())
        return PendingIntent.getBroadcast(
            context,
            REQUEST_ALARM,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun signalUri(signal: WorkoutSignal): Uri =
        Uri.Builder()
            .scheme("bybb")
            .authority("signal")
            .appendPath(signal.kind.name)
            .appendPath(signal.at.toEpochMilliseconds().toString())
            .appendQueryParameter("item", signal.itemId.orEmpty())
            .build()
}
