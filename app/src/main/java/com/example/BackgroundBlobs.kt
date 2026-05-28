package com.example

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun BackgroundBlobs(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    // We set up slower durations of 12, 15, and 18 seconds to make the floating blobs incredibly restful and modern
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundBlobs")

    // Blob 1: Pink / Magenta Glow
    val blob1Time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Blob1Time"
    )

    // Blob 2: Cyan / Emerald Glow
    val blob2Time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Blob2Time"
    )

    // Blob 3: Purple / Blue Glow
    val blob3Time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Blob3Time"
    )

    // In Light mode, we make the colors softer and slightly less saturated to maintain text contrast
    val blobColor1 = if (isDarkTheme) Color(0x4D8B5CF6) else Color(0x2A8B5CF6) // Purple-600 (30% alpha in dark, ~16% in light)
    val blobColor2 = if (isDarkTheme) Color(0x332563EB) else Color(0x1F2563EB) // Blue-600 (20% alpha in dark, 12% in light)
    val blobColor3 = if (isDarkTheme) Color(0x1A10B981) else Color(0x1010B981) // Emerald-500 (10% alpha in dark, 6% in light)

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        if (width == 0f || height == 0f) return@Canvas

        // Calculations for Blob 1 (Sine & Cosine circular drift)
        val x1 = width * (0.35f + 0.20f * kotlin.math.sin(blob1Time))
        val y1 = height * (0.30f + 0.15f * kotlin.math.cos(blob1Time))
        val radius1 = width.coerceAtMost(height) * (0.4f + 0.05f * kotlin.math.sin(blob1Time * 1.5f))

        // Calculations for Blob 2 (Opposite direction oval drift)
        val x2 = width * (0.65f + 0.15f * kotlin.math.cos(blob2Time))
        val y2 = height * (0.70f + 0.20f * kotlin.math.sin(blob2Time))
        val radius2 = width.coerceAtMost(height) * (0.45f + 0.06f * kotlin.math.cos(blob2Time * 1.2f))

        // Calculations for Blob 3 (Central undulating horizontal drift)
        val x3 = width * (0.50f + 0.25f * kotlin.math.sin(blob3Time * 0.8f))
        val y3 = height * (0.50f + 0.10f * kotlin.math.cos(blob3Time * 1.3f))
        val radius3 = width.coerceAtMost(height) * (0.38f + 0.04f * kotlin.math.sin(blob3Time))

        // Draw Blob 1
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blobColor1, Color.Transparent),
                center = Offset(x1, y1),
                radius = radius1
            ),
            center = Offset(x1, y1),
            radius = radius1
        )

        // Draw Blob 2
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blobColor2, Color.Transparent),
                center = Offset(x2, y2),
                radius = radius2
            ),
            center = Offset(x2, y2),
            radius = radius2
        )

        // Draw Blob 3
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blobColor3, Color.Transparent),
                center = Offset(x3, y3),
                radius = radius3
            ),
            center = Offset(x3, y3),
            radius = radius3
        )
    }
}
