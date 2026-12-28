package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.catalog.ActivityGroup
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.core.figure.FigureGroupKey
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.FigureOption
import io.github.guluevruslan.bybb.core.figure.programFigureGroups
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_calm
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_games
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_gym
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_outdoors
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_water
import io.github.guluevruslan.bybb.ui.generated.resources.group_abs
import io.github.guluevruslan.bybb.ui.generated.resources.group_arms
import io.github.guluevruslan.bybb.ui.generated.resources.group_back
import io.github.guluevruslan.bybb.ui.generated.resources.group_cardio
import io.github.guluevruslan.bybb.ui.generated.resources.group_chest
import io.github.guluevruslan.bybb.ui.generated.resources.group_glutes
import io.github.guluevruslan.bybb.ui.generated.resources.group_legs
import io.github.guluevruslan.bybb.ui.generated.resources.group_shoulders
import io.github.guluevruslan.bybb.ui.generated.resources.picture_auto
import io.github.guluevruslan.bybb.ui.generated.resources.picture_auto_sub
import io.github.guluevruslan.bybb.ui.generated.resources.picture_title
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors

private fun ProgramColor.toSheetColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
internal fun ProgramPictureSheet(
    selected: String?,
    automatic: FigureMove,
    color: ProgramColor,
    onSelect: (String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val dark = colors == DarkBybbColors
    val language = Locale.current.language
    val bigFont = LocalDensity.current.fontScale > 1.1f
    val groups = remember { programFigureGroups() }
    val palette = coreFigureColors(color)
    val figureColors = FigureColors(
        body = palette.body.toSheetColor(),
        far = palette.far.toSheetColor(),
        accent = palette.accent.toSheetColor(),
        plate = palette.plate.toSheetColor(),
    )
    val tileColor = color.fill(dark).toSheetColor()
    val selectedMove = FigureMove.byKey(selected)
    val automaticSelected = selectedMove == FigureMove.NONE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                detectTapGestures { }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = stringResource(Res.string.picture_title),
                onBack = onBack,
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (bigFont) {
                    maxOf(2, floor(maxWidth.value / 170f).toInt())
                } else {
                    maxOf(3, floor(maxWidth.value / 130f).toInt())
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "auto", span = { GridItemSpan(maxLineSpan) }) {
                        AutomaticTile(
                            move = automatic,
                            selected = automaticSelected,
                            tileColor = tileColor,
                            figureColors = figureColors,
                            onClick = { onSelect(null) },
                        )
                    }
                    groups.forEach { group ->
                        item(
                            key = "heading-${group.key}",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            GroupHeading(group.key)
                        }
                        items(
                            items = group.options,
                            key = { option -> "figure-${option.move.key}" },
                        ) { option ->
                            FigureTile(
                                option = option,
                                name = option.exercise.name(language),
                                selected = selectedMove == option.move,
                                tileColor = tileColor,
                                figureColors = figureColors,
                                onClick = { onSelect(option.move.key) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeading(key: FigureGroupKey) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = when (key) {
        is FigureGroupKey.Muscle -> key.group.label
        is FigureGroupKey.Activity -> key.group.label
    }
    Text(
        text = stringResource(label),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .semantics { heading() },
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 14.sp,
            lineHeight = 18.9.sp,
        ),
        color = colors.secondaryText,
    )
}

@Composable
private fun AutomaticTile(
    move: FigureMove,
    selected: Boolean,
    tileColor: Color,
    figureColors: FigureColors,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = stringResource(Res.string.picture_auto)
    val subtitle = stringResource(Res.string.picture_auto_sub)
    val ring = if (selected) colors.text else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.contentDescription = "$title. $subtitle"
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tileColor)
                .border(3.dp, ring, RoundedCornerShape(14.dp))
                .padding(4.dp),
        ) {
            Figure(
                move = move,
                colors = figureColors,
                animated = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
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
}

@Composable
private fun FigureTile(
    option: FigureOption,
    name: String,
    selected: Boolean,
    tileColor: Color,
    figureColors: FigureColors,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val ring = if (selected) colors.text else Color.Transparent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = name
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(tileColor)
                .border(3.dp, ring, RoundedCornerShape(16.dp))
                .padding(6.dp),
        ) {
            Figure(
                move = option.move,
                colors = figureColors,
                animated = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W500,
                fontSize = 12.sp,
                lineHeight = 15.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val MuscleGroup.label: StringResource
    get() = when (this) {
        MuscleGroup.BACK -> Res.string.group_back
        MuscleGroup.CHEST -> Res.string.group_chest
        MuscleGroup.LEGS -> Res.string.group_legs
        MuscleGroup.GLUTES -> Res.string.group_glutes
        MuscleGroup.SHOULDERS -> Res.string.group_shoulders
        MuscleGroup.ARMS -> Res.string.group_arms
        MuscleGroup.ABS -> Res.string.group_abs
        MuscleGroup.CARDIO -> Res.string.group_cardio
    }

private val ActivityGroup.label: StringResource
    get() = when (this) {
        ActivityGroup.GYM_CARDIO -> Res.string.activity_group_gym
        ActivityGroup.OUTDOORS -> Res.string.activity_group_outdoors
        ActivityGroup.WATER -> Res.string.activity_group_water
        ActivityGroup.CALM -> Res.string.activity_group_calm
        ActivityGroup.GROUPS_AND_GAMES -> Res.string.activity_group_games
    }
