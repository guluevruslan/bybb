package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.ui.notification.NotificationTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionNone
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/** What the screens open after a tap on a notification. */
internal object IosLinks {
    val startProgram = MutableStateFlow<String?>(null)
    val openIntakesDay = MutableStateFlow<LocalDate?>(null)
}

/**
 * Gets the taps on notifications. The system keeps only a weak link, so [IosApp] holds the
 * one instance. It is a class, because Kotlin/Native cannot build an object that extends a
 * class of the system.
 */
internal class IosNotificationTaps :
    NSObject(),
    UNUserNotificationCenterDelegateProtocol {
    private val scope = MainScope()

    /** Must be called before the start of the app ends, or the tap that started it is lost. */
    fun listen() {
        UNUserNotificationCenter.currentNotificationCenter().delegate = this
    }

    /** The app is on screen: the app sounds a signal itself, a reminder is shown as usual. */
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        val target = IosNotificationCenter.targetOf(willPresentNotification.request)
        withCompletionHandler(
            if (target == NotificationTarget.Signal) {
                UNNotificationPresentationOptionNone
            } else {
                UNNotificationPresentationOptionBanner or
                    UNNotificationPresentationOptionList or
                    UNNotificationPresentationOptionSound
            },
        )
    }

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        val action = didReceiveNotificationResponse.actionIdentifier
        val target = IosNotificationCenter.targetOf(didReceiveNotificationResponse.notification.request)
        scope.launch {
            try {
                if (target != null) handle(action, target)
            } catch (_: Exception) {
                // The button did nothing: the reminder stays unmarked and comes again.
            } finally {
                withCompletionHandler()
            }
        }
    }

    private suspend fun handle(action: String, target: NotificationTarget) {
        when {
            action == UNNotificationDefaultActionIdentifier -> when (target) {
                is NotificationTarget.Intake -> IosLinks.openIntakesDay.value = target.slot.day
                is NotificationTarget.Course -> IosLinks.openIntakesDay.value = target.day
                is NotificationTarget.Workout, NotificationTarget.Signal -> Unit
            }
            action == IosNotificationCenter.ACTION_START && target is NotificationTarget.Workout ->
                IosLinks.startProgram.value = target.programId
            else -> {
                IosApp.open()
                val start = IosApp.start.first { it is IosStart.Ready || it is IosStart.Failed }
                val notifications = (start as? IosStart.Ready)?.notifications ?: return
                withContext(Dispatchers.Default) { notifications.act(action, target) }
            }
        }
    }
}
