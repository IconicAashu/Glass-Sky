package com.glasssky.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.weather.ui.theme.LocalGlassColors
import com.glasssky.weather.ui.theme.RoyalPurpleMid

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 10.dp,
    customBackground: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glassColors = LocalGlassColors.current

    val backgroundBrush = if (customBackground != null) {
        Brush.verticalGradient(listOf(customBackground, customBackground))
    } else {
        if (glassColors.isDark) {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.16f),
                0.5f to Color.White.copy(alpha = 0.10f),
                1.0f to Color.White.copy(alpha = 0.06f)
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.68f),
                0.5f to Color.White.copy(alpha = 0.50f),
                1.0f to Color.White.copy(alpha = 0.42f)
            )
        }
    }

    // Ultra-soft translucent edge highlight instead of harsh solid white stroke
    val borderGradient = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = if (glassColors.isDark) 0.24f else 0.45f),
        1.0f to Color.White.copy(alpha = 0.08f)
    )

    val shadowTint = if (glassColors.isDark) {
        Color(0xFF0B041F).copy(alpha = 0.42f)
    } else {
        RoyalPurpleMid.copy(alpha = 0.16f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(brush = backgroundBrush)
            .border(
                width = borderWidth,
                brush = borderGradient,
                shape = shape
            ),
        content = content
    )
}
