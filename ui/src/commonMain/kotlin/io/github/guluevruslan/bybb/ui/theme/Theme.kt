package io.github.guluevruslan.bybb.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.onest
import io.github.guluevruslan.bybb.ui.generated.resources.sofia_sans_extra_condensed
import org.jetbrains.compose.resources.Font

@Immutable
data class BybbColors(
    val background: Color,
    val sheet: Color,
    val field: Color,
    val buttonOnCard: Color,
    val line: Color,
    val text: Color,
    val secondaryText: Color,
    val disabledArrow: Color,
    val primaryFill: Color,
    val primaryText: Color,
    val done: Color,
    val onDone: Color,
    val doneText: Color,
    val restTimer: Color,
    val destructiveFill: Color,
    val destructiveText: Color,
    val workingMuscle: Color,
    val figureFar: Color,
)

val LightBybbColors = BybbColors(
    background = Color(0xFFFFFFFF),
    sheet = Color(0xFFFFFFFF),
    field = Color(0xFFF1F1EF),
    buttonOnCard = Color(0xFFFFFFFF),
    line = Color(0xFFDCDCD8),
    text = Color(0xFF17181A),
    secondaryText = Color(0xFF5C5E63),
    disabledArrow = Color(0xFFB4B5B8),
    primaryFill = Color(0xFF1F3FD6),
    primaryText = Color(0xFF1F3FD6),
    done = Color(0xFF0B7A53),
    onDone = Color(0xFFFFFFFF),
    doneText = Color(0xFF0B7A53),
    restTimer = Color(0xFFFFC61A),
    destructiveFill = Color(0xFFC4232A),
    destructiveText = Color(0xFFC4232A),
    workingMuscle = Color(0xFFD8292F),
    figureFar = Color(0xFF8A8C92),
)

val DarkBybbColors = BybbColors(
    background = Color(0xFF121315),
    sheet = Color(0xFF1C1D20),
    field = Color(0xFF222327),
    buttonOnCard = Color(0xFF33353A),
    line = Color(0xFF3A3C41),
    text = Color(0xFFF4F4F2),
    secondaryText = Color(0xFFA7A9AF),
    disabledArrow = Color(0xFF74767C),
    primaryFill = Color(0xFF3352EA),
    primaryText = Color(0xFF93A6FF),
    done = Color(0xFF0F8158),
    onDone = Color(0xFFFFFFFF),
    doneText = Color(0xFF4CC38A),
    restTimer = Color(0xFFFFC61A),
    destructiveFill = Color(0xFFC4232A),
    destructiveText = Color(0xFFFF8A80),
    workingMuscle = Color(0xFFFF5A4F),
    figureFar = Color(0xFF8A8C92),
)

@Immutable
data class BybbTypography(
    val bodyFont: FontFamily,
    val headingFont: FontFamily,
    val body: TextStyle = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.W500,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    ),
    val label: TextStyle = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    ),
    val title: TextStyle = TextStyle(
        fontFamily = headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 38.sp,
        lineHeight = 38.sp,
    ),
)

@Composable
private fun bybbTypography(): BybbTypography {
    val onest = FontFamily(
        Font(
            resource = Res.font.onest,
            weight = FontWeight.W400,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            resource = Res.font.onest,
            weight = FontWeight.W500,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            resource = Res.font.onest,
            weight = FontWeight.W600,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            resource = Res.font.onest,
            weight = FontWeight.W700,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )
    val sofia = FontFamily(
        Font(
            resource = Res.font.sofia_sans_extra_condensed,
            weight = FontWeight.W700,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
        Font(
            resource = Res.font.sofia_sans_extra_condensed,
            weight = FontWeight.W800,
            variationSettings = FontVariation.Settings(FontVariation.weight(800)),
        ),
    )
    return BybbTypography(bodyFont = onest, headingFont = sofia)
}

private val LocalBybbColors = staticCompositionLocalOf { LightBybbColors }
private val LocalBybbTypography = staticCompositionLocalOf<BybbTypography> {
    error("BybbTypography is not provided")
}

object BybbTheme {
    val colors: BybbColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBybbColors.current

    val typography: BybbTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalBybbTypography.current
}

@Composable
fun BybbTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) DarkBybbColors else LightBybbColors
    val typography = bybbTypography()
    val materialColors = if (dark) {
        darkColorScheme(
            primary = colors.primaryFill,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.sheet,
            onSurface = colors.text,
            surfaceVariant = colors.field,
            onSurfaceVariant = colors.secondaryText,
            outline = colors.line,
            error = colors.destructiveFill,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = colors.primaryFill,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.sheet,
            onSurface = colors.text,
            surfaceVariant = colors.field,
            onSurfaceVariant = colors.secondaryText,
            outline = colors.line,
            error = colors.destructiveFill,
            onError = Color.White,
        )
    }
    val materialTypography = Typography(
        bodyLarge = typography.body,
        bodyMedium = typography.bodyMedium,
        labelLarge = typography.label,
        headlineLarge = typography.title,
    )
    CompositionLocalProvider(
        LocalBybbColors provides colors,
        LocalBybbTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = materialTypography,
            content = content,
        )
    }
}
