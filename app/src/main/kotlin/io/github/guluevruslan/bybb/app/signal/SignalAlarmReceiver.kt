package io.github.guluevruslan.bybb.app.signal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.app.reminder.RECEIVER_TIMEOUT_MILLIS
import io.github.guluevruslan.bybb.app.reminder.launchReceiverWork
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.settings.duringWorkoutAllowed
import io.github.guluevruslan.bybb.data.currentSignals
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Receives the safety alarm of a workout signal and delivers it once. */
class SignalAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val signal = SignalAlarms.signalOf(intent) ?: return
        val app = context.applicationContext as BybbApplication
        val pending = goAsync()
        app.scope.launchReceiverWork(
            timeoutMillis = RECEIVER_TIMEOUT_MILLIS,
            onFinished = { pending.finish() },
        ) {
            if (!app.awaitDatabase()) return@launchReceiverWork
            val workout = app.workouts.running.first() ?: return@launchReceiverWork
            val notifications = app.settings.notifications.first()
            val duringWorkoutOn = duringWorkoutAllowed(notifications, workout.notifyDuring)
            if (!duringWorkoutOn) return@launchReceiverWork
            // A rest that was extended, skipped or paused no longer has this signal.
            if (signal !in workout.currentSignals()) return@launchReceiverWork
            val schedule = app.signals
            val now = Clock.System.now()
            if (!alarmDelivers(signal.at, now, schedule.wasFired(signal))) {
                return@launchReceiverWork
            }
            if (!schedule.claimFired(signal)) return@launchReceiverWork
            val library = try {
                ExerciseLibrary(app.exercises.own.first())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                ExerciseLibrary()
            }
            val settings = app.settings.settings.first()
            val item = signal.itemId?.let { id -> workout.items.firstOrNull { it.id == id } }
            fireSignal(
                context = context.applicationContext,
                app = app,
                workout = workout,
                signal = signal,
                item = item,
                library = library,
                weightUnit = settings.weightUnit,
                duringWorkoutOn = duringWorkoutOn,
            )
        }
    }
}
