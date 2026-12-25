package com.glasssky.weather.ui.screens.developer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.glasssky.weather.ui.components.AtmosphericBackground
import com.glasssky.weather.ui.components.GlassCard
import com.glasssky.weather.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AboutDeveloperScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val glassColors = LocalGlassColors.current

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            scope.launch { snackbarHostState.showSnackbar("No app available to open link") }
        }
    }

    fun copyUpi() {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("UPI ID", "iconic-aashu@ybl"))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch { snackbarHostState.showSnackbar("UPI ID copied to clipboard") }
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
                            .background(if (glassColors.isDark) Color(0xE6251946) else Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            color = glassColors.textPrimary,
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
                    Text(
                        text = "About Developer",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = glassColors.textPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 36.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Hero Profile Header with large circular photo & soft lavender glow ring
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = CircleShape,
                                ambientColor = RoyalPurpleMid.copy(alpha = 0.45f),
                                spotColor = RoyalPurpleStart.copy(alpha = 0.48f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(RoyalPurpleStart, LavenderCanvasMid, RoyalPurpleMid)
                                )
                            )
                            .padding(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.dev_profile_aashu),
                            contentDescription = "Aashu Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Aashu",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = glassColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(glassColors.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "@IconicAashu",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = glassColors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Developer & Creator of Glass Sky",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = glassColors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Section Title
                    Text(
                        text = "CONNECT & SOCIALS",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = glassColors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, bottom = 10.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        SocialLinkGlassCard(
                            icon = Icons.Default.Code,
                            title = "GitHub Profile",
                            subtitle = "@IconicAashu • github.com/IconicAashu",
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            onClick = { openUrl("https://github.com/IconicAashu") }
                        )
                        SocialLinkGlassCard(
                            icon = Icons.Default.FolderOpen,
                            title = "Project Repository",
                            subtitle = "github.com/IconicAashu/Glass-Sky",
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            onClick = { openUrl("https://github.com/IconicAashu/Glass-Sky") }
                        )
                        SocialLinkGlassCard(
                            icon = Icons.Default.Email,
                            title = "Email",
                            subtitle = "aashu@hilmail.co",
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            onClick = { openUrl("mailto:aashu@hilmail.co") }
                        )
                        SocialLinkGlassCard(
                            icon = Icons.AutoMirrored.Filled.Send,
                            title = "Telegram Community",
                            subtitle = "t.me/VCDevlopement",
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            onClick = { openUrl("https://t.me/VCDevlopement") }
                        )
                        SocialLinkGlassCard(
                            icon = Icons.Default.Favorite,
                            title = "Support UPI",
                            subtitle = "iconic-aashu@ybl • Tap to copy",
                            trailingIcon = Icons.Default.ContentCopy,
                            onClick = { copyUpi() }
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = "Designed & Developed with ❤️ by Aashu",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = glassColors.textPrimary.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Glass Sky v2.0.0",
                        fontSize = 11.5.sp,
                        color = glassColors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialLinkGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        borderWidth = 0.6.dp,
        elevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glassColors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = glassColors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = glassColors.textPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = glassColors.textMuted,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(glassColors.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = glassColors.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
