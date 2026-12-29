package com.seedwall.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.seedwall.app.domain.model.ThemeMode

/**
 * Tactile Matte Layered Surface tokens — ZERO frosted glass or translucent panels.
 */
@Immutable
data class MattePalette(
    val bgCanvas: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val borderHairline: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val statusActive: Color,
    val statusWarning: Color,
    val statusError: Color,
    val statusInfo: Color,
    val isDark: Boolean
)

val LightMattePalette = MattePalette(
    bgCanvas = Color(0xFFF4F2EE),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFAF9F7),
    borderHairline = Color(0xFFE4E0D8),
    inkPrimary = Color(0xFF161513),
    inkSecondary = Color(0xFF6A655D),
    accentPrimary = Color(0xFF161513),
    onAccentPrimary = Color(0xFFFFFFFF),
    statusActive = Color(0xFF1F7A4D),
    statusWarning = Color(0xFFB4690E),
    statusError = Color(0xFFC23B2B),
    statusInfo = Color(0xFF2D5E8C),
    isDark = false
)

val DarkMattePalette = MattePalette(
    bgCanvas = Color(0xFF111110),
    surfaceCard = Color(0xFF1B1B19),
    surfaceElevated = Color(0xFF232320),
    borderHairline = Color(0xFF2C2B28),
    inkPrimary = Color(0xFFF2EFEA),
    inkSecondary = Color(0xFF9E9990),
    accentPrimary = Color(0xFFF2EFEA),
    onAccentPrimary = Color(0xFF111110),
    statusActive = Color(0xFF43B57B),
    statusWarning = Color(0xFFE59F3E),
    statusError = Color(0xFFE86B5D),
    statusInfo = Color(0xFF6FA6D6),
    isDark = true
)

val LocalMattePalette = compositionLocalOf { LightMattePalette }

private val SeedWallTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
)

@Composable
fun SeedWallTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val matte = if (isDark) DarkMattePalette else LightMattePalette
    val colorScheme = if (isDark) {
        darkColorScheme(
            background = matte.bgCanvas,
            surface = matte.surfaceCard,
            onBackground = matte.inkPrimary,
            onSurface = matte.inkPrimary,
            primary = matte.accentPrimary,
            onPrimary = matte.onAccentPrimary,
            outline = matte.borderHairline
        )
    } else {
        lightColorScheme(
            background = matte.bgCanvas,
            surface = matte.surfaceCard,
            onBackground = matte.inkPrimary,
            onSurface = matte.inkPrimary,
            primary = matte.accentPrimary,
            onPrimary = matte.onAccentPrimary,
            outline = matte.borderHairline
        )
    }

    CompositionLocalProvider(LocalMattePalette provides matte) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SeedWallTypography,
            content = content
        )
    }
}
