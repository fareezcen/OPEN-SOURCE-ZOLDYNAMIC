package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZoldynamicDarkColorScheme = darkColorScheme(
    primary = MonoWhite,
    onPrimary = MonoBlack,
    primaryContainer = MonoSurfaceHighlight,
    onPrimaryContainer = MonoWhite,
    secondary = MonoSilver,
    onSecondary = MonoBlack,
    secondaryContainer = MonoSurfaceElevated,
    onSecondaryContainer = MonoWhite,
    tertiary = MonoMuted,
    onTertiary = MonoBlack,
    background = MonoBlack,
    onBackground = MonoWhite,
    surface = MonoObsidian,
    onSurface = MonoWhite,
    surfaceVariant = MonoSurface,
    onSurfaceVariant = MonoMuted,
    outline = MonoHairline,
    outlineVariant = MonoHairlineStrong
)

val ZoldynamicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun ZoldynamicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZoldynamicDarkColorScheme,
        typography = ZoldynamicTypography,
        shapes = ZoldynamicShapes,
        content = content
    )
}
