package io.github.guluevruslan.bybb.ui.testing

import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.allPluralStringResources
import io.github.guluevruslan.bybb.ui.generated.resources.allStringArrayResources
import io.github.guluevruslan.bybb.ui.generated.resources.allStringResources
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import java.util.Locale

private val loadedLanguages: MutableSet<String> = mutableSetOf()

object StringPreload {
    /**
     * Compose resources 1.13.0 loads an uncached string with Dispatchers.Unconfined. Inside a
     * LaunchedEffect running on TestThreadDispatcher (isDispatchNeeded is false on the event
     * thread), that nested unconfined coroutine is queued instead of running at once, while
     * stringResource parks the event thread until it finishes: a deadlock. Loading every string
     * of the app for the current language before a scene is created puts them into the library
     * cache, so composition never takes that path. The app itself is not affected because
     * AndroidUiDispatcher always dispatches.
     */
    @OptIn(ExperimentalResourceApi::class)
    fun ensure() {
        val language = Locale.getDefault().language
        synchronized(loadedLanguages) {
            if (language in loadedLanguages) return
            runBlocking {
                val environment = getSystemResourceEnvironment()
                Res.allStringResources.values.forEach { resource ->
                    getString(environment, resource)
                }
                Res.allPluralStringResources.values.forEach { resource ->
                    getPluralString(environment, resource, 1)
                }
                Res.allStringArrayResources.values.forEach { resource ->
                    getStringArray(environment, resource)
                }
            }
            loadedLanguages.add(language)
        }
    }
}
