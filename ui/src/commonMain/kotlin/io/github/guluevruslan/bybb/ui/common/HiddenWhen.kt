package io.github.guluevruslan.bybb.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

// A screen behind a sheet or a dialog leaves its semantics to the layer above.
internal fun Modifier.hiddenWhen(covered: Boolean): Modifier =
    then(if (covered) Modifier.clearAndSetSemantics {} else Modifier)
