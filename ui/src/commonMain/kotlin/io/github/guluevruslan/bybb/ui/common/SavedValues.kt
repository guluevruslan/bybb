package io.github.guluevruslan.bybb.ui.common

import io.github.guluevruslan.bybb.core.history.YearMonth
import kotlinx.datetime.LocalDate

/**
 * Reads saved state by name instead of by position. A missing key or a value of
 * another type gives null, so one broken value falls back alone to its default.
 */
internal class SavedValues(private val map: Map<*, *>?) {
    private fun raw(name: String): Any? = map?.get(name)

    fun string(name: String): String? = raw(name) as? String

    fun int(name: String): Int? = raw(name) as? Int

    fun boolean(name: String): Boolean? = raw(name) as? Boolean

    fun list(name: String): List<*>? = raw(name) as? List<*>

    /** A child map as saved, or null when the key is missing or is not a map. */
    fun map(name: String): Map<*, *>? = raw(name) as? Map<*, *>

    fun child(name: String): SavedValues = SavedValues(raw(name) as? Map<*, *>)

    /** A child map, or null when the key is missing or is not a map. */
    fun childOrNull(name: String): SavedValues? = (raw(name) as? Map<*, *>)?.let(::SavedValues)

    inline fun <reified T : Enum<T>> enumOf(name: String): T? {
        val value = string(name) ?: return null
        return enumValues<T>().firstOrNull { it.name == value }
    }

    fun date(name: String): LocalDate? {
        val value = string(name) ?: return null
        return runCatching { LocalDate.parse(value) }.getOrNull()
    }

    fun yearMonth(name: String): YearMonth? {
        val value = string(name) ?: return null
        val parts = value.split("-", limit = 2)
        if (parts.size != 2) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        if (year !in 1..9999 || month !in 1..12) return null
        return YearMonth(year, month)
    }

    /** String entries of a child map; a value of another type becomes an empty string. */
    fun stringValues(name: String): Map<String, String> {
        val source = raw(name) as? Map<*, *> ?: return emptyMap()
        val result = HashMap<String, String>()
        for ((key, value) in source) {
            if (key !is String) continue
            result[key] = value as? String ?: ""
        }
        return result
    }

    /** Int entries of a child map; entries of another value type are skipped. */
    fun intValues(name: String): Map<String, Int> {
        val source = raw(name) as? Map<*, *> ?: return emptyMap()
        val result = HashMap<String, Int>()
        for ((key, value) in source) {
            if (key !is String) continue
            if (value !is Int) continue
            result[key] = value
        }
        return result
    }
}

/** A saved map of the plain types Android can put into a Bundle; null values are left out. */
internal fun savedMap(vararg pairs: Pair<String, Any?>): HashMap<String, Any> {
    val result = HashMap<String, Any>()
    for ((key, value) in pairs) {
        val saved = savedValue(value) ?: continue
        result[key] = saved
    }
    return result
}

private fun savedValue(value: Any?): Any? = when (value) {
    null -> null
    is String, is Int, is Boolean -> value
    is Map<*, *> -> {
        val result = HashMap<String, Any>()
        for ((key, item) in value) {
            if (key !is String) continue
            val saved = savedValue(item) ?: continue
            result[key] = saved
        }
        result
    }
    is Iterable<*> -> {
        val result = ArrayList<Any>()
        for (item in value) {
            val saved = savedValue(item) ?: continue
            result.add(saved)
        }
        result
    }
    is Array<*> -> {
        val result = ArrayList<Any>()
        for (item in value) {
            val saved = savedValue(item) ?: continue
            result.add(saved)
        }
        result
    }
    else -> error("Unsupported saved value type: ${value::class}")
}
