package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.ui.feedback.FeedbackActions
import io.github.guluevruslan.bybb.ui.feedback.FeedbackAppInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIPasteboard
import platform.posix.uname
import platform.posix.utsname

/** The feedback actions on iOS. */
internal object IosFeedback : FeedbackActions {
    override val appInfo: FeedbackAppInfo by lazy {
        FeedbackAppInfo(
            version = "${info("CFBundleShortVersionString")} (${info("CFBundleVersion")})",
            phone = phoneModel(),
            system = UIDevice.currentDevice.systemVersion,
            systemName = "iOS",
        )
    }

    override fun sendMail(to: String, subject: String, body: String): Boolean =
        openLink("mailto:$to?subject=${encoded(subject)}&body=${encoded(body)}")

    override fun openLink(url: String): Boolean {
        val target = NSURL.URLWithString(url) ?: return false
        if (!UIApplication.sharedApplication.canOpenURL(target)) return false
        IosLock.markOwnWindow()
        UIApplication.sharedApplication.openURL(
            target,
            options = emptyMap<Any?, Any>(),
            completionHandler = null,
        )
        return true
    }

    override fun copy(text: String): Boolean {
        UIPasteboard.generalPasteboard.string = text
        return true
    }

    private fun info(key: String): String =
        NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: ""

    /** The model as Apple names it for developers, for example "iPhone17,1". */
    @OptIn(ExperimentalForeignApi::class)
    private fun phoneModel(): String = memScoped {
        val names = alloc<utsname>()
        if (uname(names.ptr) == 0) names.machine.toKString() else UIDevice.currentDevice.model
    }

    /** Everything except letters and digits of ASCII as %XX of UTF-8. */
    private fun encoded(text: String): String = buildString {
        for (byte in text.encodeToByteArray()) {
            val char = byte.toInt().toChar()
            if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9') {
                append(char)
            } else {
                append('%')
                append((byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
            }
        }
    }
}
