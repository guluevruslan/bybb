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
import io.github.guluevruslan.bybb.app.signal.SignalNotifications
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeBeforeTime
import io.github.guluevruslan.bybb.core.intake.IntakeCourseNotification
import io.github.guluevruslan.bybb.core.intake.IntakeCourseTitle
import io.github.guluevruslan.bybb.core.intake.IntakeLineText
import io.github.guluevruslan.bybb.core.intake.IntakeMissedKey
import io.github.guluevruslan.bybb.core.intake.IntakeMissedNotification
import io.github.guluevruslan.bybb.core.intake.IntakeMissedShown
import io.github.guluevruslan.bybb.core.intake.IntakeShownSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlotNotification
import io.github.guluevruslan.bybb.core.intake.IntakeSlotTitle
import io.github.guluevruslan.bybb.core.intake.MealRelation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.util.Calendar

/** Channels, texts, actions and cancellation of intake notifications. */
object IntakeNotifications {
    const val SLOT_ID = 4
    const val COURSE_ID = 5
    const val MISSED_ID = 6

    const val MISSED_TAG = "intake:missed"

    const val ACTION_CHECK = "io.github.guluevruslan.bybb.action.CHECK_INTAKE_REMINDERS"
    const val ACTION_TAKEN = "io.github.guluevruslan.bybb.action.INTAKE_TAKEN"
    const val ACTION_SKIP = "io.github.guluevruslan.bybb.action.INTAKE_SKIP"
    const val ACTION_SNOOZE = "io.github.guluevruslan.bybb.action.INTAKE_SNOOZE"
    const val ACTION_OPEN_INTAKES = "io.github.guluevruslan.bybb.action.OPEN_INTAKES"

    const val EXTRA_SLOT_DAY = "intake_slot_day"
    const val EXTRA_SLOT_TIME = "intake_slot_time"
    const val EXTRA_INTAKE_DAY = "intake_day"
    const val EXTRA_ITEM_IDS = "intake_item_ids"
    const val EXTRA_MISSED_LINES = "intake_missed_lines"

    private const val TAG_PREFIX = "intake:"
    private const val REQUEST_OPEN_INTAKES = 40
    private const val REQUEST_TAKEN = 41
    private const val REQUEST_SNOOZE = 42
    private const val REQUEST_SKIP = 43

    /** The notification tag of a slot: 'intake:<day>T<time>'. */
    fun slotTag(slot: IntakeSlot): String {
        val time = formatTime24(slot.time)
        return "$TAG_PREFIX${slot.day}T$time"
    }

    /** Slot notifications on screen with the item ids they show. */
    fun activeShownSlots(context: Context): List<IntakeShownSlot> =
        NotificationManagerCompat.from(context).activeNotifications.mapNotNull { active ->
            if (active.id != SLOT_ID) return@mapNotNull null
            val slot = parseSlotTag(active.tag) ?: return@mapNotNull null
            val ids = active.notification.extras
                ?.getStringArray(EXTRA_ITEM_IDS)
                ?.toSet()
                .orEmpty()
            IntakeShownSlot(slot = slot, itemIds = ids)
        }

    /** Item ids whose course notification is currently on screen. */
    fun activeCourseTags(context: Context): List<String> =
        NotificationManagerCompat.from(context).activeNotifications.mapNotNull { active ->
            if (active.id != COURSE_ID || active.tag == null) null else active.tag
        }

    /** The missed-intake summary on screen, or null when it is not shown. */
    fun activeMissed(context: Context): IntakeMissedShown? {
        val active = NotificationManagerCompat.from(context).activeNotifications
            .firstOrNull { it.id == MISSED_ID && it.tag == MISSED_TAG }
            ?: return null
        val extras = active.notification.extras ?: return null
        val day = extras.getString(EXTRA_INTAKE_DAY)
            ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
            ?: return null
        val keys = extras.getStringArray(EXTRA_MISSED_LINES)
            ?.mapNotNull { text -> parseMissedKey(text) }
            .orEmpty()
        return IntakeMissedShown(day = day, keys = keys)
    }

    fun showSlot(context: Context, slot: IntakeSlotNotification, silent: Boolean) {
        val localized = AppLanguage.localized(context)
        show(localized, slotTag(slot.slot), SLOT_ID, buildSlot(localized, slot, silent))
    }

    fun cancelSlot(context: Context, slot: IntakeSlot) {
        NotificationManagerCompat.from(context).cancel(slotTag(slot), SLOT_ID)
    }

    fun showCourse(context: Context, notice: IntakeCourseNotification) {
        val localized = AppLanguage.localized(context)
        val title = when {
            notice.kind == IntakeCourseTitle.LAST_DAY && notice.tomorrow ->
                localized.getString(R.string.notification_intake_course_last_tomorrow)
            notice.kind == IntakeCourseTitle.LAST_DAY ->
                localized.getString(R.string.notification_intake_course_last)
            notice.tomorrow ->
                localized.getString(R.string.notification_intake_course_resumes_tomorrow)
            else ->
                localized.getString(R.string.notification_intake_course_resumes)
        }
        val builder = NotificationCompat.Builder(localized, SignalNotifications.CHANNEL_INTAKE_COURSE)
            .setSmallIcon(R.drawable.ic_signal)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntakes(localized, notice.day))
            .setContentTitle(title)
            .setContentText(notice.itemName)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicCourse(localized, notice.day))
        show(localized, notice.itemId, COURSE_ID, builder.build())
    }

    fun cancelCourse(context: Context, itemId: String) {
        NotificationManagerCompat.from(context).cancel(itemId, COURSE_ID)
    }

    fun showMissed(context: Context, notification: IntakeMissedNotification) {
        val localized = AppLanguage.localized(context)
        show(localized, MISSED_TAG, MISSED_ID, buildMissed(localized, notification))
    }

    fun cancelMissed(context: Context) {
        NotificationManagerCompat.from(context).cancel(MISSED_TAG, MISSED_ID)
    }

    private fun buildSlot(
        context: Context,
        slot: IntakeSlotNotification,
        silent: Boolean,
    ): Notification {
        val lines = slot.lines.map { line -> lineText(context, line) }
        val itemIds = slot.lines.map { line -> line.itemId }.toTypedArray()
        val prefix = when (slot.beforeTime) {
            IntakeBeforeTime.NONE -> ""
            IntakeBeforeTime.TODAY -> context.getString(
                R.string.notification_intake_at_time,
                formatTime24(slot.slot.time),
            )
            IntakeBeforeTime.TOMORROW -> context.getString(
                R.string.notification_intake_at_time_tomorrow,
                formatTime24(slot.slot.time),
            )
        }
        val title = when (slot.title) {
            IntakeSlotTitle.NORMAL -> context.getString(R.string.notification_intake_title)
            IntakeSlotTitle.LATE -> context.getString(
                R.string.notification_intake_late,
                formatTime(context, slot.slot.time),
            )
        }
        val builder = NotificationCompat.Builder(context, SignalNotifications.CHANNEL_INTAKE_REMINDER)
            .setSmallIcon(R.drawable.ic_signal)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(silent)
            .setContentIntent(openIntakes(context, slot.slot.day))
            .setContentTitle(title)
            .setContentText(prefix + lines.joinToString("; "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(prefix + lines.joinToString("\n")))
        builder.addExtras(Bundle().apply { putStringArray(EXTRA_ITEM_IDS, itemIds) })
        if (slot.showNames) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            builder.setPublicVersion(publicSlot(context, slot.slot.day))
        }
        builder.addAction(
            R.drawable.ic_signal,
            context.getString(
                if (slot.takeAll) {
                    R.string.notification_intake_take_all
                } else {
                    R.string.notification_intake_taken
                },
            ),
            action(context, ACTION_TAKEN, slot.slot, REQUEST_TAKEN, itemIds),
        )
        builder.addAction(
            R.drawable.ic_signal,
            context.getString(R.string.notification_intake_snooze),
            action(context, ACTION_SNOOZE, slot.slot, REQUEST_SNOOZE),
        )
        builder.addAction(
            R.drawable.ic_signal,
            context.getString(R.string.notification_intake_skip),
            action(context, ACTION_SKIP, slot.slot, REQUEST_SKIP, itemIds),
        )
        return builder.build()
    }

    private fun buildMissed(
        context: Context,
        notification: IntakeMissedNotification,
    ): Notification {
        val items = notification.lines.map { line -> "${line.name} ${formatTime24(line.time)}" }
        val builder = NotificationCompat.Builder(context, SignalNotifications.CHANNEL_INTAKE_REMINDER)
            .setSmallIcon(R.drawable.ic_signal)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntakes(context, notification.day))
            .setContentTitle(context.getString(R.string.notification_intake_missed_title))
            .setContentText(items.joinToString("; "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(items.joinToString("\n")))
        builder.addExtras(
            Bundle().apply {
                putString(EXTRA_INTAKE_DAY, notification.day.toString())
                putStringArray(
                    EXTRA_MISSED_LINES,
                    notification.lines
                        .map { line -> missedKeyText(IntakeMissedKey(line.itemId, line.time)) }
                        .toTypedArray(),
                )
            },
        )
        if (notification.showNames) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            builder.setPublicVersion(publicSlot(context, notification.day))
        }
        return builder.build()
    }

    private fun missedKeyText(key: IntakeMissedKey): String =
        "${key.itemId}|${formatTime24(key.time)}"

    private fun parseMissedKey(text: String): IntakeMissedKey? {
        val separator = text.lastIndexOf('|')
        if (separator <= 0 || separator == text.lastIndex) return null
        val itemId = text.substring(0, separator)
        val time = runCatching { LocalTime.parse(text.substring(separator + 1)) }.getOrNull()
            ?: return null
        return IntakeMissedKey(itemId = itemId, time = time)
    }

    private fun lineText(context: Context, line: IntakeLineText): String {
        val dose = doseText(context, line)
        val parts = mutableListOf(line.name, dose)
        mealText(context, line.meal)?.let { meal -> parts.add(meal) }
        return parts.joinToString(", ")
    }

    private fun doseText(context: Context, line: IntakeLineText): String = when (line.unit) {
        DoseUnit.CAPSULE ->
            context.resources.getQuantityString(
                R.plurals.notification_intake_capsule,
                line.quantity,
                line.amountText,
            )
        DoseUnit.TABLET ->
            context.resources.getQuantityString(
                R.plurals.notification_intake_tablet,
                line.quantity,
                line.amountText,
            )
        DoseUnit.DROP ->
            context.resources.getQuantityString(
                R.plurals.notification_intake_drop,
                line.quantity,
                line.amountText,
            )
        DoseUnit.MG ->
            "${line.amountText}\u00A0${context.getString(R.string.notification_intake_unit_mg)}"
        DoseUnit.G ->
            "${line.amountText}\u00A0${context.getString(R.string.notification_intake_unit_g)}"
        DoseUnit.ML ->
            "${line.amountText}\u00A0${context.getString(R.string.notification_intake_unit_ml)}"
        DoseUnit.IU ->
            "${line.amountText}\u00A0${context.getString(R.string.notification_intake_unit_iu)}"
    }

    private fun mealText(context: Context, meal: MealRelation): String? = when (meal) {
        MealRelation.ANY -> null
        MealRelation.BEFORE -> context.getString(R.string.notification_intake_meal_before)
        MealRelation.WITH -> context.getString(R.string.notification_intake_meal_with)
        MealRelation.AFTER -> context.getString(R.string.notification_intake_meal_after)
    }

    private fun formatTime24(time: LocalTime): String =
        "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

    private fun formatTime(context: Context, time: LocalTime): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, time.hour)
            set(Calendar.MINUTE, time.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return DateFormat.getTimeFormat(context).format(calendar.time)
    }

    private fun parseSlotTag(tag: String?): IntakeSlot? {
        if (tag == null || !tag.startsWith(TAG_PREFIX)) return null
        val body = tag.removePrefix(TAG_PREFIX)
        val separator = body.indexOf('T')
        if (separator <= 0 || separator == body.lastIndex) return null
        return try {
            IntakeSlot(
                day = LocalDate.parse(body.substring(0, separator)),
                time = LocalTime.parse(body.substring(separator + 1)),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun publicSlot(context: Context, day: LocalDate): Notification =
        NotificationCompat.Builder(context, SignalNotifications.CHANNEL_INTAKE_REMINDER)
            .setSmallIcon(R.drawable.ic_signal)
            .setContentTitle(context.getString(R.string.notification_intake_title))
            .setContentIntent(openIntakes(context, day))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

    private fun publicCourse(context: Context, day: LocalDate): Notification =
        NotificationCompat.Builder(context, SignalNotifications.CHANNEL_INTAKE_COURSE)
            .setSmallIcon(R.drawable.ic_signal)
            .setContentTitle(context.getString(R.string.notification_intake_course_public))
            .setContentIntent(openIntakes(context, day))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

    private fun show(context: Context, tag: String, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }
        NotificationManagerCompat.from(context).notify(tag, id, notification)
    }

    private fun openIntakes(context: Context, day: LocalDate): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION_OPEN_INTAKES)
            .setData(
                Uri.Builder()
                    .scheme("bybb")
                    .authority("intake_open")
                    .appendPath(day.toString())
                    .build(),
            )
            .putExtra(EXTRA_INTAKE_DAY, day.toString())
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_INTAKES,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun action(
        context: Context,
        action: String,
        slot: IntakeSlot,
        requestCode: Int,
        itemIds: Array<String>? = null,
    ): PendingIntent {
        val intent = Intent(context, IntakeReminderReceiver::class.java)
            .setAction(action)
            .setData(
                Uri.Builder()
                    .scheme("bybb")
                    .authority("intake")
                    .appendPath(slotTag(slot))
                    .appendPath(action.substringAfterLast('.'))
                    .build(),
            )
            .putExtra(EXTRA_SLOT_DAY, slot.day.toString())
            .putExtra(EXTRA_SLOT_TIME, formatTime24(slot.time))
        if (itemIds != null) intent.putExtra(EXTRA_ITEM_IDS, itemIds)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
