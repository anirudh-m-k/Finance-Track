package com.financetrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Calm, premium palette: one navy accent, neutral surfaces, semantic money
 * colours. Deliberately restrained — no gradients, no rainbow categories in
 * chrome (category colours live in charts only).
 */
object FT {
    val Primary = Color(0xFF1A3A5C)
    val PrimaryLight = Color(0xFF2D5F8A)
    val PrimarySoft = Color(0xFFE8F0F8)

    val Bg = Color(0xFFF8F9FB)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF1F3F5)
    val Outline = Color(0xFFE3E7EC)
    val TextPrimary = Color(0xFF1A1D21)
    val TextSecondary = Color(0xFF6B7280)

    val DarkBg = Color(0xFF0D1117)
    val DarkSurface = Color(0xFF161B22)
    val DarkSurfaceVariant = Color(0xFF21262D)
    val DarkOutline = Color(0xFF30363D)
    val DarkText = Color(0xFFE6EDF3)
    val DarkTextSecondary = Color(0xFF8B949E)

    val Green = Color(0xFF10B981)
    val Red = Color(0xFFEF4444)
    val Amber = Color(0xFFF59E0B)
    val Blue = Color(0xFF3B82F6)
    val Purple = Color(0xFFA855F7)
    val Cyan = Color(0xFF06B6D4)

    /** Used for text/icons on dark surfaces where PrimaryLight is too dim. */
    val AccentDark = Color(0xFF8FBCE6)

    val CategoryColors = listOf(
        Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFFEC4899),
        Color(0xFFF59E0B), Color(0xFF06B6D4), Color(0xFFA855F7), Color(0xFF94A3B8),
    )
}

private val LightScheme = lightColorScheme(
    primary = FT.Primary,
    onPrimary = Color.White,
    primaryContainer = FT.PrimarySoft,
    onPrimaryContainer = FT.Primary,
    secondary = FT.PrimaryLight,
    onSecondary = Color.White,
    background = FT.Bg,
    onBackground = FT.TextPrimary,
    surface = FT.Surface,
    onSurface = FT.TextPrimary,
    surfaceVariant = FT.SurfaceVariant,
    onSurfaceVariant = FT.TextSecondary,
    outline = FT.Outline,
    outlineVariant = FT.Outline,
    error = FT.Red,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = FT.PrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E334D),
    onPrimaryContainer = Color(0xFFD6E8F7),
    secondary = Color(0xFF4A90D9),
    onSecondary = Color.White,
    background = FT.DarkBg,
    onBackground = FT.DarkText,
    surface = FT.DarkSurface,
    onSurface = FT.DarkText,
    surfaceVariant = FT.DarkSurfaceVariant,
    onSurfaceVariant = FT.DarkTextSecondary,
    outline = FT.DarkOutline,
    outlineVariant = FT.DarkOutline,
    error = FT.Red,
    onError = Color.White,
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.3.sp),
)

val LocalIsDark = staticCompositionLocalOf { false }

@Composable
fun FinanceTrackTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
