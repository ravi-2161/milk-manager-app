package com.milkmanagement.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MilkBlue = Color(0xFF1A73E8)
val MilkOrange = Color(0xFFF5A623)
val MilkGreen = Color(0xFF34C759)
val MilkRed = Color(0xFFFF453A)
val MilkBackground = Color(0xFF0B0B0D)
val MilkSurface = Color(0xFF1A1A1E)
val MilkSurfaceHigh = Color(0xFF232329)
val MilkMuted = Color(0xFF9A9AA4)

private val DarkColors = darkColorScheme(
    primary = MilkBlue,
    onPrimary = Color.White,
    secondary = MilkOrange,
    onSecondary = Color.Black,
    tertiary = MilkGreen,
    background = MilkBackground,
    onBackground = Color(0xFFF4F5F7),
    surface = MilkSurface,
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = MilkSurfaceHigh,
    onSurfaceVariant = MilkMuted,
    error = MilkRed,
)

@Composable
fun MilkManagerTheme(content: @Composable () -> Unit) {
    // The app keeps its dark, high-contrast look in both system modes for readability.
    isSystemInDarkTheme()
    MaterialTheme(colorScheme = DarkColors, content = content)
}
