package com.christech.airtouch.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0A0E14)
val SurfaceDark = Color(0xFF121822)
val SurfaceElevated = Color(0xFF1B2432)
val AccentCyan = Color(0xFF00E5FF)
val AccentTeal = Color(0xFF1DE9B6)
val StatusSuccess = Color(0xFF22C55E)
val StatusWarning = Color(0xFFF59E0B)
val StatusError = Color(0xFFEF4444)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val AirTouchDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = BgDark,
    secondary = AccentTeal,
    onSecondary = BgDark,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = StatusError,
    onError = Color.White
)

@Composable
fun ChristechAirTouchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AirTouchDarkColorScheme,
        content = content
    )
}
