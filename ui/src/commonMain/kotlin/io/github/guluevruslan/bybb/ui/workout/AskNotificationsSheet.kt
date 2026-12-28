package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.NotificationAsk
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_body
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_body_restore
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_body_schedule
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_body_take
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_enable
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_later
import io.github.guluevruslan.bybb.ui.generated.resources.notifications_question
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AskNotificationsSheet(
    reason: NotificationAsk,
    onEnable: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val body: StringResource = when (reason) {
        NotificationAsk.INTAKE -> Res.string.notifications_body_take
        NotificationAsk.PROGRAM -> Res.string.notifications_body_schedule
        NotificationAsk.WORKOUT, NotificationAsk.DURING_WORKOUT -> Res.string.notifications_body
        NotificationAsk.RESTORE -> Res.string.notifications_body_restore
    }
    BottomSheet(
        onClose = onLater,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.notifications_question))
        Text(
            text = stringResource(body),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrimaryButton(
                text = stringResource(Res.string.notifications_enable),
                onClick = onEnable,
            )
            SecondaryButton(
                text = stringResource(Res.string.notifications_later),
                onClick = onLater,
            )
        }
    }
}
