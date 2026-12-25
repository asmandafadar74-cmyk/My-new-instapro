package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val InstaSaveDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = TextPrimary,
    primaryContainer = VioletContainer,
    onPrimaryContainer = VioletOnContainer,
    secondary = MagentaSecondary,
    onSecondary = TextPrimary,
    secondaryContainer = MagentaContainer,
    onSecondaryContainer = MagentaOnContainer,
    tertiary = AmberTertiary,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceStroke,
    outline = SurfaceStroke,
    outlineVariant = SurfaceElevated,
    error = ErrorRose,
    onError = ObsidianBg,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

val InstaSaveShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun InstaSaveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InstaSaveDarkColorScheme,
        typography = InstaSaveTypography,
        shapes = InstaSaveShapes,
        content = content
    )
}
