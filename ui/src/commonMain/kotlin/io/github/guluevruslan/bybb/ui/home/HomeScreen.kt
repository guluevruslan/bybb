package io.github.guluevruslan.bybb.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.continue_workout
import io.github.guluevruslan.bybb.ui.generated.resources.create_program
import io.github.guluevruslan.bybb.ui.generated.resources.done_count
import io.github.guluevruslan.bybb.ui.generated.resources.first_body
import io.github.guluevruslan.bybb.ui.generated.resources.first_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.idle_hint
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_in
import io.github.guluevruslan.bybb.ui.generated.resources.my_programs
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.restore_file
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val RunningFigureColors: FigureColors = run {
    val palette = coreFigureColors(ProgramColor(0x1F3FD6))
    FigureColors(
        body = palette.body.toColor(),
        far = palette.far.toColor(),
        accent = palette.accent.toColor(),
        plate = palette.plate.toColor(),
    )
}

private fun ProgramColor.toColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
fun HomeScreen(
    state: HomeState,
    onSettings: () -> Unit,
    onResume: () -> Unit,
    onCreate: () -> Unit,
    onRestore: () -> Unit,
    onProgram: (String) -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val titleStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.title_workouts),
                modifier = Modifier.weight(1f),
                style = titleStyle,
                color = colors.text,
            )
            val settingsLabel = stringResource(Res.string.settings)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onSettings)
                    .semantics { contentDescription = settingsLabel },
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = BybbIconKind.GEAR,
                    contentDescription = null,
                    size = 24.dp,
                    color = colors.text,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        ) {
            if (state.running != null) {
                RunningCard(state.running, onResume)
                Spacer(Modifier.height(18.dp))
            }

            if (state.programs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    FirstLaunchCard(
                        onCreate = onCreate,
                        onRestore = onRestore,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                    )
                }
            } else {
                ProgramsHeader(onCreate)
                if (state.running == null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.idle_hint),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    Spacer(Modifier.height(10.dp))
                } else {
                    Spacer(Modifier.height(10.dp))
                }
                ProgramGrid(state.programs, state.today, dark, onProgram)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 14.dp),
        ) {
            BottomTab(
                label = stringResource(Res.string.title_workouts),
                icon = BybbIconKind.BARBELL,
                selected = true,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            BottomTab(
                label = stringResource(Res.string.history),
                icon = BybbIconKind.CLOCK,
                selected = false,
                onClick = onHistory,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RunningCard(workout: RunningWorkout, onResume: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.primaryFill)
            .clickable(role = Role.Button, onClick = onResume)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = pluralStringResource(Res.plurals.minutes_in, workout.minutes, workout.minutes),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = Color.White,
                )
                Text(
                    text = workout.name,
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 48.sp,
                        lineHeight = 45.6.sp,
                    ),
                    color = Color.White,
                )
                Text(
                    text = stringResource(Res.string.done_count, workout.done, workout.total),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                    ),
                    color = Color.White,
                )
            }
            Figure(
                move = workout.move,
                colors = RunningFigureColors,
                animated = true,
                modifier = Modifier.size(136.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.continue_workout),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                ),
                color = Color(0xFF1F3FD6),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FirstLaunchCard(
    onCreate: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.field),
    ) {
        val wide = maxWidth >= 500.dp
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Figure(
                    move = FigureMove.SQUAT,
                    colors = FigureColors(
                        body = colors.text,
                        far = colors.figureFar,
                        accent = colors.workingMuscle,
                        plate = colors.restTimer,
                    ),
                    animated = true,
                    modifier = Modifier
                        .weight(0.4f)
                        .height(190.dp),
                )
                Column(
                    modifier = Modifier.weight(0.6f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FirstLaunchTitle()
                    FirstLaunchBody()
                    FirstLaunchCreateButton(onCreate)
                    FirstLaunchRestoreButton(onRestore)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Figure(
                    move = FigureMove.SQUAT,
                    colors = FigureColors(
                        body = colors.text,
                        far = colors.figureFar,
                        accent = colors.workingMuscle,
                        plate = colors.restTimer,
                    ),
                    animated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                )
                FirstLaunchTitle()
                FirstLaunchBody()
                FirstLaunchCreateButton(onCreate)
                FirstLaunchRestoreButton(onRestore)
            }
        }
    }
}

@Composable
private fun FirstLaunchTitle() {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = stringResource(Res.string.first_title),
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 38.sp,
            lineHeight = 38.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun FirstLaunchBody() {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = stringResource(Res.string.first_body),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 16.sp,
            lineHeight = 21.6.sp,
        ),
        color = colors.secondaryText,
    )
}

@Composable
private fun FirstLaunchCreateButton(onCreate: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryFill)
            .clickable(role = Role.Button, onClick = onCreate)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.create_program),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FirstLaunchRestoreButton(onRestore: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onRestore),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.restore_file),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.primaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ProgramsHeader(onCreate: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.my_programs),
            modifier = Modifier.padding(end = 8.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = colors.text,
        )
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onCreate),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.PLUS,
                contentDescription = null,
                size = 20.dp,
                color = colors.primaryText,
            )
            Text(
                text = stringResource(Res.string.new_program),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.primaryText,
            )
        }
    }
}

@Composable
private fun ProgramGrid(
    programs: List<ProgramCard>,
    today: LocalDate,
    dark: Boolean,
    onProgram: (String) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = maxOf(2, (maxWidth.value / 180f).toInt())
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            programs.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { program ->
                        ProgramTile(
                            program = program,
                            today = today,
                            dark = dark,
                            onProgram = onProgram,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramTile(
    program: ProgramCard,
    today: LocalDate,
    dark: Boolean,
    onProgram: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = BybbTheme.typography
    val palette = coreFigureColors(program.color)
    val background = program.color.fill(dark).toColor()
    val textColor = palette.text.toColor()
    val figureColors = FigureColors(
        body = palette.body.toColor(),
        far = palette.far.toColor(),
        accent = palette.accent.toColor(),
        plate = palette.plate.toColor(),
    )
    val statusLabel = statusText(program.status, today)
    val nameStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        lineHeight = 1.em,
        color = textColor,
    )
    val statusStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        lineHeight = (19f / 14f).em,
        color = textColor,
    )
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val innerWidthPx = with(density) { (maxWidth - 28.dp).roundToPx() }
        val figureMinHeightPx = with(density) { 40.dp.roundToPx() }
        val gapsHeightPx = with(density) { 12.dp.roundToPx() }
        val nameMinFontSize = with(density) { 16.dp.toSp() }
        val statusMinFontSize = with(density) { 10.dp.toSp() }

        val fittedStatus = remember(statusLabel, innerWidthPx, statusStyle, statusMinFontSize, textMeasurer) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = statusLabel,
                widthPx = innerWidthPx,
                maxHeightPx = Int.MAX_VALUE,
                style = statusStyle,
                minFontSize = statusMinFontSize,
                maxFontSize = 14.sp,
                maxLines = 1,
                keepWordsWhole = false,
            )
        }
        val nameBudgetPx = innerWidthPx - figureMinHeightPx - gapsHeightPx - fittedStatus.heightPx
        val fittedName = remember(program.name, innerWidthPx, nameBudgetPx, nameStyle, nameMinFontSize, textMeasurer) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = program.name,
                widthPx = innerWidthPx,
                maxHeightPx = nameBudgetPx,
                style = nameStyle,
                minFontSize = nameMinFontSize,
                maxFontSize = 28.sp,
                maxLines = 2,
                keepWordsWhole = true,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(background)
                .clickable(role = Role.Button) { onProgram(program.id) }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Figure(
                move = program.move,
                colors = figureColors,
                animated = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            BasicText(
                text = program.name,
                modifier = Modifier.clearAndSetSemantics { contentDescription = program.name },
                style = fittedName.style,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = statusLabel,
                style = fittedStatus.style,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class FittedText(
    val style: TextStyle,
    val heightPx: Int,
)

private fun fitTextStyle(
    textMeasurer: TextMeasurer,
    text: String,
    widthPx: Int,
    maxHeightPx: Int,
    style: TextStyle,
    minFontSize: TextUnit,
    maxFontSize: TextUnit,
    maxLines: Int,
    keepWordsWhole: Boolean,
): FittedText {
    val words = if (keepWordsWhole) {
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    } else {
        listOf(text)
    }
    val minSp = minFontSize.value
    val sizes = buildList {
        var size = maxFontSize.value
        while (size > minSp) {
            add(size)
            size -= 1f
        }
        add(minSp)
    }
    for (size in sizes) {
        val candidate = style.copy(fontSize = size.sp)
        val wordsFit = words.all { word ->
            textMeasurer.measure(
                text = AnnotatedString(word),
                style = candidate,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints(),
            ).size.width <= widthPx
        }
        if (!wordsFit) continue
        val layout = textMeasurer.measure(
            text = AnnotatedString(text),
            style = candidate,
            maxLines = maxLines,
            constraints = Constraints(maxWidth = widthPx),
        )
        if (layout.hasVisualOverflow) continue
        if (layout.size.height > maxHeightPx) continue
        return FittedText(candidate, layout.size.height)
    }
    val fallback = style.copy(fontSize = minFontSize)
    val layout = textMeasurer.measure(
        text = AnnotatedString(text),
        style = fallback,
        maxLines = maxLines,
        constraints = Constraints(maxWidth = widthPx),
    )
    return FittedText(fallback, layout.size.height)
}

@Composable
private fun RowScope.BottomTab(
    label: String,
    icon: BybbIconKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val tint = if (selected) colors.primaryText else colors.secondaryText
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = tint,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 13.sp,
                lineHeight = 17.5.sp,
            ),
            color = tint,
            textAlign = TextAlign.Center,
        )
    }
}
