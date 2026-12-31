package io.github.guluevruslan.bybb.app.reminder

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.guluevruslan.bybb.app.AppLanguage
import io.github.guluevruslan.bybb.app.MainActivity
import io.github.guluevruslan.bybb.app.R
import io.github.guluevruslan.bybb.app.lock.LockSettings
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.WorkoutReminder
import io.github.guluevruslan.bybb.data.reminder.ReminderPlanner
import io.github.guluevruslan.bybb.data.reminder.ReminderTitle
import io.github.guluevruslan.bybb.data.reminder.ShownWorkoutReminder
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.util.Calendar
import kotlin.time.Clock

/** Texts and actions of the workout reminder notification. */
object ReminderNotifications {
    const val REMINDER_ID = 3

    const val EXTRA_PROGRAM_ID = "program_id"
    const val EXTRA_DAY = "day"
    const val EXTRA_START_PROGRAM_ID = "start_program_id"

    const val ACTION_CHECK = "io.github.guluevruslan.bybb.action.CHECK_REMINDERS"
    const val ACTION_SNOOZE = "io.github.guluevruslan.bybb.action.SNOOZE_REMINDER"
    const val ACTION_SNOOZED = "io.github.guluevruslan.bybb.action.SNOOZED_REMINDER"
    const val ACTION_START_PROGRAM = "io.github.guluevruslan.bybb.action.START_PROGRAM"

    private const val REQUEST_OPEN_APP = 10
    private const val REQUEST_START = 11
    private const val REQUEST_SNOOZE = 12

    fun show(context: Context, reminder: WorkoutReminder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }
        val notification = build(AppLanguage.localized(context), reminder)
        NotificationManagerCompat.from(context)
            .notify(reminder.program.id, REMINDER_ID, notification)
    }

    fun cancel(context: Context, programId: String) {
        NotificationManagerCompat.from(context).cancel(programId, REMINDER_ID)
    }

    /** Workout reminders on screen with their planned day. */
    fun activeShown(context: Context): List<ShownWorkoutReminder> =
        NotificationManagerCompat.from(context).activeNotifications.mapNotNull { active ->
            if (active.id != REMINDER_ID || active.tag == null) return@mapNotNull null
            val day = active.notification.extras
                ?.getString(EXTRA_DAY)
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
            ShownWorkoutReminder(programId = active.tag, day = day)
        }

    /** The URI that keeps the PendingIntents of different programs apart. */
    fun reminderUri(programId: String): Uri =
        Uri.Builder()
            .scheme("bybb")
            .authority("reminder")
            .appendPath(programId)
            .build()

    private fun build(context: Context, reminder: WorkoutReminder): Notification {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(zone).date
        val title = ReminderPlanner.title(reminder.day, reminder.time, now, zone)
        val tomorrow = reminder.day == today + DatePeriod(days = 1)
        val builder = NotificationCompat.Builder(context, SignalNotifications.CHANNEL_WORKOUT_REMINDER)
            .setSmallIcon(R.drawable.ic_signal)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .setContentTitle(titleText(context, title, reminder.time))
            .setContentText(text(context, reminder.program))
        builder.addExtras(Bundle().apply { putString(EXTRA_DAY, reminder.day.toString()) })
        if (reminder.program.items.isNotEmpty() && !tomorrow) {
            builder.addAction(
                R.drawable.ic_signal,
                context.getString(R.string.notification_reminder_start),
                startAction(context, reminder.program.id),
            )
        }
        builder.addAction(
            R.drawable.ic_signal,
            context.getString(R.string.notification_reminder_snooze),
            snoozeAction(context, reminder.program.id, reminder.day),
        )
        if (LockSettings.enabled(context)) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    NotificationCompat.Builder(
                        context,
                        SignalNotifications.CHANNEL_WORKOUT_REMINDER,
                    )
                        .setSmallIcon(R.drawable.ic_signal)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context))
                        .setContentTitle(titleText(context, title, reminder.time))
                        .setContentText(context.getString(R.string.notification_reminder_now))
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .build(),
                )
        }
        return builder.build()
    }

    private fun titleText(context: Context, title: ReminderTitle, time: LocalTime?): String =
        when (title) {
            ReminderTitle.TODAY_AT_TIME -> if (time != null) {
                context.getString(R.string.notification_reminder_today_at, formatTime(context, time))
            } else {
                context.getString(R.string.notification_reminder_today)
            }
            ReminderTitle.TODAY -> context.getString(R.string.notification_reminder_today)
            ReminderTitle.TOMORROW_AT_TIME -> if (time != null) {
                context.getString(
                    R.string.notification_reminder_tomorrow_at,
                    formatTime(context, time),
                )
            } else {
                context.getString(R.string.notification_reminder_tomorrow)
            }
            ReminderTitle.TOMORROW -> context.getString(R.string.notification_reminder_tomorrow)
            ReminderTitle.NOW -> context.getString(R.string.notification_reminder_now)
        }

    private fun text(context: Context, program: Program): String {
        val count = program.items.size
        if (count == 0) return program.name
        val exercises = context.resources.getQuantityString(R.plurals.notification_exercises, count, count)
        return context.getString(R.string.notification_reminder_text, program.name, exercises)
    }

    private fun formatTime(context: Context, time: LocalTime): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, time.hour)
            set(Calendar.MINUTE, time.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return DateFormat.getTimeFormat(context).format(calendar.time)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun startAction(context: Context, programId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION_START_PROGRAM)
            .setData(
                Uri.Builder()
                    .scheme("bybb")
                    .authority("start")
                    .appendPath(programId)
                    .build(),
            )
            .putExtra(EXTRA_START_PROGRAM_ID, programId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            REQUEST_START,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun snoozeAction(context: Context, programId: String, day: LocalDate): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_SNOOZE)
            .setData(reminderUri(programId))
            .putExtra(EXTRA_PROGRAM_ID, programId)
            .putExtra(EXTRA_DAY, day.toString())
        return PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
