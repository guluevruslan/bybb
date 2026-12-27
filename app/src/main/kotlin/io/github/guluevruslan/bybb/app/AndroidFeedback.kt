package io.github.guluevruslan.bybb.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import io.github.guluevruslan.bybb.ui.feedback.FeedbackActions
import io.github.guluevruslan.bybb.ui.feedback.FeedbackAppInfo
import io.github.guluevruslan.bybb.ui.feedback.feedbackPhoneName

/** The Android implementation of the feedback actions. */
class AndroidFeedback(
    private val activity: ComponentActivity,
) : FeedbackActions {
    override val appInfo: FeedbackAppInfo by lazy {
        val packageInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)
        FeedbackAppInfo(
            version = "${packageInfo.versionName.orEmpty()} (${packageInfo.longVersionCode})",
            phone = feedbackPhoneName(
                Build.MANUFACTURER.orEmpty(),
                Build.MODEL.orEmpty(),
            ),
            system = Build.VERSION.RELEASE.orEmpty(),
        )
    }

    override fun sendMail(to: String, subject: String, body: String): Boolean {
        val uri = Uri.parse(
            "mailto:$to?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
        )
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return launch(intent)
    }

    override fun openLink(url: String): Boolean =
        launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    override fun copy(text: String): Boolean {
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("bybb", text))
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
    }

    private fun launch(intent: Intent): Boolean {
        val lock = (activity.application as? BybbApplication)?.lock
        lock?.markOwnWindow()
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            lock?.clearOwnWindow()
            false
        }
    }
}
