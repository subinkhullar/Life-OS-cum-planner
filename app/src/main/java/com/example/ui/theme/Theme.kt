package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SettingsEntity

@Immutable
data class LifeOSPalette(
    val bg: Color,
    val bgElevated: Color,
    val surface: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val border: Color,
    val borderHighlight: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textOnAccent: Color,
    val atmo1: Color,
    val atmo2: Color,
    val isLight: Boolean
)

val LocalLifeOSPalette = staticCompositionLocalOf { midnightObsidianPalette() }

fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> fallback
        }
    }.getOrDefault(fallback)
}

fun midnightObsidianPalette(atmo1: Color = Color(0x1A00D4FF), atmo2: Color = Color(0x08FFFFFF)) = LifeOSPalette(
    bg = Color(0xFF080B12),
    bgElevated = Color(0xFF0E131E),
    surface = Color(0xFF151A25),
    surfaceGlass = Color(0xBF151A25),
    surfaceGlassStrong = Color(0xE8151A25),
    border = Color(0x1CFFFFFF),
    borderHighlight = Color(0x2EFFFFFF),
    accent = Color(0xFF00D4FF),
    accentSoft = Color(0x2900D4FF),
    accentGlow = Color(0x7300D4FF),
    success = Color(0xFF34C759),
    warning = Color(0xFFFFB340),
    danger = Color(0xFFFF453A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFAAB4C5),
    textMuted = Color(0xFF7B869B),
    textOnAccent = Color(0xFF041018),
    atmo1 = atmo1,
    atmo2 = atmo2,
    isLight = false
)

fun resolveAtmosphereColors(atmosphere: String): Pair<Color, Color> = when (atmosphere) {
    "mountain-lake" -> Color(0x2E38BDF8) to Color(0x1F10B981)
    "ocean-horizon" -> Color(0x380EA5E9) to Color(0x242DD4BF)
    "forest-retreat" -> Color(0x2E22C55E) to Color(0x14A3E635)
    "city-night" -> Color(0x29F59E0B) to Color(0x243B82F6)
    "northern-lights" -> Color(0x332DD4BF) to Color(0x2434D399)
    else -> Color(0x1A00D4FF) to Color(0x0AFFFFFF)
}

fun resolveLifeOSPalette(settings: SettingsEntity?): LifeOSPalette {
    val themeId = settings?.theme ?: "midnight-obsidian"
    val (atmo1, atmo2) = resolveAtmosphereColors(settings?.atmosphere ?: "minimalist-dark")
    return when (themeId) {
        "arctic-glass" -> LifeOSPalette(
            bg = Color(0xFFEEF3F9),
            bgElevated = Color(0xFFE3EBF5),
            surface = Color(0xFFFFFFFF),
            surfaceGlass = Color(0xCCFFFFFF),
            surfaceGlassStrong = Color(0xF0FFFFFF),
            border = Color(0x1A0F172A),
            borderHighlight = Color(0xE6FFFFFF),
            accent = Color(0xFF007AFF),
            accentSoft = Color(0x24007AFF),
            accentGlow = Color(0x59007AFF),
            success = Color(0xFF28A745),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            textOnAccent = Color(0xFFFFFFFF),
            atmo1 = Color(0x22007AFF),
            atmo2 = Color(0x1434C759),
            isLight = true
        )
        "ocean-serenity" -> LifeOSPalette(
            bg = Color(0xFF04131E),
            bgElevated = Color(0xFF081E2E),
            surface = Color(0xFF0D293D),
            surfaceGlass = Color(0xBF0D293D),
            surfaceGlassStrong = Color(0xEB0D293D),
            border = Color(0x1FFFFFFF),
            borderHighlight = Color(0x30FFFFFF),
            accent = Color(0xFF2EE6D6),
            accentSoft = Color(0x292EE6D6),
            accentGlow = Color(0x732EE6D6),
            success = Color(0xFF34C759),
            warning = Color(0xFFFFB340),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFF4FBFF),
            textSecondary = Color(0xFFA6C8D9),
            textMuted = Color(0xFF7FA3B5),
            textOnAccent = Color(0xFF031B1A),
            atmo1 = atmo1,
            atmo2 = atmo2,
            isLight = false
        )
        "forest-zen" -> LifeOSPalette(
            bg = Color(0xFF07120D),
            bgElevated = Color(0xFF0C1B14),
            surface = Color(0xFF13281E),
            surfaceGlass = Color(0xBF13281E),
            surfaceGlassStrong = Color(0xEB13281E),
            border = Color(0x1FFFFFFF),
            borderHighlight = Color(0x30FFFFFF),
            accent = Color(0xFF4ADE80),
            accentSoft = Color(0x294ADE80),
            accentGlow = Color(0x6B4ADE80),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFFB340),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFF3FBF6),
            textSecondary = Color(0xFFA9C7B5),
            textMuted = Color(0xFF7A9E89),
            textOnAccent = Color(0xFF04190C),
            atmo1 = atmo1,
            atmo2 = atmo2,
            isLight = false
        )
        "sunset-gold" -> LifeOSPalette(
            bg = Color(0xFF130D09),
            bgElevated = Color(0xFF1C140E),
            surface = Color(0xFF281D15),
            surfaceGlass = Color(0xBF281D15),
            surfaceGlassStrong = Color(0xEB281D15),
            border = Color(0x1FFFFFFF),
            borderHighlight = Color(0x30FFFFFF),
            accent = Color(0xFFFFB340),
            accentSoft = Color(0x2EFFB340),
            accentGlow = Color(0x73FFB340),
            success = Color(0xFF34C759),
            warning = Color(0xFFFFB340),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFFFFBF5),
            textSecondary = Color(0xFFD4BFA9),
            textMuted = Color(0xFFA6907A),
            textOnAccent = Color(0xFF1C1004),
            atmo1 = atmo1,
            atmo2 = atmo2,
            isLight = false
        )
        "graphite-titanium" -> LifeOSPalette(
            bg = Color(0xFF111215),
            bgElevated = Color(0xFF181A1F),
            surface = Color(0xFF21242B),
            surfaceGlass = Color(0xBF21242B),
            surfaceGlassStrong = Color(0xEB21242B),
            border = Color(0x1FFFFFFF),
            borderHighlight = Color(0x30FFFFFF),
            accent = Color(0xFFE2E8F0),
            accentSoft = Color(0x26E2E8F0),
            accentGlow = Color(0x59E2E8F0),
            success = Color(0xFF34C759),
            warning = Color(0xFFFFB340),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFB4BCC8),
            textMuted = Color(0xFF848D9A),
            textOnAccent = Color(0xFF111215),
            atmo1 = atmo1,
            atmo2 = atmo2,
            isLight = false
        )
        "custom" -> {
            val bg = parseHexColor(settings?.customBgHex ?: "#080B12", Color(0xFF080B12))
            val surf = parseHexColor(settings?.customSurfaceHex ?: "#151A25", Color(0xFF151A25))
            val acc = parseHexColor(settings?.customAccentHex ?: "#00D4FF", Color(0xFF00D4FF))
            val txt = parseHexColor(settings?.customTextHex ?: "#FFFFFF", Color(0xFFFFFFFF))
            val luma = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
            val isLight = luma > 0.55f
            LifeOSPalette(
                bg = bg,
                bgElevated = surf,
                surface = surf,
                surfaceGlass = surf.copy(alpha = 0.78f),
                surfaceGlassStrong = surf.copy(alpha = 0.94f),
                border = if (isLight) Color(0x1F0F172A) else Color(0x1FFFFFFF),
                borderHighlight = if (isLight) Color(0xCCFFFFFF) else Color(0x30FFFFFF),
                accent = acc,
                accentSoft = acc.copy(alpha = 0.18f),
                accentGlow = acc.copy(alpha = 0.45f),
                success = Color(0xFF34C759),
                warning = Color(0xFFFFB340),
                danger = Color(0xFFFF453A),
                textPrimary = txt,
                textSecondary = txt.copy(alpha = 0.74f),
                textMuted = txt.copy(alpha = 0.55f),
                textOnAccent = if ((0.299f * acc.red + 0.587f * acc.green + 0.114f * acc.blue) > 0.55f) Color(0xFF041018) else Color(0xFFFFFFFF),
                atmo1 = acc.copy(alpha = 0.16f),
                atmo2 = Color(0xFF34C759).copy(alpha = 0.09f),
                isLight = isLight
            )
        }
        else -> midnightObsidianPalette(atmo1, atmo2)
    }
}

private val LifeOSTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

private val LifeOSShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun LifeOSTheme(
    settings: SettingsEntity?,
    content: @Composable () -> Unit
) {
    val palette = resolveLifeOSPalette(settings)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.textOnAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.success,
            onSecondary = Color.White,
            tertiary = palette.warning,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.textOnAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.success,
            onSecondary = Color(0xFF04190C),
            tertiary = palette.warning,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalLifeOSPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeOSTypography,
            shapes = LifeOSShapes,
            content = content
        )
    }
}
