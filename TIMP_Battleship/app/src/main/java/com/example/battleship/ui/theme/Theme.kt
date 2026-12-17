package com.example.battleship.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF20D9CF),
    onPrimary = Color(0xFF071420),
    primaryContainer = Color(0xFF173447),
    onPrimaryContainer = Color(0xFFE5F0F5),
    secondary = Color(0xFF69A9C6),
    onSecondary = Color(0xFF071420),
    secondaryContainer = Color(0xFF173447),
    onSecondaryContainer = Color(0xFFE5F0F5),
    tertiary = Color(0xFFF5C96B),
    onTertiary = Color(0xFF071420),
    background = Color(0xFF071420),
    onBackground = Color(0xFFE5F0F5),
    surface = Color(0xFF102638),
    onSurface = Color(0xFFE5F0F5),
    surfaceVariant = Color(0xFF173447),
    onSurfaceVariant = Color(0xFF91A9B8),
    surfaceContainer = Color(0xFF102638),
    surfaceContainerHigh = Color(0xFF173447),
    outline = Color(0xFF28546A),
    outlineVariant = Color(0xFF28546A),
    error = Color(0xFFEF5350),
    onError = Color(0xFFFFFFFF)
)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF007F86),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDEAF0),
    onPrimaryContainer = Color(0xFF102638),
    secondary = Color(0xFF526C7B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7F0F4),
    onSecondaryContainer = Color(0xFF102638),
    tertiary = Color(0xFFC58A24),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFEDF4F7),
    onBackground = Color(0xFF102638),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF102638),
    surfaceVariant = Color(0xFFDDEAF0),
    onSurfaceVariant = Color(0xFF526C7B),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE7F0F4),
    outline = Color(0xFF87ABB9),
    outlineVariant = Color(0xFFB7CCD5),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF)
)

val LocalBattleColors = staticCompositionLocalOf { DarkBattleColors }

@Composable
fun BattleshipTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val battleColors = if (darkTheme) DarkBattleColors else LightBattleColors
    CompositionLocalProvider(LocalBattleColors provides battleColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography(
                displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 42.sp),
                headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp),
                headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
                headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
                titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp),
                bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
                labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp)
            ),
            content = content
        )
    }
}
