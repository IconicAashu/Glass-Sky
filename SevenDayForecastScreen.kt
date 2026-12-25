package com.glasssky.weather.ui.screens.forecast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.data.model.DailyItem
import com.glasssky.weather.data.model.WeatherConditionMapper
import com.glasssky.weather.data.model.WeatherLocation
import com.glasssky.weather.ui.components.*
import com.glasssky.weather.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@Composable
fun SevenDayForecastScreen(
    location: WeatherLocation?,
    dailyList: List<DailyItem>,
    isCelsius: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    var expandedIndex by remember { mutableIntStateOf(0) }

    val weekMin = remember(dailyList) { dailyList.minOfOrNull { it.tempMin } ?: 0.0 }
    val weekMax = remember(dailyList) { dailyList.maxOfOrNull { it.tempMax } ?: 30.0 }
    val weekRange = (weekMax - weekMin).coerceAtLeast(1.0)

    AtmosphericBackground(atmosphere = AtmosphereType.PARTLY_CLOUDY_DAY, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Floating Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = glassColors.iconTint
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "7-Day Extended Forecast",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.textPrimary
                    )
                    Text(
                        text = location?.name?.takeIf { it.isNotBlank() } ?: "Select a city",
                        fontSize = 12.5.sp,
                        color = glassColors.textMuted
                    )
                }
            }

            if (dailyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ClayWeatherIcon(type = ClayIconType.CLOUDY, size = 80.dp, animate = true)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No forecast loaded yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = glassColors.textPrimary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    itemsIndexed(
                        items = dailyList,
                        key = { _, item -> item.date }
                    ) { index, day ->
                        ExpandableDayForecastCard(
                            day = day,
                            isToday = index == 0,
                            isExpanded = index == expandedIndex,
                            isCelsius = isCelsius,
                            weekMin = weekMin,
                            weekRange = weekRange,
                            onToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedIndex = if (expandedIndex == index) -1 else index
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableDayForecastCard(
    day: DailyItem,
    isToday: Boolean,
    isExpanded: Boolean,
    isCelsius: Boolean,
    weekMin: Double,
    weekRange: Double,
    onToggle: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    val condition = WeatherConditionMapper.getCondition(day.weatherCode, isDay = true)

    val high = if (isCelsius) day.tempMax.roundToInt() else (day.tempMax * 9.0 / 5.0 + 32.0).roundToInt()
    val low = if (isCelsius) day.tempMin.roundToInt() else (day.tempMin * 9.0 / 5.0 + 32.0).roundToInt()
    val formattedDate = remember(day.date) {
        try {
            val parse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val out = SimpleDateFormat("d MMM", Locale.getDefault())
            parse.parse(day.date)?.let { out.format(it) } ?: day.date
        } catch (e: Exception) {
            day.date
        }
    }

    val startFrac = ((day.tempMin - weekMin) / weekRange).toFloat().coerceIn(0f, 0.9f)
    val endFrac = ((day.tempMax - weekMin) / weekRange).toFloat().coerceIn(startFrac + 0.1f, 1f)

    GlassCard(
        shape = RoundedCornerShape(24.dp),
        borderWidth = 0.6.dp,
        elevation = if (isExpanded) 12.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Day & Date
                Column(modifier = Modifier.width(68.dp)) {
                    Text(
                        text = if (isToday) "Today" else day.dayName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.textPrimary
                    )
                    Text(
                        text = formattedDate,
                        fontSize = 11.5.sp,
                        color = glassColors.textMuted
                    )
                }

                // 3D Claymorphic Icon
                ClayWeatherIcon(
                    type = mapWeatherCodeToClayIcon(day.weatherCode, isDay = true),
                    size = 40.dp,
                    animate = isExpanded,
                    showShadow = false
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Condition + Rain pill
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = condition.description,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = glassColors.textSecondary,
                        maxLines = 1
                    )
                    if (day.precipitationProbability > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = ClayRainDeep,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${day.precipitationProbability}% rain",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = ClayRainDeep
                            )
                        }
                    }
                }

                // High / Low
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$low°",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = glassColors.textMuted
                    )
                    Text(
                        text = "$high°",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Visual Min-to-Max Gradient Temperature Range Bar
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (glassColors.isDark) Color.White.copy(0.10f) else RoyalPurpleMid.copy(0.10f))
            ) {
                val totalW = maxWidth
                val offset = totalW * startFrac
                val barW = totalW * (endFrac - startFrac)
                Box(
                    modifier = Modifier
                        .offset(x = offset)
                        .width(barW)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF60A5FA), RoyalPurpleStart, Color(0xFFF59E0B))
                            )
                        )
                )
            }

            // Expandable Daily Details Accordion
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.78f, stiffness = 340f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider(color = glassColors.accent.copy(alpha = 0.14f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DailyDetailChip(
                            icon = Icons.Default.Umbrella,
                            label = "Rain",
                            value = "${day.precipitationProbability}%"
                        )
                        DailyDetailChip(
                            icon = Icons.Default.Air,
                            label = "Max Wind",
                            value = "${day.windSpeedMax.roundToInt()} km/h"
                        )
                        DailyDetailChip(
                            icon = Icons.Default.WbSunny,
                            label = "UV Peak",
                            value = "${day.uvIndexMax.roundToInt()}"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DailyDetailChip(
                            icon = Icons.Default.WbTwilight,
                            label = "Sunrise",
                            value = day.sunrise
                        )
                        DailyDetailChip(
                            icon = Icons.Default.NightsStay,
                            label = "Sunset",
                            value = day.sunset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyDetailChip(
    icon: ImageVector,
    label: String,
    value: String
) {
    val glassColors = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = glassColors.textPrimary)
        Text(text = label, fontSize = 10.5.sp, color = glassColors.textMuted)
    }
}
