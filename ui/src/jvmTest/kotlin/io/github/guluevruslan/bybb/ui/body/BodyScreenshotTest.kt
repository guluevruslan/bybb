package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.cleanBirthDate
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth_why
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

class BodyScreenshotTest {
    private val today = LocalDate(2026, 12, 22)

    private fun record(metric: BodyMetric, day: LocalDate, value: Int) =
        BodyRecord(metric = metric, day = day, value = value)

    private fun sampleRecords(): List<BodyRecord> {
        val todayRecords = listOf(
            record(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), 68_000),
            record(BodyMetric.FAT, LocalDate(2026, 12, 19), 250),
            record(BodyMetric.WATER, LocalDate(2026, 12, 19), 520),
            record(BodyMetric.MUSCLE, LocalDate(2026, 12, 19), 27_400),
            record(BodyMetric.NECK, LocalDate(2026, 12, 19), 330),
            record(BodyMetric.SHOULDERS, LocalDate(2026, 12, 19), 1_040),
            record(BodyMetric.CHEST, LocalDate(2026, 12, 19), 920),
            record(BodyMetric.WAIST, LocalDate(2026, 12, 19), 720),
            record(BodyMetric.HIPS, LocalDate(2026, 12, 19), 990),
            record(BodyMetric.BICEPS_RIGHT, LocalDate(2026, 12, 19), 295),
            record(BodyMetric.BICEPS_LEFT, LocalDate(2026, 12, 19), 290),
            record(BodyMetric.THIGH_RIGHT, LocalDate(2026, 12, 19), 570),
            record(BodyMetric.THIGH_LEFT, LocalDate(2026, 12, 19), 565),
            record(BodyMetric.CALF_RIGHT, LocalDate(2026, 12, 19), 365),
            record(BodyMetric.CALF_LEFT, LocalDate(2026, 12, 19), 365),
        )
        val earlier = listOf(
            record(BodyMetric.WEIGHT, LocalDate(2026, 12, 18), 68_400),
            record(BodyMetric.FAT, LocalDate(2026, 12, 18), 255),
            record(BodyMetric.BICEPS_RIGHT, LocalDate(2026, 12, 18), 290),
        )
        return earlier + todayRecords
    }

    private val sampleProfile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 3, 14),
        heightMillimetres = 1680,
    )

    @Composable
    private fun BodyContent(
        profile: BodyProfile = sampleProfile,
        records: List<BodyRecord> = sampleRecords(),
        locale: String = "ru",
    ) {
        val separator = if (locale == "en") '.' else ','
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            BodyScreen(
                state = bodyState(profile, records, today, separator),
                backTitle = stringResource(Res.string.settings),
                onBack = {},
                onSex = {},
                onBirthDate = {},
                onHeight = {},
                onWeight = {},
                onMetric = {},
                onRecord = {},
            )
        }
    }

    @Composable
    private fun SheetContent(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            content()
        }
    }

    @Test
    fun bodyRu() = screenshots("body-ru") {
        BodyContent()
    }

    @Test
    fun bodyEmptyRu() = screenshots(
        name = "body-empty-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        BodyContent(
            profile = BodyProfile(),
            records = emptyList(),
        )
    }

    @Test
    fun bodySexRu() = screenshots(
        name = "body-sex-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BodySexSheet(
                draft = BodySheetState.sex(sampleProfile),
                onDraft = {},
                onDone = {},
                onClose = {},
            )
        }
    }

    @Test
    fun bodyBirthRu() = screenshots(
        name = "body-birth-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BodyNumberSheet(
                title = stringResource(Res.string.body_birth),
                text = "14.03.1996",
                unit = null,
                hint = stringResource(Res.string.body_birth_why),
                error = null,
                fieldWidth = 230.dp,
                keyboardType = KeyboardType.Number,
                clean = ::cleanBirthDate,
                onText = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun bodyEn() = screenshots(
        name = "body-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        BodyContent(locale = "en")
    }
}
