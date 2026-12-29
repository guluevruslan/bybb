package io.github.guluevruslan.bybb.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.common.LocalPhoneSystem
import io.github.guluevruslan.bybb.ui.common.PhoneSystem
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.SectionHeading
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_backup_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_backup_system
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_backup_system_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_backup_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_changes_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_changes_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_children_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_children_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_contact
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_date
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_delete_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_delete_body_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_delete_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_feedback_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_feedback_body_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_feedback_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_intro
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_intro_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_lead
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_lead_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_open_browser
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_alarms
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_biometric
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_biometric_ios
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_foreground
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_notifications
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_reboot
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_perm_vibration
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_permissions_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_title
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_what_body
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_what_storage
import io.github.guluevruslan.bybb.ui.generated.resources.privacy_what_title
import io.github.guluevruslan.bybb.ui.settings.SettingsScaffold
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

@Composable
private fun textFor(android: StringResource, ios: StringResource): String =
    stringResource(if (LocalPhoneSystem.current == PhoneSystem.IOS) ios else android)

@Composable
fun PrivacyScreen(
    backTitle: String,
    onBack: () -> Unit,
    onOpenBrowser: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val ios = LocalPhoneSystem.current == PhoneSystem.IOS
    val guard = remember { PrivacyTapGuard() }
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        PrivacyTitle(stringResource(Res.string.privacy_title))
        Text(
            text = stringResource(Res.string.privacy_date),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = BybbTheme.colors.secondaryText,
        )
        PrivacyParagraph(textFor(Res.string.privacy_intro, Res.string.privacy_intro_ios))
        PrivacyLeadCard(textFor(Res.string.privacy_lead, Res.string.privacy_lead_ios))
        PrivacySection(
            title = stringResource(Res.string.privacy_what_title),
            paragraphs = listOf(
                stringResource(Res.string.privacy_what_body),
                stringResource(Res.string.privacy_what_storage),
            ),
        )
        PrivacySection(
            title = stringResource(Res.string.privacy_backup_title),
            paragraphs = listOf(
                stringResource(Res.string.privacy_backup_body),
                textFor(Res.string.privacy_backup_system, Res.string.privacy_backup_system_ios),
            ),
        )
        PrivacyHeading(stringResource(Res.string.privacy_permissions_title))
        PrivacyBullet(stringResource(Res.string.privacy_perm_notifications))
        if (!ios) PrivacyBullet(stringResource(Res.string.privacy_perm_alarms))
        if (!ios) PrivacyBullet(stringResource(Res.string.privacy_perm_foreground))
        PrivacyBullet(textFor(Res.string.privacy_perm_biometric, Res.string.privacy_perm_biometric_ios))
        if (!ios) PrivacyBullet(stringResource(Res.string.privacy_perm_reboot))
        if (!ios) PrivacyBullet(stringResource(Res.string.privacy_perm_vibration))
        PrivacySection(
            title = stringResource(Res.string.privacy_feedback_title),
            paragraphs = listOf(textFor(Res.string.privacy_feedback_body, Res.string.privacy_feedback_body_ios)),
        )
        PrivacySection(
            title = stringResource(Res.string.privacy_delete_title),
            paragraphs = listOf(textFor(Res.string.privacy_delete_body, Res.string.privacy_delete_body_ios)),
        )
        PrivacySection(
            title = stringResource(Res.string.privacy_children_title),
            paragraphs = listOf(stringResource(Res.string.privacy_children_body)),
        )
        PrivacySection(
            title = stringResource(Res.string.privacy_changes_title),
            paragraphs = listOf(
                stringResource(Res.string.privacy_changes_body),
                stringResource(Res.string.privacy_contact),
            ),
        )
        SecondaryButton(
            text = stringResource(Res.string.privacy_open_browser),
            onClick = { guarded(guard, onOpenBrowser) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PrivacyTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .semantics { heading() },
        style = TextStyle(
            fontFamily = BybbTheme.typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 30.sp,
            lineHeight = 32.sp,
        ),
        color = BybbTheme.colors.text,
    )
}

@Composable
private fun PrivacyHeading(text: String) {
    SectionHeading(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() },
    )
}

@Composable
private fun PrivacySection(
    title: String,
    paragraphs: List<String>,
) {
    PrivacyHeading(title)
    paragraphs.forEach { PrivacyParagraph(it) }
}

@Composable
private fun PrivacyParagraph(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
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
private fun PrivacyLeadCard(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
            color = colors.text,
        )
    }
}

@Composable
private fun PrivacyBullet(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "\u2022",
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

private fun guarded(guard: PrivacyTapGuard, action: () -> Boolean) {
    if (!guard.allow()) return
    val done = action()
    if (!done) guard.reset()
}

/** Lets a quick double tap start an external app only once. */
private class PrivacyTapGuard {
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
