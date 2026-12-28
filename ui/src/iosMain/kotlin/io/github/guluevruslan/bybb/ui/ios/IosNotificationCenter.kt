package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.ui.notification.NotificationButtons
import io.github.guluevruslan.bybb.ui.notification.NotificationContent
import io.github.guluevruslan.bybb.ui.notification.NotificationTarget
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSettings
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNNotificationTrigger
import platform.UserNotifications.UNShowPreviewsSetting
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.DurationUnit

/** What the person allowed in the settings of the phone. */
internal data class IosPermission(
    val allowed: Boolean,
    /** The phone was never asked, so the question of the system can still be shown. */
    val canAsk: Boolean,
    /** Anyone can read notifications on the locked screen. */
    val openPreviews: Boolean,
)

/** A notification on screen. */
internal data class DeliveredNotification(val id: String, val target: NotificationTarget)

/** Names of the buttons of notifications, in the language of the app. */
internal data class ButtonTitles(
    val start: String,
    val later: String,
    val taken: String,
    val takeAll: String,
    val skip: String,
)

/** The notification center of iOS as suspend functions. */
internal object IosNotificationCenter {
    const val ACTION_START = "start"
    const val ACTION_LATER = "later"
    const val ACTION_TAKEN = "taken"
    const val ACTION_SKIP = "skip"

    private const val TARGET_KEY = "target"
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    suspend fun permission(): IosPermission {
        val settings = suspendCancellableCoroutine<UNNotificationSettings?> { next ->
            center.getNotificationSettingsWithCompletionHandler { next.resume(it) }
        }
        return IosPermission(
            allowed = settings?.authorizationStatus == UNAuthorizationStatusAuthorized,
            canAsk = settings?.authorizationStatus == UNAuthorizationStatusNotDetermined,
            openPreviews = settings?.showPreviewsSetting == UNShowPreviewsSetting.UNShowPreviewsSettingAlways,
        )
    }

    /** Shows the question of the system; returns when the person has answered. */
    suspend fun ask(): Boolean = suspendCancellableCoroutine { next ->
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
        ) { granted, _ -> next.resume(granted) }
    }

    fun setButtons(titles: ButtonTitles) {
        val start = action(ACTION_START, titles.start, opensApp = true)
        val later = action(ACTION_LATER, titles.later)
        val skip = action(ACTION_SKIP, titles.skip)
        center.setNotificationCategories(
            setOf(
                category(NotificationButtons.WORKOUT_START, listOf(start, later)),
                category(NotificationButtons.WORKOUT_LATER, listOf(later)),
                category(
                    NotificationButtons.INTAKE_ONE,
                    listOf(action(ACTION_TAKEN, titles.taken), later, skip),
                ),
                category(
                    NotificationButtons.INTAKE_ALL,
                    listOf(action(ACTION_TAKEN, titles.takeAll), later, skip),
                ),
            ),
        )
    }

    /** The ids of the notifications that wait for their moment. */
    suspend fun waiting(): List<String> = suspendCancellableCoroutine { next ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            next.resume(requests.orEmpty().mapNotNull { (it as? UNNotificationRequest)?.identifier })
        }
    }

    suspend fun delivered(): List<DeliveredNotification> = suspendCancellableCoroutine { next ->
        center.getDeliveredNotificationsWithCompletionHandler { notifications ->
            next.resume(
                notifications.orEmpty().mapNotNull { entry ->
                    val request = (entry as? UNNotification)?.request ?: return@mapNotNull null
                    val target = targetOf(request) ?: return@mapNotNull null
                    DeliveredNotification(request.identifier, target)
                },
            )
        }
    }

    fun targetOf(request: UNNotificationRequest): NotificationTarget? =
        NotificationTarget.decode(request.content.userInfo[TARGET_KEY] as? String)

    fun cancelWaiting(ids: List<String>) {
        if (ids.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(ids)
    }

    fun takeBack(ids: List<String>) {
        if (ids.isNotEmpty()) center.removeDeliveredNotificationsWithIdentifiers(ids)
    }

    /** Hands [content] over. A waiting notification with the same id is replaced. */
    suspend fun add(content: NotificationContent) {
        val trigger = triggerOf(content) ?: return
        val notification = UNMutableNotificationContent().apply {
            setTitle(content.title)
            setBody(content.text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier(content.target.thread)
            setUserInfo(mapOf<Any?, Any?>(TARGET_KEY to content.target.encode()))
            content.buttons?.let { setCategoryIdentifier(it.name) }
        }
        val request = UNNotificationRequest.requestWithIdentifier(content.id, notification, trigger)
        suspendCancellableCoroutine { next ->
            // A failure means that notifications were switched off meanwhile.
            center.addNotificationRequest(request) { _ -> next.resume(Unit) }
        }
    }

    /**
     * Signals of a workout come after an exact time. Reminders follow the clock on the wall,
     * so they stay at 8 in the morning when the person travels. Null when the moment is over.
     */
    private fun triggerOf(content: NotificationContent): UNNotificationTrigger? {
        val left = (content.at - Clock.System.now()).toDouble(DurationUnit.SECONDS)
        if (left <= 0) return null
        if (content.target == NotificationTarget.Signal) {
            return UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(left, repeats = false)
        }
        val local = content.at.toLocalDateTime(TimeZone.currentSystemDefault())
        val components = NSDateComponents().apply {
            year = local.year.toLong()
            month = local.month.number.toLong()
            day = local.day.toLong()
            hour = local.hour.toLong()
            minute = local.minute.toLong()
            second = local.second.toLong()
        }
        return UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = false)
    }

    private fun action(id: String, title: String, opensApp: Boolean = false): UNNotificationAction =
        UNNotificationAction.actionWithIdentifier(
            identifier = id,
            title = title,
            options = if (opensApp) {
                UNNotificationActionOptionForeground
            } else {
                UNNotificationActionOptionNone
            },
        )

    private fun category(
        buttons: NotificationButtons,
        actions: List<UNNotificationAction>,
    ): UNNotificationCategory = UNNotificationCategory.categoryWithIdentifier(
        identifier = buttons.name,
        actions = actions,
        intentIdentifiers = emptyList<String>(),
        options = UNNotificationCategoryOptionNone,
    )
}
