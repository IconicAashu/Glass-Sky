package com.glasssky.weather.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.data.model.DailyItem
import com.glasssky.weather.data.model.WeatherConditionMapper
import com.glasssky.weather.data.model.WeatherDomainData
import com.glasssky.weather.ui.components.*
import com.glasssky.weather.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onRefresh: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenCalendarForecast: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleUnits: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    var showMenuSheet by remember { mutableStateOf(false) }

    val atmosphere = when (uiState) {
        is HomeUiState.Success -> {
            WeatherConditionMapper.getCondition(
                uiState.data.current.weatherCode,
                uiState.data.current.isDay
            ).atmosphere
        }
        else -> AtmosphereType.PARTLY_CLOUDY_DAY
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val isRefreshing = (uiState as? HomeUiState.Success)?.isRefreshing == true

    AtmosphericBackground(atmosphere = atmosphere, modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState) {
                is HomeUiState.Loading -> {
                    LavenderLoadingSkeleton()
                }

                is HomeUiState.NeedsLocation -> {
                    LocationPermissionPrompt(
                        permissionDenied = uiState.permissionDenied,
                        onEnableLocation = onRequestLocationPermission,
                        onSearchManually = onOpenSearch
                    )
                }

                is HomeUiState.Error -> {
                    ErrorStateView(
                        message = uiState.message,
                        onOpenMenu = { showMenuSheet = true },
                        onOpenSearch = onOpenSearch,
                        onRetry = onRetry
                    )
                }

                is HomeUiState.Success -> {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRefresh()
                        },
                        state = pullToRefreshState,
                        indicator = {
                            if (isRefreshing || pullToRefreshState.distanceFraction > 0.08f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .statusBarsPadding()
                                        .padding(top = 6.dp)
                                        .scale(pullToRefreshState.distanceFraction.coerceIn(0.4f, 1.1f))
                                        .shadow(8.dp, CircleShape, ambientColor = RoyalPurpleMid.copy(0.25f))
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.85f))
                                        .border(1.dp, Color.White, CircleShape)
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ClayWeatherIcon(
                                        type = ClayIconType.PARTLY_CLOUDY_DAY,
                                        size = 28.dp,
                                        animate = true
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        DashboardContent(
                            data = uiState.data,
                            isCelsius = uiState.isCelsius,
                            onOpenMenu = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showMenuSheet = true
                            },
                            onOpenSearch = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSearch()
                            },
                            onOpenCalendarForecast = onOpenCalendarForecast
                        )
                    }
                }
            }
        }

        // Spring-animated glassmorphic Menu (⋮) Bottom Sheet
        if (showMenuSheet) {
            val isCelsius = (uiState as? HomeUiState.Success)?.isCelsius ?: true
            GlassMenuBottomSheet(
                isCelsius = isCelsius,
                onDismiss = { showMenuSheet = false },
                onToggleUnits = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleUnits()
                },
                onOpenFavorites = {
                    showMenuSheet = false
                    onOpenFavorites()
                },
                onOpenForecast = {
                    showMenuSheet = false
                    onOpenCalendarForecast()
                },
                onOpenMap = {
                    showMenuSheet = false
                    onOpenMap()
                },
                onOpenNotifications = {
                    showMenuSheet = false
                    onOpenNotifications()
                },
                onOpenSettings = {
                    showMenuSheet = false
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
private fun DashboardContent(
    data: WeatherDomainData,
    isCelsius: Boolean,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendarForecast: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    var selectedDayIndex by remember(data.location.id) { mutableIntStateOf(0) }
    val selectedDay = data.daily.getOrNull(selectedDayIndex)

    // Entrance stagger choreography
    var entered by remember(data.lastUpdated) { mutableStateOf(false) }
    LaunchedEffect(data.lastUpdated) {
        entered = false
        delay(40)
        entered = true
    }

    val topBarAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(420),
        label = "TopBarAlpha"
    )
    val heroIconScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "HeroIconScale"
    )
    val metricsOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 280f),
        label = "MetricsSlide"
    )
    val metricsAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(520, delayMillis = 120),
        label = "MetricsAlpha"
    )

    // Display values react cleanly to selected day preview or live current weather
    val displayTempRaw = if (selectedDayIndex == 0 || selectedDay == null) {
        data.current.temperature
    } else {
        selectedDay.tempMax
    }
    val displayTempTarget = if (isCelsius) displayTempRaw.roundToInt() else (displayTempRaw * 9.0 / 5.0 + 32.0).roundToInt()
    val animatedTemp by animateIntAsState(
        targetValue = displayTempTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "HeroTempRoll"
    )

    val displayWeatherCode = if (selectedDayIndex == 0 || selectedDay == null) {
        data.current.weatherCode
    } else {
        selectedDay.weatherCode
    }
    val displayIsDay = if (selectedDayIndex == 0) data.current.isDay else true
    val conditionInfo = WeatherConditionMapper.getCondition(displayWeatherCode, displayIsDay)

    val precipChance = if (selectedDayIndex == 0 || selectedDay == null) {
        data.daily.firstOrNull()?.precipitationProbability ?: 0
    } else {
        selectedDay.precipitationProbability
    }
    val windRaw = if (selectedDayIndex == 0 || selectedDay == null) {
        data.current.windSpeed
    } else {
        selectedDay.windSpeedMax
    }
    val windFormatted = if (isCelsius) "${windRaw.roundToInt()} km/h" else "${(windRaw * 0.621371).roundToInt()} mph"

    val formattedDateTime = remember(data.lastUpdated, selectedDayIndex) {
        if (selectedDayIndex == 0 || selectedDay == null) {
            SimpleDateFormat("EEEE, d MMMM H:mm", Locale.getDefault()).format(Date())
        } else {
            val parse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val out = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
            try {
                parse.parse(selectedDay.date)?.let { out.format(it) } ?: selectedDay.dayName
            } catch (e: Exception) {
                selectedDay.dayName
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. TOP NAVIGATION BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .alpha(topBarAlpha)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = glassColors.iconTint,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = glassColors.iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = data.location.name,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedDateTime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = glassColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add City",
                        tint = glassColors.iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // 2. HERO TEMPERATURE & 3D CLAYMORPHIC WEATHER ICON (Unified Centered Focal Centerpiece)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 4.dp)
            ) {
                val isCompact = maxWidth < 360.dp
                val tempSize = if (isCompact) 98.sp else 120.sp
                val iconSize = if (isCompact) 118.dp else 140.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 164.dp else 188.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Tightly unified centered cluster: Temp + Degree Ring + Condition + tucked lower-right 3D icon
                    Box(
                        modifier = Modifier
                            .wrapContentWidth()
                            .widthIn(min = if (isCompact) 240.dp else 270.dp, max = if (isCompact) 290.dp else 320.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(x = if (isCompact) (-14).dp else (-18).dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "$animatedTemp",
                                    style = TextStyle(
                                        brush = Brush.verticalGradient(
                                            colors = if (glassColors.isDark) {
                                                listOf(Color.White, Color(0xFFC4B5FD))
                                            } else {
                                                listOf(HeroTempTop, HeroTempBottom)
                                            }
                                        ),
                                        fontSize = tempSize,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-5).sp,
                                        lineHeight = tempSize
                                    )
                                )
                                Canvas(
                                    modifier = Modifier
                                        .padding(top = if (isCompact) 16.dp else 20.dp, start = 2.dp)
                                        .size(if (isCompact) 24.dp else 28.dp)
                                ) {
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = if (glassColors.isDark) {
                                                listOf(Color.White, Color(0xFFC4B5FD))
                                            } else {
                                                listOf(HeroTempTop, HeroTempBottom)
                                            }
                                        ),
                                        style = Stroke(width = if (isCompact) 5.5.dp.toPx() else 6.5.dp.toPx())
                                    )
                                }
                            }

                            Text(
                                text = conditionInfo.description,
                                fontSize = if (isCompact) 18.sp else 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = glassColors.textSecondary,
                                modifier = Modifier.offset(x = (-10).dp, y = (-4).dp)
                            )
                        }

                        // 3D Hero Icon tucked tightly to lower-right of temperature digits
                        ClayWeatherIcon(
                            type = mapWeatherCodeToClayIcon(displayWeatherCode, displayIsDay, conditionInfo.atmosphere),
                            size = iconSize,
                            animate = true,
                            showShadow = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 8.dp, y = 4.dp)
                                .scale(heroIconScale)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. FLOATING GLASSMORPHIC METRICS PILL CARD (softer border, clearer diffused shadow)
            GlassCard(
                shape = RoundedCornerShape(26.dp),
                borderWidth = 0.75.dp,
                elevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .offset(y = metricsOffsetY)
                    .alpha(metricsAlpha)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Upright Open Purple Umbrella Icon (custom drawn)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(min = 84.dp)
                    ) {
                        OpenUmbrellaIcon(
                            color = glassColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$precipChance%",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Precipitation",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = glassColors.textMuted,
                            maxLines = 1
                        )
                    }

                    MetricColumn(
                        icon = Icons.Default.WaterDrop,
                        value = "${data.current.relativeHumidity}%",
                        label = "Humidity"
                    )
                    MetricColumn(
                        icon = Icons.Default.Air,
                        value = windFormatted,
                        label = "Wind speed"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. INTERACTIVE HOURLY TEMPERATURE CURVE GRAPH
            HourlyTemperatureCurve(
                hourlyList = data.hourly,
                isCelsius = isCelsius,
                refreshKey = data.lastUpdated,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        // 5. BOTTOM 7-DAY FORECAST + SCROLLABLE EXTENDED DETAILS (Seamless full-bleed lavender zone)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(
                    Brush.verticalGradient(
                        if (glassColors.isDark) {
                            listOf(
                                Color(0xFF311F61).copy(alpha = 0.55f),
                                Color(0xFF21124A).copy(alpha = 0.85f)
                            )
                        } else {
                            listOf(
                                Color(0xFFCBB8FF).copy(alpha = 0.44f),
                                Color(0xFFA68DF8).copy(alpha = 0.58f),
                                Color(0xFF9F85F7).copy(alpha = 0.65f)
                            )
                        }
                    )
                )
                .padding(top = 18.dp, bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Forecasts",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (glassColors.isDark) Color.White else CardDayIndigo
                )
                Text(
                    text = "Details",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (glassColors.isDark) Color(0xFFC4B5FD) else RoyalPurpleMid,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenCalendarForecast)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = data.daily,
                    key = { _, item -> item.date }
                ) { index, day ->
                    DayForecastPillCard(
                        day = day,
                        index = index,
                        isSelected = index == selectedDayIndex,
                        isCelsius = isCelsius,
                        entered = entered,
                        onClick = {
                            if (selectedDayIndex != index) {
                                selectedDayIndex = index
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 6. Scrollable Extended Weather Details (AQI + Bento Grid with live API data)
            ExtendedWeatherDetailsSection(
                current = data.current,
                airQuality = data.airQuality,
                isCelsius = isCelsius
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Weather data by Open-Meteo.com",
                fontSize = 11.sp,
                color = if (glassColors.isDark) Color.White.copy(alpha = 0.55f) else DeepIndigo.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Clean upright OPEN umbrella icon matching the reference metrics card.
 */
@Composable
private fun OpenUmbrellaIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.9.dp.toPx()

        // Upright open dome canopy
        val canopy = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.10f, h * 0.52f)
            cubicTo(w * 0.14f, h * 0.10f, w * 0.86f, h * 0.10f, w * 0.90f, h * 0.52f)
            close()
        }
        drawPath(path = canopy, color = color)

        // Small top finial tip
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.08f),
            end = Offset(w * 0.50f, h * 0.20f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Central vertical shaft
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.50f, h * 0.80f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Curved J-hook handle at bottom
        val hook = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.50f, h * 0.80f)
            cubicTo(w * 0.50f, h * 0.95f, w * 0.72f, h * 0.95f, w * 0.72f, h * 0.80f)
        }
        drawPath(
            path = hook,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun MetricColumn(
    icon: ImageVector,
    value: String,
    label: String
) {
    val glassColors = LocalGlassColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(min = 84.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = glassColors.accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = glassColors.textPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = glassColors.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun DayForecastPillCard(
    day: DailyItem,
    index: Int,
    isSelected: Boolean,
    isCelsius: Boolean,
    entered: Boolean,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    val scope = rememberCoroutineScope()
    val bounceScale = remember { Animatable(1f) }

    val highTemp = if (isCelsius) day.tempMax.roundToInt() else (day.tempMax * 9.0 / 5.0 + 32.0).roundToInt()
    val lowTemp = if (isCelsius) day.tempMin.roundToInt() else (day.tempMin * 9.0 / 5.0 + 32.0).roundToInt()

    val dayLabel = if (index == 0) {
        "MON" // Fallback replaced below with actual short uppercase day name
    } else day.dayName
    val formattedDay = remember(day.date, index) {
        try {
            val parse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val out = SimpleDateFormat("EEE", Locale.getDefault())
            parse.parse(day.date)?.let { out.format(it).uppercase(Locale.getDefault()) } ?: day.dayName.take(3).uppercase()
        } catch (e: Exception) {
            day.dayName.take(3).uppercase()
        }
    }

    // Sequential 40ms cascade entrance
    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 360, delayMillis = 180 + index * 40),
        label = "DayCardAlpha"
    )
    val entranceOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "DayCardSlide"
    )

    val cardShape = RoundedCornerShape(24.dp)

    val dayTextColor = when {
        isSelected -> Color.White
        glassColors.isDark -> Color(0xFFF5F3FF)
        else -> CardDayIndigo // High-contrast deep purple/indigo fix!
    }
    val lowTextColor = when {
        isSelected -> Color(0xFFE9D5FF)
        glassColors.isDark -> Color(0xFFC4B5FD)
        else -> CardLowLavender // Readable lavender-indigo!
    }

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(128.dp)
            .offset(y = entranceOffsetY)
            .alpha(entranceAlpha)
            .scale(bounceScale.value)
            .shadow(
                elevation = if (isSelected) 14.dp else 6.dp,
                shape = cardShape,
                ambientColor = RoyalPurpleMid.copy(alpha = if (isSelected) 0.52f else 0.14f),
                spotColor = RoyalPurpleMid.copy(alpha = if (isSelected) 0.55f else 0.14f)
            )
            .clip(cardShape)
            .background(
                brush = if (isSelected) {
                    Brush.verticalGradient(listOf(RoyalPurpleMid, RoyalPurpleEnd))
                } else {
                    Brush.verticalGradient(
                        if (glassColors.isDark) {
                            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.08f))
                        } else {
                            listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.38f))
                        }
                    )
                }
            )
            .clickable {
                onClick()
                scope.launch {
                    bounceScale.animateTo(0.95f, tween(80))
                    bounceScale.animateTo(1.03f, tween(110))
                    bounceScale.animateTo(1.0f, spring(dampingRatio = 0.6f, stiffness = 400f))
                }
            }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = formattedDay.ifBlank { dayLabel },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = dayTextColor,
                maxLines = 1
            )

            ClayWeatherIcon(
                type = mapWeatherCodeToClayIcon(day.weatherCode, isDay = true),
                size = 34.dp,
                animate = isSelected,
                showShadow = false
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "$highTemp°",
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = dayTextColor,
                    maxLines = 1
                )
                Text(
                    text = "$lowTemp°",
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = lowTextColor,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassMenuBottomSheet(
    isCelsius: Boolean,
    onDismiss: () -> Unit,
    onToggleUnits: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (glassColors.isDark) Color(0xF51D123B) else Color(0xF7F5F2FF),
        contentColor = glassColors.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(RoyalPurpleMid.copy(alpha = 0.30f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                ClayWeatherIcon(type = ClayIconType.SUN_SHOWER, size = 40.dp, animate = false)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Glass Sky",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.textPrimary
                    )
                    Text(
                        text = "Weather Forecasts",
                        fontSize = 12.sp,
                        color = glassColors.textMuted
                    )
                }
            }

            // Quick Unit Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RoyalPurpleMid.copy(alpha = if (glassColors.isDark) 0.28f else 0.10f))
                    .clickable(onClick = onToggleUnits)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Thermostat, null, tint = glassColors.accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Temperature Unit", fontWeight = FontWeight.Medium, color = glassColors.textPrimary)
                }
                Text(
                    text = if (isCelsius) "°C" else "°F",
                    fontWeight = FontWeight.Bold,
                    color = glassColors.accent,
                    fontSize = 16.sp
                )
            }

            MenuSheetRow(Icons.Default.Bookmark, "Saved Cities", onOpenFavorites)
            MenuSheetRow(Icons.Default.CalendarMonth, "7-Day Extended Forecast", onOpenForecast)
            MenuSheetRow(Icons.Default.Map, "Weather Radar Map", onOpenMap)
            MenuSheetRow(Icons.Default.Notifications, "Weather Alerts", onOpenNotifications)
            MenuSheetRow(Icons.Default.Settings, "Settings & About Glass Sky", onOpenSettings)
        }
    }
}

@Composable
private fun MenuSheetRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = glassColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = glassColors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LavenderLoadingSkeleton() {
    val infinite = rememberInfiniteTransition(label = "Shimmer")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ShimmerAlpha"
    )
    val shimmerColor = Color.White.copy(alpha = alpha)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(160.dp, 24.dp).clip(RoundedCornerShape(12.dp)).background(shimmerColor))
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.size(120.dp, 14.dp).clip(RoundedCornerShape(8.dp)).background(shimmerColor))
        Spacer(modifier = Modifier.height(34.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(modifier = Modifier.size(130.dp, 110.dp).clip(RoundedCornerShape(24.dp)).background(shimmerColor))
            Box(modifier = Modifier.size(130.dp, 130.dp).clip(CircleShape).background(shimmerColor))
        }
        Spacer(modifier = Modifier.height(28.dp))
        Box(modifier = Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(26.dp)).background(shimmerColor))
        Spacer(modifier = Modifier.height(28.dp))
        Box(modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(22.dp)).background(shimmerColor))
        Spacer(modifier = Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(4) {
                Box(modifier = Modifier.width(68.dp).height(126.dp).clip(RoundedCornerShape(24.dp)).background(shimmerColor))
            }
        }
    }
}

@Composable
private fun LocationPermissionPrompt(
    permissionDenied: Boolean,
    onEnableLocation: () -> Unit,
    onSearchManually: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            shape = RoundedCornerShape(30.dp),
            elevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ClayWeatherIcon(
                    type = ClayIconType.PARTLY_CLOUDY_DAY,
                    size = 112.dp,
                    animate = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (permissionDenied) "Location Access Needed" else "Find Your Local Weather",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = glassColors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow location access to load live forecasts and air quality for your exact city, or search manually.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = glassColors.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(10.dp, RoundedCornerShape(25.dp), ambientColor = RoyalPurpleDeep.copy(0.35f))
                        .clip(RoundedCornerShape(25.dp))
                        .background(Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleDeep)))
                        .clickable(onClick = onEnableLocation),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enable Location",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.65f))
                        .clickable(onClick = onSearchManually),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Search City Manually",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalPurpleMid
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorStateView(
    message: String,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onRetry: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onOpenMenu) {
                Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = glassColors.iconTint)
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Default.Add, contentDescription = "Add City", tint = glassColors.iconTint)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ClayWeatherIcon(type = ClayIconType.FOG_OVERCAST, size = 96.dp, animate = true)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Weather Unavailable",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = glassColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = glassColors.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleMid, contentColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
