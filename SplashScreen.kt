package com.glasssky.weather.ui.screens.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.ui.components.ClayIconType
import com.glasssky.weather.ui.components.ClayWeatherIcon
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var startAnimation by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (startAnimation) 1.0f else 0.72f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "SplashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnimation) 1.0f else 0.0f,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "SplashAlpha"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(950)
        onSplashFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    0.0f to Color(0xFFF3F0FF),
                    0.45f to Color(0xFFC7B2FF),
                    1.0f to Color(0xFF9F85F7),
                    start = Offset(1000f, 0f),
                    end = Offset(0f, 2200f)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .scale(scale * 1.1f)
                .alpha(alpha * 0.55f)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.75f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            ClayWeatherIcon(
                type = ClayIconType.SUN_SHOWER,
                size = 148.dp,
                animate = true
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Glass Sky",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Color(0xFF352163)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Weather Forecasts",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF5B21B6).copy(alpha = 0.80f)
            )
        }
    }
}
