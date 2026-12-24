package io.github.guluevruslan.bybb.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.appName

@Composable
fun Hello() {
    MaterialTheme {
        Text(text = appName())
    }
}
