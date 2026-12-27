package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.COMMON_SUPPLEMENTS
import io.github.guluevruslan.bybb.core.intake.CommonSupplement
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.searchSupplements
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SearchField
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.food.SectionHeading
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_medicine
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_supplement
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_already_in_list
import io.github.guluevruslan.bybb.ui.generated.resources.intake_common_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_contraceptive_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_kind_contraceptive
import io.github.guluevruslan.bybb.ui.generated.resources.intake_kind_medicine
import io.github.guluevruslan.bybb.ui.generated.resources.intake_medicine_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_nothing_ready
import io.github.guluevruslan.bybb.ui.generated.resources.intake_open_item
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/** The localized name of a common supplement. */
fun commonSupplementName(entry: CommonSupplement, language: String): String =
    if (language == "ru") entry.ru else entry.en

@Composable
internal fun IntakeAddScreen(
    items: List<IntakeItem>,
    query: String,
    language: String,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onMedicine: () -> Unit,
    onContraceptive: () -> Unit,
    onCommon: (CommonSupplement) -> Unit,
    onUsed: (IntakeItem) -> Unit,
    onAddSupplement: (String) -> Unit,
    onAddMedicine: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val trimmed = query.trim()
    LaunchedEffect(trimmed) {
        scroll.scrollTo(0)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                ScreenHeader(
                    title = stringResource(Res.string.menu_supplements),
                    onBack = onBack,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(Res.string.intake_add_title),
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 42.sp,
                        lineHeight = 42.sp,
                    ),
                    color = colors.text,
                )
                SearchField(
                    value = query,
                    onValueChange = onQuery,
                    placeholder = stringResource(Res.string.name),
                    description = stringResource(Res.string.name),
                )
                if (trimmed.isEmpty()) {
                    AddKindCard(
                        onMedicine = onMedicine,
                        onContraceptive = onContraceptive,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SectionHeading(stringResource(Res.string.intake_common_title))
                        for (entry in COMMON_SUPPLEMENTS) {
                            AddRow(
                                name = commonSupplementName(entry, language),
                                onClick = { onCommon(entry) },
                            )
                        }
                    }
                } else {
                    val used = usedIntakeItems(items, query)
                    if (used.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SectionHeading(stringResource(Res.string.intake_already_in_list))
                            for (item in used) {
                                AddRow(
                                    name = item.name,
                                    onClick = { onUsed(item) },
                                    actionDescription = stringResource(
                                        Res.string.intake_open_item,
                                        item.name,
                                    ),
                                )
                            }
                        }
                    }
                    val searched = searchSupplements(trimmed, language)
                    val usedNames = used.map { it.name.lowercase() }.toSet()
                    val results = searched.filter { entry ->
                        entry.ru.lowercase() !in usedNames &&
                            entry.en.lowercase() !in usedNames
                    }
                    if (searched.isEmpty()) {
                        SectionHeading(stringResource(Res.string.intake_nothing_ready))
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (entry in results) {
                                AddRow(
                                    name = commonSupplementName(entry, language),
                                    onClick = { onCommon(entry) },
                                )
                            }
                        }
                    }
                    val exact = searched.any { entry ->
                        entry.ru.equals(trimmed, ignoreCase = true) ||
                            entry.en.equals(trimmed, ignoreCase = true)
                    }
                    if (!exact) {
                        TextAction(
                            text = stringResource(Res.string.intake_add_supplement, trimmed),
                            icon = BybbIconKind.PLUS,
                            onClick = { onAddSupplement(trimmed) },
                        )
                        TextAction(
                            text = stringResource(Res.string.intake_add_medicine, trimmed),
                            icon = BybbIconKind.PLUS,
                            onClick = { onAddMedicine(trimmed) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddKindCard(
    onMedicine: () -> Unit,
    onContraceptive: () -> Unit,
) {
    val colors = BybbTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field),
    ) {
        KindRow(
            icon = BybbIconKind.PLUS,
            title = stringResource(Res.string.intake_kind_medicine),
            subtitle = stringResource(Res.string.intake_medicine_hint),
            onClick = onMedicine,
        )
        KindRow(
            icon = BybbIconKind.CALENDAR,
            title = stringResource(Res.string.intake_kind_contraceptive),
            subtitle = stringResource(Res.string.intake_contraceptive_hint),
            onClick = onContraceptive,
        )
    }
}

@Composable
private fun KindRow(
    icon: BybbIconKind,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
        Column(modifier = Modifier.weight(1f)) {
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
private fun AddRow(
    name: String,
    onClick: () -> Unit,
    actionDescription: String? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            BybbIcon(
                icon = if (actionDescription != null) BybbIconKind.NEXT else BybbIconKind.PLUS,
                contentDescription = actionDescription,
                size = 24.dp,
                color = if (actionDescription != null) colors.secondaryText else colors.primaryText,
            )
        }
    }
}
