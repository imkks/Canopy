package com.krish.canopy.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Light: flat cream ground, forest ink, amber only for action.
// surfaceTint is pinned to the surface colour in both schemes so
// Material elevation never tints cards — surfaces stay flat and opaque.
private val CanopyLightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Cream,
    primaryContainer = Teal100,
    onPrimaryContainer = Forest,
    secondary = AmberDeep,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Forest,
    tertiary = Teal700,
    onTertiary = Cream,
    tertiaryContainer = SuccessSoft,
    onTertiaryContainer = Forest,
    background = Cream,
    onBackground = Ink,
    surface = SurfaceWarm,
    onSurface = Ink,
    surfaceVariant = CreamDeep,
    onSurfaceVariant = Muted,
    surfaceTint = SurfaceWarm,
    outline = BorderStrong,
    outlineVariant = BorderWarm,
    error = DangerSoft,
    onError = Color.White,
    errorContainer = DangerSoftBg,
    onErrorContainer = DangerSoft,
    // inverseSurface is the one hero surface: forest in light mode.
    inverseSurface = Forest,
    inverseOnSurface = Cream,
    inversePrimary = Amber,
    scrim = ForestDeep,
)

// Dark: same identity after lights-out — deep forest ground, cream ink.
// Amber becomes primary here because forest-on-forest would vanish; it
// still means "the action", nothing else. The hero (inverseSurface)
// lifts one solid step above the background instead of glowing.
private val CanopyDarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = Forest,
    primaryContainer = Teal800,
    onPrimaryContainer = Teal100,
    secondary = Teal200,
    onSecondary = Forest,
    secondaryContainer = NightSurfaceVariant,
    onSecondaryContainer = Teal100,
    tertiary = LeafLight,
    onTertiary = ForestDeep,
    tertiaryContainer = Color(0xFF173D2C),
    onTertiaryContainer = Color(0xFFCDE8D6),
    background = NightBg,
    onBackground = Cream,
    surface = NightSurface,
    onSurface = Cream,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = OnNightMuted,
    surfaceTint = NightSurface,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = NightError,
    onError = ForestDeep,
    errorContainer = NightErrorContainer,
    onErrorContainer = DangerSoftBg,
    inverseSurface = Teal800,
    inverseOnSurface = Cream,
    inversePrimary = Amber,
    scrim = Color.Black,
)

/**
 * Canopy theme. Follows the system dark-mode setting by default; pass
 * [darkTheme] explicitly for an in-app appearance setting later.
 *
 * Note for screen lanes: dark mode only reaches UI that reads
 * MaterialTheme.colorScheme (or the shared components). Screens that
 * hardcode a cream background / ink text will stay light in dark mode
 * until migrated to scheme colours.
 */
@Composable
fun CanopyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) CanopyDarkColorScheme else CanopyLightColorScheme,
        typography = CanopyTypography,
        shapes = CanopyShapes,
        content = content,
    )
}
