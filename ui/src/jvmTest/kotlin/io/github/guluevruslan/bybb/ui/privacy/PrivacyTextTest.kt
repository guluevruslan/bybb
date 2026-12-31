package io.github.guluevruslan.bybb.ui.privacy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrivacyTextTest {
    // The resource keys in the order the screen shows them; the docs must have
    // the same blocks in this order.
    private val keys = listOf(
        "privacy_title",
        "privacy_date",
        "privacy_intro",
        "privacy_lead",
        "privacy_what_title",
        "privacy_what_body",
        "privacy_what_storage",
        "privacy_backup_title",
        "privacy_backup_body",
        "privacy_backup_system",
        "privacy_permissions_title",
        "privacy_perm_notifications",
        "privacy_perm_alarms",
        "privacy_perm_foreground",
        "privacy_perm_biometric",
        "privacy_perm_reboot",
        "privacy_perm_vibration",
        "privacy_feedback_title",
        "privacy_feedback_body",
        "privacy_delete_title",
        "privacy_delete_body",
        "privacy_children_title",
        "privacy_children_body",
        "privacy_changes_title",
        "privacy_changes_body",
        "privacy_contact",
    )

    private val iosKeys = keys
        .filterNot { it in ANDROID_ONLY }
        .map { if (it in WITH_IOS_TEXT) "${it}_ios" else it }

    @Test
    fun englishResourcesMatchDocs() {
        assertEquals(
            normalizedDoc("en"),
            keys.map { normalize(resources("values").getValue(it)) },
        )
    }

    @Test
    fun russianResourcesMatchDocs() {
        assertEquals(
            normalizedDoc("ru"),
            keys.map { normalize(resources("values-ru").getValue(it)) },
        )
    }

    @Test
    fun iosResourcesMatchDocs() {
        for ((folder, language) in listOf("values" to "en", "values-ru" to "ru")) {
            val strings = resources(folder)
            assertEquals(
                normalizedDoc(language, "PRIVACY_IOS.md"),
                iosKeys.map { normalize(strings.getValue(it)) },
            )
            for (key in iosKeys) {
                val text = strings.getValue(key)
                assertFalse("Android" in text, "$folder $key names Android")
                assertFalse('\u2014' in text || '\u2013' in text, "$folder $key has a long dash")
            }
        }
    }

    @Test
    fun privacyTextsHaveNoLongDashes() {
        for (folder in listOf("values", "values-ru")) {
            val strings = resources(folder)
            for (key in keys) {
                val text = strings.getValue(key)
                assertFalse('\u2014' in text, "$folder $key has an em dash")
                assertFalse('\u2013' in text, "$folder $key has an en dash")
            }
            val button = strings.getValue("privacy_open_browser")
            assertFalse('\u2014' in button, "$folder privacy_open_browser has an em dash")
        }
    }

    @Test
    fun urlIsThePublishedPage() {
        assertEquals("https://guluevruslan.github.io/bybb/PRIVACY.html", PRIVACY_URL)
        assertEquals("https://guluevruslan.github.io/bybb/PRIVACY_IOS.html", PRIVACY_IOS_URL)
    }

    @Test
    fun bothLanguagesHaveTheSameKeys() {
        val en = resources("values")
        val ru = resources("values-ru")
        for (key in keys) {
            assertTrue(key in en, "values has no $key")
            assertTrue(key in ru, "values-ru has no $key")
        }
        assertEquals("Privacy", en.getValue("menu_privacy"))
        assertEquals("Конфиденциальность", ru.getValue("menu_privacy"))
    }

    private fun normalizedDoc(language: String, name: String = "PRIVACY.md"): List<String> {
        val file = listOf(File("docs/$name"), File("../docs/$name"))
            .firstOrNull { it.isFile }
            ?: error("Missing docs/$name")
        val text = file.readText(Charsets.UTF_8)
        val separator = text.lines().indexOfFirst { it.trim() == "---" }
        check(separator > 0) { "docs/$name has no language separator" }
        val lines = if (language == "en") {
            text.lines().subList(0, separator)
        } else {
            text.lines().subList(separator + 1, text.lines().size)
        }
        return docBlocks(lines).map(::normalize)
    }

    private fun docBlocks(lines: List<String>): List<String> {
        val blocks = mutableListOf<String>()
        var paragraph = mutableListOf<String>()
        fun flush() {
            if (paragraph.isNotEmpty()) {
                blocks += paragraph.joinToString(" ")
                paragraph = mutableListOf()
            }
        }
        for (raw in lines) {
            val line = raw.trim()
            when {
                line.isEmpty() -> flush()
                line.startsWith("## ") -> {
                    flush()
                    blocks += line.removePrefix("## ")
                }
                line.startsWith("# ") -> {
                    flush()
                    blocks += line.removePrefix("# ")
                }
                line.startsWith("- ") -> {
                    flush()
                    paragraph += line.removePrefix("- ")
                }
                else -> paragraph += line
            }
        }
        flush()
        return blocks
    }

    private fun normalize(text: String): String = text
        .replace(Regex("\\[([^\\]]*)\\]\\([^)]*\\)\\.?"), "")
        .replace("**", "")
        .replace('\u2014', ' ')
        .replace(':', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun resources(folder: String): Map<String, String> {
        val relative = "src/commonMain/composeResources/$folder/strings.xml"
        val file = listOf(File(relative), File("ui/$relative")).firstOrNull { it.isFile }
            ?: error("Missing resource file $relative")
        val text = file.readText(Charsets.UTF_8)
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(text)
            .associate { match ->
                match.groupValues[1] to unescape(match.groupValues[2])
            }
    }

    private fun unescape(value: String): String = value
        .replace("&#160;", "\u00A0")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("\\'", "'")

    private companion object {
        val ANDROID_ONLY = setOf(
            "privacy_perm_alarms",
            "privacy_perm_foreground",
            "privacy_perm_reboot",
            "privacy_perm_vibration",
        )
        val WITH_IOS_TEXT = setOf(
            "privacy_intro",
            "privacy_lead",
            "privacy_backup_system",
            "privacy_perm_biometric",
            "privacy_feedback_body",
            "privacy_delete_body",
        )
    }
}
