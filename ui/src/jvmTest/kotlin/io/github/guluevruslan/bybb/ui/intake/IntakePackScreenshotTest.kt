package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakePackScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val screens = listOf(
        TestScreen.NORMAL,
        TestScreen.NORMAL_DARK,
        TestScreen.NARROW,
        TestScreen.BIG_FONT,
        TestScreen.LANDSCAPE,
    )

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        pack: IntakeRepeat.Pack = IntakeRepeat.Pack.P21_7_EMPTY,
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = pack,
        end = CourseEnd.Never,
        times = listOf(IntakeTime(LocalTime(21, 0), 1000)),
    )

    private fun item(
        id: String = "p1",
        name: String = "Противозачаточные",
        plans: List<IntakePlan> = listOf(plan()),
    ) = IntakeItem(
        id = id,
        name = name,
        kind = IntakeKind.CONTRACEPTIVE,
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
        plans = plans,
    )

    @Composable
    private fun Content(
        items: List<IntakeItem>,
        records: List<IntakeRecord> = emptyList(),
        language: String = "ru",
        stateFactory: () -> IntakeState,
    ) {
        val state = remember { stateFactory() }
        val source = remember(items, records) {
            IntakeSource(
                items = flowOf(items),
                records = { _, _ -> flowOf(records) },
            )
        }
        IntakeHost(
            state = state,
            source = source,
            language = language,
            today = today,
            currentTime = { LocalTime(10, 15) },
            onMessage = {},
            onCalendar = {},
        )
    }

    private fun schemeState(configure: IntakeState.() -> Unit = {}): IntakeState =
        IntakeState().apply {
            openAdd()
            openEditor(newContraceptiveDraft("Противозачаточные", today))
            configure()
        }

    @Test
    fun intakeSchemeEmpty(): Unit = screenshots(
        name = "intake-scheme-empty",
        screens = screens,
    ) {
        Content(items = emptyList(), stateFactory = { schemeState() })
    }

    @Test
    fun intakeSchemeOwn(): Unit = screenshots(
        name = "intake-scheme-own",
        screens = screens,
    ) {
        Content(
            items = emptyList(),
            stateFactory = {
                schemeState {
                    changePackScheme(PackScheme.OWN)
                    changePackActive("24")
                    changePackEmpty("4")
                    changePackMode(PackMode.ALREADY)
                    changePackPill("12")
                }
            },
        )
    }

    @Test
    fun intakeSchemeEnglish(): Unit = screenshots(
        name = "intake-scheme-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            items = emptyList(),
            language = "en",
            stateFactory = {
                IntakeState().apply {
                    openAdd()
                    openEditor(newContraceptiveDraft("Birth control", today))
                    changePackScheme(PackScheme.P21_7_OFF)
                    changePackMode(PackMode.ALREADY)
                }
            },
        )
    }

    @Test
    fun intakePackActive(): Unit = screenshots(
        name = "intake-pack",
        screens = screens,
    ) {
        val records = listOf(
            IntakeRecord(
                itemId = "p1",
                day = LocalDate(2026, 12, 21),
                time = LocalTime(21, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalTime(21, 4),
            ),
        )
        Content(
            items = listOf(item()),
            records = records,
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                }
            },
        )
    }

    @Test
    fun intakePackMarkedToday(): Unit = screenshots(
        name = "intake-pack-marked",
        screens = screens,
    ) {
        val records = listOf(
            IntakeRecord(
                itemId = "p1",
                day = today,
                time = LocalTime(21, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalTime(21, 4),
            ),
        )
        Content(
            items = listOf(item()),
            records = records,
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                }
            },
        )
    }

    @Test
    fun intakePackBreak(): Unit = screenshots(
        name = "intake-pack-break",
        screens = screens,
    ) {
        val breakItem = item(
            plans = listOf(
                plan(
                    from = LocalDate(2026, 11, 27),
                    start = LocalDate(2026, 11, 27),
                    pack = IntakeRepeat.Pack.P21_7_OFF,
                ),
            ),
        )
        Content(
            items = listOf(breakItem),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                }
            },
        )
    }

    @Test
    fun intakeMissedPillSheet(): Unit = screenshots(
        name = "intake-missed-pill",
        screens = screens,
    ) {
        Content(
            items = listOf(item()),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                    openMissedPill(
                        MissedPillDraft(
                            itemId = "p1",
                            day = LocalDate(2026, 12, 22),
                            pillNumber = 22,
                            time = LocalTime(21, 0),
                            amountMilli = 1000,
                        ),
                    )
                }
            },
        )
    }

    @Test
    fun intakeNewPackSheet(): Unit = screenshots(
        name = "intake-new-pack",
        screens = screens,
    ) {
        Content(
            items = listOf(item()),
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                    askNewPack()
                }
            },
        )
    }

    @Test
    fun intakeSkippedPillSheet(): Unit = screenshots(
        name = "intake-skipped-pill",
        screens = screens,
    ) {
        val records = listOf(
            IntakeRecord(
                itemId = "p1",
                day = LocalDate(2026, 12, 22),
                time = LocalTime(21, 0),
                status = IntakeStatus.SKIPPED,
                amountMilli = 1000,
            ),
        )
        Content(
            items = listOf(item()),
            records = records,
            stateFactory = {
                IntakeState().apply {
                    openList()
                    openItem("p1")
                    openSheet(
                        itemId = "p1",
                        day = LocalDate(2026, 12, 22),
                        time = LocalTime(21, 0),
                        amount = "1",
                        takenAt = LocalTime(21, 0),
                    )
                }
            },
        )
    }
}
