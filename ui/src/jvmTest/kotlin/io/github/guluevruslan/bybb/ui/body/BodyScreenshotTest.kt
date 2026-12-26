package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.cleanBirthDate
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth
import io.github.guluevruslan.bybb.ui.generated.resources.body_birth_why
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_title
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
    private fun MainContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            BodyScreen(
                backTitle = stringResource(Res.string.settings),
                onBack = {},
                onPart = {},
                onRecord = {},
            )
        }
    }

    @Composable
    private fun PartContent(
        part: BodyPart,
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
            BodyPartScreen(
                part = part,
                state = bodyState(profile, records, today, separator),
                backTitle = stringResource(Res.string.body_title),
                onBack = {},
                onSex = {},
                onBirthDate = {},
                onHeight = {},
                onWeight = {},
                onMetric = {},
                onRecord = if (part == BodyPart.BASIC) null else ({ }),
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
    fun bodyMainRu() = screenshots(
        name = "body-main-ru",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        MainContent()
    }

    @Test
    fun bodyMainEn() = screenshots(
        name = "body-main-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        MainContent()
    }

    private val partScreens = listOf(
        TestScreen.NORMAL,
        TestScreen.NORMAL_DARK,
        TestScreen.NARROW,
        TestScreen.BIG_FONT,
    )

    @Test
    fun bodyBasicsRu() = screenshots(
        name = "body-basics-ru",
        screens = partScreens,
    ) {
        PartContent(BodyPart.BASIC)
    }

    @Test
    fun bodyCompositionRu() = screenshots(
        name = "body-composition-ru",
        screens = partScreens,
    ) {
        PartContent(BodyPart.COMPOSITION)
    }

    @Test
    fun bodyCompositionEmptyRu() = screenshots(
        name = "body-composition-empty-ru",
        screens = partScreens,
    ) {
        PartContent(
            part = BodyPart.COMPOSITION,
            profile = BodyProfile(),
            records = emptyList(),
        )
    }

    @Test
    fun bodyGirthRu() = screenshots(
        name = "body-girth-ru",
        screens = partScreens,
    ) {
        PartContent(BodyPart.GIRTH)
    }

    @Test
    fun bodySexRu() = screenshots(
        name = "body-sex-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BodySexSheet(
                draft = BodySheetState.sex(sampleProfile),
                onSelect = {},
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

    @Composable
    private fun EntryContent(
        draft: BodyEntryDraft,
        locale: String = "ru",
    ) {
        val separator = if (locale == "en") '.' else ','
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            BodyEntryScreen(
                draft = draft,
                records = sampleRecords(),
                today = today,
                decimalSeparator = separator,
                backTitle = stringResource(Res.string.body_title),
                onBack = {},
                onOpenDate = {},
                onField = { _, _ -> },
                onSave = {},
            )
        }
    }

    @Test
    fun bodyEntryRu() = screenshots("body-entry-ru") {
        val base = newBodyEntryDraft(BodyPart.GIRTH, today, sampleRecords(), ',')
        val draft = bodyEntrySetText(
            bodyEntrySetText(base, BodyMetric.CHEST, "91,5"),
            BodyMetric.WAIST,
            "71,5",
        )
        EntryContent(draft)
    }

    @Test
    fun bodyDateRu() = screenshots(
        name = "body-date-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW),
    ) {
        val draft = newBodyEntryDraft(BodyPart.GIRTH, today, sampleRecords(), ',')
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            EntryContent(draft)
            DateSheet(
                today = today,
                selected = today,
                marked = bodyMarkedDays(sampleRecords(), BodyPart.GIRTH),
                onSelect = {},
                onClose = {},
            )
        }
    }

    @Test
    fun bodyStateEn() = screenshots(
        name = "body-state-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        EntryContent(
            draft = newBodyEntryDraft(BodyPart.COMPOSITION, today, sampleRecords(), '.'),
            locale = "en",
        )
    }

    private fun metricRecords(): List<BodyRecord> = sampleRecords() + listOf(
        record(BodyMetric.WEIGHT, LocalDate(2026, 11, 24), 69_200),
        record(BodyMetric.WEIGHT, LocalDate(2026, 10, 20), 70_100),
        record(BodyMetric.WEIGHT, LocalDate(2026, 9, 22), 71_400),
    )

    @Composable
    private fun partTitle(part: BodyPart): String = when (part) {
        BodyPart.BASIC -> stringResource(Res.string.body_basic)
        BodyPart.COMPOSITION -> stringResource(Res.string.body_composition)
        BodyPart.GIRTH -> stringResource(Res.string.body_girth)
    }

    @Composable
    private fun MetricContent(
        metric: BodyMetric,
        records: List<BodyRecord> = metricRecords(),
        period: BodyPeriod = BodyPeriod.THREE_MONTHS,
        locale: String = "ru",
    ) {
        val separator = if (locale == "en") '.' else ','
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            BodyMetricScreen(
                metric = metric,
                records = records,
                today = today,
                period = period,
                selectedDay = null,
                decimalSeparator = separator,
                backTitle = partTitle(metric.part),
                onBack = {},
                onPeriod = {},
                onSelectDay = {},
                onAdd = {},
                onEdit = { _, _ -> },
            )
        }
    }

    @Composable
    private fun MeasureContent(draft: BodyMeasureDraft) {
        val records = metricRecords()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            MetricContent(BodyMetric.WEIGHT)
            BodyMeasureSheet(
                draft = draft,
                records = records,
                today = today,
                decimalSeparator = ',',
                onDraft = {},
                onOpenDate = {},
                onSave = {},
                onDelete = {},
                onClose = {},
            )
        }
    }

    @Test
    fun bodyWeightRu() = screenshots("body-weight-ru") {
        MetricContent(BodyMetric.WEIGHT)
    }

    @Test
    fun bodyArmRu() = screenshots(
        name = "body-arm-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        MetricContent(BodyMetric.BICEPS_RIGHT, sampleRecords())
    }

    @Test
    fun bodyNewRu() = screenshots(
        name = "body-new-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        MeasureContent(newBodyMeasureDraft(BodyMetric.WEIGHT, today, metricRecords(), ','))
    }

    @Test
    fun bodyFixRu() = screenshots(
        name = "body-fix-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        MeasureContent(
            newBodyMeasureEdit(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), metricRecords(), ','),
        )
    }

    @Test
    fun bodyWeightEn() = screenshots(
        name = "body-weight-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        MetricContent(BodyMetric.WEIGHT, locale = "en")
    }
}
