package com.glasssky.weather.ui.screens.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasssky.weather.BuildConfig
import com.glasssky.weather.data.model.WeatherLocation
import com.glasssky.weather.ui.components.GlassCard
import com.glasssky.weather.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.*

private const val TAG = "GlassSkyRadar"

enum class RadarLayerMode(val label: String) {
    PRECIPITATION("Precipitation"),
    CLOUDS("Clouds"),
    STORM("Storm")
}

@Serializable
data class RainViewerResponse(
    val host: String = "https://tilecache.rainviewer.com",
    val radar: RainViewerRadar = RainViewerRadar(),
    val satellite: RainViewerSatellite = RainViewerSatellite()
)

@Serializable
data class RainViewerRadar(
    val past: List<RainViewerFrame> = emptyList(),
    val nowcast: List<RainViewerFrame> = emptyList()
)

@Serializable
data class RainViewerSatellite(
    val infrared: List<RainViewerFrame> = emptyList()
)

@Serializable
data class RainViewerFrame(
    val time: Long,
    val path: String
)

private val radarHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

private val radarJson = Json { ignoreUnknownKeys = true; isLenient = true }
private val bitmapCache = LinkedHashMap<String, Bitmap>(160, 0.75f, true)
private val tileSemaphore = Semaphore(10)

private suspend fun fetchBitmap(url: String, maxRetries: Int = 2): Bitmap? =
    withContext(Dispatchers.IO) {
        synchronized(bitmapCache) {
            bitmapCache[url]?.let { return@withContext it }
        }
        tileSemaphore.withPermit {
            synchronized(bitmapCache) {
                bitmapCache[url]?.let { return@withPermit it }
            }
            var attempt = 0
            while (attempt <= maxRetries) {
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "GlassSky-Weather/2.0.0")
                        .build()
                    radarHttpClient.newCall(req).execute().use { res ->
                        if (!res.isSuccessful) {
                            Log.w(TAG, "Tile HTTP ${res.code}: $url")
                            if (res.code == 404 || res.code == 401 || res.code == 403) {
                                return@withPermit null
                            }
                        } else {
                            val bytes = res.body?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (bmp != null) {
                                    synchronized(bitmapCache) {
                                        if (bitmapCache.size > 160) {
                                            val firstKey = bitmapCache.keys.firstOrNull()
                                            if (firstKey != null) bitmapCache.remove(firstKey)
                                        }
                                        bitmapCache[url] = bmp
                                    }
                                    return@withPermit bmp
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Tile error (attempt $attempt): ${e.message}")
                }
                attempt++
                if (attempt <= maxRetries) delay(250L * attempt)
            }
            null
        }
    }

private fun latToTileY(lat: Double, zoom: Int): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
    val n = (1 shl zoom).toDouble()
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
}

private fun lonToTileX(lon: Double, zoom: Int): Double {
    val n = (1 shl zoom).toDouble()
    return (lon + 180.0) / 360.0 * n
}

private fun tileXToLon(x: Double, zoom: Int): Double = x / (1 shl zoom) * 360.0 - 180.0
private fun tileYToLat(y: Double, zoom: Int): Double {
    val n = PI - 2.0 * PI * y / (1 shl zoom)
    return Math.toDegrees(atan(sinh(n)))
}

private fun buildOverlayTileUrl(
    radarHost: String,
    frame: RainViewerFrame,
    mode: RadarLayerMode,
    nativeZoom: Int,
    tx: Int,
    ty: Int
): String {
    return when (mode) {
        RadarLayerMode.PRECIPITATION ->
            "$radarHost${frame.path}/256/$nativeZoom/$tx/$ty/2/1_1.png"
        RadarLayerMode.CLOUDS ->
            "$radarHost${frame.path}/256/$nativeZoom/$tx/$ty/0/0_0.png"
        RadarLayerMode.STORM ->
            "$radarHost${frame.path}/256/$nativeZoom/$tx/$ty/6/1_1.png"
    }
}

@Composable
fun WeatherMapScreen(
    location: WeatherLocation?,
    currentTemp: Double,
    isCelsius: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current

    val homeLat = location?.latitude ?: 0.0
    val homeLon = location?.longitude ?: 0.0

    var centerLat by remember(homeLat) { mutableDoubleStateOf(homeLat) }
    var centerLon by remember(homeLon) { mutableDoubleStateOf(homeLon) }
    var zoomLevel by remember { mutableIntStateOf(6) }
    var layerMode by remember { mutableStateOf(RadarLayerMode.PRECIPITATION) }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    var radarHost by remember { mutableStateOf("https://tilecache.rainviewer.com") }
    var radarFrames by remember { mutableStateOf<List<RainViewerFrame>>(emptyList()) }
    var satelliteFrames by remember { mutableStateOf<List<RainViewerFrame>>(emptyList()) }
    var pastCount by remember { mutableIntStateOf(0) }
    var frameIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var isLoadingFrames by remember { mutableStateOf(true) }

    val tileBitmaps = remember { mutableStateMapOf<String, Bitmap>() }

    val basemapPath = if (glassColors.isDark) "dark_all" else "rastertiles/voyager"
    val cartoKeyParam = remember {
        val k = BuildConfig.CARTO_API_KEY.replace("\\s".toRegex(), "")
        if (k.isNotEmpty()) "?key=$k" else ""
    }

    // Clear stale cache once when key/basemap changes
    LaunchedEffect(cartoKeyParam) {
        synchronized(bitmapCache) { bitmapCache.clear() }
        tileBitmaps.clear()
    }

    // Fetch live RainViewer radar + infrared satellite cloud frames
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url("https://api.rainviewer.com/public/weather-maps.json")
                    .header("User-Agent", "GlassSky-Weather/2.0.0")
                    .build()
                radarHttpClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        val parsed = radarJson.decodeFromString<RainViewerResponse>(res.body?.string().orEmpty())
                        val rFrames = parsed.radar.past + parsed.radar.nowcast
                        val sFrames = parsed.satellite.infrared
                        withContext(Dispatchers.Main) {
                            radarHost = parsed.host
                            radarFrames = rFrames
                            satelliteFrames = sFrames
                            pastCount = parsed.radar.past.size
                            frameIndex = parsed.radar.past.lastIndex.coerceAtLeast(0)
                            isLoadingFrames = false
                        }
                    } else {
                        withContext(Dispatchers.Main) { isLoadingFrames = false }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "RainViewer metadata error: ${e.message}")
                withContext(Dispatchers.Main) { isLoadingFrames = false }
            }
        }
    }

    val activeFrames = remember(layerMode, radarFrames, satelliteFrames) {
        if (layerMode == RadarLayerMode.CLOUDS) satelliteFrames else radarFrames
    }

    LaunchedEffect(layerMode, activeFrames) {
        if (activeFrames.isNotEmpty()) {
            frameIndex = if (layerMode == RadarLayerMode.CLOUDS) {
                activeFrames.lastIndex
            } else {
                (pastCount - 1).coerceIn(0, activeFrames.lastIndex)
            }
        }
    }

    // Playback animation loop
    LaunchedEffect(isPlaying, activeFrames) {
        if (isPlaying && activeFrames.isNotEmpty()) {
            while (true) {
                delay(900)
                frameIndex = (frameIndex + 1) % activeFrames.size
            }
        }
    }

    val activeFrame = activeFrames.getOrNull(frameIndex)
    val maxTile = (1 shl zoomLevel) - 1
    val centerTx = lonToTileX(centerLon, zoomLevel)
    val centerTy = latToTileY(centerLat, zoomLevel)

    // Compute exact tile size & full viewport tile bounds so ZERO blank edges ever appear
    val tileSizePx = remember(viewportSize.width) {
        if (viewportSize.width <= 0) 384f
        else (viewportSize.width / 3.2f).coerceIn(256f, 480f)
    }

    val minTileX = remember(centerTx, viewportSize.width, tileSizePx) {
        val halfTiles = (viewportSize.width / 2f) / tileSizePx
        floor(centerTx - halfTiles).toInt().coerceAtLeast(0)
    }
    val maxTileX = remember(centerTx, viewportSize.width, tileSizePx, maxTile) {
        val halfTiles = (viewportSize.width / 2f) / tileSizePx
        ceil(centerTx + halfTiles).toInt().coerceAtMost(maxTile)
    }
    val minTileY = remember(centerTy, viewportSize.height, tileSizePx) {
        val halfTiles = (viewportSize.height / 2f) / tileSizePx
        floor(centerTy - halfTiles).toInt().coerceAtLeast(0)
    }
    val maxTileY = remember(centerTy, viewportSize.height, tileSizePx, maxTile) {
        val halfTiles = (viewportSize.height / 2f) / tileSizePx
        ceil(centerTy + halfTiles).toInt().coerceAtMost(maxTile)
    }

    // 1. CONCURRENT BASEMAP TILE LOADER — Completely decoupled from radar playback frame!
    // Never cancelled by animation ticks, fills 100% of screen left-to-right & top-to-bottom instantaneously.
    LaunchedEffect(minTileX, maxTileX, minTileY, maxTileY, zoomLevel, basemapPath, cartoKeyParam) {
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect
        for (tx in minTileX..maxTileX) {
            for (dy in minTileY..maxTileY) {
                val baseUrl = "https://basemaps.cartocdn.com/$basemapPath/$zoomLevel/$tx/$dy.png$cartoKeyParam"
                if (!tileBitmaps.containsKey(baseUrl)) {
                    launch {
                        fetchBitmap(baseUrl)?.let { bmp ->
                            tileBitmaps[baseUrl] = bmp
                        }
                    }
                }
            }
        }
    }

    // 2. CONCURRENT RAINVIEWER OVERLAY TILE LOADER (maxNativeZoom = 7 with overzoom fallback)
    LaunchedEffect(minTileX, maxTileX, minTileY, maxTileY, zoomLevel, activeFrame, layerMode) {
        val frame = activeFrame ?: return@LaunchedEffect
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect
        val nativeZoom = minOf(zoomLevel, 7)
        val zoomShift = (zoomLevel - nativeZoom).coerceAtLeast(0)
        val seen = HashSet<String>()

        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                val ntx = tx shr zoomShift
                val nty = ty shr zoomShift
                val overlayUrl = buildOverlayTileUrl(radarHost, frame, layerMode, nativeZoom, ntx, nty)
                if (seen.add(overlayUrl) && !tileBitmaps.containsKey(overlayUrl)) {
                    launch {
                        fetchBitmap(overlayUrl)?.let { bmp ->
                            tileBitmaps[overlayUrl] = bmp
                        }
                    }
                }
            }
        }
    }

    val displayTemp = if (isCelsius) currentTemp.roundToInt() else (currentTemp * 9.0 / 5.0 + 32.0).roundToInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (glassColors.isDark) DarkVioletBgTop else LavenderCanvasSoft)
            .onSizeChanged { viewportSize = it }
    ) {
        // Full-Screen Interactive Tile Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoomLevel, tileSizePx) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newTx = (lonToTileX(centerLon, zoomLevel) - pan.x / tileSizePx)
                        val newTy = (latToTileY(centerLat, zoomLevel) - pan.y / tileSizePx)
                        centerLon = tileXToLon(newTx, zoomLevel).coerceIn(-179.0, 179.0)
                        centerLat = tileYToLat(newTy, zoomLevel).coerceIn(-80.0, 80.0)
                        if (zoom > 1.25f && zoomLevel < 10) zoomLevel++
                        else if (zoom < 0.78f && zoomLevel > 3) zoomLevel--
                    }
                }
        ) {
            val halfW = size.width / 2f
            val halfH = size.height / 2f
            val drawTilePx = tileSizePx.roundToInt()
            val nativeZoom = minOf(zoomLevel, 7)
            val zoomShift = (zoomLevel - nativeZoom).coerceAtLeast(0)
            val subCount = 1 shl zoomShift

            for (tx in minTileX..maxTileX) {
                for (ty in minTileY..maxTileY) {
                    val left = (halfW + (tx - centerTx) * tileSizePx).roundToInt()
                    val top = (halfH + (ty - centerTy) * tileSizePx).roundToInt()

                    // Basemap Carto Tile (full viewport coverage)
                    val baseUrl = "https://basemaps.cartocdn.com/$basemapPath/$zoomLevel/$tx/$ty.png$cartoKeyParam"
                    tileBitmaps[baseUrl]?.let { bmp ->
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(left, top),
                            dstSize = IntSize(drawTilePx + 1, drawTilePx + 1)
                        )
                    }

                    // RainViewer Overlay Tile (with overzoom sub-quadrant cropping when zoom > 7)
                    if (activeFrame != null) {
                        val ntx = tx shr zoomShift
                        val nty = ty shr zoomShift
                        val overlayUrl = buildOverlayTileUrl(radarHost, activeFrame, layerMode, nativeZoom, ntx, nty)
                        tileBitmaps[overlayUrl]?.let { bmp ->
                            val subX = tx and (subCount - 1)
                            val subY = ty and (subCount - 1)
                            val srcW = (bmp.width / subCount).coerceAtLeast(1)
                            val srcH = (bmp.height / subCount).coerceAtLeast(1)
                            drawImage(
                                image = bmp.asImageBitmap(),
                                srcOffset = IntOffset(subX * srcW, subY * srcH),
                                srcSize = IntSize(srcW, srcH),
                                dstOffset = IntOffset(left, top),
                                dstSize = IntSize(drawTilePx + 1, drawTilePx + 1),
                                alpha = if (layerMode == RadarLayerMode.CLOUDS) 0.62f else 0.72f
                            )
                        }
                    }
                }
            }

            // Glowing purple location pin centered on user's city
            val pinX = halfW + ((lonToTileX(homeLon, zoomLevel) - centerTx) * tileSizePx).toFloat()
            val pinY = halfH + ((latToTileY(homeLat, zoomLevel) - centerTy) * tileSizePx).toFloat()

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(RoyalPurpleStart.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(pinX, pinY),
                    radius = 28.dp.toPx()
                ),
                radius = 28.dp.toPx(),
                center = Offset(pinX, pinY)
            )
            drawCircle(color = RoyalPurpleMid, radius = 9.dp.toPx(), center = Offset(pinX, pinY))
            drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(pinX, pinY))
        }

        // Top Floating Glass Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                borderWidth = 0.8.dp,
                elevation = 12.dp,
                customBackground = if (glassColors.isDark) Color(0xDF161029) else Color(0xE8F6F3FF),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = glassColors.iconTint
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Weather Radar",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary
                        )
                        Text(
                            text = "${location?.name ?: "Map"} • $displayTemp°",
                            fontSize = 12.sp,
                            color = glassColors.textMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            centerLat = homeLat
                            centerLon = homeLon
                            zoomLevel = 6
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Recenter",
                            tint = glassColors.accent
                        )
                    }
                }
            }

            // Layer Switcher Pills (Precipitation / Clouds Satellite / Storm)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RadarLayerMode.entries.forEach { mode ->
                    RadarSchemePill(mode.label, layerMode == mode) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        layerMode = mode
                    }
                }
            }
        }

        // Bottom Floating Playback Controller & Legend
        GlassCard(
            shape = RoundedCornerShape(26.dp),
            borderWidth = 0.8.dp,
            elevation = 16.dp,
            customBackground = if (glassColors.isDark) Color(0xDF161029) else Color(0xEBF6F3FF),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val timeLabel = remember(activeFrame, frameIndex, pastCount, layerMode, isLoadingFrames) {
                    if (activeFrame == null) {
                        if (isLoadingFrames) "Loading live ${layerMode.label.lowercase()}…"
                        else "${layerMode.label} offline"
                    } else {
                        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(activeFrame.time * 1000L))
                        val tag = when {
                            layerMode == RadarLayerMode.CLOUDS -> "Satellite"
                            frameIndex == pastCount - 1 -> "Live"
                            frameIndex >= pastCount -> "Forecast"
                            else -> "Past"
                        }
                        "$fmt • $tag"
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(8.dp, CircleShape, ambientColor = RoyalPurpleMid.copy(0.35f))
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(RoyalPurpleStart, RoyalPurpleEnd)))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isPlaying = !isPlaying
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = glassColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        RadarTimelineSlider(
                            value = if (activeFrames.size > 1) frameIndex.toFloat() / activeFrames.lastIndex.toFloat() else 0f,
                            enabled = activeFrames.size > 1,
                            onValueChange = { frac ->
                                isPlaying = false
                                frameIndex = (frac * activeFrames.lastIndex).roundToInt().coerceIn(0, activeFrames.lastIndex.coerceAtLeast(0))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Intensity Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (layerMode == RadarLayerMode.CLOUDS) "Thin" else "Light",
                        fontSize = 10.5.sp,
                        color = glassColors.textMuted,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    if (layerMode == RadarLayerMode.CLOUDS) {
                                        listOf(
                                            Color(0xFF94A3B8),
                                            Color(0xFFCBD5E1),
                                            Color(0xFFFFFFFF),
                                            Color(0xFF93C5FD)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFF60A5FA),
                                            Color(0xFF22C55E),
                                            Color(0xFFFACC15),
                                            Color(0xFFEF4444),
                                            Color(0xFFA855F7)
                                        )
                                    }
                                )
                            )
                    )
                    Text(
                        if (layerMode == RadarLayerMode.CLOUDS) "Dense" else "Storm",
                        fontSize = 10.5.sp,
                        color = glassColors.textMuted,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun RadarTimelineSlider(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassColors = LocalGlassColors.current
    val clamped = value.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(frac)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(frac)
                }
            }
    ) {
        val trackH = 6.dp.toPx()
        val thumbR = 8.5.dp.toPx()
        val usableW = (size.width - thumbR * 2).coerceAtLeast(1f)
        val centerY = size.height / 2f
        val thumbX = thumbR + clamped * usableW

        drawRoundRect(
            color = glassColors.accent.copy(alpha = 0.22f),
            topLeft = Offset(thumbR, centerY - trackH / 2f),
            size = Size(usableW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
        )

        if (clamped > 0.005f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleMid)),
                topLeft = Offset(thumbR, centerY - trackH / 2f),
                size = Size((thumbX - thumbR).coerceAtLeast(trackH), trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
        }

        drawCircle(
            color = RoyalPurpleMid.copy(alpha = 0.25f),
            radius = thumbR * 1.45f,
            center = Offset(thumbX, centerY)
        )
        drawCircle(
            color = RoyalPurpleMid,
            radius = thumbR,
            center = Offset(thumbX, centerY)
        )
        drawCircle(
            color = Color.White,
            radius = thumbR * 0.45f,
            center = Offset(thumbX, centerY)
        )
    }
}

@Composable
private fun RadarSchemePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glassColors = LocalGlassColors.current
    Box(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = RoyalPurpleMid.copy(0.16f))
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(RoyalPurpleStart, RoyalPurpleEnd))
                else Brush.horizontalGradient(
                    if (glassColors.isDark) listOf(Color(0xDD1E1538), Color(0xDD1E1538))
                    else listOf(Color.White.copy(0.86f), Color.White.copy(0.76f))
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else glassColors.textPrimary
        )
    }
}
