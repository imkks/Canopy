package com.krish.canopy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light-locked v1: cream content surfaces with forest-teal heroes inside
// screens (the Stitch Canopy look). A dark scheme can come with the
// appearance setting later; screens must not assume system dark mode.
private val CanopyColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Cream,
    primaryContainer = Teal100,
    onPrimaryContainer = Forest,
    secondary = AmberDeep,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Forest,
    tertiary = Leaf,
    onTertiary = Color.White,
    tertiaryContainer = SuccessSoft,
    onTertiaryContainer = Forest,
    background = Cream,
    onBackground = Ink,
    surface = SurfaceWarm,
    onSurface = Ink,
    surfaceVariant = CreamDeep,
    onSurfaceVariant = Muted,
    surfaceTint = Forest,
    outline = BorderStrong,
    outlineVariant = BorderWarm,
    error = DangerSoft,
    onError = Color.White,
    errorContainer = DangerSoftBg,
    onErrorContainer = DangerSoft,
    inverseSurface = Forest,
    inverseOnSurface = Cream,
    inversePrimary = Amber,
    scrim = ForestDeep,
)

@Composable
fun CanopyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CanopyColorScheme,
        typography = CanopyTypography,
        shapes = CanopyShapes,
        content = content,
    )
}
