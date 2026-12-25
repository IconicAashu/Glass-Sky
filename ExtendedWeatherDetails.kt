package com.glasssky.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.data.model.AirQualityData
import com.glasssky.weather.data.model.CurrentWeather
import com.glasssky.weather.data.model.WeatherConditionMapper
import com.glasssky.weather.ui.theme.*
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ExtendedWeatherDetailsSection(
    current: CurrentWeather,
    airQuality: AirQualityData?,
    isCelsius: Boolean,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val unitTemp = if (isCelsius) "°C" else "°F"

    val feelsRaw = if (isCelsius) current.apparentTemperature else current.apparentTemperature * 9.0 / 5.0 + 32.0
    val actualRaw = if (isCelsius) current.temperature else current.temperature * 9.0 / 5.0 + 32.0
    val diff = feelsRaw - actualRaw
    val feelsNote = when {
        diff >= 2.0 -> "Warmer due to humidity"
        diff <= -2.0 -> "Cooler with the breeze"
        else -> "Similar to actual temperature"
    }

    val (uvLabel, uvColor) = WeatherConditionMapper.getUvLevel(current.uvIndex)
    val dewDisplay = current.dewPoint?.let {
        val v = if (isCelsius) it else it * 9.0 / 5.0 + 32.0
        "${v.roundToInt()}$unitTemp"
    } ?: "--"
    val pressureDisplay = current.pressureHpa?.let { "${it.roundToInt()} hPa" } ?: "--"
    val visibilityDisplay = current.visibilityKm?.let {
        if (isCelsius) String.format(Locale.getDefault(), "%.1f km", it)
        else String.format(Locale.getDefault(), "%.1f mi", it * 0.621371)
    } ?: "--"
    val cloudDisplay = current.cloudCover?.let { "$it%" } ?: "--"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Extended Details",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (glassColors.isDark) Color.White else CardDayIndigo,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
        )

        // 1. Full-Width Air Quality Index (AQI) Card
        if (airQuality != null) {
            AqiGlassCard(airQuality = airQuality)
        }

        // 2. Row 1: UV Index & Feels Like
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoMetricCard(
                icon = Icons.Default.WbSunny,
                title = "UV Index",
                value = String.format(Locale.getDefault(), "%.0f", current.uvIndex),
                subtitle = uvLabel,
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                GradientProgressBar(
                    fraction = (current.uvIndex / 11.0).toFloat().coerceIn(0f, 1f),
                    accentColor = uvColor
                )
            }

            BentoMetricCard(
                icon = Icons.Default.Thermostat,
                title = "Feels Like",
                value = "${feelsRaw.roundToInt()}°",
                subtitle = feelsNote,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Full-Width Sunrise & Sunset Arc Card
        SunriseSunsetArcCard(sunrise = current.sunrise, sunset = current.sunset)

        // 4. Row 2: Pressure & Visibility
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoMetricCard(
                icon = Icons.Default.Speed,
                title = "Pressure",
                value = pressureDisplay,
                subtitle = when {
                    (current.pressureHpa ?: 1013.0) < 1005.0 -> "Low pressure"
                    (current.pressureHpa ?: 1013.0) > 1022.0 -> "High pressure"
                    else -> "Normal"
                },
                modifier = Modifier.weight(1f)
            )

            BentoMetricCard(
                icon = Icons.Default.Visibility,
                title = "Visibility",
                value = visibilityDisplay,
                subtitle = when {
                    (current.visibilityKm ?: 10.0) >= 8.0 -> "Clear view"
                    (current.visibilityKm ?: 10.0) >= 4.0 -> "Moderate haze"
                    else -> "Low visibility"
                },
                modifier = Modifier.weight(1f)
            )
        }

        // 5. Row 3: Dew Point & Cloud Cover
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoMetricCard(
                icon = Icons.Default.WaterDrop,
                title = "Dew Point",
                value = dewDisplay,
                subtitle = "Current moisture level",
                modifier = Modifier.weight(1f)
            )

            BentoMetricCard(
                icon = Icons.Default.Cloud,
                title = "Cloud Cover",
                value = cloudDisplay,
                subtitle = when {
                    (current.cloudCover ?: 0) >= 75 -> "Mostly overcast"
                    (current.cloudCover ?: 0) >= 35 -> "Scattered clouds"
                    else -> "Mostly clear"
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AqiGlassCard(airQuality: AirQualityData) {
    val glassColors = LocalGlassColors.current
    val badgeColor = when {
        airQuality.aqi <= 50 -> Color(0xFF10B981)
        airQuality.aqi <= 100 -> Color(0xFFF59E0B)
        airQuality.aqi <= 150 -> Color(0xFFF97316)
        else -> Color(0xFFEF4444)
    }

    GlassCard(
        shape = RoundedCornerShape(24.dp),
        borderWidth = 0.5.dp,
        elevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = null,
                        tint = glassColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Air Quality Index",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = glassColors.textMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = airQuality.category,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${airQuality.aqi}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glassColors.textPrimary
                )
                Text(
                    text = "US AQI",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = glassColors.textMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            GradientProgressBar(
                fraction = (airQuality.aqi / 200f).coerceIn(0f, 1f),
                accentColor = badgeColor
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PollutantChip("PM2.5", String.format(Locale.getDefault(), "%.1f µg/m³", airQuality.pm25))
                PollutantChip("PM10", String.format(Locale.getDefault(), "%.1f µg/m³", airQuality.pm10))
                PollutantChip("O₃", String.format(Locale.getDefault(), "%.0f µg/m³", airQuality.ozone))
            }
        }
    }
}

@Composable
private fun PollutantChip(label: String, value: String) {
    val glassColors = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, fontSize = 10.5.sp, color = glassColors.textMuted, fontWeight = FontWeight.Medium)
        Text(text = value, fontSize = 12.5.sp, color = glassColors.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BentoMetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    extra: (@Composable ColumnScope.() -> Unit)? = null
) {
    val glassColors = LocalGlassColors.current
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        borderWidth = 0.5.dp,
        elevation = 6.dp,
        modifier = modifier.heightIn(min = 112.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glassColors.textMuted
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = glassColors.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = glassColors.textMuted,
                maxLines = 2,
                lineHeight = 14.sp
            )
            extra?.invoke(this)
        }
    }
}

@Composable
private fun GradientProgressBar(fraction: Float, accentColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF10B981), accentColor)
                    )
                )
        )
    }
}

@Composable
private fun SunriseSunsetArcCard(sunrise: String, sunset: String) {
    val glassColors = LocalGlassColors.current
    val progress = computeSunProgress(sunrise, sunset)

    GlassCard(
        shape = RoundedCornerShape(24.dp),
        borderWidth = 0.5.dp,
        elevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.WbTwilight,
                    contentDescription = null,
                    tint = glassColors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sunrise & Sunset",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glassColors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val w = size.width
                val h = size.height
                val radius = minOf(w / 2f, h - 8.dp.toPx())
                val center = Offset(w / 2f, h - 6.dp.toPx())

                // Dashed full horizon arc
                drawArc(
                    color = glassColors.accent.copy(alpha = 0.25f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                        cap = StrokeCap.Round
                    )
                )

                // Active elapsed daylight arc
                drawArc(
                    brush = Brush.horizontalGradient(listOf(ClaySunWarm, RoyalPurpleMid)),
                    startAngle = 180f,
                    sweepAngle = 180f * progress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Baseline horizon
                drawLine(
                    color = glassColors.accent.copy(alpha = 0.18f),
                    start = Offset(0f, center.y),
                    end = Offset(w, center.y),
                    strokeWidth = 1.dp.toPx()
                )

                // Glowing sun dot along arc
                val angleRad = PI * (1.0 - progress)
                val sunX = center.x + radius * cos(angleRad).toFloat()
                val sunY = center.y - radius * sin(angleRad).toFloat()

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(ClaySunGold.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(sunX, sunY),
                        radius = 14.dp.toPx()
                    ),
                    radius = 14.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
                drawCircle(color = ClaySunGold, radius = 6.dp.toPx(), center = Offset(sunX, sunY))
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("Sunrise", fontSize = 11.sp, color = glassColors.textMuted)
                    Text(sunrise, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = glassColors.textPrimary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Sunset", fontSize = 11.sp, color = glassColors.textMuted)
                    Text(sunset, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = glassColors.textPrimary)
                }
            }
        }
    }
}

private fun computeSunProgress(sunrise: String, sunset: String): Float {
    return try {
        val sr = sunrise.split(":").let { it[0].toInt() * 60 + it[1].toInt() }
        val ss = sunset.split(":").let { it[0].toInt() * 60 + it[1].toInt() }
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (ss <= sr) 0.5f else ((now - sr).toFloat() / (ss - sr).toFloat()).coerceIn(0f, 1f)
    } catch (e: Exception) {
        0.55f
    }
}
