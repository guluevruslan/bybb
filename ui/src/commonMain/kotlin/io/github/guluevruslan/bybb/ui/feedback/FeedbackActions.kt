package io.github.guluevruslan.bybb.ui.feedback

/** The data of the phone that the feedback letter contains. */
data class FeedbackAppInfo(
    val version: String,
    val phone: String,
    val system: String,
    val systemName: String = "Android",
)

/** Everything the feedback screen needs from the platform. */
interface FeedbackActions {
    val appInfo: FeedbackAppInfo

    /** Opens the mail app with a letter to [to]; false when no mail app is found. */
    fun sendMail(to: String, subject: String, body: String): Boolean

    /** Opens [url] in a browser; false when nothing can open the link. */
    fun openLink(url: String): Boolean

    /**
     * Copies [text] to the clipboard. Returns true when the app should show its own
     * confirmation message; false when the system shows one itself.
     */
    fun copy(text: String): Boolean
}

/** The defaults for previews and tests that do not use the feedback screen. */
object NoFeedbackActions : FeedbackActions {
    override val appInfo = FeedbackAppInfo(version = "", phone = "", system = "")

    override fun sendMail(to: String, subject: String, body: String): Boolean = false

    override fun openLink(url: String): Boolean = false

    override fun copy(text: String): Boolean = true
}
