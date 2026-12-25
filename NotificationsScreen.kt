package com.glasssky.weather.ui.screens.notifications

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.data.model.WeatherDomainData
import com.glasssky.weather.data.notifications.WeatherNotificationHelper
import com.glasssky.weather.ui.components.AtmosphericBackground
import com.glasssky.weather.ui.components.ClayIconType
import com.glasssky.weather.ui.components.ClayWeatherIcon
import com.glasssky.weather.ui.components.GlassCard
import com.glasssky.weather.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun NotificationsScreen(
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onBack: () -> Unit,
    weatherData: WeatherDomainData? = null,
    rainNotifications: Boolean = true,
    onToggleRainNotifications: (Boolean) -> Unit = {},
    dailyBriefing: Boolean = true,
    onToggleDailyBriefing: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val glassColors = LocalGlassColors.current

    val postNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else null

    val checkedTime = remember(weatherData?.lastUpdated) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    // Derive real-time alerts from live weather & AQI telemetry
    val activeAlerts = remember(weatherData) {
        val list = mutableListOf<Triple<String, String, Color>>()
        val d = weatherData
        if (d != null) {
            if (d.current.weatherCode in listOf(95, 96, 99)) {
                list.add(Triple("Thunderstorm Warning", "Active storm conditions detected in ${d.location.name}.", Color(0xFFEF4444)))
            }
            if (d.current.windSpeed >= 40.0) {
                list.add(Triple("High Wind Advisory", "Wind speeds reaching ${d.current.windSpeed.roundToInt()} km/h.", Color(0xFFF97316)))
            }
            if ((d.airQuality?.aqi ?: 0) > 150) {
                list.add(Triple("Poor Air Quality", "US AQI is ${d.airQuality?.aqi}. Limit prolonged outdoor exertion.", Color(0xFFEF4444)))
            }
            val nextRain = d.hourly.take(6).firstOrNull { it.precipitationProbability >= 60 }
            if (nextRain != null) {
                list.add(Triple("Rain Expected Soon", "${nextRain.precipitationProbability}% chance around ${nextRain.formattedTime}.", ClayRainDeep))
            }
        }
        list
    }

    AtmosphericBackground(atmosphere = AtmosphereType.PARTLY_CLOUDY_DAY, modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .navigationBarsPadding()
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = RoyalPurpleMid.copy(0.25f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (glassColors.isDark) Color(0xE6251946) else Color.White.copy(0.92f))
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Text(data.visuals.message, color = glassColors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Header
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
                            text = "Weather Alerts",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary
                        )
                        Text(
                            text = "Live status • Checked at $checkedTime",
                            fontSize = 12.sp,
                            color = glassColors.textMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 32.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Active Alerts or All Clear card
                    if (activeAlerts.isEmpty()) {
                        GlassCard(
                            shape = RoundedCornerShape(26.dp),
                            borderWidth = 0.6.dp,
                            elevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayWeatherIcon(
                                    type = ClayIconType.CLEAR_DAY,
                                    size = 56.dp,
                                    animate = true,
                                    showShadow = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "All Clear",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = glassColors.textPrimary
                                    )
                                    Text(
                                        text = "No active weather warnings for ${weatherData?.location?.name ?: "your area"}.",
                                        fontSize = 12.5.sp,
                                        color = glassColors.textMuted
                                    )
                                }
                            }
                        }
                    } else {
                        activeAlerts.forEach { (title, desc, color) ->
                            GlassCard(
                                shape = RoundedCornerShape(22.dp),
                                borderWidth = 0.6.dp,
                                elevation = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(color.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = glassColors.textPrimary)
                                        Text(desc, fontSize = 12.5.sp, color = glassColors.textMuted)
                                    }
                                }
                            }
                        }
                    }

                    // Notification Preferences
                    Text(
                        text = "NOTIFICATION PREFERENCES",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = glassColors.accent,
                        modifier = Modifier.padding(start = 6.dp)
                    )

                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        borderWidth = 0.6.dp,
                        elevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            AlertToggleRow(
                                icon = Icons.Default.WarningAmber,
                                title = "Severe Weather Alerts",
                                subtitle = "Real-time storm, wind & hazard warnings",
                                checked = notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                            HorizontalDivider(color = glassColors.accent.copy(alpha = 0.10f), modifier = Modifier.padding(vertical = 8.dp))
                            AlertToggleRow(
                                icon = Icons.Default.Umbrella,
                                title = "Rain & Weather Changes",
                                subtitle = "Heads-up when rain probability ≥ 50%",
                                checked = rainNotifications,
                                onCheckedChange = onToggleRainNotifications
                            )
                            HorizontalDivider(color = glassColors.accent.copy(alpha = 0.10f), modifier = Modifier.padding(vertical = 8.dp))
                            AlertToggleRow(
                                icon = Icons.Default.WbSunny,
                                title = "Daily Weather Digests",
                                subtitle = "Smart morning & afternoon sky summaries",
                                checked = dailyBriefing,
                                onCheckedChange = onToggleDailyBriefing
                            )
                        }
                    }

                    // Send Test Notification button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = RoyalPurpleDeep.copy(0.35f))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleEnd)))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (postNotifPerm != null && !postNotifPerm.status.isGranted) {
                                    postNotifPerm.launchPermissionRequest()
                                } else {
                                    val sent = WeatherNotificationHelper.sendTestNotification(
                                        context,
                                        weatherData?.location?.name
                                    )
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (sent) "Test notification sent!" else "Enable notifications in system settings"
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Send Test Notification",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(glassColors.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = glassColors.textPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = glassColors.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = RoyalPurpleMid,
                uncheckedThumbColor = RoyalPurpleMid,
                uncheckedTrackColor = Color.White.copy(alpha = 0.65f)
            )
        )
    }
}
