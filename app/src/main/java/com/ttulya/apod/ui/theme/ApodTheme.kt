package com.ttulya.apod.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ApodColors = darkColorScheme(
    primary = Color(0xFFB69CFF),
    background = Color(0xFF0B1020),
    surface = Color(0xFF171D30),
    onBackground = Color(0xFFF7F5FF),
    onSurface = Color(0xFFF7F5FF)
)

@Composable
fun ApodTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApodColors,
        content = content
    )
}
