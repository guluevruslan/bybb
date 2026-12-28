package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_workout_another
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_workout_edit
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_workout_title
import org.jetbrains.compose.resources.stringResource

/** Asks what to do when the program was already finished today. */
@Composable
fun RepeatWorkoutSheet(
    programName: String,
    onEdit: () -> Unit,
    onStartAnother: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.repeat_workout_title, programName))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrimaryButton(
                text = stringResource(Res.string.repeat_workout_edit),
                onClick = onEdit,
            )
            SecondaryButton(
                text = stringResource(Res.string.repeat_workout_another),
                onClick = onStartAnother,
            )
        }
    }
}
