package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.signals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import platform.AudioToolbox.AudioServicesPlayAlertSound
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Sounds the end of rest and of timers while the app is in front, also when notifications are
 * off, as on Android. In the background the system shows the notification planned before.
 */
internal suspend fun soundSignals(running: Flow<Workout?>, active: StateFlow<Boolean>) {
    combine(running, active) { workout, inFront -> workout.takeIf { inFront } }
        .collectLatest { workout ->
            if (workout == null) return@collectLatest
            var from = Clock.System.now()
            while (true) {
                val next = workout.signals(from).firstOrNull() ?: break
                delay(next.at - Clock.System.now())
                val late = Clock.System.now() - next.at
                if (late < LATE_AFTER) AudioServicesPlayAlertSound(SIGNAL_SOUND)
                from = next.at + 1.milliseconds
            }
        }
}

/** A sound of the system for a message; with the silent switch on the phone only vibrates. */
private const val SIGNAL_SOUND = 1007u
private val LATE_AFTER = 5.seconds
