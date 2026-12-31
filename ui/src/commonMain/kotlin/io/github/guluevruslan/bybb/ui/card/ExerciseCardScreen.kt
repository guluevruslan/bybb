package io.github.guluevruslan.bybb.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.ui.common.ColoredTop
import io.github.guluevruslan.bybb.ui.components.AddTextAction
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_by_time
import io.github.guluevruslan.bybb.ui.generated.resources.card_added
import io.github.guluevruslan.bybb.ui.generated.resources.card_done
import io.github.guluevruslan.bybb.ui.generated.resources.card_note_add
import io.github.guluevruslan.bybb.ui.generated.resources.card_note_title
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

data class ExerciseCardState(
    val name: String,
    val move: FigureMove,
    val muscles: String?,
    val equipment: String?,
    val steps: List<String>,
    val action: CardAction,
    val note: String = "",
    val kind: SetKind = SetKind.WEIGHT_REPS,
    val bestSets: List<BestSet> = emptyList(),
)

sealed interface CardAction {
    data object None : CardAction
    data class Add(val text: String) : CardAction
    data class Added(val details: String) : CardAction
}

private val FigureFar = Color(0xFFA9B6F2)
private val FigureAccent = Color(0xFFFF5A4F)
private val FigurePlate = Color(0xFFFFC61A)

@Composable
fun ExerciseCardScreen(
    state: ExerciseCardState,
    backTitle: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onNote: () -> Unit = {},
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxHeight < 480.dp
            val figureHeight = if (compact) 140.dp else 214.dp
            if (compact) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CardTop(move = state.move, backTitle = backTitle, onBack = onBack, figureHeight = figureHeight)
                    CardBody(
                        state = state,
                        today = today,
                        onNote = onNote,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .cardContentEdge(state.action),
                    )
                    CardBottom(
                        action = state.action,
                        onAdd = onAdd,
                        onEdit = onEdit,
                        onDone = onDone,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CardTop(move = state.move, backTitle = backTitle, onBack = onBack, figureHeight = figureHeight)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CardBody(
                            state = state,
                            today = today,
                            onNote = onNote,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .cardContentEdge(state.action),
                        )
                    }
                    CardBottom(
                        action = state.action,
                        onAdd = onAdd,
                        onEdit = onEdit,
                        onDone = onDone,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun Modifier.cardContentEdge(action: CardAction): Modifier =
    if (action == CardAction.None) {
        navigationBarsPadding().padding(bottom = 20.dp)
    } else {
        padding(bottom = 10.dp)
    }

@Composable
private fun CardTop(
    move: FigureMove,
    backTitle: String,
    onBack: () -> Unit,
    figureHeight: Dp,
) {
    val colors = BybbTheme.colors
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    ColoredTop(light = false)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.primaryFill)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(bottom = 14.dp),
        ) {
            ScreenHeader(
                title = backTitle,
                onBack = onBack,
                color = onPrimary,
            )
            Figure(
                move = move,
                colors = FigureColors(
                    body = onPrimary,
                    far = FigureFar,
                    accent = FigureAccent,
                    plate = FigurePlate,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(figureHeight),
            )
        }
    }
}

@Composable
private fun CardBody(
    state: ExerciseCardState,
    today: LocalDate,
    onNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = state.name,
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 38.sp,
                lineHeight = 38.sp,
            ),
            color = colors.text,
        )
        MetaRow(state)
        if (state.steps.isNotEmpty()) {
            Steps(state.steps)
        }
        NoteBlock(note = state.note, onNote = onNote)
        BestSetBlock(
            kind = state.kind,
            bestSets = state.bestSets,
            today = today,
        )
    }
}

@Composable
private fun NoteBlock(note: String, onNote: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    if (note.isEmpty()) {
        AddTextAction(
            text = stringResource(Res.string.card_note_add),
            onClick = onNote,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onNote)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.card_note_title),
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            BybbIcon(
                icon = BybbIconKind.PEN,
                contentDescription = null,
                size = 18.dp,
                color = colors.secondaryText,
            )
        }
        Text(
            text = note,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
    }
}

@Composable
private fun MetaRow(state: ExerciseCardState) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val style = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val muscles = state.muscles
        if (muscles != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(colors.workingMuscle),
                )
                Text(
                    text = muscles,
                    style = style,
                    color = colors.text,
                )
            }
        }
        val equipment = if (muscles == null) {
            stringResource(Res.string.activity_by_time)
        } else {
            state.equipment?.replaceFirstChar { it.titlecase() }
        }
        if (equipment != null) {
            Text(
                text = equipment,
                style = style,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun Steps(steps: List<String>) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    val style = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEachIndexed { index, step ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${index + 1}.",
                    modifier = Modifier.width(22.dp * fontScale),
                    style = style,
                    color = colors.text,
                )
                Text(
                    text = step,
                    modifier = Modifier.weight(1f),
                    style = style,
                    color = colors.text,
                )
            }
        }
    }
}

@Composable
private fun CardBottom(
    action: CardAction,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (action == CardAction.None) return
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
    ) {
        when (action) {
            CardAction.None -> Unit
            is CardAction.Add -> PrimaryButton(
                text = action.text,
                onClick = onAdd,
            )
            is CardAction.Added -> AddedRow(
                details = action.details,
                onEdit = onEdit,
                onDone = onDone,
            )
        }
    }
}

@Composable
private fun AddedRow(
    details: String,
    onEdit: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 58.dp)
                .clickable(role = Role.Button, onClick = onEdit),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(Res.string.card_added),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = details,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        Box(
            modifier = Modifier
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.primaryFill)
                .clickable(role = Role.Button, onClick = onDone)
                .padding(horizontal = 26.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.card_done),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.3.sp,
                ),
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}
