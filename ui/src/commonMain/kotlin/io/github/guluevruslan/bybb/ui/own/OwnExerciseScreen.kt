package io.github.guluevruslan.bybb.ui.own

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.BybbTextField
import io.github.guluevruslan.bybb.ui.components.ChoiceChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.choose_muscle_group
import io.github.guluevruslan.bybb.ui.generated.resources.create_activity
import io.github.guluevruslan.bybb.ui.generated.resources.create_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name_and_group
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.new_activity
import io.github.guluevruslan.bybb.ui.generated.resources.new_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.own_kind_distance_time
import io.github.guluevruslan.bybb.ui.generated.resources.own_kind_reps
import io.github.guluevruslan.bybb.ui.generated.resources.own_kind_time
import io.github.guluevruslan.bybb.ui.generated.resources.own_kind_weight_reps
import io.github.guluevruslan.bybb.ui.generated.resources.own_muscle_group
import io.github.guluevruslan.bybb.ui.generated.resources.own_name_activity_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.own_name_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.own_set_kind
import io.github.guluevruslan.bybb.ui.generated.resources.own_similar_move
import io.github.guluevruslan.bybb.ui.generated.resources.section_exercises
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.muscleGroupLabel
import io.github.guluevruslan.bybb.ui.program.ProgramColorBlock
import io.github.guluevruslan.bybb.ui.program.ProgramFormScaffold
import io.github.guluevruslan.bybb.ui.program.ProgramFormTitle
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toUiColor(): Color = Color(0xFF000000L or rgb.toLong())

private fun figureMoveOrNull(key: String?): FigureMove? =
    key?.let { value -> FigureMove.entries.firstOrNull { it.key == value } }

internal fun similarMoveChoices(
    section: CatalogSection,
    group: MuscleGroup? = null,
): List<CatalogExercise> {
    val all = Catalog.all.filter {
        it.section == section && figureMove(it.move) != FigureMove.NONE
    }
    val pool = if (section == CatalogSection.EXERCISE && group != null) {
        val ofGroup = all.filter { it.group == group }
        if (ofGroup.isEmpty()) all else ofGroup
    } else {
        all
    }
    return pool.distinctBy { it.move }
}

private fun Modifier.bleedHorizontally(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val bleed = horizontal.roundToPx()
    val width = constraints.maxWidth + bleed * 2
    val placeable = measurable.measure(
        constraints.copy(minWidth = width, maxWidth = width),
    )
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-bleed, 0)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnExerciseScreen(
    draft: OwnDraft,
    colorSheet: Boolean,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onMove: (String?) -> Unit,
    onGroup: (MuscleGroup) -> Unit,
    onKind: (SetKind) -> Unit,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = if (draft.activity) {
        stringResource(Res.string.new_activity)
    } else {
        stringResource(Res.string.new_exercise)
    }
    val buttonText = if (draft.activity) {
        stringResource(Res.string.create_activity)
    } else {
        stringResource(Res.string.create_exercise)
    }
    val hint = when {
        draft.canCreate -> null
        draft.activity -> stringResource(Res.string.enter_name)
        draft.name.isBlank() && draft.group == null -> stringResource(Res.string.enter_name_and_group)
        draft.name.isBlank() -> stringResource(Res.string.enter_name)
        else -> stringResource(Res.string.choose_muscle_group)
    }
    val placeholder = if (draft.activity) {
        stringResource(Res.string.own_name_activity_placeholder)
    } else {
        stringResource(Res.string.own_name_placeholder)
    }
    ProgramFormScaffold(
        headerTitle = stringResource(Res.string.section_exercises),
        onBack = onBack,
        scrollState = rememberScrollState(),
        colorSheet = colorSheet,
        selectedColor = draft.color,
        onColor = onColor,
        onColorSheet = onColorSheet,
        button = {
            PrimaryButton(
                text = buttonText,
                onClick = { if (draft.canCreate) onCreate() },
                enabled = draft.canCreate,
                hint = hint,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            )
        },
        modifier = modifier,
        content = {
            ProgramFormTitle(title)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OwnPicture(draft = draft)
                BybbTextField(
                    value = draft.name,
                    onValueChange = onName,
                    placeholder = placeholder,
                    label = stringResource(Res.string.name),
                    modifier = Modifier.weight(1f),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.own_similar_move))
                MovesRow(draft = draft, onMove = onMove)
            }
            if (!draft.activity) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(Res.string.own_muscle_group))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            ChoiceChip(
                                text = muscleGroupLabel(group),
                                selected = draft.group == group,
                                onClick = { onGroup(group) },
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                                minHeight = 44.dp,
                                corner = 22.dp,
                                horizontalPadding = 15.dp,
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(Res.string.own_set_kind))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SetKind.entries.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { kind ->
                                    ChoiceChip(
                                        text = stringResource(kind.label),
                                        selected = draft.kind == kind,
                                        onClick = { onKind(kind) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        minHeight = 48.dp,
                                        corner = 14.dp,
                                        horizontalPadding = 8.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            ProgramColorBlock(
                selected = draft.color,
                onSelect = onColor,
                onMore = { onColorSheet(true) },
                showHint = false,
            )
        },
    )
}

@Composable
private fun OwnPicture(draft: OwnDraft) {
    val colors = BybbTheme.colors
    val dark = colors == DarkBybbColors
    val palette = coreFigureColors(draft.color)
    val move = figureMoveOrNull(draft.move)
    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(draft.color.fill(dark).toUiColor())
            .padding(8.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (move != null) {
            Figure(
                move = move,
                colors = FigureColors(
                    body = palette.body.toUiColor(),
                    far = palette.far.toUiColor(),
                    accent = palette.accent.toUiColor(),
                    plate = palette.plate.toUiColor(),
                ),
                animated = false,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BybbIcon(
                icon = BybbIconKind.BARBELL,
                contentDescription = null,
                size = 44.dp,
                color = palette.text.toUiColor(),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun MovesRow(
    draft: OwnDraft,
    onMove: (String?) -> Unit,
) {
    val colors = BybbTheme.colors
    val language = Locale.current.language
    val section = if (draft.activity) CatalogSection.ACTIVITY else CatalogSection.EXERCISE
    val group = if (draft.activity) null else draft.group
    val choices = similarMoveChoices(section, group)
    val chosenMove = draft.move
    val chosen = chosenMove?.let { key ->
        choices.firstOrNull { it.move == key }
            ?: Catalog.all.firstOrNull { it.section == section && it.move == key }
            ?: Catalog.all.firstOrNull { it.move == key }
    }
    val entries = if (chosen != null && choices.none { it.move == chosen.move }) {
        listOf(chosen) + choices
    } else {
        choices
    }
    val listState = rememberLazyListState()
    LaunchedEffect(draft.activity, draft.group) {
        listState.scrollToItem(0)
    }
    LazyRow(
        state = listState,
        modifier = Modifier.bleedHorizontally(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(entries, key = { it.move }) { entry ->
            val selected = draft.move == entry.move
            MoveTile(
                entry = entry,
                name = entry.name(language),
                selected = selected,
                onClick = {
                    onMove(if (selected) null else entry.move)
                },
                borderColor = if (selected) colors.text else Color.Transparent,
            )
        }
    }
}

@Composable
private fun MoveTile(
    entry: CatalogExercise,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    borderColor: Color,
) {
    val colors = BybbTheme.colors
    val move = figureMove(entry.move)
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .border(3.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = name
            }
            .padding(4.dp),
    ) {
        Figure(
            move = move,
            colors = FigureColors(
                body = colors.text,
                far = colors.figureFar,
                accent = colors.workingMuscle,
                plate = colors.restTimer,
            ),
            animated = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private val SetKind.label: StringResource
    get() = when (this) {
        SetKind.WEIGHT_REPS -> Res.string.own_kind_weight_reps
        SetKind.REPS -> Res.string.own_kind_reps
        SetKind.TIME -> Res.string.own_kind_time
        SetKind.DISTANCE_TIME -> Res.string.own_kind_distance_time
    }
