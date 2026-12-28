package io.github.guluevruslan.bybb.ui.feedback

import io.github.guluevruslan.bybb.ui.food.isRussian

/** The mailbox of the app, never a personal one. */
const val FEEDBACK_ADDRESS = "guluevruslan@yandex.ru"

/** The page for issues; the link carries no data of the phone. */
const val FEEDBACK_GITHUB_URL = "https://github.com/guluevruslan/bybb/issues/new"

/** The subject of the feedback letter. */
fun feedbackSubject(language: String): String =
    if (isRussian(language)) "bybb: обратная связь" else "bybb: feedback"

/**
 * The body of the feedback letter: two empty lines for the text of the person,
 * then the app version, the phone and the version of its system. Nothing else.
 */
fun feedbackBody(info: FeedbackAppInfo, language: String): String {
    val ru = isRussian(language)
    val versionLabel = if (ru) "Версия приложения" else "App version"
    val phoneLabel = if (ru) "Телефон" else "Phone"
    return buildString {
        append("\n\n")
        append(versionLabel)
        append(": ")
        append(info.version)
        append("\n")
        append(phoneLabel)
        append(": ")
        append(info.phone)
        append("\n${info.systemName}: ")
        append(info.system)
    }
}

/**
 * The name of the phone: the maker and the model, without repeating the maker
 * when the model already starts with it.
 */
fun feedbackPhoneName(manufacturer: String, model: String): String {
    val maker = manufacturer.trim()
    val device = model.trim()
    return when {
        maker.isEmpty() -> device
        device.isEmpty() -> maker
        device.startsWith(maker, ignoreCase = true) -> device
        else -> "$maker $device"
    }
}
