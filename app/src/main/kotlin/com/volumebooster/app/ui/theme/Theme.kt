package com.volumebooster.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BoosterDarkColorScheme = darkColorScheme(
    primary = BoostCyan,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = ZetaSakuraPink,
    onSecondary = DarkBackground,
    tertiary = BoostGreen,
    onTertiary = DarkBackground,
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
