package io.github.guluevruslan.bybb.ui.feedback

import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackTextTest {
    private val info = FeedbackAppInfo(
        version = "1.0 (123)",
        phone = "Google Pixel 8",
        system = "17",
    )

    @Test
    fun subjectInBothLanguages() {
        assertEquals("bybb: обратная связь", feedbackSubject("ru"))
        assertEquals("bybb: feedback", feedbackSubject("en"))
    }

    @Test
    fun bodyInBothLanguages() {
        assertEquals(
            "\n\nВерсия приложения: 1.0 (123)\n" +
                "Телефон: Google Pixel 8\n" +
                "Android: 17",
            feedbackBody(info, "ru"),
        )
        assertEquals(
            "\n\nApp version: 1.0 (123)\n" +
                "Phone: Google Pixel 8\n" +
                "Android: 17",
            feedbackBody(info, "en"),
        )
    }

    @Test
    fun bodyHasOnlyTheTextLines() {
        val body = feedbackBody(info, "ru")
        assertEquals(5, body.split("\n").size)
        assertEquals("", body.split("\n")[0])
        assertEquals("", body.split("\n")[1])
        assertEquals(
            listOf(
                "Версия приложения: 1.0 (123)",
                "Телефон: Google Pixel 8",
                "Android: 17",
            ),
            body.split("\n").drop(2),
        )
    }

    @Test
    fun addressAndLinkAreTheConstants() {
        assertEquals("guluevruslan@yandex.ru", FEEDBACK_ADDRESS)
        assertEquals("https://github.com/guluevruslan/bybb/issues/new", FEEDBACK_GITHUB_URL)
    }

    @Test
    fun phoneNameDoesNotRepeatTheMaker() {
        assertEquals("OnePlus 15", feedbackPhoneName("OnePlus", "OnePlus 15"))
        assertEquals("onePlus 15", feedbackPhoneName("OnePlus", "onePlus 15"))
        assertEquals("Google Pixel 8", feedbackPhoneName("Google", "Pixel 8"))
        assertEquals("Xiaomi Redmi Note 13", feedbackPhoneName("Xiaomi", "Redmi Note 13"))
        assertEquals("Pixel 8", feedbackPhoneName("", "Pixel 8"))
        assertEquals("Google", feedbackPhoneName("Google", ""))
        assertEquals("", feedbackPhoneName(" ", " "))
        assertEquals("OnePlus 15", feedbackPhoneName(" OnePlus ", "  OnePlus 15  "))
    }
}
