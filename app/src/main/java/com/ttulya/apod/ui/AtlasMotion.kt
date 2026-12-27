package com.ttulya.apod.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.ttulya.apod.ui.theme.Atlas

@Composable
internal fun PhotoPlaceholder() {
    val transition = rememberInfiniteTransition(label = "photo loading")
    val position by transition.animateFloat(0f, 1200f,
        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "shimmer")
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(
        listOf(Atlas.panel, Atlas.rule, Atlas.panel), Offset(position - 300f, 0f), Offset(position, 300f)
    )))
}

@Composable
internal fun favoriteMotion(selected: Boolean): Modifier {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.45f), label = "favorite")
    return Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
}
