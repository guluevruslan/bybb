package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_closing
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_high_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_high_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_intro
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_light_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_light_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_low_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_low_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_medium_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_medium_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_activity_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_description
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_intro
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_oil_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_oil_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_parts_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_parts_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_weight_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_dish_yield_weight_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_closing
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_harris_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_harris_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_intro
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_katch_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_katch_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_mifflin_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_mifflin_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_formula_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_closing
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_fast_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_fast_text_lb
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_fast_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_intro
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_normal_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_normal_text_lb
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_normal_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_slow_text
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_slow_text_lb
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_slow_title
import io.github.guluevruslan.bybb.ui.generated.resources.info_pace_title
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import org.jetbrains.compose.resources.stringResource

enum class InfoTopic {
    ACTIVITY,
    PACE,
    FORMULA,
    DISH_YIELD,
}

private data class InfoOption(val title: String, val text: String)

private data class InfoContent(
    val title: String,
    val intro: String,
    val options: List<InfoOption>,
    val closing: String?,
)

/** The small "i" button that opens the explanation of [subject]. */
@Composable
fun InfoButton(
    subject: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val description = stringResource(Res.string.info_description, subject)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = BybbIconKind.INFO,
            contentDescription = null,
            size = 22.dp,
            color = colors.secondaryText,
        )
    }
}

@Composable
fun InfoSheet(
    topic: InfoTopic,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val content = infoContent(topic)
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    val optionTitleStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(content.title)
        Text(
            text = content.intro,
            style = textStyle,
            color = colors.text,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (option in content.options) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = option.title,
                        style = optionTitleStyle,
                        color = colors.text,
                    )
                    Text(
                        text = option.text,
                        style = textStyle,
                        color = colors.secondaryText,
                    )
                }
            }
        }
        val closing = content.closing
        if (closing != null) {
            Text(
                text = closing,
                style = textStyle,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun infoContent(topic: InfoTopic): InfoContent = when (topic) {
    InfoTopic.FORMULA -> InfoContent(
        title = stringResource(Res.string.info_formula_title),
        intro = stringResource(Res.string.info_formula_intro),
        options = listOf(
            InfoOption(
                title = stringResource(Res.string.info_formula_mifflin_title),
                text = stringResource(Res.string.info_formula_mifflin_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_formula_harris_title),
                text = stringResource(Res.string.info_formula_harris_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_formula_katch_title),
                text = stringResource(Res.string.info_formula_katch_text),
            ),
        ),
        closing = stringResource(Res.string.info_formula_closing),
    )

    InfoTopic.ACTIVITY -> InfoContent(
        title = stringResource(Res.string.info_activity_title),
        intro = stringResource(Res.string.info_activity_intro),
        options = listOf(
            InfoOption(
                title = stringResource(Res.string.info_activity_low_title),
                text = stringResource(Res.string.info_activity_low_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_activity_light_title),
                text = stringResource(Res.string.info_activity_light_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_activity_medium_title),
                text = stringResource(Res.string.info_activity_medium_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_activity_high_title),
                text = stringResource(Res.string.info_activity_high_text),
            ),
        ),
        closing = stringResource(Res.string.info_activity_closing),
    )

    InfoTopic.PACE -> {
        val pounds = LocalWeightUnit.current == WeightUnit.LB
        InfoContent(
            title = stringResource(Res.string.info_pace_title),
            intro = stringResource(Res.string.info_pace_intro),
            options = listOf(
                InfoOption(
                    title = stringResource(Res.string.info_pace_slow_title),
                    text = stringResource(
                        if (pounds) Res.string.info_pace_slow_text_lb else Res.string.info_pace_slow_text,
                    ),
                ),
                InfoOption(
                    title = stringResource(Res.string.info_pace_normal_title),
                    text = stringResource(
                        if (pounds) Res.string.info_pace_normal_text_lb else Res.string.info_pace_normal_text,
                    ),
                ),
                InfoOption(
                    title = stringResource(Res.string.info_pace_fast_title),
                    text = stringResource(
                        if (pounds) Res.string.info_pace_fast_text_lb else Res.string.info_pace_fast_text,
                    ),
                ),
            ),
            closing = stringResource(Res.string.info_pace_closing),
        )
    }

    InfoTopic.DISH_YIELD -> InfoContent(
        title = stringResource(Res.string.info_dish_yield_title),
        intro = stringResource(Res.string.info_dish_yield_intro),
        options = listOf(
            InfoOption(
                title = stringResource(Res.string.info_dish_yield_parts_title),
                text = stringResource(Res.string.info_dish_yield_parts_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_dish_yield_weight_title),
                text = stringResource(Res.string.info_dish_yield_weight_text),
            ),
            InfoOption(
                title = stringResource(Res.string.info_dish_yield_oil_title),
                text = stringResource(Res.string.info_dish_yield_oil_text),
            ),
        ),
        closing = null,
    )
}
