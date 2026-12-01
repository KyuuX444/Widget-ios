package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val IosLightColorScheme = lightColorScheme(
    primary = IosBlueLight,
    onPrimary = IosLightSurface,
    primaryContainer = IosLightSurfaceSecondary,
    onPrimaryContainer = IosLightTextPrimary,
    secondary = IosLightTextSecondary,
    onSecondary = IosLightSurface,
    secondaryContainer = IosLightSurfaceSecondary,
    onSecondaryContainer = IosLightTextPrimary,
    background = IosLightGroupedBackground,
    onBackground = IosLightTextPrimary,
    surface = IosLightSurface,
    onSurface = IosLightTextPrimary,
    surfaceVariant = IosLightSurfaceSecondary,
    onSurfaceVariant = IosLightTextSecondary,
    outline = IosLightSeparator,
    outlineVariant = IosLightSeparator.copy(alpha = 0.55f),
    error = IosRed
)

private val IosDarkColorScheme = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = IosDarkTextPrimary,
    primaryContainer = IosDarkSurfaceSecondary,
    onPrimaryContainer = IosDarkTextPrimary,
    secondary = IosDarkTextSecondary,
    onSecondary = IosDarkTextPrimary,
    secondaryContainer = IosDarkSurfaceSecondary,
    onSecondaryContainer = IosDarkTextPrimary,
    background = IosDarkGroupedBackground,
    onBackground = IosDarkTextPrimary,
    surface = IosDarkSurface,
    onSurface = IosDarkTextPrimary,
    surfaceVariant = IosDarkSurfaceSecondary,
    onSurfaceVariant = IosDarkTextSecondary,
    outline = IosDarkSeparator,
    outlineVariant = IosDarkSeparator.copy(alpha = 0.55f),
    error = IosRed
)

val IosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PhotoWidgetTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) IosDarkColorScheme else IosLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = IosShapes,
        content = content
    )
}
