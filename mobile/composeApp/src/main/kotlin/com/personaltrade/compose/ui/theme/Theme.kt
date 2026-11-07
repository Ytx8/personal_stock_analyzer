package com.personaltrade.compose.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DarkBackground = Color(0xFF10141D)
val DarkSurface = Color(0xFF1A1F2C)
val DarkSurfaceVariant = Color(0xFF242B3D)
val BullishGreen = Color(0xFF00C853)
val BearishRed = Color(0xFFFF3D00)
val AccentBlue = Color(0xFF2979FF)
val WarningAmber = Color(0xFFFFAB00)

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = BullishGreen,
    tertiary = WarningAmber,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFE2E8F0),
    onSurface = Color(0xFFE2E8F0),
    error = BearishRed
)

@Composable
fun StockAssistantTheme(
    darkTheme: Boolean = true, // Default to sleek financial dark mode
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
