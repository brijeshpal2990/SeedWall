package com.seedwall.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.seedwall.app.domain.model.M3ePaletteTheme
import com.seedwall.app.domain.model.ThemeMode

/**
 * Material 3 Expressive tactile matte surface tokens — ZERO frosted glass or banding artifacts.
 * Supports Android 12+ Dynamic Wallpaper Colors plus 5 curated light/dark palettes.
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
    val accentContainer: Color,
    val onAccentContainer: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val statusActive: Color,
    val statusWarning: Color,
    val statusError: Color,
    val statusInfo: Color,
    val isDark: Boolean
)

val ClayLightPalette = MattePalette(
    bgCanvas = Color(0xFFFAF6F1),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF2ECE4),
    borderHairline = Color(0xFFDDD1C5),
    inkPrimary = Color(0xFF1C1612),
    inkSecondary = Color(0xFF6A5F56),
    accentPrimary = Color(0xFFA64B2A),
    onAccentPrimary = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFFFDCC9),
    onAccentContainer = Color(0xFF381002),
    glowPrimary = Color(0xFFE87442),
    glowSecondary = Color(0xFFF4B942),
    statusActive = Color(0xFF1B7548),
    statusWarning = Color(0xFFA85F0A),
    statusError = Color(0xFFC23B2B),
    statusInfo = Color(0xFF2D5E8C),
    isDark = false
)

val ClayDarkPalette = MattePalette(
    bgCanvas = Color(0xFF14110F),
    surfaceCard = Color(0xFF1F1A17),
    surfaceElevated = Color(0xFF2A231F),
    borderHairline = Color(0xFF3A302A),
    inkPrimary = Color(0xFFF6EFE8),
    inkSecondary = Color(0xFFAA9B90),
    accentPrimary = Color(0xFFFFB596),
    onAccentPrimary = Color(0xFF4D1A06),
    accentContainer = Color(0xFF6E2C12),
    onAccentContainer = Color(0xFFFFDCC9),
    glowPrimary = Color(0xFFE87A4A),
    glowSecondary = Color(0xFFF5C451),
    statusActive = Color(0xFF46B97E),
    statusWarning = Color(0xFFE59F3E),
    statusError = Color(0xFFE86B5D),
    statusInfo = Color(0xFF6FA6D6),
    isDark = true
)

val SageLightPalette = ClayLightPalette.copy(
    bgCanvas = Color(0xFFF5F9F4),
    surfaceElevated = Color(0xFFEBF2E9),
    borderHairline = Color(0xFFCBD8C7),
    inkPrimary = Color(0xFF131C14),
    inkSecondary = Color(0xFF566458),
    accentPrimary = Color(0xFF2F6B3E),
    accentContainer = Color(0xFFB9F0C0),
    onAccentContainer = Color(0xFF06210D),
    glowPrimary = Color(0xFF38A357),
    glowSecondary = Color(0xFF8FD975)
)

val SageDarkPalette = ClayDarkPalette.copy(
    bgCanvas = Color(0xFF0F1611),
    surfaceCard = Color(0xFF172119),
    surfaceElevated = Color(0xFF212D24),
    borderHairline = Color(0xFF2E3D31),
    inkPrimary = Color(0xFFEBF4EC),
    inkSecondary = Color(0xFF96AA99),
    accentPrimary = Color(0xFF97D7A2),
    onAccentPrimary = Color(0xFF073816),
    accentContainer = Color(0xFF1E522B),
    onAccentContainer = Color(0xFFB9F0C0),
    glowPrimary = Color(0xFF46B97E),
    glowSecondary = Color(0xFFA0E689)
)

val IndigoDarkPalette = ClayDarkPalette.copy(
    bgCanvas = Color(0xFF0D0F18),
    surfaceCard = Color(0xFF161A27),
    surfaceElevated = Color(0xFF20263A),
    borderHairline = Color(0xFF313850),
    inkPrimary = Color(0xFFEEF0FA),
    inkSecondary = Color(0xFF98A1BE),
    accentPrimary = Color(0xFFB5C6FF),
    onAccentPrimary = Color(0xFF0F1F56),
    accentContainer = Color(0xFF2B3D78),
    onAccentContainer = Color(0xFFDCE4FF),
    glowPrimary = Color(0xFF7EA3FF),
    glowSecondary = Color(0xFFC084FC)
)

val PlumDarkPalette = ClayDarkPalette.copy(
    bgCanvas = Color(0xFF151016),
    surfaceCard = Color(0xFF211923),
    surfaceElevated = Color(0xFF2D2330),
    borderHairline = Color(0xFF443849),
    inkPrimary = Color(0xFFF5EDF6),
    inkSecondary = Color(0xFFAD9EB1),
    accentPrimary = Color(0xFFECB6E9),
    onAccentPrimary = Color(0xFF461E47),
    accentContainer = Color(0xFF633463),
    onAccentContainer = Color(0xFFFFD6FC),
    glowPrimary = Color(0xFFE28BE0),
    glowSecondary = Color(0xFFFFB38A)
)

val OceanLightPalette = ClayLightPalette.copy(
    bgCanvas = Color(0xFFF2F7F9),
    surfaceElevated = Color(0xFFE6F0F3),
    borderHairline = Color(0xFFC2D3D8),
    inkPrimary = Color(0xFF101C20),
    inkSecondary = Color(0xFF516367),
    accentPrimary = Color(0xFF006678),
    accentContainer = Color(0xFFA4EEFF),
    onAccentContainer = Color(0xFF001F26),
    glowPrimary = Color(0xFF0CA4B8),
    glowSecondary = Color(0xFF52E0E5)
)

val OceanDarkPalette = ClayDarkPalette.copy(
    bgCanvas = Color(0xFF0C1417),
    surfaceCard = Color(0xFF142024),
    surfaceElevated = Color(0xFF1D2E33),
    borderHairline = Color(0xFF2B4148),
    inkPrimary = Color(0xFFE7F3F6),
    inkSecondary = Color(0xFF8EA8B0),
    accentPrimary = Color(0xFF6CD9EE),
    onAccentPrimary = Color(0xFF003640),
    accentContainer = Color(0xFF004F5E),
    onAccentContainer = Color(0xFFA4EEFF),
    glowPrimary = Color(0xFF2CC5DA),
    glowSecondary = Color(0xFF7FF0F5)
)

val LocalMattePalette = compositionLocalOf { ClayLightPalette }

private val SeedWallTypography = Typography(
    headlineSmall = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
)

@Composable
fun SeedWallTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    paletteTheme: M3ePaletteTheme = M3ePaletteTheme.CLAY,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val forceDark = paletteTheme == M3ePaletteTheme.INDIGO || paletteTheme == M3ePaletteTheme.PLUM
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark || forceDark
        ThemeMode.LIGHT -> forceDark
        ThemeMode.DARK -> true
    }

    val matte = when (paletteTheme) {
        M3ePaletteTheme.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                MattePalette(
                    bgCanvas = dyn.background,
                    surfaceCard = dyn.surfaceContainerLowest,
                    surfaceElevated = dyn.surfaceContainerHigh,
                    borderHairline = dyn.outlineVariant,
                    inkPrimary = dyn.onBackground,
                    inkSecondary = dyn.onSurfaceVariant,
                    accentPrimary = dyn.primary,
                    onAccentPrimary = dyn.onPrimary,
                    accentContainer = dyn.primaryContainer,
                    onAccentContainer = dyn.onPrimaryContainer,
                    glowPrimary = dyn.primary,
                    glowSecondary = dyn.tertiary,
                    statusActive = if (isDark) Color(0xFF46B97E) else Color(0xFF1B7548),
                    statusWarning = if (isDark) Color(0xFFE59F3E) else Color(0xFFA85F0A),
                    statusError = dyn.error,
                    statusInfo = dyn.secondary,
                    isDark = isDark
                )
            } else {
                if (isDark) ClayDarkPalette else ClayLightPalette
            }
        }
        M3ePaletteTheme.CLAY -> if (isDark) ClayDarkPalette else ClayLightPalette
        M3ePaletteTheme.SAGE -> if (isDark) SageDarkPalette else SageLightPalette
        M3ePaletteTheme.INDIGO -> IndigoDarkPalette
        M3ePaletteTheme.PLUM -> PlumDarkPalette
        M3ePaletteTheme.OCEAN -> if (isDark) OceanDarkPalette else OceanLightPalette
    }

    val colorScheme = if (matte.isDark) {
        darkColorScheme(
            background = matte.bgCanvas,
            surface = matte.surfaceCard,
            onBackground = matte.inkPrimary,
            onSurface = matte.inkPrimary,
            primary = matte.accentPrimary,
            onPrimary = matte.onAccentPrimary,
            primaryContainer = matte.accentContainer,
            onPrimaryContainer = matte.onAccentContainer,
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
            primaryContainer = matte.accentContainer,
            onPrimaryContainer = matte.onAccentContainer,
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
