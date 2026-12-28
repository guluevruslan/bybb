package io.github.guluevruslan.bybb.ui.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationSignificantTimeChangeNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.systemBackgroundColor

/** Follows whether the app is in front, and tells the lock. Main thread only. */
internal object IosScreenState {
    private val activeFlow = MutableStateFlow(false)
    private val returnsFlow = MutableStateFlow(0)
    private var listening = false
    private var cover: UIView? = null

    /** The app is in front of the person. */
    val active: StateFlow<Boolean> = activeFlow.asStateFlow()

    /** Grows when the app comes to the front and when the day or the time zone changes. */
    val returns: StateFlow<Int> = returnsFlow.asStateFlow()

    fun listen() {
        if (listening) return
        listening = true
        on(UIApplicationDidBecomeActiveNotification) {
            uncover()
            IosLock.onActive()
            activeFlow.value = true
            returnsFlow.value += 1
        }
        on(UIApplicationWillResignActiveNotification) {
            if (IosLock.coversContent) cover()
            IosLock.onInactive()
            activeFlow.value = false
        }
        on(UIApplicationDidEnterBackgroundNotification) { IosLock.onBackground() }
        on(UIApplicationWillEnterForegroundNotification) { IosLock.onForeground() }
        on(UIApplicationSignificantTimeChangeNotification) { returnsFlow.value += 1 }
    }

    private fun on(name: String?, block: () -> Unit) {
        // The app listens as long as it lives, so the observer is never removed.
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = name,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> block() }
    }

    /**
     * Hides the content before the system takes the picture for the list of open apps. A
     * plain view is used, because the screens may not draw another frame in time.
     */
    @OptIn(ExperimentalForeignApi::class)
    private fun cover() {
        if (cover != null) return
        val window = keyWindow() ?: return
        val view = UIView(frame = window.bounds)
        view.backgroundColor = UIColor.systemBackgroundColor
        view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        window.addSubview(view)
        cover = view
    }

    private fun uncover() {
        cover?.removeFromSuperview()
        cover = null
    }
}

private fun keyWindow(): UIWindow? {
    val windows = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
    return windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
}

/** The controller in front, on which a window of the system can be shown. */
internal fun topController(): UIViewController? {
    var top = keyWindow()?.rootViewController ?: return null
    while (true) top = top.presentedViewController ?: return top
}
