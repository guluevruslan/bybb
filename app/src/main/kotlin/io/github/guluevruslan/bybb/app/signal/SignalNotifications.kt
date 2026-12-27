package io.github.guluevruslan.bybb.app.signal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.guluevruslan.bybb.app.AppLanguage
import io.github.guluevruslan.bybb.app.MainActivity
import io.github.guluevruslan.bybb.app.R
import io.github.guluevruslan.bybb.app.lock.LockSettings
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.nextSet

/** Channels, texts and builders of the workout signal notifications. */
object SignalNotifications {
    const val PROGRESS_ID = 1
    const val ALERT_ID = 2

    const val CHANNEL_GROUP_WORKOUTS = "workouts"
    const val CHANNEL_GROUP_INTAKES = "intakes"
    const val CHANNEL_PROGRESS = "workout_progress"
    const val CHANNEL_WORKOUT_SIGNAL = "workout_signal"
    const val CHANNEL_WORKOUT_REMINDER = "workout_reminder"
    const val CHANNEL_INTAKE_REMINDER = "intake_reminder"
    const val CHANNEL_INTAKE_COURSE = "intake_course"

    const val ACTION_EXTEND = "io.github.guluevruslan.bybb.action.EXTEND_REST"
    const val ACTION_SKIP = "io.github.guluevruslan.bybb.action.SKIP_REST"

    private const val REQUEST_EXTEND = 1
    private const val REQUEST_SKIP = 2
    private const val REQUEST_OPEN_PROGRESS = 3
    private const val REQUEST_OPEN_ALERT = 4
    private const val ALERT_TIMEOUT_MILLIS = 10 * 60 * 1000L

    fun createChannels(context: Context) {
        val localized = AppLanguage.localized(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        // Calling create again updates the name in the current language and
        // keeps the choices of the user (sound, importance, vibration).
        manager.createNotificationChannelGroup(
            NotificationChannelGroup(
                CHANNEL_GROUP_WORKOUTS,
                localized.getString(R.string.channel_group_workouts),
            ),
        )
        manager.createNotificationChannelGroup(
            NotificationChannelGroup(
                CHANNEL_GROUP_INTAKES,
                localized.getString(R.string.channel_group_intakes),
            ),
        )
        for (old in listOf("rest_end", "timer_goal", "activity_plan")) {
            manager.deleteNotificationChannel(old)
        }
        val progress = NotificationChannel(
            CHANNEL_PROGRESS,
            localized.getString(R.string.channel_progress),
            NotificationManager.IMPORTANCE_LOW,
        )
        progress.group = CHANNEL_GROUP_WORKOUTS
        progress.setSound(null, null)
        progress.enableVibration(false)
        progress.setShowBadge(false)
        manager.createNotificationChannel(progress)
        createAlertChannel(
            manager,
            localized,
            CHANNEL_WORKOUT_SIGNAL,
            R.string.channel_workout_signal,
            CHANNEL_GROUP_WORKOUTS,
        )
        createAlertChannel(
            manager,
            localized,
            CHANNEL_WORKOUT_REMINDER,
            R.string.channel_workout_reminder,
            CHANNEL_GROUP_WORKOUTS,
        )
        createIntakeChannel(
            manager,
            localized,
            CHANNEL_INTAKE_REMINDER,
            R.string.channel_intake_reminder,
            NotificationManager.IMPORTANCE_HIGH,
            CHANNEL_GROUP_INTAKES,
        )
        createIntakeChannel(
            manager,
            localized,
            CHANNEL_INTAKE_COURSE,
            R.string.channel_intake_course,
            NotificationManager.IMPORTANCE_DEFAULT,
            CHANNEL_GROUP_INTAKES,
        )
    }

    private fun createIntakeChannel(
        manager: NotificationManager,
        context: Context,
        id: String,
        @StringRes name: Int,
        importance: Int,
        group: String,
    ) {
        val channel = NotificationChannel(id, context.getString(name), importance)
        channel.group = group
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)
    }

    private fun createAlertChannel(
        manager: NotificationManager,
        context: Context,
        id: String,
        @StringRes name: Int,
        group: String,
    ) {
        val channel = NotificationChannel(
            id,
            context.getString(name),
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.group = group
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            attributes,
        )
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)
    }

    fun cancelAlert(context: Context) {
        NotificationManagerCompat.from(context).cancel(ALERT_ID)
    }

    /** Simple notification shown until the service works out the next signal. */
    fun placeholder(context: Context): Notification {
        val localized = AppLanguage.localized(context)
        val title = localized.getString(R.string.notification_workout_in_progress)
        val builder = NotificationCompat.Builder(localized, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_signal)
            .setContentTitle(title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(localized, REQUEST_OPEN_PROGRESS))
        if (LockSettings.enabled(localized)) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    publicNotification(
                        context = localized,
                        channel = CHANNEL_PROGRESS,
                        title = title,
                        text = null,
                        contentIntent = openApp(localized, REQUEST_OPEN_PROGRESS),
                        ongoing = true,
                    ),
                )
        }
        return builder.build()
    }

    /** Ongoing countdown to the next signal. */
    fun progress(
        context: Context,
        library: ExerciseLibrary,
        workout: Workout,
        signal: WorkoutSignal,
        item: WorkoutItem?,
        extendSeconds: Int,
    ): Notification {
        val localized = AppLanguage.localized(context)
        val builder = NotificationCompat.Builder(localized, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_signal)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(signal.at.toEpochMilliseconds())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(localized, REQUEST_OPEN_PROGRESS))
        var publicTitle: String? = null
        var publicText: String? = null
        when (signal.kind) {
            SignalKind.REST_END -> {
                builder.setContentTitle(localized.getString(R.string.notification_rest_title))
                val text = restProgressText(localized, library, workout, item)
                if (text != null) builder.setContentText(text)
                publicTitle = localized.getString(R.string.notification_rest_title)
                builder.addAction(
                    R.drawable.ic_signal,
                    localized.getString(R.string.notification_extend, extendSeconds),
                    restAction(localized, ACTION_EXTEND, REQUEST_EXTEND),
                )
                builder.addAction(
                    R.drawable.ic_signal,
                    localized.getString(R.string.notification_skip),
                    restAction(localized, ACTION_SKIP, REQUEST_SKIP),
                )
            }
            SignalKind.TIMER_GOAL -> {
                val entry = entryOf(library, item)
                builder.setContentTitle(
                    entry?.name(language(localized))
                        ?: localized.getString(R.string.notification_timer_goal_title),
                )
                publicTitle = localized.getString(R.string.notification_timer_goal_title)
                item?.timer?.goalSeconds?.let { goal ->
                    val text = localized.getString(
                        R.string.notification_timer_progress,
                        Format.duration(goal),
                    )
                    builder.setContentText(text)
                    publicText = text
                }
            }
            SignalKind.ACTIVITY_PLAN -> {
                val entry = entryOf(library, item)
                builder.setContentTitle(
                    entry?.name(language(localized))
                        ?: localized.getString(R.string.notification_activity_plan_title),
                )
                publicTitle = localized.getString(R.string.notification_activity_plan_title)
                item?.plannedMinutes?.let { minutes ->
                    val text = localized.getString(
                        R.string.notification_activity_progress,
                        plural(localized, R.plurals.notification_minutes, minutes),
                    )
                    builder.setContentText(text)
                    publicText = text
                }
            }
        }
        if (LockSettings.enabled(localized) && publicTitle != null) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    publicNotification(
                        context = localized,
                        channel = CHANNEL_PROGRESS,
                        title = publicTitle,
                        text = publicText,
                        contentIntent = openApp(localized, REQUEST_OPEN_PROGRESS),
                        ongoing = true,
                    ),
                )
        }
        return builder.build()
    }

    /** The alert notification fired when a signal comes while the app is not visible. */
    fun alert(
        context: Context,
        library: ExerciseLibrary,
        workout: Workout,
        signal: WorkoutSignal,
        item: WorkoutItem?,
        weightUnit: WeightUnit = WeightUnit.KG,
    ): Notification {
        val localized = AppLanguage.localized(context)
        val builder = NotificationCompat.Builder(localized, channelOf(signal.kind))
            .setSmallIcon(R.drawable.ic_signal)
            .setAutoCancel(true)
            .setTimeoutAfter(ALERT_TIMEOUT_MILLIS)
            .setContentIntent(openApp(localized, REQUEST_OPEN_ALERT))
        val entry = entryOf(library, item)
        var publicTitle: String? = null
        var publicText: String? = null
        when (signal.kind) {
            SignalKind.REST_END -> {
                val next = if (item != null && !item.done && entry != null) {
                    workout.nextSet(item.id, entry.kind)
                } else {
                    null
                }
                if (entry != null && next != null) {
                    builder.setContentTitle(
                        localized.getString(R.string.notification_time_for_set, next.number),
                    )
                    builder.setContentText(
                        setSummary(localized, entry, next.values, entry.kind, weightUnit),
                    )
                } else {
                    builder.setContentTitle(localized.getString(R.string.notification_rest_over))
                }
                publicTitle = localized.getString(R.string.notification_rest_over)
            }
            SignalKind.TIMER_GOAL -> {
                builder.setContentTitle(
                    entry?.name(language(localized))
                        ?: localized.getString(R.string.notification_timer_goal_title),
                )
                publicTitle = localized.getString(R.string.notification_timer_goal_title)
                item?.timer?.goalSeconds?.let { goal ->
                    val text = localized.getString(
                        R.string.notification_timer_goal_reached,
                        Format.duration(goal),
                    )
                    builder.setContentText(text)
                    publicText = text
                }
            }
            SignalKind.ACTIVITY_PLAN -> {
                builder.setContentTitle(
                    entry?.name(language(localized))
                        ?: localized.getString(R.string.notification_activity_plan_title),
                )
                publicTitle = localized.getString(R.string.notification_activity_plan_title)
                item?.plannedMinutes?.let { minutes ->
                    val text = localized.getString(
                        R.string.notification_activity_plan_done,
                        plural(localized, R.plurals.notification_minutes, minutes),
                    )
                    builder.setContentText(text)
                    publicText = text
                }
            }
        }
        if (LockSettings.enabled(localized) && publicTitle != null) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    publicNotification(
                        context = localized,
                        channel = channelOf(signal.kind),
                        title = publicTitle,
                        text = publicText,
                        contentIntent = openApp(localized, REQUEST_OPEN_ALERT),
                        autoCancel = true,
                        timeoutAfter = ALERT_TIMEOUT_MILLIS,
                        category = NotificationCompat.CATEGORY_REMINDER,
                    ),
                )
        }
        return builder.build()
    }

    private fun publicNotification(
        context: Context,
        channel: String,
        title: String,
        text: String?,
        contentIntent: PendingIntent,
        ongoing: Boolean = false,
        autoCancel: Boolean = false,
        timeoutAfter: Long? = null,
        category: String? = null,
    ): Notification {
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_signal)
            .setContentTitle(title)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (text != null) builder.setContentText(text)
        if (ongoing) builder.setOngoing(true)
        if (autoCancel) builder.setAutoCancel(true)
        if (timeoutAfter != null) builder.setTimeoutAfter(timeoutAfter)
        if (category != null) builder.setCategory(category)
        return builder.build()
    }

    private fun restProgressText(
        context: Context,
        library: ExerciseLibrary,
        workout: Workout,
        item: WorkoutItem?,
    ): String? {
        val workoutItem = item ?: return null
        if (workoutItem.done) return null
        val entry = entryOf(library, workoutItem) ?: return null
        val next = workout.nextSet(workoutItem.id, entry.kind) ?: return null
        return context.getString(
            R.string.notification_rest_text,
            entry.name(language(context)),
            next.number,
        )
    }

    private fun setSummary(
        context: Context,
        entry: CatalogExercise,
        values: SetValues,
        kind: SetKind,
        weightUnit: WeightUnit,
    ): String {
        val name = entry.name(language(context))
        val separator = decimalSeparator(context)
        return when (kind) {
            SetKind.WEIGHT_REPS -> {
                val unitLabel = context.getString(
                    when (weightUnit) {
                        WeightUnit.KG -> R.string.weight_unit_kg
                        WeightUnit.LB -> R.string.weight_unit_lb
                    },
                )
                val weight = context.getString(
                    R.string.notification_weight_unit,
                    Format.weight(values.weightGrams ?: 0, separator, weightUnit),
                    unitLabel,
                )
                context.getString(
                    R.string.notification_set_weight_reps,
                    name,
                    weight,
                    values.reps ?: 0,
                )
            }
            SetKind.REPS -> context.getString(
                R.string.notification_set_simple,
                name,
                plural(context, R.plurals.notification_reps, values.reps ?: 0),
            )
            SetKind.TIME -> context.getString(
                R.string.notification_set_simple,
                name,
                Format.duration(values.seconds ?: 0),
            )
            SetKind.DISTANCE_TIME -> context.getString(
                R.string.notification_set_distance_time,
                name,
                distanceText(context, values.meters ?: 0),
                Format.duration(values.seconds ?: 0),
            )
        }
    }

    private fun distanceText(context: Context, meters: Int): String =
        if (meters < 1000) {
            context.getString(R.string.notification_meters, meters)
        } else {
            context.getString(
                R.string.notification_kilometers,
                Format.thousandths(meters, decimalSeparator(context)),
            )
        }

    private fun decimalSeparator(context: Context): Char =
        context.getString(R.string.decimal_separator).first()

    private fun entryOf(library: ExerciseLibrary, item: WorkoutItem?): CatalogExercise? =
        item?.let { library.byId(it.exerciseId) }

    private fun language(context: Context): String =
        context.resources.configuration.locales[0].language

    private fun plural(context: Context, @PluralsRes id: Int, quantity: Int): String =
        context.resources.getQuantityString(id, quantity, quantity)

    private fun channelOf(@Suppress("UNUSED_PARAMETER") kind: SignalKind): String =
        CHANNEL_WORKOUT_SIGNAL

    private fun openApp(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun restAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, SignalService::class.java).setAction(action)
        return PendingIntent.getForegroundService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
