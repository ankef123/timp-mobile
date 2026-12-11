package com.example.battleship.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF22B8CF),
    secondary = Color(0xFF94A3B8),
    background = Color(0xFF0B1728),
    surface = Color(0xFF152A42),
    onPrimary = Color(0xFF07151C)
)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF087F8C),
    secondary = Color(0xFF52657A),
    background = Color(0xFFF4F9FC),
    surface = Color(0xFFFFFFFF)
)

@Composable
fun BattleshipTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography(),
        content = content
    )
}
