package com.glasssky.weather.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.ui.theme.*
import kotlin.math.PI
import kotlin.math.sin

/**
 * Cohesive 3D Claymorphic Weather Icon Set matching the reference image.
 * Polished for soft diffused shadows (warm glow for sun, no dark outlines on active cards)
 * and plumper claymorphic clouds with subtle lavender underside shading.
 */
enum class ClayIconType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    CLOUDY,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    LIGHT_RAIN,
    HEAVY_RAIN,
    SUN_SHOWER,
    NIGHT_RAIN,
    THUNDERSTORM,
    RAIN_STORM,
    FOG_DAY,
    FOG_NIGHT,
    FOG_OVERCAST,
    SNOW,
    SNOWFLAKE
}

fun mapWeatherCodeToClayIcon(
    weatherCode: Int,
    isDay: Boolean = true,
    atmosphere: AtmosphereType? = null
): ClayIconType {
    return when (weatherCode) {
        0, 1 -> if (isDay) ClayIconType.CLEAR_DAY else ClayIconType.CLEAR_NIGHT
        2 -> if (isDay) ClayIconType.PARTLY_CLOUDY_DAY else ClayIconType.PARTLY_CLOUDY_NIGHT
        3 -> ClayIconType.CLOUDY
        45, 48 -> if (isDay) ClayIconType.FOG_DAY else ClayIconType.FOG_NIGHT
        51, 53, 55 -> if (isDay) ClayIconType.SUN_SHOWER else ClayIconType.NIGHT_RAIN
        61, 63, 80 -> if (isDay) ClayIconType.LIGHT_RAIN else ClayIconType.NIGHT_RAIN
        65, 81, 82 -> ClayIconType.HEAVY_RAIN
        71, 73, 75, 85, 86 -> ClayIconType.SNOW
        77 -> ClayIconType.SNOWFLAKE
        95 -> ClayIconType.THUNDERSTORM
        96, 99 -> ClayIconType.RAIN_STORM
        else -> when (atmosphere) {
            AtmosphereType.CLEAR_DAY -> ClayIconType.CLEAR_DAY
            AtmosphereType.CLEAR_NIGHT -> ClayIconType.CLEAR_NIGHT
            AtmosphereType.PARTLY_CLOUDY_DAY -> ClayIconType.PARTLY_CLOUDY_DAY
            AtmosphereType.PARTLY_CLOUDY_NIGHT -> ClayIconType.PARTLY_CLOUDY_NIGHT
            AtmosphereType.OVERCAST -> ClayIconType.CLOUDY
            AtmosphereType.FOGGY -> ClayIconType.FOG_OVERCAST
            AtmosphereType.RAINY -> if (isDay) ClayIconType.SUN_SHOWER else ClayIconType.NIGHT_RAIN
            AtmosphereType.SNOWY -> ClayIconType.SNOW
            AtmosphereType.THUNDERSTORM -> ClayIconType.THUNDERSTORM
            null -> if (isDay) ClayIconType.CLEAR_DAY else ClayIconType.CLEAR_NIGHT
        }
    }
}

@Composable
fun WeatherIllustration3D(
    atmosphere: AtmosphereType,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    weatherCode: Int? = null,
    animate: Boolean = true
) {
    val iconType = if (weatherCode != null) {
        mapWeatherCodeToClayIcon(weatherCode, isDay, atmosphere)
    } else {
        when (atmosphere) {
            AtmosphereType.CLEAR_DAY -> ClayIconType.CLEAR_DAY
            AtmosphereType.CLEAR_NIGHT -> ClayIconType.CLEAR_NIGHT
            AtmosphereType.PARTLY_CLOUDY_DAY -> ClayIconType.PARTLY_CLOUDY_DAY
            AtmosphereType.PARTLY_CLOUDY_NIGHT -> ClayIconType.PARTLY_CLOUDY_NIGHT
            AtmosphereType.OVERCAST -> ClayIconType.CLOUDY
            AtmosphereType.FOGGY -> if (isDay) ClayIconType.FOG_DAY else ClayIconType.FOG_NIGHT
            AtmosphereType.RAINY -> if (isDay) ClayIconType.SUN_SHOWER else ClayIconType.NIGHT_RAIN
            AtmosphereType.SNOWY -> ClayIconType.SNOW
            AtmosphereType.THUNDERSTORM -> ClayIconType.THUNDERSTORM
        }
    }

    ClayWeatherIcon(
        type = iconType,
        size = size,
        animate = animate,
        modifier = modifier
    )
}

@Composable
fun MiniWeatherIllustration3D(
    atmosphere: AtmosphereType,
    isDay: Boolean = true,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    WeatherIllustration3D(
        atmosphere = atmosphere,
        isDay = isDay,
        modifier = modifier,
        size = size,
        animate = false
    )
}

@Composable
fun ClayWeatherIcon(
    type: ClayIconType,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    animate: Boolean = true,
    showShadow: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ClayWeatherAnim")

    val floatY by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = -0.024f,
            targetValue = 0.024f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "CloudFloat"
        )
    } else {
        rememberStaticFloat(0f)
    }

    val sunRotation by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "SunRot"
        )
    } else {
        rememberStaticFloat(0f)
    }

    val rainPhase by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "RainPhase"
        )
    } else {
        rememberStaticFloat(0.25f)
    }

    val lightningPulse by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3400
                    0.85f at 0
                    0.85f at 2400
                    1.0f at 2480
                    0.75f at 2560
                    1.0f at 2640
                    0.85f at 2850
                    0.85f at 3400
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "LightningPulse"
        )
    } else {
        rememberStaticFloat(1f)
    }

    val twinkle by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "StarTwinkle"
        )
    } else {
        rememberStaticFloat(1f)
    }

    val isSunnyIcon = type == ClayIconType.CLEAR_DAY

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val bob = h * floatY

            // Soft, wide, diffused ambient shadow — warm-tinted for pure sun, soft lavender for clouds.
            // Omitted on compact mini icons (showShadow = false) so active purple cards have zero dark smudge!
            if (showShadow && w >= 64f) {
                val shadowColor = if (isSunnyIcon) {
                    Color(0xFFFFB703).copy(alpha = 0.22f)
                } else {
                    RoyalPurpleMid.copy(alpha = 0.14f)
                }
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(shadowColor, shadowColor.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.87f),
                        radius = w * 0.44f
                    ),
                    topLeft = Offset(w * 0.06f, h * 0.72f),
                    size = Size(w * 0.88f, h * 0.28f)
                )
            }

            when (type) {
                ClayIconType.CLEAR_DAY -> {
                    drawClaySun(
                        center = Offset(w * 0.5f, h * 0.50f + bob * 0.55f),
                        radius = w * 0.25f,
                        rotationDeg = sunRotation
                    )
                }

                ClayIconType.CLEAR_NIGHT -> {
                    drawClayMoon(
                        center = Offset(w * 0.48f, h * 0.49f + bob * 0.55f),
                        radius = w * 0.26f,
                        twinkle = twinkle
                    )
                }

                ClayIconType.CLOUDY -> {
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.52f + bob),
                        scale = w / 96f
                    )
                }

                ClayIconType.PARTLY_CLOUDY_DAY -> {
                    drawClaySun(
                        center = Offset(w * 0.65f, h * 0.35f + bob * 0.35f),
                        radius = w * 0.19f,
                        rotationDeg = sunRotation
                    )
                    drawClayCloud(
                        center = Offset(w * 0.46f, h * 0.56f + bob),
                        scale = w / 102f
                    )
                }

                ClayIconType.PARTLY_CLOUDY_NIGHT -> {
                    drawClayMoon(
                        center = Offset(w * 0.64f, h * 0.36f + bob * 0.35f),
                        radius = w * 0.18f,
                        twinkle = twinkle
                    )
                    drawClayCloud(
                        center = Offset(w * 0.46f, h * 0.56f + bob),
                        scale = w / 102f
                    )
                }

                ClayIconType.LIGHT_RAIN -> {
                    drawClayRaindrops(
                        baseX = w * 0.50f,
                        startY = h * 0.61f + bob,
                        scale = w / 98f,
                        phase = rainPhase,
                        count = 3
                    )
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.45f + bob),
                        scale = w / 98f
                    )
                }

                ClayIconType.HEAVY_RAIN -> {
                    drawClayRaindrops(
                        baseX = w * 0.50f,
                        startY = h * 0.59f + bob,
                        scale = w / 98f,
                        phase = rainPhase,
                        count = 4
                    )
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.43f + bob),
                        scale = w / 96f
                    )
                }

                ClayIconType.SUN_SHOWER -> {
                    drawClaySun(
                        center = Offset(w * 0.65f, h * 0.32f + bob * 0.4f),
                        radius = w * 0.19f,
                        rotationDeg = sunRotation
                    )
                    drawClayRaindrops(
                        baseX = w * 0.46f,
                        startY = h * 0.59f + bob,
                        scale = w / 100f,
                        phase = rainPhase,
                        count = 3
                    )
                    drawClayCloud(
                        center = Offset(w * 0.45f, h * 0.47f + bob),
                        scale = w / 100f
                    )
                }

                ClayIconType.NIGHT_RAIN -> {
                    drawClayMoon(
                        center = Offset(w * 0.66f, h * 0.32f + bob * 0.4f),
                        radius = w * 0.17f,
                        twinkle = twinkle
                    )
                    drawClayRaindrops(
                        baseX = w * 0.45f,
                        startY = h * 0.59f + bob,
                        scale = w / 100f,
                        phase = rainPhase,
                        count = 3
                    )
                    drawClayCloud(
                        center = Offset(w * 0.45f, h * 0.47f + bob),
                        scale = w / 100f
                    )
                }

                ClayIconType.THUNDERSTORM -> {
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.44f + bob),
                        scale = w / 98f
                    )
                    drawClayLightning(
                        center = Offset(w * 0.54f, h * 0.64f + bob * 0.5f),
                        scale = w / 98f,
                        alpha = lightningPulse
                    )
                }

                ClayIconType.RAIN_STORM -> {
                    drawClayWindWaves(
                        center = Offset(w * 0.48f, h * 0.60f + bob * 0.7f),
                        scale = w / 102f
                    )
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.43f + bob),
                        scale = w / 100f
                    )
                    drawClayLightning(
                        center = Offset(w * 0.58f, h * 0.68f + bob * 0.5f),
                        scale = w / 106f,
                        alpha = lightningPulse
                    )
                }

                ClayIconType.FOG_DAY -> {
                    drawClaySun(
                        center = Offset(w * 0.63f, h * 0.34f + bob * 0.3f),
                        radius = w * 0.17f,
                        rotationDeg = sunRotation
                    )
                    drawClayCloud(
                        center = Offset(w * 0.47f, h * 0.47f + bob),
                        scale = w / 104f
                    )
                    drawClayWindWaves(
                        center = Offset(w * 0.48f, h * 0.64f + bob * 0.6f),
                        scale = w / 100f
                    )
                }

                ClayIconType.FOG_NIGHT -> {
                    drawClayMoon(
                        center = Offset(w * 0.63f, h * 0.34f + bob * 0.3f),
                        radius = w * 0.17f,
                        twinkle = twinkle
                    )
                    drawClayCloud(
                        center = Offset(w * 0.47f, h * 0.47f + bob),
                        scale = w / 104f
                    )
                    drawClayWindWaves(
                        center = Offset(w * 0.48f, h * 0.64f + bob * 0.6f),
                        scale = w / 100f
                    )
                }

                ClayIconType.FOG_OVERCAST -> {
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.45f + bob),
                        scale = w / 100f
                    )
                    drawClayWindWaves(
                        center = Offset(w * 0.48f, h * 0.63f + bob * 0.6f),
                        scale = w / 98f
                    )
                }

                ClayIconType.SNOW -> {
                    drawClaySnowDots(
                        baseX = w * 0.50f,
                        startY = h * 0.59f + bob,
                        scale = w / 98f,
                        phase = rainPhase
                    )
                    drawClayCloud(
                        center = Offset(w * 0.50f, h * 0.44f + bob),
                        scale = w / 98f
                    )
                }

                ClayIconType.SNOWFLAKE -> {
                    drawClaySnowflake(
                        center = Offset(w * 0.50f, h * 0.49f + bob * 0.5f),
                        radius = w * 0.28f,
                        rotationDeg = sunRotation * 0.5f
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberStaticFloat(value: Float): androidx.compose.runtime.State<Float> {
    return androidx.compose.runtime.rememberUpdatedState(value)
}

private fun DrawScope.drawClaySun(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    // Soft warm outer glow halo — no dark outlines anywhere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE57F).copy(alpha = 0.62f),
                ClaySunWarm.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.95f
        ),
        radius = radius * 1.95f,
        center = center
    )

    // 8 soft rounded triangular sun rays rotating gently
    rotate(degrees = rotationDeg, pivot = center) {
        val rayCount = 8
        for (i in 0 until rayCount) {
            val angle = i * (360f / rayCount)
            rotate(degrees = angle, pivot = center) {
                val rayPath = Path().apply {
                    moveTo(center.x - radius * 0.22f, center.y - radius * 1.12f)
                    quadraticTo(center.x, center.y - radius * 1.56f, center.x + radius * 0.22f, center.y - radius * 1.12f)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFE875), ClaySunWarm),
                        startY = center.y - radius * 1.52f,
                        endY = center.y - radius * 1.05f
                    )
                )
            }
        }
    }

    // 3D matte claymorphic sun sphere with luminous top-left specular glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF8C4),
                Color(0xFFFFE054),
                Color(0xFFFFB703)
            ),
            center = Offset(center.x - radius * 0.26f, center.y - radius * 0.28f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawClayMoon(
    center: Offset,
    radius: Float,
    twinkle: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ClayMoonPurple.copy(alpha = 0.40f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.8f
        ),
        radius = radius * 1.8f,
        center = center
    )

    val outer = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center = center, radius = radius))
    }
    val cutout = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center = Offset(center.x + radius * 0.42f, center.y - radius * 0.24f),
                radius = radius * 0.84f
            )
        )
    }
    val crescent = Path().apply {
        op(outer, cutout, PathOperation.Difference)
    }

    drawPath(
        path = crescent,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFB49BF9),
                ClayMoonPurple,
                ClayMoonDeep
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        )
    )

    val s1 = Offset(center.x + radius * 0.46f, center.y - radius * 0.30f)
    val s2 = Offset(center.x + radius * 0.82f, center.y + radius * 0.08f)
    drawSparkle(s1, radius * 0.22f, Color(0xFFFDE047).copy(alpha = twinkle))
    drawSparkle(s2, radius * 0.14f, Color(0xFFFFF7B2).copy(alpha = 1.25f - twinkle * 0.5f))
}

private fun DrawScope.drawSparkle(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        quadraticTo(center.x, center.y, center.x + size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + size)
        quadraticTo(center.x, center.y, center.x - size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - size)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Plumper 3D claymorphic cloud with soft inner white highlights
 * and delicate pastel lavender bottom shading matching the reference.
 */
private fun DrawScope.drawClayCloud(
    center: Offset,
    scale: Float
) {
    val left = center.x - 33f * scale
    val bottom = center.y + 19f * scale
    val width = 66f * scale
    val height = 29f * scale

    val cloudBrush = Brush.verticalGradient(
        0.0f to Color.White,
        0.48f to Color(0xFFFAF9FF),
        0.78f to Color(0xFFE5DEFF),
        1.0f to Color(0xFFC8BAFA),
        startY = center.y - 26f * scale,
        endY = bottom
    )

    // Back upper main puff (plumper & taller)
    drawCircle(
        brush = cloudBrush,
        radius = 20.5f * scale,
        center = Offset(center.x - 2f * scale, center.y - 5f * scale)
    )
    // Left puff
    drawCircle(
        brush = cloudBrush,
        radius = 15.5f * scale,
        center = Offset(center.x - 19f * scale, center.y + 3f * scale)
    )
    // Right puff
    drawCircle(
        brush = cloudBrush,
        radius = 14.5f * scale,
        center = Offset(center.x + 19.5f * scale, center.y + 4.5f * scale)
    )
    // Smooth pill body
    drawRoundRect(
        brush = cloudBrush,
        topLeft = Offset(left, bottom - height * 0.86f),
        size = Size(width, height * 0.86f),
        cornerRadius = CornerRadius(15f * scale, 15f * scale)
    )

    // Soft 3D inner white highlights on top puffs
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.92f), Color.Transparent),
            center = Offset(center.x - 6f * scale, center.y - 12f * scale),
            radius = 15f * scale
        ),
        radius = 15f * scale,
        center = Offset(center.x - 6f * scale, center.y - 12f * scale)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
            center = Offset(center.x - 20f * scale, center.y - 3f * scale),
            radius = 10f * scale
        ),
        radius = 10f * scale,
        center = Offset(center.x - 20f * scale, center.y - 3f * scale)
    )
}

private fun DrawScope.drawClayRaindrops(
    baseX: Float,
    startY: Float,
    scale: Float,
    phase: Float,
    count: Int
) {
    val offsetsX = when (count) {
        3 -> listOf(-14f, 0f, 14f)
        4 -> listOf(-18f, -6f, 6f, 18f)
        else -> listOf(-12f, 12f)
    }

    offsetsX.forEachIndexed { idx, ox ->
        val staggered = (phase + idx * 0.31f) % 1f
        val dy = staggered * 18f * scale
        val alpha = sin(staggered * PI).toFloat().coerceIn(0.32f, 1f)
        val cx = baseX + ox * scale
        val cy = startY + dy

        val dropPath = Path().apply {
            moveTo(cx, cy - 5.5f * scale)
            quadraticTo(cx + 4.5f * scale, cy + 1f * scale, cx, cy + 5.5f * scale)
            quadraticTo(cx - 4.5f * scale, cy + 1f * scale, cx, cy - 5.5f * scale)
            close()
        }
        drawPath(
            path = dropPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    ClayRainBlue.copy(alpha = alpha),
                    ClayRainDeep.copy(alpha = alpha)
                ),
                startY = cy - 6f * scale,
                endY = cy + 6f * scale
            )
        )
    }
}

private fun DrawScope.drawClayLightning(
    center: Offset,
    scale: Float,
    alpha: Float
) {
    val path = Path().apply {
        moveTo(center.x + 2f * scale, center.y - 14f * scale)
        lineTo(center.x - 9f * scale, center.y + 1f * scale)
        lineTo(center.x - 1f * scale, center.y + 1f * scale)
        lineTo(center.x - 5f * scale, center.y + 16f * scale)
        lineTo(center.x + 10f * scale, center.y - 2f * scale)
        lineTo(center.x + 1f * scale, center.y - 2f * scale)
        close()
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ClayLightningYellow.copy(alpha = 0.52f * alpha),
                Color.Transparent
            ),
            center = center,
            radius = 18f * scale
        ),
        radius = 18f * scale,
        center = center
    )

    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(
                ClayLightningYellow.copy(alpha = alpha),
                ClayLightningAmber.copy(alpha = alpha)
            ),
            startY = center.y - 14f * scale,
            endY = center.y + 16f * scale
        )
    )
}

private fun DrawScope.drawClayWindWaves(
    center: Offset,
    scale: Float
) {
    val strokeW = 3.2f * scale
    val waveColors = listOf(Color(0xFF93C5FD), Color(0xFFA78BFA))

    for (i in 0..1) {
        val yOff = i * 7.5f * scale
        val p = Path().apply {
            moveTo(center.x - 24f * scale, center.y + yOff)
            cubicTo(
                center.x - 12f * scale, center.y - 5f * scale + yOff,
                center.x - 2f * scale, center.y + 5f * scale + yOff,
                center.x + 10f * scale, center.y + yOff
            )
            cubicTo(
                center.x + 17f * scale, center.y - 3f * scale + yOff,
                center.x + 22f * scale, center.y + 2f * scale + yOff,
                center.x + 25f * scale, center.y - 1f * scale + yOff
            )
        }
        drawPath(
            path = p,
            color = waveColors[i].copy(alpha = 0.90f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawClaySnowDots(
    baseX: Float,
    startY: Float,
    scale: Float,
    phase: Float
) {
    val positions = listOf(-15f, -5f, 6f, 16f)
    positions.forEachIndexed { idx, ox ->
        val staggered = (phase + idx * 0.27f) % 1f
        val dy = staggered * 16f * scale
        val driftX = sin(staggered * PI * 2).toFloat() * 3f * scale
        val alpha = sin(staggered * PI).toFloat().coerceIn(0.35f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = (2.8f + (idx % 2) * 0.8f) * scale,
            center = Offset(baseX + ox * scale + driftX, startY + dy)
        )
    }
}

private fun DrawScope.drawClaySnowflake(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val strokeW = radius * 0.14f
        val branchBrush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFDBEAFE), Color(0xFFA78BFA)),
            center = center,
            radius = radius * 1.1f
        )

        for (i in 0 until 6) {
            rotate(degrees = i * 60f, pivot = center) {
                val endY = center.y - radius
                drawLine(
                    brush = branchBrush,
                    start = center,
                    end = Offset(center.x, endY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                val prongY = center.y - radius * 0.62f
                val prongLen = radius * 0.26f
                drawLine(
                    brush = branchBrush,
                    start = Offset(center.x, prongY),
                    end = Offset(center.x - prongLen, prongY - prongLen * 0.7f),
                    strokeWidth = strokeW * 0.78f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = branchBrush,
                    start = Offset(center.x, prongY),
                    end = Offset(center.x + prongLen, prongY - prongLen * 0.7f),
                    strokeWidth = strokeW * 0.78f,
                    cap = StrokeCap.Round
                )
            }
        }
        drawCircle(color = Color.White, radius = radius * 0.16f, center = center)
    }
}
