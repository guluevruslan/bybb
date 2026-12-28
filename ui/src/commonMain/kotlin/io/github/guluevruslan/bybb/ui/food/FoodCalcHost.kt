package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.ui.common.launchWrite
import io.github.guluevruslan.bybb.ui.components.Chip
import io.github.guluevruslan.bybb.ui.components.InfoButton
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.RadioRow
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SectionHeading
import io.github.guluevruslan.bybb.ui.components.SwitchRow
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The host of the calorie calculator: loads the body parameters, shows the screen and
 * writes the body parameters and the norm when the result is applied.
 */
@Composable
internal fun FoodCalcHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    profile: BodyProfile,
    records: List<BodyRecord>,
    loaded: Boolean,
    norms: List<Norm>,
    mealLists: List<MealList>,
    ready: Boolean,
    onMessage: (String) -> Unit,
    onInfo: (InfoTopic) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val calc = state.calc.ui
    if (!loaded || calc == null) {
        Box(modifier.fillMaxSize().background(colors.background))
        return
    }
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val unit = LocalWeightUnit.current
    val params = remember(profile, records, today) {
        calcParams(profile, records, today)
    }
    val view = remember(calc, params, today, language, unit) {
        calcView(calc, params, today, language, unit)
    }

    fun takeNorm() {
        val current = state.calc.ui ?: return
        val result = view.result ?: return
        if (!ready) return
        if (!state.beginWrite()) return
        scope.launchWrite(
            onFailed = { onMessage(saveFailed) },
            onEnd = { state.endWrite() },
        ) {
            if (current.source == CalcSource.HAND && current.updateParams) {
                val write = calcBodyWrite(current, params, today, unit, language)
                if (write != null) source.saveBody(write)
            }
            val firstMealListId = mealLists.firstOrNull()?.id
            state.applyCalc(
                macros = result.macros,
                firstMealListId = firstMealListId,
                firstNorm = norms.isEmpty(),
                usedColors = norms.map { it.color },
            )
        }
    }

    FoodCalcScreen(
        view = view,
        takeEnabled = view.canTake && ready && !state.saving,
        onBack = { state.back() },
        onSource = state.calc::selectSource,
        onSex = state.calc::selectSex,
        onAgeText = state.calc::changeAge,
        onAgeStep = state.calc::stepAge,
        onHeightText = { text -> state.calc.changeHeight(text, language) },
        onHeightStep = { direction -> state.calc.stepHeight(direction, language) },
        onWeightText = { text -> state.calc.changeWeight(text, language) },
        onWeightStep = { direction -> state.calc.stepWeight(direction, language, unit) },
        onBodyFatText = { text -> state.calc.changeBodyFat(text, language) },
        onBodyFatStep = { direction -> state.calc.stepBodyFat(direction, language) },
        onGoalText = { text -> state.calc.changeGoal(text, language) },
        onGoalStep = { direction ->
            state.calc.stepGoal(direction, language, view.goal.placeholder, unit)
        },
        onUpdateParams = state.calc::setUpdateParams,
        onActivity = state.calc::selectActivity,
        onTempo = state.calc::selectTempo,
        onFormula = state.calc::selectFormula,
        onTake = ::takeNorm,
        onInfo = onInfo,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodCalcScreen(
    view: CalcView,
    takeEnabled: Boolean,
    onBack: () -> Unit,
    onSource: (CalcSource) -> Unit,
    onSex: (Sex) -> Unit,
    onAgeText: (String) -> Unit,
    onAgeStep: (Int) -> Unit,
    onHeightText: (String) -> Unit,
    onHeightStep: (Int) -> Unit,
    onWeightText: (String) -> Unit,
    onWeightStep: (Int) -> Unit,
    onBodyFatText: (String) -> Unit,
    onBodyFatStep: (Int) -> Unit,
    onGoalText: (String) -> Unit,
    onGoalStep: (Int) -> Unit,
    onUpdateParams: (Boolean) -> Unit,
    onActivity: (Activity) -> Unit,
    onTempo: (CalcTempo) -> Unit,
    onFormula: (Formula) -> Unit,
    onTake: () -> Unit,
    onInfo: (InfoTopic) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val compact = maxHeight < 700.dp || fontScale > 1.15f
        val landscape = maxHeight < 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                ) {
                    ScreenHeader(title = view.parentTitle, onBack = onBack)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = view.title,
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeading(view.sourceTitle)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chip in view.sourceChips) {
                                Chip(
                                    text = chip.label,
                                    selected = chip.selected,
                                    onClick = { onSource(chip.value) },
                                )
                            }
                        }
                    }
                    val cardTitle = view.paramsCardTitle
                    if (cardTitle != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.field)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = cardTitle,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.text,
                            )
                            val cardSubtitle = view.paramsCardSubtitle
                            if (!cardSubtitle.isNullOrEmpty()) {
                                Text(
                                    text = cardSubtitle,
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W400,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                    ),
                                    color = colors.secondaryText,
                                )
                            }
                        }
                    }
                    if (view.sexChips.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chip in view.sexChips) {
                                Chip(
                                    text = chip.label,
                                    selected = chip.selected,
                                    onClick = { onSex(chip.value) },
                                )
                            }
                        }
                    }
                    view.age?.let { field ->
                        CalcStepperRow(field = field, onText = onAgeText, onStep = onAgeStep)
                    }
                    view.height?.let { field ->
                        CalcStepperRow(field = field, onText = onHeightText, onStep = onHeightStep)
                    }
                    view.weight?.let { field ->
                        CalcStepperRow(field = field, onText = onWeightText, onStep = onWeightStep)
                    }
                    view.bodyFat?.let { field ->
                        CalcStepperRow(field = field, onText = onBodyFatText, onStep = onBodyFatStep)
                    }
                    CalcStepperRow(field = view.goal, onText = onGoalText, onStep = onGoalStep)
                    if (view.showUpdateParams) {
                        SwitchRow(
                            title = view.updateParamsText,
                            checked = view.updateParams,
                            onCheckedChange = onUpdateParams,
                        )
                    }
                    val problem = view.problem
                    if (problem != null) {
                        NoteText(problem)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InfoHeading(view.activityTitle, InfoTopic.ACTIVITY, onInfo)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chip in view.activityChips) {
                                Chip(
                                    text = chip.label,
                                    selected = chip.selected,
                                    onClick = { onActivity(chip.value) },
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InfoHeading(view.tempoTitle, InfoTopic.PACE, onInfo)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chip in view.tempoChips) {
                                Chip(
                                    text = chip.label,
                                    selected = chip.selected,
                                    onClick = { onTempo(chip.value) },
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InfoHeading(view.formulaTitle, InfoTopic.FORMULA, onInfo)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            view.formulaRows.forEachIndexed { index, row ->
                                RadioRow(
                                    title = row.title,
                                    subtitle = row.subtitle,
                                    selected = row.selected,
                                    enabled = row.enabled,
                                    onClick = { if (row.enabled) onFormula(row.formula) },
                                    divider = index != view.formulaRows.lastIndex,
                                )
                            }
                        }
                    }
                    NoteText(view.guideText)
                    val minorNote = view.minorNote
                    if (minorNote != null) {
                        NoteText(minorNote)
                    }
                    val compactResult = view.result
                    if (compact && compactResult != null) {
                        CalcResultLines(compactResult)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                    val result = view.result
                    if (landscape && result != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = result.targetText,
                                style = TextStyle(
                                    fontFamily = typography.headingFont,
                                    fontWeight = FontWeight.W800,
                                    fontSize = 40.sp,
                                    lineHeight = 40.sp,
                                ),
                                color = colors.text,
                            )
                            Text(
                                text = result.macrosText,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W600,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                ),
                                color = colors.text,
                            )
                            PrimaryButton(
                                text = view.takeText,
                                onClick = onTake,
                                enabled = takeEnabled,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (result != null) {
                                CalcResultCalories(result)
                                if (!compact) {
                                    CalcResultLines(result)
                                }
                            }
                            PrimaryButton(
                                text = view.takeText,
                                onClick = onTake,
                                enabled = takeEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A section heading of the calculator with the "i" button right after the text.
 * The row reports only the text line height: the 48 dp touch target overhangs it
 * evenly, so the heading keeps its place and the spacing between sections does not grow.
 */
@Composable
private fun InfoHeading(
    text: String,
    topic: InfoTopic,
    onInfo: (InfoTopic) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
                )
                val height = 27.sp.roundToPx()
                val y = (height - placeable.height) / 2
                layout(width = placeable.width, height = height) {
                    placeable.placeRelative(0, y)
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionHeading(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
        )
        InfoButton(
            subject = text,
            onClick = { onInfo(topic) },
        )
    }
}

@Composable
private fun CalcResultCalories(result: CalcResultView) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 340.dp * fontScale.coerceIn(1f, 1.6f)
        val numberStyle = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 40.sp,
            lineHeight = 40.sp,
        )
        val macrosStyle = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W600,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        )
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = result.targetText,
                    style = numberStyle,
                    color = colors.text,
                )
                Text(
                    text = result.macrosText,
                    style = macrosStyle,
                    color = colors.text,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = result.targetText,
                    modifier = Modifier.weight(1f),
                    style = numberStyle,
                    color = colors.text,
                )
                Text(
                    text = result.macrosText,
                    style = macrosStyle,
                    color = colors.text,
                )
            }
        }
    }
}

@Composable
private fun CalcResultLines(result: CalcResultView) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val style = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = result.goalText,
            style = style,
            color = colors.secondaryText,
        )
        Text(
            text = result.restingText,
            style = style,
            color = colors.secondaryText,
        )
        val limited = result.limitedText
        if (limited != null) {
            Text(
                text = limited,
                style = style,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun CalcStepperRow(
    field: StepField,
    onText: (String) -> Unit,
    onStep: (Int) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fieldWidth = (88f * fontScale.coerceIn(1f, 1.5f)).dp
            val labelWidth = maxWidth - fieldWidth - 120.dp
            val longestWord = field.label.split(' ', '-').maxByOrNull { it.length } ?: field.label
            val wordWidth = with(density) {
                textMeasurer.measure(longestWord, style = labelStyle).size.width.toDp()
            }
            val stacked = maxWidth < 280.dp * fontScale || wordWidth > labelWidth
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = field.label,
                        style = labelStyle,
                        color = colors.text,
                    )
                    CalcStepper(field = field, onText = onText, onStep = onStep, showLabel = false)
                }
            } else {
                CalcStepper(field = field, onText = onText, onStep = onStep, showLabel = true)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun CalcStepper(
    field: StepField,
    onText: (String) -> Unit,
    onStep: (Int) -> Unit,
    showLabel: Boolean,
) {
    NumberStepper(
        label = if (showLabel) field.label else null,
        labelHint = field.labelHint,
        value = field.value,
        onValueChange = onText,
        lessDescription = field.lessLabel,
        moreDescription = field.moreLabel,
        inputDescription = field.inputLabel,
        onLess = { onStep(-1) },
        onMore = { onStep(1) },
        suffix = field.suffix.ifEmpty { null },
        placeholder = field.placeholder,
        modifier = Modifier.padding(vertical = 5.dp),
    )
}
