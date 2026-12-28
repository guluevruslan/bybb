package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults

/**
 * The language of the app. It is kept where iOS itself keeps the choice made in the settings
 * of the phone, so both places always show the same.
 */
internal object IosLanguage {
    private const val KEY = "AppleLanguages"

    fun choice(): LanguageChoice {
        // Only the values of the app: the defaults together also hold the languages of the phone.
        val own = NSBundle.mainBundle.bundleIdentifier
            ?.let { NSUserDefaults.standardUserDefaults.persistentDomainForName(it) }
        val first = (own?.get(KEY) as? List<*>)?.firstOrNull() as? String
        return when (first?.substringBefore('-')) {
            "ru" -> LanguageChoice.RU
            "en" -> LanguageChoice.EN
            else -> LanguageChoice.SYSTEM
        }
    }

    fun set(choice: LanguageChoice) {
        val defaults = NSUserDefaults.standardUserDefaults
        when (choice) {
            LanguageChoice.SYSTEM -> defaults.removeObjectForKey(KEY)
            LanguageChoice.RU -> defaults.setObject(listOf("ru"), forKey = KEY)
            LanguageChoice.EN -> defaults.setObject(listOf("en"), forKey = KEY)
        }
    }
}
