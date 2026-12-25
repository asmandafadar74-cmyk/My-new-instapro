package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Obsidian & Velvet Purple Brand Palette
val ObsidianBg = Color(0xFF09070F)
val SurfaceDark = Color(0xFF120E1D)
val SurfaceCard = Color(0xFF191328)
val SurfaceElevated = Color(0xFF221A36)
val SurfaceStroke = Color(0xFF31254D)

val VioletPrimary = Color(0xFFA855F7)
val VioletDeep = Color(0xFF7C3AED)
val VioletContainer = Color(0xFF2D1952)
val VioletOnContainer = Color(0xFFEBD9FF)

val MagentaSecondary = Color(0xFFEC4899)
val MagentaContainer = Color(0xFF471535)
val MagentaOnContainer = Color(0xFFFFD8EC)

val AmberTertiary = Color(0xFFF59E0B)
val AmberContainer = Color(0xFF3E260A)
val AmberOnContainer = Color(0xFFFFE6B3)

val SuccessEmerald = Color(0xFF22C55E)
val SuccessContainer = Color(0xFF103321)
val ErrorRose = Color(0xFFFB7185)
val ErrorContainer = Color(0xFF451421)

val TextPrimary = Color(0xFFF8F5FF)
val TextSecondary = Color(0xFFB5A9CE)
val TextMuted = Color(0xFF7D7098)

// Signature Instagram-inspired sunset-to-violet gradients
val InstaGradientColors = listOf(AmberTertiary, MagentaSecondary, VioletPrimary)

fun instaLinearGradient(
    start: Offset = Offset.Zero,
    end: Offset = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
): Brush = Brush.linearGradient(
    colors = InstaGradientColors,
    start = start,
    end = end
)

val InstaHorizontalGradient: Brush = Brush.horizontalGradient(
    colors = listOf(VioletDeep, MagentaSecondary, AmberTertiary)
)

val HeroOverlayGradient: Brush = Brush.verticalGradient(
    colors = listOf(
        ObsidianBg.copy(alpha = 0.25f),
        ObsidianBg.copy(alpha = 0.65f),
        ObsidianBg.copy(alpha = 0.96f)
    )
)

val CardSheenGradient: Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF23183C),
        Color(0xFF150F24)
    )
)
