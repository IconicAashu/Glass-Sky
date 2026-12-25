package com.glasssky.weather.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.glasssky.weather.data.repository.ThemeMode

@Immutable
data class GlassThemeColors(
    val cardBackground: Color,
    val cardBorderTop: Color,
    val cardBorderBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val iconTint: Color,
    val accent: Color,
    val isDark: Boolean
)

val LocalGlassColors = staticCompositionLocalOf {
    GlassThemeColors(
        cardBackground = FrostedWhiteMid,
        cardBorderTop = Color.White.copy(alpha = 0.85f),
        cardBorderBottom = Color.White.copy(alpha = 0.50f),
        textPrimary = DeepIndigo,
        textSecondary = ConditionIndigo,
        textMuted = CardLowLavender,
        iconTint = MenuPurple,
        accent = RoyalPurpleMid,
        isDark = false
    )
}

private val LightLavenderColorScheme = lightColorScheme(
    primary = RoyalPurpleMid,
    secondary = LavenderPeriwinkle,
    tertiary = ClaySunWarm,
    background = LavenderCanvasSoft,
    surface = FrostedWhiteStrong,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = DeepIndigo,
    onSurface = DeepIndigo
)

private val DarkLavenderColorScheme = darkColorScheme(
    primary = RoyalPurpleStart,
    secondary = LavenderCanvasMid,
    tertiary = ClaySunGold,
    background = DarkVioletBgTop,
    surface = DarkVioletCard,
    onPrimary = Color.White,
    onSecondary = DeepIndigo,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun GlassSkyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemInDark
    }

    val animatedCardBg by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.48f),
        animationSpec = tween(420),
        label = "GlassCardBg"
    )
    val animatedBorderTop by animateColorAsState(
        targetValue = if (isDark) Color(0xFFC4B5FD).copy(alpha = 0.20f) else Color.White.copy(alpha = 0.65f),
        animationSpec = tween(420),
        label = "GlassBorderTop"
    )
    val animatedBorderBottom by animateColorAsState(
        targetValue = if (isDark) Color(0xFFC4B5FD).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.25f),
        animationSpec = tween(420),
        label = "GlassBorderBottom"
    )
    val animatedTextPrimary by animateColorAsState(
        targetValue = if (isDark) DarkTextPrimary else DeepIndigo,
        animationSpec = tween(420),
        label = "GlassTextPrimary"
    )
    val animatedTextSecondary by animateColorAsState(
        targetValue = if (isDark) DarkTextSecondary else ConditionIndigo,
        animationSpec = tween(420),
        label = "GlassTextSecondary"
    )
    val animatedTextMuted by animateColorAsState(
        targetValue = if (isDark) DarkTextSecondary.copy(alpha = 0.78f) else CardLowLavender,
        animationSpec = tween(420),
        label = "GlassTextMuted"
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (isDark) DarkAccentStart else MenuPurple,
        animationSpec = tween(420),
        label = "GlassIconTint"
    )

    val glassThemeColors = GlassThemeColors(
        cardBackground = animatedCardBg,
        cardBorderTop = animatedBorderTop,
        cardBorderBottom = animatedBorderBottom,
        textPrimary = animatedTextPrimary,
        textSecondary = animatedTextSecondary,
        textMuted = animatedTextMuted,
        iconTint = animatedIconTint,
        accent = if (isDark) Color(0xFFA78BFA) else RoyalPurpleMid,
        isDark = isDark
    )

    val colorScheme = if (isDark) DarkLavenderColorScheme else LightLavenderColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.let {
                it.statusBarColor = Color.Transparent.toArgb()
                it.navigationBarColor = Color.Transparent.toArgb()
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    it.isStatusBarContrastEnforced = false
                    it.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(it, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalGlassColors provides glassThemeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
