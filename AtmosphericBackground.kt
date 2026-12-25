package com.glasssky.weather.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.ui.theme.*

@Composable
fun AtmosphericBackground(
    atmosphere: AtmosphereType,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalGlassColors.current.isDark

    // Subtle slow-breathing gradient drift so the canvas feels alive without distracting
    val infiniteTransition = rememberInfiniteTransition(label = "AmbientBgBreath")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AmbientDrift"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (!isDark) {
                // Richer soft pastel lavender-violet gradient depth so frosted white cards pop clearly
                drawRect(
                    brush = Brush.linearGradient(
                        0.0f to Color(0xFFDFD5FF),
                        0.32f to Color(0xFFECE7FF),
                        0.68f to Color(0xFFCBB8FF),
                        1.0f to Color(0xFF9F85F7),
                        start = Offset(w * (0.10f + drift * 0.05f), 0f),
                        end = Offset(w * (0.35f - drift * 0.05f), h)
                    )
                )

                // Soft pastel violet depth across the upper-left & top edge
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFBBA2FF).copy(alpha = 0.58f),
                            Color(0xFFD6C8FF).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.08f + drift * 0.04f), h * (0.06f + drift * 0.03f)),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * (0.08f + drift * 0.04f), h * (0.06f + drift * 0.03f))
                )

                // Crisp soft luminous white glow on the upper-right (matching reference)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color(0xFFF5F2FF).copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.90f - drift * 0.05f), h * (0.12f + drift * 0.04f)),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * (0.90f - drift * 0.05f), h * (0.12f + drift * 0.04f))
                )

                // Gentle periwinkle-lavender depth behind middle metrics card so glass pops
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFB8A0FC).copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.16f, h * 0.52f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.16f, h * 0.52f)
                )

                // Bottom-left periwinkle-violet depth anchor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9F85F7).copy(alpha = 0.55f),
                            Color(0xFFC4B5FD).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.12f + drift * 0.05f), h * (0.86f - drift * 0.04f)),
                        radius = w * 0.92f
                    ),
                    radius = w * 0.92f,
                    center = Offset(w * (0.12f + drift * 0.05f), h * (0.86f - drift * 0.04f))
                )
            } else {
                // Harmonized Dark Royal-Violet Glassmorphism Variant
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            DarkVioletBgTop,
                            DarkVioletBgMid,
                            DarkVioletBgBottom
                        ),
                        start = Offset(w * 0.85f, 0f),
                        end = Offset(w * 0.15f, h)
                    )
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RoyalPurpleMid.copy(alpha = 0.38f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.78f - drift * 0.06f), h * 0.18f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * (0.78f - drift * 0.06f), h * 0.18f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4C1D95).copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.18f, h * 0.85f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.18f, h * 0.85f)
                )
            }
        }

        content()
    }
}
