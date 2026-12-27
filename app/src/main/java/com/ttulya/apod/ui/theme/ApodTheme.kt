package com.ttulya.apod.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ApodColors = darkColorScheme(
    primary = Color(0xFF9ADDD4),
    onPrimary = Color(0xFF08382F),
    secondaryContainer = Color(0xFF254943),
    onSecondaryContainer = Color(0xFFB5E5D8),
    surfaceContainer = Color(0xFF192B30),
    surfaceContainerHighest = Color(0xFF1D3237),
    onSurfaceVariant = Color(0xFFB2C2C1),
    outlineVariant = Color(0xFF34484B),
    background = Color(0xFF0B1519),
    surface = Color(0xFF122227),
    onBackground = Color(0xFFF3EEE3),
    onSurface = Color(0xFFF3EEE3)
)

@Composable
fun ApodTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApodColors,
        content = content
    )
}
