package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.components.ReorderList
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_more
import io.github.guluevruslan.bybb.ui.generated.resources.edit_program
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.reorder_hint
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

data class EditProgramState(
    val name: String,
    val color: ProgramColor,
    val move: FigureMove,
    val items: List<ReorderItem>,
    val colorSheet: Boolean = false,
    val notifyDuring: Boolean? = null,
    val figure: String? = null,
    val pictureOpen: Boolean = false,
)

val EditProgramState.canSave: Boolean
    get() = name.trim().isNotEmpty()

@Composable
fun EditProgramScreen(
    state: EditProgramState,
    backTitle: String,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (String) -> Unit,
    onAddItem: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    notifications: NotificationSettings = NotificationSettings(),
    notificationsEnabled: Boolean = true,
    onNotifyDuring: (Boolean) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onPictureOpen: (Boolean) -> Unit = {},
    onFigure: (String?) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    ProgramFormScaffold(
        headerTitle = backTitle,
        onBack = onBack,
        scrollState = scrollState,
        colorSheet = state.colorSheet,
        selectedColor = state.color,
        onColor = onColor,
        onColorSheet = onColorSheet,
        pictureOpen = state.pictureOpen,
        pictureContent = {
            ProgramPictureSheet(
                selected = state.figure,
                automatic = state.move,
                color = state.color,
                onSelect = { figure ->
                    onFigure(figure)
                    onPictureOpen(false)
                },
                onBack = { onPictureOpen(false) },
            )
        },
        button = {
            PrimaryButton(
                text = stringResource(Res.string.save),
                onClick = { if (state.canSave) onSave() },
                enabled = state.canSave,
                hint = if (state.canSave) null else stringResource(Res.string.enter_name),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            )
        },
        onViewport = { viewport = it },
        modifier = modifier,
        content = {
            ProgramFormTitle(stringResource(Res.string.edit_program))
            ProgramNameCard(
                name = state.name,
                onName = onName,
                color = state.color,
                move = programFigure(state.figure, listOf(state.move)),
                onPicture = { onPictureOpen(true) },
            )
            ProgramColorBlock(
                selected = state.color,
                onSelect = onColor,
                onMore = { onColorSheet(true) },
            )
            val notifyChecked = state.notifyDuring ?: notifications.duringWorkoutOn
            ProgramNotifyRow(
                checked = notifyChecked,
                onCheckedChange = onNotifyDuring,
                showNote = notifyChecked &&
                    (!notifications.duringWorkoutOn || !notificationsEnabled),
                onOpenNotificationSettings = onOpenNotificationSettings,
            )
            ExercisesSection(
                items = state.items,
                onMove = onMove,
                onRemove = onRemove,
                onAddItem = onAddItem,
                scrollState = scrollState,
                viewport = { viewport },
            )
        },
    )
}

@Composable
private fun ExercisesSection(
    items: List<ReorderItem>,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (String) -> Unit,
    onAddItem: () -> Unit,
    scrollState: ScrollState,
    viewport: () -> LayoutCoordinates?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (items.isEmpty()) 8.dp else 4.dp),
    ) {
        Text(
            text = stringResource(Res.string.exercises_section),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.text,
        )
        if (items.isEmpty()) {
            ProgramChooseButton(onClick = onAddItem)
        } else {
            if (items.size > 1) {
                Text(
                    text = stringResource(Res.string.reorder_hint),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            ReorderList(
                items = items,
                onMove = onMove,
                onRemove = onRemove,
                scrollState = scrollState,
                viewport = viewport,
                modifier = Modifier.fillMaxWidth(),
            )
            TextAction(
                text = stringResource(Res.string.add_more),
                icon = BybbIconKind.PLUS,
                onClick = onAddItem,
            )
        }
    }
}
