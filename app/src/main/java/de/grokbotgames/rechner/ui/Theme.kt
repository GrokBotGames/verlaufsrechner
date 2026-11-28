package de.grokbotgames.rechner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF0B6E8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBF5),
    onPrimaryContainer = Color(0xFF00232E),
    secondary = Color(0xFF4A6572),
    secondaryContainer = Color(0xFFDDE9EF),
    onSecondaryContainer = Color(0xFF0E1D25),
    tertiary = Color(0xFFB3261E),
    tertiaryContainer = Color(0xFFF9DEDC),
    onTertiaryContainer = Color(0xFF410E0B),
    background = Color(0xFFF6F8F9),
    surface = Color(0xFFF6F8F9),
    onSurface = Color(0xFF14191C),
    surfaceVariant = Color(0xFFE6ECEF),
    onSurfaceVariant = Color(0xFF3F484D),
    surfaceContainer = Color(0xFFEAF0F2),
    surfaceContainerHigh = Color(0xFFE0E8EB),
    outline = Color(0xFF70797E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6CD0EE),
    onPrimary = Color(0xFF003543),
    primaryContainer = Color(0xFF0B4F63),
    onPrimaryContainer = Color(0xFFCDEBF5),
    secondary = Color(0xFFB3CAD6),
    secondaryContainer = Color(0xFF2E434E),
    onSecondaryContainer = Color(0xFFDDE9EF),
    tertiary = Color(0xFFF2B8B5),
    tertiaryContainer = Color(0xFF5A2320),
    onTertiaryContainer = Color(0xFFF9DEDC),
    background = Color(0xFF101416),
    surface = Color(0xFF101416),
    onSurface = Color(0xFFE2E8EB),
    surfaceVariant = Color(0xFF283035),
    onSurfaceVariant = Color(0xFFBFC8CD),
    surfaceContainer = Color(0xFF1A2124),
    surfaceContainerHigh = Color(0xFF222A2E),
    outline = Color(0xFF8A9398),
)

@Composable
fun RechnerTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
