package io.github.guluevruslan.bybb.ui.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_address
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_android
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_copy
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_github
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_github_sub
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_intro
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_note
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_phone
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_version
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_what
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_write
import io.github.guluevruslan.bybb.ui.generated.resources.feedback_write_sub
import io.github.guluevruslan.bybb.ui.generated.resources.menu_feedback
import io.github.guluevruslan.bybb.ui.settings.SettingsRow
import io.github.guluevruslan.bybb.ui.settings.SettingsScaffold
import io.github.guluevruslan.bybb.ui.settings.SettingsTitle
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.stringResource

@Composable
fun FeedbackScreen(
    backTitle: String,
    info: FeedbackAppInfo,
    onBack: () -> Unit,
    onWriteLetter: () -> Boolean,
    onGitHub: () -> Boolean,
    onCopy: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val guard = remember { FeedbackTapGuard() }
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.menu_feedback))
        Text(
            text = stringResource(Res.string.feedback_intro),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        FeedbackCard {
            SettingsRow(
                title = stringResource(Res.string.feedback_write),
                value = stringResource(Res.string.feedback_write_sub),
                onClick = { guarded(guard, onWriteLetter) },
            )
            SettingsRow(
                title = stringResource(Res.string.feedback_github),
                value = stringResource(Res.string.feedback_github_sub),
                onClick = { guarded(guard, onGitHub) },
            )
        }
        Text(
            text = stringResource(Res.string.feedback_what),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = colors.text,
        )
        FeedbackCard {
            FeedbackInfoRow(
                title = stringResource(Res.string.feedback_version),
                value = info.version,
            )
            FeedbackInfoRow(
                title = stringResource(Res.string.feedback_phone),
                value = info.phone,
            )
            FeedbackInfoRow(
                title = stringResource(Res.string.feedback_android),
                value = info.system,
                last = true,
            )
        }
        Text(
            text = stringResource(Res.string.feedback_note),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
        FeedbackCard {
            FeedbackAddressRow(
                address = FEEDBACK_ADDRESS,
                copyLabel = stringResource(Res.string.feedback_copy),
                onCopy = { guarded(guard, onCopy) },
            )
        }
    }
}

@Composable
private fun FeedbackCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BybbTheme.colors.field)
            .padding(horizontal = 16.dp),
        content = content,
    )
}

@Composable
private fun FeedbackInfoRow(
    title: String,
    value: String,
    last: Boolean = false,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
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
                text = value,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        if (!last) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
        }
    }
}

@Composable
private fun FeedbackAddressRow(
    address: String,
    copyLabel: String,
    onCopy: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = stringResource(Res.string.feedback_address),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = address,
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
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onCopy)
                .semantics { contentDescription = copyLabel },
            contentAlignment = Alignment.Center,
        ) {
            BybbIcon(
                icon = BybbIconKind.COPY,
                contentDescription = null,
                size = 22.dp,
                color = colors.text,
            )
        }
    }
}

private fun guarded(guard: FeedbackTapGuard, action: () -> Boolean) {
    if (!guard.allow()) return
    val done = action()
    if (!done) guard.reset()
}

/** Lets a quick double tap start an external app only once. */
private class FeedbackTapGuard {
    private var last: TimeMark? = null

    fun allow(): Boolean {
        val previous = last
        if (previous != null && previous.elapsedNow() < TAP_DELAY) return false
        last = TimeSource.Monotonic.markNow()
        return true
    }

    fun reset() {
        last = null
    }

    private companion object {
        val TAP_DELAY = 500.milliseconds
    }
}
