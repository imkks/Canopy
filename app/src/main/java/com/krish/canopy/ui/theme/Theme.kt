package com.krish.canopy.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Pass 2, color. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0 — ramps adapted from tokens.md.
//
// Every scheme is one tinted neutral ramp plus one accent:
//   Editorial  warm ramp, amber accent, ink primary on light,
//              off-white primary on dark
//   Midnight   ink ramp, brass accent, off-white primary on dark
//   Dawn       warm ramp, terracotta accent as the light primary
// Surfaces never read as a green, brown or blue wash. The world shows
// in the accent and in the Life Tree moment (LocalCanopyPalette), not
// in the chrome. Three text roles per ramp. Borders are hairlines.
// v4: tertiary is a muted neutral in every scheme (v3 put leaf green
// in the chrome), accent/error containers are neutral ramp steps
// rather than amber/clay washes, and outlines sit nearer hairline
// weight. Semantic colour survives only as ink: error, danger.
// surfaceTint is pinned to the surface so Material elevation never
// tints a card, and every container role is set so no default
// Material tint leaks in.

private fun lightScheme(
    rampBg: Color,
    rampCard: Color,
    rampRaised: Color,
    rampContainer: Color,
    textPrimary: Color,
    textSecondary: Color,
    hairline: Color,
    outline: Color,
    primary: Color,
    onPrimary: Color,
    accent: Color,
    onAccent: Color,
    accentContainer: Color,
    tertiary: Color,
    error: Color,
    hero: Color,
    onHero: Color,
    inversePrimary: Color,
    errorContainer: Color,
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = rampContainer,
    onPrimaryContainer = textPrimary,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = accentContainer,
    onSecondaryContainer = textPrimary,
    tertiary = tertiary,
    onTertiary = rampBg,
    tertiaryContainer = rampContainer,
    onTertiaryContainer = textPrimary,
    background = rampBg,
    onBackground = textPrimary,
    surface = rampCard,
    onSurface = textPrimary,
    surfaceVariant = rampRaised,
    onSurfaceVariant = textSecondary,
    surfaceTint = rampCard,
    surfaceDim = rampRaised,
    surfaceBright = rampCard,
    surfaceContainerLowest = rampCard,
    surfaceContainerLow = rampBg,
    surfaceContainer = rampContainer,
    surfaceContainerHigh = rampRaised,
    surfaceContainerHighest = rampRaised,
    outline = outline,
    outlineVariant = hairline,
    error = error,
    onError = rampBg,
    errorContainer = errorContainer,
    onErrorContainer = textPrimary,
    inverseSurface = hero,
    inverseOnSurface = onHero,
    inversePrimary = inversePrimary,
    scrim = textPrimary,
)

private fun darkScheme(
    rampDeepest: Color,
    rampBg: Color,
    rampCard: Color,
    rampRaised: Color,
    textPrimary: Color,
    textSecondary: Color,
    hairline: Color,
    outline: Color,
    primary: Color,
    onPrimary: Color,
    accent: Color,
    onAccent: Color,
    tertiary: Color,
    error: Color,
    hero: Color,
    onHero: Color,
    errorContainer: Color,
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = rampRaised,
    onPrimaryContainer = textPrimary,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = rampRaised,
    onSecondaryContainer = textPrimary,
    tertiary = tertiary,
    onTertiary = rampBg,
    tertiaryContainer = rampRaised,
    onTertiaryContainer = textPrimary,
    background = rampBg,
    onBackground = textPrimary,
    surface = rampCard,
    onSurface = textPrimary,
    surfaceVariant = rampRaised,
    onSurfaceVariant = textSecondary,
    surfaceTint = rampCard,
    surfaceDim = rampDeepest,
    surfaceBright = rampRaised,
    surfaceContainerLowest = rampDeepest,
    surfaceContainerLow = rampCard,
    surfaceContainer = rampCard,
    surfaceContainerHigh = rampRaised,
    surfaceContainerHighest = rampRaised,
    outline = outline,
    outlineVariant = hairline,
    error = error,
    onError = rampBg,
    errorContainer = errorContainer,
    onErrorContainer = textPrimary,
    inverseSurface = hero,
    inverseOnSurface = onHero,
    inversePrimary = accent,
    scrim = rampDeepest,
)

private fun canopyColorScheme(choice: CanopyThemeChoice, dark: Boolean): ColorScheme =
    when (choice) {
        CanopyThemeChoice.EDITORIAL -> if (dark) {
            // Warm ramp, dark. Off-white primary, amber accent small.
            darkScheme(
                rampDeepest = Color(0xFF12110F),
                rampBg = Color(0xFF161513),
                rampCard = Color(0xFF1C1A18),
                rampRaised = Color(0xFF262421),
                textPrimary = Color(0xFFEFE9DE),
                textSecondary = Color(0xFFAAA398),
                hairline = Color(0xFF2E2B27),
                outline = Color(0xFF3A372F),
                primary = Color(0xFFEFE9DE),
                onPrimary = Color(0xFF1F1B16),
                accent = Color(0xFFE8B04C),
                onAccent = Color(0xFF241A08),
                tertiary = Color(0xFFAAA398), // muted neutral, never leaf green in chrome
                error = Color(0xFFD96A5B),
                hero = Color(0xFF262421),
                onHero = Color(0xFFEFE9DE),
                errorContainer = Color(0xFF2A231D),
            )
        } else {
            // Warm ramp, light. Ink primary, amber accent rarely.
            lightScheme(
                rampBg = Color(0xFFF7F4EE),
                rampCard = Color(0xFFFDFBF7),
                rampRaised = Color(0xFFEFE9DF),
                rampContainer = Color(0xFFF3EEE3),
                textPrimary = Color(0xFF1F1B16),
                textSecondary = Color(0xFF5E554A),
                hairline = Color(0xFFE7E0D2),
                outline = Color(0xFFD8CFBC),
                primary = Color(0xFF1F1B16),
                onPrimary = Color(0xFFF7F4EE),
                accent = Color(0xFF96600E),
                onAccent = Color(0xFFFFF8EC),
                accentContainer = Color(0xFFF3EEE3), // neutral container, no accent wash
                tertiary = Color(0xFF6E6558), // muted neutral, never leaf green in chrome
                error = Color(0xFFB3402A),
                hero = Color(0xFF1F1B16),
                onHero = Color(0xFFEFE9DE),
                inversePrimary = Color(0xFFD99A2B),
                errorContainer = Color(0xFFF3EEE3),
            )
        }

        CanopyThemeChoice.MIDNIGHT -> if (dark) {
            // Ink ramp, dark. Near-black ground, brass accent.
            darkScheme(
                rampDeepest = Color(0xFF07080D),
                rampBg = Color(0xFF0B0D14),
                rampCard = Color(0xFF11141C),
                rampRaised = Color(0xFF1A1E28),
                textPrimary = Color(0xFFEEF0F5),
                textSecondary = Color(0xFFA3A9B8),
                hairline = Color(0xFF232936),
                outline = Color(0xFF2E3546),
                primary = Color(0xFFEEF0F5),
                onPrimary = Color(0xFF11141C),
                accent = Color(0xFFC9A227),
                onAccent = Color(0xFF1A1405),
                tertiary = Color(0xFFA3A9B8), // muted neutral, never leaf green in chrome
                error = Color(0xFFE0655A),
                hero = Color(0xFF161B26),
                onHero = Color(0xFFE9DFC8),
                errorContainer = Color(0xFF1E2431),
            )
        } else {
            // Ink ramp, light. The same instrument by day.
            lightScheme(
                rampBg = Color(0xFFF5F7FA),
                rampCard = Color(0xFFFFFFFF),
                rampRaised = Color(0xFFECEFF4),
                rampContainer = Color(0xFFF0F3F8),
                textPrimary = Color(0xFF111827),
                textSecondary = Color(0xFF4B5565),
                hairline = Color(0xFFDDE3EC),
                outline = Color(0xFFC9D2E0),
                primary = Color(0xFF111827),
                onPrimary = Color(0xFFF5F7FA),
                accent = Color(0xFF8A6D14),
                onAccent = Color(0xFFFFF8E6),
                accentContainer = Color(0xFFF0F3F8), // neutral container, no accent wash
                tertiary = Color(0xFF6B7487), // muted neutral, never leaf green in chrome
                error = Color(0xFFB3402A),
                hero = Color(0xFF111827),
                onHero = Color(0xFFE9DFC8),
                inversePrimary = Color(0xFFC9A227),
                errorContainer = Color(0xFFF0F3F8),
            )
        }

        CanopyThemeChoice.DAWN -> if (dark) {
            // Warm ramp, dark, espresso-leaning. Off-white primary,
            // terracotta accent small.
            darkScheme(
                rampDeepest = Color(0xFF120E0B),
                rampBg = Color(0xFF171310),
                rampCard = Color(0xFF1F1A16),
                rampRaised = Color(0xFF2A231D),
                textPrimary = Color(0xFFF0E7DB),
                textSecondary = Color(0xFFB3A48F),
                hairline = Color(0xFF332A22),
                outline = Color(0xFF453A30),
                primary = Color(0xFFF0E7DB),
                onPrimary = Color(0xFF2A211B),
                accent = Color(0xFFD97B52),
                onAccent = Color(0xFF2A1509),
                tertiary = Color(0xFFB3A48F), // muted neutral, never leaf green in chrome
                error = Color(0xFFDE7A5F),
                hero = Color(0xFF2A231D),
                onHero = Color(0xFFF0E7DB),
                errorContainer = Color(0xFF2E2620),
            )
        } else {
            // Warm ramp, light. Terracotta carries the primary action,
            // surfaces stay paper-neutral.
            lightScheme(
                rampBg = Color(0xFFF8F3EC),
                rampCard = Color(0xFFFDFAF5),
                rampRaised = Color(0xFFF1E7DA),
                rampContainer = Color(0xFFF5ECDF),
                textPrimary = Color(0xFF2A211B),
                textSecondary = Color(0xFF65564A),
                hairline = Color(0xFFEADCCB),
                outline = Color(0xFFDEC9AE),
                primary = Color(0xFFA8431F),
                onPrimary = Color(0xFFFFF6EE),
                accent = Color(0xFFA8431F),
                onAccent = Color(0xFFFFF6EE),
                accentContainer = Color(0xFFF5ECDF), // neutral container, no accent wash
                tertiary = Color(0xFF7A6A56), // muted neutral, never leaf green in chrome
                error = Color(0xFFA63A24),
                hero = Color(0xFF2A211B),
                onHero = Color(0xFFF8EFE4),
                inversePrimary = Color(0xFFD97B52),
                errorContainer = Color(0xFFF5ECDF),
            )
        }
    }

/**
 * Canopy theme. The integration API for the coordinator:
 *
 * ```
 * CanopyTheme(
 *     choice = CanopyThemeChoice.fromStorageKey(state.themeKey),
 *     dark = state.darkOverride, // Boolean?, null = theme default
 * ) { CanopyApp(...) }
 * ```
 *
 * [choice] picks the ramp tint, accent, type voice, radii and tree
 * colors. [dark] null means: Midnight is dark-first, Editorial and
 * Dawn follow the system setting. Pass an explicit Boolean for an
 * in-app appearance override. The old no-arg call `CanopyTheme { }`
 * still compiles and gives Editorial following the system.
 *
 * Inside, read MaterialTheme.colorScheme for chrome and
 * MaterialTheme.canopy (LocalCanopyPalette) for the hero surface,
 * accent and tree colors. Screens that hardcode raw tokens
 * (Cream, Forest, Ink) will not switch themes until migrated.
 */
@Composable
fun CanopyTheme(
    choice: CanopyThemeChoice = CanopyThemeChoice.EDITORIAL,
    dark: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedDark = dark ?: if (choice.prefersDark) true else systemDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !resolvedDark
                isAppearanceLightNavigationBars = !resolvedDark
            }
        }
    }
    CompositionLocalProvider(
        LocalCanopyPalette provides canopyPalette(choice, resolvedDark),
    ) {
        MaterialTheme(
            colorScheme = canopyColorScheme(choice, resolvedDark),
            typography = canopyTypography(choice),
            shapes = canopyShapes(choice),
            content = content,
        )
    }
}
