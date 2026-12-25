package com.glasssky.weather.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.R
import com.glasssky.weather.data.model.AtmosphereType
import com.glasssky.weather.data.repository.ThemeMode
import com.glasssky.weather.data.updater.GitHubUpdater
import com.glasssky.weather.data.updater.UpdateCheckResult
import com.glasssky.weather.data.updater.UpdateInfo
import com.glasssky.weather.ui.components.*
import com.glasssky.weather.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    currentTheme: ThemeMode,
    isCelsius: Boolean,
    windUnit: String,
    notificationsEnabled: Boolean,
    weatherAnimationsEnabled: Boolean,
    animationIntensity: String,
    dynamicBackgroundEnabled: Boolean,
    rainNotifications: Boolean,
    dailyBriefing: Boolean,
    refreshInterval: String,
    language: String,
    savedCitiesCount: Int,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleCelsius: () -> Unit,
    onSelectWindUnit: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAnimations: (Boolean) -> Unit,
    onSelectIntensity: (String) -> Unit,
    onToggleDynamicBg: (Boolean) -> Unit,
    onToggleRainNotifs: (Boolean) -> Unit,
    onToggleDailyBriefing: (Boolean) -> Unit,
    onSelectRefreshInterval: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenSavedCities: () -> Unit,
    onOpenAboutDeveloper: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val installedVersion = remember { GitHubUpdater.getInstalledVersion(context) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf("Tap to check GitHub for latest release") }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }

    val glassColors = LocalGlassColors.current

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("No app available to open link")
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            snackbarHostState.showSnackbar("UPI ID copied to clipboard")
        }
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
                            .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = RoyalPurpleMid.copy(0.28f))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.90f))
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            color = DeepIndigo,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Header Bar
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
                            text = "Settings",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary
                        )
                        Text(
                            text = "Glass Sky Preferences & Info",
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
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 1. APPEARANCE
                    SettingsGroupCard(title = "APPEARANCE") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemePill("Light", currentTheme == ThemeMode.LIGHT, Modifier.weight(1f)) {
                                onSelectTheme(ThemeMode.LIGHT)
                            }
                            ThemePill("System", currentTheme == ThemeMode.SYSTEM, Modifier.weight(1f)) {
                                onSelectTheme(ThemeMode.SYSTEM)
                            }
                            ThemePill("Dark", currentTheme == ThemeMode.DARK, Modifier.weight(1f)) {
                                onSelectTheme(ThemeMode.DARK)
                            }
                        }
                    }

                    // 2. UNITS & LOCATION
                    SettingsGroupCard(title = "UNITS & LOCATIONS") {
                        SettingsActionRow(
                            icon = Icons.Default.Thermostat,
                            title = "Temperature Unit",
                            subtitle = if (isCelsius) "Celsius (°C)" else "Fahrenheit (°F)",
                            onClick = onToggleCelsius
                        )
                        SoftDivider()
                        SettingsActionRow(
                            icon = Icons.Default.Air,
                            title = "Wind Speed Unit",
                            subtitle = windUnit,
                            onClick = {
                                val next = when (windUnit) {
                                    "km/h" -> "mph"
                                    "mph" -> "m/s"
                                    else -> "km/h"
                                }
                                onSelectWindUnit(next)
                            }
                        )
                        SoftDivider()
                        SettingsActionRow(
                            icon = Icons.Default.LocationCity,
                            title = "Saved Cities",
                            subtitle = "$savedCitiesCount saved locations",
                            onClick = onOpenSavedCities
                        )
                    }

                    // 3. PERSONALIZATION & ALERTS
                    SettingsGroupCard(title = "EXPERIENCE & ALERTS") {
                        SettingsSwitchRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Weather Animations",
                            subtitle = "3D clay icon motion & background drift",
                            checked = weatherAnimationsEnabled,
                            onCheckedChange = onToggleAnimations
                        )
                        SoftDivider()
                        SettingsSwitchRow(
                            icon = Icons.Default.Notifications,
                            title = "Weather Alerts",
                            subtitle = "Severe conditions & advisory notifications",
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                        SoftDivider()
                        SettingsSwitchRow(
                            icon = Icons.Default.Umbrella,
                            title = "Rain Notifications",
                            subtitle = "Alerts before incoming precipitation",
                            checked = rainNotifications,
                            onCheckedChange = onToggleRainNotifs
                        )
                        SoftDivider()
                        SettingsActionRow(
                            icon = Icons.Default.Refresh,
                            title = "Refresh Interval",
                            subtitle = refreshInterval,
                            onClick = {
                                val next = when (refreshInterval) {
                                    "15m" -> "30m"
                                    "30m" -> "1h"
                                    else -> "15m"
                                }
                                onSelectRefreshInterval(next)
                            }
                        )
                    }

                    // 4. ABOUT GLASS SKY + LIVE GITHUB AUTO-UPDATER
                    SettingsGroupCard(title = "ABOUT GLASS SKY") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                ClayWeatherIcon(
                                    type = ClayIconType.SUN_SHOWER,
                                    size = 44.dp,
                                    animate = false,
                                    showShadow = false
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Glass Sky",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glassColors.textPrimary
                                )
                                Text(
                                    text = "Version v$installedVersion • Weather Forecasts",
                                    fontSize = 12.5.sp,
                                    color = glassColors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Live Check for Updates Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(RoyalPurpleMid.copy(alpha = 0.10f))
                                .clickable(enabled = !isCheckingUpdate) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isCheckingUpdate = true
                                    updateStatusText = "Checking GitHub Releases…"
                                    scope.launch {
                                        val res = GitHubUpdater.checkForUpdates(context)
                                        isCheckingUpdate = false
                                        when (res) {
                                            is UpdateCheckResult.Available -> {
                                                updateStatusText = "Update v${res.info.latestVersion} available!"
                                                availableUpdate = res.info
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                updateStatusText = "You're on the latest version (v${res.currentVersion})"
                                                snackbarHostState.showSnackbar("You're on the latest version")
                                            }
                                            is UpdateCheckResult.Error -> {
                                                updateStatusText = res.message
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RoyalPurpleMid.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        color = RoyalPurpleMid,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = RoyalPurpleMid,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Check for Updates",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = glassColors.textPrimary
                                )
                                Text(
                                    text = updateStatusText,
                                    fontSize = 11.5.sp,
                                    color = glassColors.textMuted
                                )
                            }
                        }
                    }

                    // 5. SLEEK CLICKABLE "ABOUT DEVELOPER" ROW (opens dedicated profile screen)
                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        borderWidth = 0.6.dp,
                        elevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAboutDeveloper)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.dev_profile_aashu),
                                contentDescription = "Aashu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "About Developer",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glassColors.textPrimary
                                )
                                Text(
                                    text = "Aashu • @IconicAashu",
                                    fontSize = 12.5.sp,
                                    color = glassColors.textMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = glassColors.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // 6. DEVELOPER CREDIT FOOTER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Designed & Developed with ❤️ by Aashu",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glassColors.textPrimary.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Glass Sky",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = glassColors.textMuted
                        )
                    }
                }
            }
        }

        availableUpdate?.let { info ->
            UpdateAvailableDialog(
                info = info,
                onDismiss = { availableUpdate = null }
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassColors = LocalGlassColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
private fun ThemePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleEnd))
                else Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.40f))
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else glassColors.textPrimary
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(RoyalPurpleMid.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = glassColors.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = glassColors.textMuted)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = glassColors.textMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(RoyalPurpleMid.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = glassColors.accent, modifier = Modifier.size(19.dp))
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

@Composable
private fun DeveloperLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (glassColors.isDark) 0.12f else 0.56f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(RoyalPurpleMid.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = glassColors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = glassColors.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = glassColors.textMuted,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(RoyalPurpleMid.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = glassColors.accent,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun SoftDivider() {
    HorizontalDivider(
        color = RoyalPurpleMid.copy(alpha = 0.10f),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
