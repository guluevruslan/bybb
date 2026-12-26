package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.period
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.CardAction
import io.github.guluevruslan.bybb.ui.components.MonthArrow
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_above
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_average_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_average_unit
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_below
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_by_days
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_by_weeks
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_empty
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_legend_eaten
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_legend_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_legend_over
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_month
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_next
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_open_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_previous
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_week
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_within
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val FatBar = Color(0xFFFFC61A)
private val ProteinLight = Color(0xFF1F3FD6)
private val ProteinDark = Color(0xFF4A66F0)
private val CarbsLight = Color(0xFF0B7A4B)
private val CarbsDark = Color(0xFF1C8554)
private val OverBar = Color(0xFFE0651A)
private val ZeroLine = Color(0xFF8B8D92)

/** The card under the totals chart and the nutrition calendar with the open-day action. */
@Composable
internal fun OpenDayCard(
    title: String,
    subtitle: String,
    canOpen: Boolean,
    openText: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    corner: Dp = 16.dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(colors.field)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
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
        if (canOpen) {
            CardAction(text = openText, onClick = onOpen)
        }
    }
}

/**
 * The host of the totals board: loads the day sums and norms of the shown period and
 * draws the totals. It writes nothing; opening a day only changes the food state.
 */
@Composable
internal fun FoodStatsHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val stats = state.stats
    if (stats == null) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }
    val shownPeriod = remember(stats.kind, stats.anchor, today) {
        period(stats.kind, minOf(stats.anchor, today))
    }

    val rangeKey = shownPeriod.start to shownPeriod.end
    var loadedRange by remember(source) {
        mutableStateOf<Pair<LocalDate, LocalDate>?>(null)
    }
    var sums by remember { mutableStateOf(emptyList<FoodDaySum>()) }
    LaunchedEffect(source, shownPeriod.start, shownPeriod.end) {
        loadedRange = null
        try {
            source.range(shownPeriod.start, shownPeriod.end).collect {
                sums = it
                loadedRange = rangeKey
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var normsLoaded by remember(source) { mutableStateOf(false) }
    var norms by remember { mutableStateOf(emptyList<Norm>()) }
    LaunchedEffect(source) {
        try {
            source.norms.collect {
                norms = it
                normsLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var trainingLoaded by remember(source) { mutableStateOf(false) }
    var trainingDays by remember(source) {
        mutableStateOf<(LocalDate) -> Boolean>({ _: LocalDate -> false })
    }
    LaunchedEffect(source) {
        try {
            source.trainingDays.collect {
                trainingDays = it
                trainingLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var modeLoaded by remember(source) { mutableStateOf(false) }
    var counting by remember(source) { mutableStateOf(false) }
    LaunchedEffect(source) {
        try {
            source.mode.collect { mode ->
                counting = mode == FoodMode.NORM
                modeLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var todayLoaded by remember(source) { mutableStateOf(false) }
    var todayChoice by remember { mutableStateOf<DayChoice?>(null) }
    LaunchedEffect(source, today) {
        try {
            source.day(today).collect {
                todayChoice = it.choice
                todayLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    val ready = loadedRange == rangeKey && normsLoaded && trainingLoaded && modeLoaded &&
        todayLoaded
    val view = if (ready) {
        remember(
            shownPeriod,
            sums,
            today,
            todayChoice,
            norms,
            trainingDays,
            counting,
            stats.selectedDay,
            language,
        ) {
            val entries = totalsEntries(
                period = shownPeriod,
                today = today,
                sums = sums,
                todayChoice = todayChoice,
                norms = norms,
                isTraining = trainingDays,
                counting = counting,
            )
            statsView(
                period = shownPeriod,
                days = entries,
                today = today,
                selectedDay = stats.selectedDay,
                language = language,
            )
        }
    } else {
        null
    }
    val dark = colors.background == DarkBybbColors.background
    val barColors = listOf(
        if (dark) ProteinDark else ProteinLight,
        FatBar,
        if (dark) CarbsDark else CarbsLight,
    )
    val weekLabel = stringResource(Res.string.food_stats_week)
    val monthLabel = stringResource(Res.string.food_stats_month)
    val previousLabel = stringResource(Res.string.food_stats_previous)
    val nextLabel = stringResource(Res.string.food_stats_next)
    val averageTitle = stringResource(Res.string.food_stats_average_title)
    val openDayText = stringResource(Res.string.food_stats_open_day)
    val historyTitle = stringResource(Res.string.history)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                ScreenHeader(
                    title = if (stats.fromCalendar) {
                        historyTitle
                    } else {
                        nutritionTitleText(language)
                    },
                    onBack = onBack,
                )
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.food_stats_title),
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 42.sp,
                        lineHeight = 42.sp,
                    ),
                    color = colors.text,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillChip(
                        text = weekLabel,
                        selected = stats.kind == PeriodKind.WEEK,
                        onClick = { state.selectStatsKind(PeriodKind.WEEK, today) },
                        modifier = Modifier.weight(1f),
                    )
                    PillChip(
                        text = monthLabel,
                        selected = stats.kind == PeriodKind.MONTH,
                        onClick = { state.selectStatsKind(PeriodKind.MONTH, today) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = view?.title ?: periodTitle(shownPeriod, language),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 18.sp,
                            lineHeight = 24.3.sp,
                        ),
                        color = colors.text,
                    )
                    MonthArrow(
                        icon = BybbIconKind.BACK,
                        description = previousLabel,
                        enabled = true,
                        onClick = { state.previousStatsPeriod(today) },
                    )
                    MonthArrow(
                        icon = BybbIconKind.NEXT,
                        description = nextLabel,
                        enabled = shownPeriod.next(today) != null,
                        onClick = { state.nextStatsPeriod(today) },
                    )
                }
                if (view == null) {
                    StatsChartPlaceholder()
                } else if (view.empty) {
                    Text(
                            text = stringResource(Res.string.food_stats_empty),
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    } else {
                        val average = view.averageNumber
                        if (average != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = average,
                                    style = TextStyle(
                                        fontFamily = typography.headingFont,
                                        fontWeight = FontWeight.W800,
                                        fontSize = 56.sp,
                                        lineHeight = 53.sp,
                                    ),
                                    color = colors.text,
                                )
                                Text(
                                    text = stringResource(Res.string.food_stats_average_unit),
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W700,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.text,
                                )
                            }
                        }
                        Text(
                            text = view.averageCaption,
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                        StatsChart(
                            view = view,
                            barColor = barColors[0],
                            dark = dark,
                            onSelect = { day -> state.selectStatsDay(day) },
                        )
                        StatsLegend(
                            hasNorm = view.hasNormLines,
                            barColor = barColors[0],
                        )
                        view.selected?.let { selected ->
                            OpenDayCard(
                                title = selected.title,
                                subtitle = selected.subtitle,
                                canOpen = selected.canOpen,
                                openText = openDayText,
                                onOpen = {
                                    if (selected.canOpen) {
                                        state.openDiaryFromStats(selected.day, today)
                                    }
                                },
                            )
                        }
                        view.counts?.let { counts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CountBlock(
                                    value = counts.within,
                                    label = stringResource(Res.string.food_stats_within),
                                    modifier = Modifier.weight(1f),
                                )
                                CountBlock(
                                    value = counts.above,
                                    label = stringResource(Res.string.food_stats_above),
                                    modifier = Modifier.weight(1f),
                                )
                                CountBlock(
                                    value = counts.below,
                                    label = stringResource(Res.string.food_stats_below),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionHeading(averageTitle)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                view.macros.forEachIndexed { index, macro ->
                                    MacroBarColumn(
                                        bar = DiaryBar(
                                            label = macro.label,
                                            fraction = macro.fraction,
                                            valueText = macro.valueText,
                                            detailText = macro.detailText,
                                        ),
                                        color = barColors.getOrElse(index) { colors.primaryFill },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionHeading(
                                if (view.kind == PeriodKind.WEEK) {
                                    stringResource(Res.string.food_stats_by_days)
                                } else {
                                    stringResource(Res.string.food_stats_by_weeks)
                                },
                            )
                            view.rows.forEachIndexed { index, row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = row.label,
                                        modifier = Modifier.weight(1f),
                                        style = TextStyle(
                                            fontFamily = typography.bodyFont,
                                            fontWeight = FontWeight.W600,
                                            fontSize = 16.sp,
                                            lineHeight = 21.6.sp,
                                        ),
                                        color = colors.text,
                                    )
                                    if (row.detail.isNotEmpty()) {
                                        Text(
                                            text = row.detail,
                                            style = TextStyle(
                                                fontFamily = typography.bodyFont,
                                                fontWeight = FontWeight.W400,
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp,
                                            ),
                                            color = colors.secondaryText,
                                        )
                                    }
                                    Text(
                                        text = row.value,
                                        modifier = Modifier.widthIn(min = 52.dp),
                                        style = TextStyle(
                                            fontFamily = typography.bodyFont,
                                            fontWeight = FontWeight.W700,
                                            fontSize = 16.sp,
                                            lineHeight = 21.6.sp,
                                        ),
                                        color = colors.text,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                if (index != view.rows.lastIndex) {
                                    HorizontalDivider(color = colors.line, thickness = 1.dp)
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun StatsChartPlaceholder() {
    val colors = BybbTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            Box(modifier = Modifier.width(40.dp).fillMaxHeight())
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = size.height * (1f - fraction)
                    drawLine(
                        color = if (fraction <= 0f) ZeroLine else colors.line,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, top = 4.dp)
                .height(18.dp),
        )
    }
}

@Composable
private fun StatsChart(
    view: StatsView,
    barColor: Color,
    dark: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val normColor = colors.text
    val measurer = rememberTextMeasurer()
    val labelWidthPx = with(LocalDensity.current) { 34.dp.roundToPx() }
    val axisBaseStyle = remember(typography) {
        TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 12.sp,
            lineHeight = 15.sp,
        )
    }
    val axisStyles = remember(view.axisLines, labelWidthPx, axisBaseStyle) {
        view.axisLines.map { line ->
            if (labelWidthPx <= 0) {
                axisBaseStyle
            } else {
                fitTextStyle(
                    textMeasurer = measurer,
                    text = line.label,
                    widthPx = labelWidthPx,
                    maxHeightPx = Int.MAX_VALUE,
                    style = axisBaseStyle,
                    minFontSize = 7.sp,
                    maxFontSize = 12.sp,
                    maxLines = 1,
                    keepWordsWhole = false,
                ).style
            }
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            Box(modifier = Modifier.width(40.dp).fillMaxHeight()) {
                view.axisLines.forEachIndexed { index, line ->
                    Text(
                        text = line.label,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = 170.dp * (1f - line.fraction) - 7.5.dp)
                            .width(34.dp),
                        style = axisStyles.getOrElse(index) { axisBaseStyle },
                        color = colors.secondaryText,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    view.axisLines.forEach { line ->
                        val y = size.height * (1f - line.fraction)
                        drawLine(
                            color = if (line.fraction <= 0f) ZeroLine else colors.line,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    view.bars.forEach { bar ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (bar.selected) colors.field else Color.Transparent)
                                .semantics {
                                    contentDescription = bar.description
                                    selected = bar.selected
                                }
                                .clickable(role = Role.Button) { onSelect(bar.day) },
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val barWidth = minOf(
                                    (w - 2.dp.toPx()).coerceAtLeast(1f),
                                    22.dp.toPx(),
                                ).coerceAtLeast(3.dp.toPx().coerceAtMost(w))
                                val left = (w - barWidth) / 2f
                                val blueHeight = bar.blueFraction * h
                                if (blueHeight > 0f) {
                                    drawTopRounded(
                                        color = barColor,
                                        left = left,
                                        width = barWidth,
                                        bottom = h,
                                        top = h - blueHeight,
                                        radius = if (bar.overFraction > 0f) 0f else 4.dp.toPx(),
                                    )
                                }
                                val overHeight = bar.overFraction * h
                                if (overHeight > 0f) {
                                    val gap = 2.dp.toPx()
                                    val bottom = h - blueHeight - gap
                                    val top = (bottom - overHeight + gap).coerceAtLeast(0f)
                                    if (bottom > top) {
                                        drawTopRounded(
                                            color = OverBar,
                                            left = left,
                                            width = barWidth,
                                            bottom = bottom,
                                            top = top,
                                            radius = 4.dp.toPx(),
                                        )
                                    }
                                }
                                bar.normFraction?.let { fraction ->
                                    val y = h * (1f - fraction)
                                    drawLine(
                                        color = normColor,
                                        start = Offset(1.dp.toPx(), y),
                                        end = Offset(w - 1.dp.toPx(), y),
                                        strokeWidth = 2.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, top = 4.dp),
        ) {
            view.bars.forEach { bar ->
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bar.label,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .wrapContentWidth(
                                align = Alignment.CenterHorizontally,
                                unbounded = true,
                            ),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 13.sp,
                            lineHeight = 17.5.sp,
                        ),
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTopRounded(
    color: Color,
    left: Float,
    width: Float,
    bottom: Float,
    top: Float,
    radius: Float,
) {
    if (bottom <= top || width <= 0f) return
    val r = minOf(radius, width / 2f, (bottom - top) / 2f).coerceAtLeast(0f)
    val path = Path().apply {
        moveTo(left, bottom)
        lineTo(left, top + r)
        quadraticBezierTo(left, top, left + r, top)
        lineTo(left + width - r, top)
        quadraticBezierTo(left + width, top, left + width, top + r)
        lineTo(left + width, bottom)
        close()
    }
    drawPath(path = path, color = color)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsLegend(
    hasNorm: Boolean,
    barColor: Color,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val labelStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor),
            )
            Text(
                text = stringResource(Res.string.food_stats_legend_eaten),
                style = labelStyle,
                color = colors.text,
            )
        }
        if (hasNorm) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(OverBar),
                )
                Text(
                    text = stringResource(Res.string.food_stats_legend_over),
                    style = labelStyle,
                    color = colors.text,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(2.dp)
                        .background(colors.text),
                )
                Text(
                    text = stringResource(Res.string.food_stats_legend_norm),
                    style = labelStyle,
                    color = colors.text,
                )
            }
        }
    }
}

@Composable
private fun CountBlock(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = modifier) {
        Text(
            text = value.toString(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 26.sp,
                lineHeight = 32.sp,
            ),
            color = colors.text,
        )
        Text(
            text = label,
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
