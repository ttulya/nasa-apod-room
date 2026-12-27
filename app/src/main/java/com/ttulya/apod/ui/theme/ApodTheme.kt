package com.ttulya.apod.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object Atlas {
    val night = Color(0xFF101619)
    val panel = Color(0xFF1A2428)
    val paper = Color(0xFFF4EFE5)
    val mist = Color(0xFFB9C5C5)
    val amber = Color(0xFFF3C584)
    val rule = Color(0xFF3A4648)
    val gutter = 20.dp
    val frame = RoundedCornerShape(8.dp)
}

private val ApodColors = darkColorScheme(
    primary = Atlas.amber, onPrimary = Atlas.night,
    primaryContainer = Color(0xFF473823), onPrimaryContainer = Atlas.paper,
    secondary = Atlas.mist, secondaryContainer = Color(0xFF423628), onSecondaryContainer = Atlas.amber,
    background = Atlas.night, onBackground = Atlas.paper,
    surface = Atlas.panel, onSurface = Atlas.paper,
    surfaceContainer = Atlas.panel, surfaceContainerHighest = Color(0xFF283236),
    onSurfaceVariant = Atlas.mist, outline = Color(0xFF889496), outlineVariant = Atlas.rule
)
private val type = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 36.sp, lineHeight = 42.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 25.sp, lineHeight = 31.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 27.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp)
)

@Composable
fun ApodTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApodColors, typography = type,
        shapes = Shapes(small = Atlas.frame, medium = Atlas.frame, large = RoundedCornerShape(14.dp)),
        content = content
    )
}
