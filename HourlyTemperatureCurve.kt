package com.glasssky.weather.ui.components

import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.data.model.HourlyItem
import com.glasssky.weather.data.model.WeatherConditionMapper
import com.glasssky.weather.ui.theme.*
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive Hourly Temperature Curve Graph:
 * - Clean evenly-spaced 3-hour X-axis labels: 0:00, 3:00, 6:00, 9:00, 12:00, 15:00, 18:00, 21:00
 * - Defaults active glowing dot to the CURRENT local time slot
 * - Ultra-smooth cubic spline curve (zero jagged bumps) with purple-to-transparent vertical wash
 * - Tap or drag to scrub along hours with floating mini glass tooltip + haptic feedback
 */
@Composable
fun HourlyTemperatureCurve(
    hourlyList: List<HourlyItem>,
    isCelsius: Boolean,
    modifier: Modifier = Modifier,
    refreshKey: Any? = Unit
) {
    if (hourlyList.isEmpty()) return

    val glassColors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val targetHours = remember { listOf(0, 3, 6, 9, 12, 15, 18, 21) }

    // Pair each even 3-hour slot with the closest live API HourlyItem
    val slots = remember(hourlyList) {
        val parsed = hourlyList.mapNotNull { item ->
            val hhmm = item.time.substringAfter("T", "")
            val h = if (hhmm.length >= 2) hhmm.substring(0, 2).toIntOrNull() else null
            if (h != null) h to item else null
        }

        targetHours.mapIndexed { idx, targetHour ->
            val best = if (parsed.isNotEmpty()) {
                parsed.minByOrNull { (h, _) ->
                    val diff = abs(h - targetHour)
                    minOf(diff, 24 - diff)
                }?.second
            } else null

            val item = best ?: hourlyList[(idx * hourlyList.size / targetHours.size).coerceIn(0, hourlyList.lastIndex)]
            "$targetHour:00" to item
        }
    }

    // Default active dot to CURRENT local hour rounded to nearest 3-hour slot
    val defaultIndex = remember {
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val currentMin = Calendar.getInstance().get(Calendar.MINUTE)
        val hourFloat = currentHour + currentMin / 60.0
        (hourFloat / 3.0).roundToInt().coerceIn(0, targetHours.lastIndex)
    }

    var selectedIndex by remember(refreshKey) { mutableIntStateOf(defaultIndex) }
    var isScrubbing by remember { mutableStateOf(false) }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }

    // Left-to-right curve draw animation
    val drawProgress = remember(refreshKey, slots) { Animatable(0f) }
    LaunchedEffect(refreshKey, slots) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
        )
    }

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "CurveDotIndex"
    )

    val dotPopScale by animateFloatAsState(
        targetValue = if (drawProgress.value > 0.75f) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 380f),
        label = "DotPop"
    )

    val temps = remember(slots, isCelsius) {
        slots.map { (_, item) ->
            if (isCelsius) item.temperature else item.temperature * 9.0 / 5.0 + 32.0
        }
    }
    val rawMin = temps.minOrNull() ?: 0.0
    val rawMax = temps.maxOrNull() ?: 10.0
    val padRange = ((rawMax - rawMin) * 0.35).coerceAtLeast(2.0)
    val minTemp = rawMin - padRange
    val maxTemp = rawMax + padRange
    val range = (maxTemp - minTemp).coerceAtLeast(1.0)

    val (activeLabel, activeItem) = slots[selectedIndex.coerceIn(0, slots.lastIndex)]
    val activeTemp = temps[selectedIndex.coerceIn(0, slots.lastIndex)].roundToInt()
    val activeCond = WeatherConditionMapper.getCondition(activeItem.weatherCode, activeItem.isDay).description

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                .pointerInput(slots) {
                    detectTapGestures { offset ->
                        if (slots.size > 1 && size.width > 0) {
                            val padX = with(density) { 20.dp.toPx() }
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                            val idx = (frac * (slots.size - 1)).roundToInt().coerceIn(0, slots.lastIndex)
                            if (idx != selectedIndex) {
                                selectedIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            isScrubbing = true
                        }
                    }
                }
                .pointerInput(slots) {
                    detectHorizontalDragGestures(
                        onDragStart = { isScrubbing = true },
                        onDragEnd = { isScrubbing = false },
                        onDragCancel = { isScrubbing = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (slots.size > 1 && size.width > 0) {
                                val padX = with(density) { 20.dp.toPx() }
                                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                                val frac = ((change.position.x - padX) / usableW).coerceIn(0f, 1f)
                                val idx = (frac * (slots.size - 1)).roundToInt().coerceIn(0, slots.lastIndex)
                                if (idx != selectedIndex) {
                                    selectedIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padX = 20.dp.toPx()
                val topY = 34.dp.toPx()
                val bottomY = h - 12.dp.toPx()
                val usableW = (w - padX * 2).coerceAtLeast(1f)
                val usableH = (bottomY - topY).coerceAtLeast(1f)

                val coords = temps.mapIndexed { idx, t ->
                    val x = padX + (idx.toFloat() / (temps.size - 1).coerceAtLeast(1)) * usableW
                    val norm = ((t - minTemp) / range).toFloat()
                    val y = bottomY - norm * usableH
                    Offset(x, y)
                }

                // Gentle smoothed Catmull-Rom / monotone cubic spline (zero jagged bumps)
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[(i - 1).coerceAtLeast(0)]
                        val p1 = coords[i]
                        val p2 = coords[i + 1]
                        val p3 = coords[(i + 2).coerceAtMost(coords.lastIndex)]
                        val cp1x = p1.x + (p2.x - p0.x) / 6f
                        val cp1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(topY - 6f, bottomY + 4f)
                        val cp2x = p2.x - (p3.x - p1.x) / 6f
                        val cp2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(topY - 6f, bottomY + 4f)
                        cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }

                val curveColor = if (glassColors.isDark) Color(0xFFC4B5FD) else RoyalPurpleMid
                val washColor = if (glassColors.isDark) Color(0xFF7C3AED) else RoyalPurpleStart

                clipRect(right = w * drawProgress.value) {
                    // Subtle translucent purple-to-transparent vertical gradient fill beneath curve
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            0.0f to washColor.copy(alpha = if (glassColors.isDark) 0.34f else 0.24f),
                            0.55f to washColor.copy(alpha = if (glassColors.isDark) 0.14f else 0.08f),
                            1.0f to Color.Transparent,
                            startY = topY,
                            endY = h
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = curveColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Interpolated dot position
                val floorIdx = animatedIndex.toInt().coerceIn(0, coords.lastIndex)
                val ceilIdx = (floorIdx + 1).coerceIn(0, coords.lastIndex)
                val frac = (animatedIndex - floorIdx).coerceIn(0f, 1f)
                val dotX = coords[floorIdx].x + (coords[ceilIdx].x - coords[floorIdx].x) * frac
                val dotY = coords[floorIdx].y + (coords[ceilIdx].y - coords[floorIdx].y) * frac

                if (dotPopScale > 0.01f) {
                    drawLine(
                        color = curveColor.copy(alpha = 0.30f),
                        start = Offset(dotX, dotY + 8.dp.toPx()),
                        end = Offset(dotX, h),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(RoyalPurpleStart.copy(alpha = 0.38f), Color.Transparent),
                            center = Offset(dotX, dotY),
                            radius = 16.dp.toPx() * dotPopScale
                        ),
                        radius = 16.dp.toPx() * dotPopScale,
                        center = Offset(dotX, dotY)
                    )

                    drawCircle(
                        color = curveColor,
                        radius = 7.dp.toPx() * dotPopScale,
                        center = Offset(dotX, dotY)
                    )

                    drawCircle(
                        color = Color.White,
                        radius = 3.4.dp.toPx() * dotPopScale,
                        center = Offset(dotX, dotY)
                    )
                }
            }

            // Floating mini glassmorphic tooltip
            androidx.compose.animation.AnimatedVisibility(
                visible = drawProgress.value > 0.85f,
                enter = fadeIn() + scaleIn(initialScale = 0.82f),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val padX = with(density) { 20.dp.toPx() }
                        val usableW = (canvasWidthPx - padX * 2).coerceAtLeast(1f)
                        val dotX = padX + (animatedIndex / (slots.size - 1).coerceAtLeast(1)) * usableW
                        val tipHalfW = with(density) { 44.dp.toPx() }
                        val clampedX = (dotX - tipHalfW).coerceIn(
                            with(density) { 8.dp.toPx() },
                            (canvasWidthPx - tipHalfW * 2 - with(density) { 8.dp.toPx() }).coerceAtLeast(8f)
                        )
                        IntOffset(clampedX.roundToInt(), with(density) { 0.dp.toPx() }.roundToInt())
                    }
            ) {
                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(12.dp),
                            ambientColor = RoyalPurpleMid.copy(alpha = 0.16f),
                            spotColor = RoyalPurpleMid.copy(alpha = 0.16f)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (glassColors.isDark) Color(0xCC2A1B54)
                            else Color.White.copy(alpha = 0.80f)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$activeTemp° • ${if (isScrubbing) activeCond else activeLabel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (glassColors.isDark) Color.White else DeepIndigo,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Clean evenly spaced 3-hour X-axis time labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            slots.forEachIndexed { idx, (label, _) ->
                val isActive = idx == selectedIndex
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isActive && glassColors.isDark -> Color.White
                        isActive -> RoyalPurpleMid
                        glassColors.isDark -> Color(0xFFC4B5FD).copy(alpha = 0.70f)
                        else -> MutedLavenderSlate
                    },
                    maxLines = 1
                )
            }
        }
    }
}
