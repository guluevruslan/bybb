package io.github.guluevruslan.bybb.ui.components

import io.github.guluevruslan.bybb.ui.testing.screenshot
import java.util.Locale
import kotlin.test.Test

class InfoScreenshotTest {
    @Test
    fun formulaSheet() {
        screenshot(
            fileName = "info-formula-normal.png",
            width = 390,
            height = 844,
        ) {
            InfoSheet(topic = InfoTopic.FORMULA, onClose = {})
        }
        screenshot(
            fileName = "info-formula-dark.png",
            width = 390,
            height = 844,
            dark = true,
        ) {
            InfoSheet(topic = InfoTopic.FORMULA, onClose = {})
        }
        screenshot(
            fileName = "info-formula-narrow-big-font.png",
            width = 320,
            height = 640,
            fontScale = 1.5f,
        ) {
            InfoSheet(topic = InfoTopic.FORMULA, onClose = {})
        }
        screenshot(
            fileName = "info-formula-landscape.png",
            width = 844,
            height = 390,
        ) {
            InfoSheet(topic = InfoTopic.FORMULA, onClose = {})
        }
        screenshot(
            fileName = "info-formula-en.png",
            width = 390,
            height = 844,
            locale = Locale.ENGLISH,
        ) {
            InfoSheet(topic = InfoTopic.FORMULA, onClose = {})
        }
    }

    @Test
    fun activityAndPaceLight() {
        screenshot(
            fileName = "info-activity-normal.png",
            width = 390,
            height = 844,
        ) {
            InfoSheet(topic = InfoTopic.ACTIVITY, onClose = {})
        }
        screenshot(
            fileName = "info-pace-normal.png",
            width = 390,
            height = 844,
        ) {
            InfoSheet(topic = InfoTopic.PACE, onClose = {})
        }
    }
}
