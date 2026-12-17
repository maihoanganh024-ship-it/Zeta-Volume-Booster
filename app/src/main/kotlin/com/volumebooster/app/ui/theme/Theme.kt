package com.volumebooster.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BoosterDarkColorScheme = darkColorScheme(
    primary = BoostCyan,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = TextPrimary,
    secondary = BoostGreen,
    onSecondary = DarkBackground,
    tertiary = BoostAmber,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DarkOutline,
    error = BoostRed,
    onError = DarkBackground,
)

@Composable
fun VolumeBoosterTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BoosterDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
