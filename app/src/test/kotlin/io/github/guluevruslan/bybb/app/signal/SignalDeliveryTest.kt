package io.github.guluevruslan.bybb.app.signal

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalDeliveryTest {
    @Test
    fun appOpenSoundsWithNotificationsOffAndOn() {
        assertEquals(
            SignalDelivery.SOUND,
            signalDelivery(activityStarted = true, duringWorkoutOn = false, canNotify = false),
        )
        assertEquals(
            SignalDelivery.SOUND,
            signalDelivery(activityStarted = true, duringWorkoutOn = true, canNotify = false),
        )
        assertEquals(
            SignalDelivery.SOUND,
            signalDelivery(activityStarted = true, duringWorkoutOn = true, canNotify = true),
        )
    }

    @Test
    fun backgroundNeedsTheGroupAndAPermission() {
        assertEquals(
            SignalDelivery.SILENT,
            signalDelivery(activityStarted = false, duringWorkoutOn = false, canNotify = true),
        )
        assertEquals(
            SignalDelivery.SILENT,
            signalDelivery(activityStarted = false, duringWorkoutOn = true, canNotify = false),
        )
        assertEquals(
            SignalDelivery.NOTIFICATION,
            signalDelivery(activityStarted = false, duringWorkoutOn = true, canNotify = true),
        )
    }
}
