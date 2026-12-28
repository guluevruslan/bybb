package io.github.guluevruslan.bybb.app.signal

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSignal

/** Delivers one workout signal the same way from the service and from its alarm. */
internal fun fireSignal(
    context: Context,
    app: BybbApplication,
    workout: Workout,
    signal: WorkoutSignal,
    item: WorkoutItem?,
    library: ExerciseLibrary,
    weightUnit: WeightUnit,
    duringWorkoutOn: Boolean,
) {
    when (
        signalDelivery(
            activityStarted = app.activityStarted,
            duringWorkoutOn = duringWorkoutOn,
            canNotify = canPostNotifications(context),
        )
    ) {
        SignalDelivery.SOUND -> SignalSound.play(context)
        SignalDelivery.NOTIFICATION -> notifySignalAlert(
            context,
            SignalNotifications.alert(
                context,
                library,
                workout,
                signal,
                item,
                weightUnit,
            ),
        )
        SignalDelivery.SILENT -> Unit
    }
}

internal fun canPostNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

internal fun notifySignalAlert(context: Context, notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
    }
    NotificationManagerCompat.from(context).notify(SignalNotifications.ALERT_ID, notification)
}
