package com.diu.reader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.diu.reader.model.ReaderTheme

@Immutable
data class DiuPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentMuted: Color,
    val onAccent: Color,
    val danger: Color
)

val OledNocturnePalette = DiuPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF0C0B0A),
    surfaceElevated = Color(0xFF161311),
    border = Color(0xFF27211C),
    textPrimary = Color(0xFFD8CCB8),
    textSecondary = Color(0xFF9C8E7A),
    textMuted = Color(0xFF6B5F50),
    accent = Color(0xFFD99B58),
    accentMuted = Color(0xFF2D2115),
    onAccent = Color(0xFF140D07),
    danger = Color(0xFFC96A5B)
)

val DeepAmberPalette = DiuPalette(
    background = Color(0xFF0B0603),
    surface = Color(0xFF160D07),
    surfaceElevated = Color(0xFF22140B),
    border = Color(0xFF382213),
    textPrimary = Color(0xFFE0A66C),
    textSecondary = Color(0xFFA87647),
    textMuted = Color(0xFF754E2D),
    accent = Color(0xFFE59348),
    accentMuted = Color(0xFF361F0E),
    onAccent = Color(0xFF1A0D04),
    danger = Color(0xFFD16D54)
)

val MidnightSepiaPalette = DiuPalette(
    background = Color(0xFF15120E),
    surface = Color(0xFF1F1A15),
    surfaceElevated = Color(0xFF2A231C),
    border = Color(0xFF3B3228),
    textPrimary = Color(0xFFD2C4AF),
    textSecondary = Color(0xFF9E907C),
    textMuted = Color(0xFF726656),
    accent = Color(0xFFCE9A62),
    accentMuted = Color(0xFF33261A),
    onAccent = Color(0xFF17110B),
    danger = Color(0xFFC96F5E)
)

fun paletteFor(theme: ReaderTheme): DiuPalette = when (theme) {
    ReaderTheme.OLED_NOCTURNE -> OledNocturnePalette
    ReaderTheme.DEEP_AMBER -> DeepAmberPalette
    ReaderTheme.MIDNIGHT_SEPIA -> MidnightSepiaPalette
}

val LocalDiuPalette = staticCompositionLocalOf { OledNocturnePalette }

private val DiuTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 31.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun DiuTheme(
    theme: ReaderTheme,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(theme)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentMuted,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.textSecondary,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.danger
    )

    CompositionLocalProvider(LocalDiuPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DiuTypography,
            content = content
        )
    }
}
