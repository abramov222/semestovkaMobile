package com.example.itjobs.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E5F74),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC2E8F5),
    onPrimaryContainer = Color(0xFF001F29),
    secondary = Color(0xFF4C626A),
    secondaryContainer = Color(0xFFCFE6F0),
    onSecondaryContainer = Color(0xFF071E25),
    tertiary = Color(0xFF8A5100),
    tertiaryContainer = Color(0xFFFFDCBC),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFF6FAFC),
    surface = Color(0xFFF6FAFC),
    surfaceContainerLow = Color(0xFFF0F4F6),
    surfaceContainer = Color(0xFFEAEEF0),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DD0E8),
    onPrimary = Color(0xFF003545),
    primaryContainer = Color(0xFF004D62),
    onPrimaryContainer = Color(0xFFC2E8F5),
    secondary = Color(0xFFB3CAD3),
    secondaryContainer = Color(0xFF344A52),
    onSecondaryContainer = Color(0xFFCFE6F0),
    tertiary = Color(0xFFFFB86E),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBC),
    background = Color(0xFF0F1416),
    surface = Color(0xFF0F1416),
    surfaceContainerLow = Color(0xFF171C1E),
    surfaceContainer = Color(0xFF1B2022),
    error = Color(0xFFFFB4AB)
)

@Composable
fun ItJobsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
