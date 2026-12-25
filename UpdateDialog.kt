package com.glasssky.weather.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.glasssky.weather.data.updater.GitHubUpdater
import com.glasssky.weather.data.updater.UpdateInfo
import com.glasssky.weather.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var progressPct by remember { mutableIntStateOf(0) }
    var downloadedMb by remember { mutableFloatStateOf(0f) }
    var totalMb by remember { mutableFloatStateOf(0f) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val animProgress by animateFloatAsState(
        targetValue = (progressPct / 100f).coerceIn(0f, 1f),
        label = "UpdateDownloadProg"
    )

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = RoyalPurpleMid.copy(alpha = 0.30f),
                    spotColor = RoyalPurpleMid.copy(alpha = 0.32f)
                )
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF9F7FF), Color(0xFFEBE4FF))
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Sparkle update badge
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .shadow(10.dp, CircleShape, ambientColor = RoyalPurpleMid.copy(0.35f))
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(RoyalPurpleStart, RoyalPurpleEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "New Update Available",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepIndigo
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Version pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalPurpleMid.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "v${info.currentVersion}  →  v${info.latestVersion}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalPurpleMid
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Formatted release notes box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 160.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.62f))
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = info.releaseNotes,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = ConditionIndigo
                    )
                }

                if (statusError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusError!!,
                        fontSize = 12.sp,
                        color = Color(0xFFDC2626),
                        textAlign = TextAlign.Center
                    )
                }

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        color = RoyalPurpleMid,
                        trackColor = RoyalPurpleMid.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (totalMb > 0f) {
                            String.format(
                                Locale.getDefault(),
                                "Downloading… %d%%  (%.1f / %.1f MB)",
                                progressPct, downloadedMb, totalMb
                            )
                        } else {
                            String.format(
                                Locale.getDefault(),
                                "Downloading… %.1f MB",
                                downloadedMb
                            )
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MutedLavenderSlate
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Later button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                            .clickable(enabled = !isDownloading) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Later",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CardDayIndigo
                        )
                    }

                    // Update Now button
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = RoyalPurpleDeep.copy(0.40f)
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleDeep))
                            )
                            .clickable(enabled = !isDownloading) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val url = info.apkDownloadUrl
                                if (url.isNullOrBlank()) {
                                    GitHubUpdater.openReleaseInBrowser(context, info.htmlUrl)
                                    onDismiss()
                                } else {
                                    isDownloading = true
                                    statusError = null
                                    scope.launch {
                                        val res = GitHubUpdater.downloadApk(
                                            context = context,
                                            downloadUrl = url,
                                            fileName = info.apkFileName ?: "GlassSky-${info.latestVersion}.apk"
                                        ) { pct, dl, total ->
                                            progressPct = pct
                                            downloadedMb = dl
                                            totalMb = total
                                        }
                                        isDownloading = false
                                        res.fold(
                                            onSuccess = { file ->
                                                try {
                                                    GitHubUpdater.installApk(context, file)
                                                    onDismiss()
                                                } catch (e: Exception) {
                                                    GitHubUpdater.openReleaseInBrowser(context, info.htmlUrl)
                                                    onDismiss()
                                                }
                                            },
                                            onFailure = {
                                                statusError = "Direct download failed. Opening release page…"
                                                GitHubUpdater.openReleaseInBrowser(context, info.htmlUrl)
                                            }
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDownloading) "Updating…" else "Update Now",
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
