package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * The line icons used on the home screen. Paths are 24x24 with a 2.2 stroke.
 */
enum class BybbIconKind(val path: String, val filled: Boolean = false) {
    GEAR("M4 7 H20 M4 17 H20 M9 4 V10 M15 14 V20"),
    PLUS("M12 5 V19 M5 12 H19"),
    MINUS("M5 12 H19"),
    BARBELL("M4 9 V15 M8 6 V18 M16 6 V18 M20 9 V15 M8 12 H16"),
    CLOCK("M12 4 A8 8 0 1 0 12 20 A8 8 0 1 0 12 4 M12 8 V12 L15 14"),
    BACK("M15 5 L8 12 L15 19"),
    NEXT("M9 5 L16 12 L9 19"),
    SEARCH("M11 4 A7 7 0 1 0 11 18 A7 7 0 1 0 11 4 M16 16 L20 20"),
    CHECK("M5 12.5 L10 17.5 L19 7"),
    MORE("M5 12 H5.01 M12 12 H12.01 M19 12 H19.01"),
    PEN("M4 20 L5 15.5 L16.5 4 L20 7.5 L8.5 19 Z"),
    BIN("M4 7 H20 M9 7 V4 H15 V7 M6 7 L7 20 H17 L18 7"),
    GRIP("M5 8 H19 M5 12 H19 M5 16 H19"),
    ERASE("M9 5 H21 V19 H9 L3 12 Z M12 9 L18 15 M18 9 L12 15"),
    PLAY("M8 5 L19 12 L8 19 Z", filled = true),
    DATABASE("M4 6 A8 3 0 1 0 20 6 A8 3 0 1 0 4 6 M4 6 V18 A8 3 0 0 0 20 18 V6 M4 12 A8 3 0 0 0 20 12"),
    PHONE("M8 3 H16 A2 2 0 0 1 18 5 V19 A2 2 0 0 1 16 21 H8 A2 2 0 0 1 6 19 V5 A2 2 0 0 1 8 3 M11 18 H13"),
    PERSON("M12 4 A4 4 0 1 0 12 12 A4 4 0 1 0 12 4 M4 21 C4 16 8 14.5 12 14.5 C16 14.5 20 16 20 21"),
    CALENDAR("M4 6 H20 V20 H4 Z M4 10 H20 M8 3 V7 M16 3 V7"),
    FOOD("M7 3 V10 M4 3 V8 A3 3 0 0 0 10 8 V3 M7 11 V21 M17 3 C14.5 5 14.5 11 17 13 V21 M17 3 V13"),
    PLAN("M4 7 H20 M4 17 H20 M9 4 V10 M15 14 V20"),
    STATS("M4 20 H20 M7 20 V12 M12 20 V5 M17 20 V9"),
    CHEVRON_DOWN("M6 9 L12 15 L18 9"),
    CHEVRON_UP("M6 15 L12 9 L18 15"),
    COPY("M9 9 H20 V20 H9 Z M5 15 H4 V4 H15 V5"),
    DRAG("M5 9 H19 M5 15 H19"),
    CALC("M5 3 H19 V21 H5 Z M8 7 H16 M8 12 H8.01 M12 12 H12.01 M16 12 H16.01 M8 16 H8.01 M12 16 H12.01 M16 16 H16.01"),
}

@Composable
fun BybbIcon(
    icon: BybbIconKind,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    color: Color = Color.Unspecified,
    strokeWidth: Float = 2.2f,
) {
    val tint = if (color == Color.Unspecified) BybbTheme.colors.text else color
    val path = remember(icon) {
        PathParser().parsePathString(icon.path).toPath()
    }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.size(size).then(semanticsModifier)) {
        val scale = this.size.minDimension / 24f
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            if (icon.filled) {
                drawPath(path = path, color = tint)
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
