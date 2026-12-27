package io.github.guluevruslan.bybb.app.signal

/** How the end of a rest or a goal is delivered. */
enum class SignalDelivery {
    /** Nothing is shown or played. */
    SILENT,

    /** Sound and vibration while the app is open. */
    SOUND,

    /** A system notification while the app is in the background. */
    NOTIFICATION,
}

/**
 * Chooses the delivery of a signal. With the app open the sound works even when
 * workout notifications are off; in the background a notification needs the group.
 */
fun signalDelivery(
    activityStarted: Boolean,
    duringWorkoutOn: Boolean,
    canNotify: Boolean,
): SignalDelivery = when {
    activityStarted -> SignalDelivery.SOUND
    !duringWorkoutOn -> SignalDelivery.SILENT
    canNotify -> SignalDelivery.NOTIFICATION
    else -> SignalDelivery.SILENT
}
