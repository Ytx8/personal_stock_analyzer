package com.personaltrade.compose.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// TradeVision Cyber-Fintech Palette (directly inspired by reference image)
val DarkBackground = Color(0xFF07090E)        // Deepest cyber-black background
val DarkSurface = Color(0xFF0E131F)           // Card / Container background
val DarkSurfaceVariant = Color(0xFF141B2D)    // Elevated widget background
val DarkBorder = Color(0xFF1D263B)            // 1px subtle neon card border

// Vibrant Neon Accents
val CyberNeonTeal = Color(0xFF00F5A0)         // Signature electric teal / green
val CyberTealDark = Color(0xFF00B875)         // Darker teal for gradients
val BullishGreen = Color(0xFF00F5A0)          // Positive metric green
val BearishRed = Color(0xFFFF4961)            // Neon crimson red for losses
val CyberPurple = Color(0xFFA855F7)           // Electric purple (Win Rate metric)
val CyberCyan = Color(0xFF00D2FF)             // Cyan blue (Active positions)
val CyberGold = Color(0xFFF59E0B)             // Amber gold (Crypto / Warnings)
val AccentBlue = Color(0xFF38BDF8)
val WarningAmber = Color(0xFFFBBF24)

// Neutral Text Hierarchy
val TextPrimary = Color(0xFFFFFFFF)           // Pure white
val MutedText = Color(0xFF8896AB)             // Cool slate gray for subtitles
val DimText = Color(0xFF55657E)               // Very dim gray for captions

val CyberCardShape = RoundedCornerShape(16.dp)
val PillShape = RoundedCornerShape(8.dp)

private val DarkColorScheme = darkColorScheme(
    primary = CyberNeonTeal,
    secondary = CyberCyan,
    tertiary = CyberPurple,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = BearishRed,
    outline = DarkBorder
)

@Composable
fun StockAssistantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
