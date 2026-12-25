package io.github.guluevruslan.bybb.app

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import java.util.Locale

/**
 * One source of truth for the interface language: the per-app locale of
 * Android 13+ or a synchronous preference on Android 10..12.
 */
object AppLanguage {
    private const val PREFS = "app_language"
    private const val KEY = "choice"

    /**
     * The locale of the process before any language was chosen, so that going
     * back to SYSTEM restores the phone's own choice on Android 10..12.
     */
    private val initialLocale: Locale by lazy { Locale.getDefault() }
    private var defaultChanged = false

    fun choice(context: Context): LanguageChoice {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return choiceFromSystem(context)
        }
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
        return LanguageChoice.entries.firstOrNull { it.name == raw } ?: LanguageChoice.SYSTEM
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun choiceFromSystem(context: Context): LanguageChoice {
        val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
        if (locales == null || locales.isEmpty) return LanguageChoice.SYSTEM
        return languageOf(locales[0]) ?: LanguageChoice.SYSTEM
    }

    private fun languageOf(locale: Locale): LanguageChoice? = when (locale.language) {
        "ru" -> LanguageChoice.RU
        "en" -> LanguageChoice.EN
        else -> null
    }

    fun set(context: Context, choice: LanguageChoice) {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setSystem(app, choice)
        } else {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, choice.name)
                .apply()
            applyDefaultLocale(choice)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun setSystem(app: Context, choice: LanguageChoice) {
        val manager = app.getSystemService(LocaleManager::class.java) ?: return
        manager.applicationLocales = when (choice) {
            LanguageChoice.SYSTEM -> LocaleList.getEmptyLocaleList()
            LanguageChoice.RU -> LocaleList.forLanguageTags("ru")
            LanguageChoice.EN -> LocaleList.forLanguageTags("en")
        }
    }

    /** Sets Locale.getDefault() for dates, numbers and exercise names on Android 10..12. */
    fun applyDefaultLocale(context: Context) {
        applyDefaultLocale(choice(context))
    }

    private fun applyDefaultLocale(choice: LanguageChoice) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        // Remember the phone's locale before the first change of this process.
        val restore = initialLocale
        when (choice) {
            LanguageChoice.RU -> {
                Locale.setDefault(Locale.forLanguageTag("ru"))
                defaultChanged = true
            }
            LanguageChoice.EN -> {
                Locale.setDefault(Locale.forLanguageTag("en"))
                defaultChanged = true
            }
            LanguageChoice.SYSTEM -> if (defaultChanged) {
                Locale.setDefault(restore)
                defaultChanged = false
            }
        }
    }

    /** Wraps the base context with the chosen language on Android 10..12. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val choice = choice(base)
        val locale = when (choice) {
            LanguageChoice.RU -> Locale.forLanguageTag("ru")
            LanguageChoice.EN -> Locale.forLanguageTag("en")
            LanguageChoice.SYSTEM -> return base
        }
        applyDefaultLocale(choice)
        val configuration = Configuration().apply { setLocale(locale) }
        return base.createConfigurationContext(configuration)
    }

    /** A context whose resources use the chosen language, for notification texts. */
    fun localized(context: Context): Context {
        val choice = choice(context)
        if (choice == LanguageChoice.SYSTEM) {
            // On Android 10..12 the application context has no locale of an older
            // activity or service; on Android 13+ it follows the system locale.
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context
            } else {
                context.applicationContext
            }
        }
        val locale = when (choice) {
            LanguageChoice.RU -> Locale.forLanguageTag("ru")
            LanguageChoice.EN -> Locale.forLanguageTag("en")
            LanguageChoice.SYSTEM -> return context
        }
        val configuration = Configuration().apply { setLocale(locale) }
        return context.createConfigurationContext(configuration)
    }
}
