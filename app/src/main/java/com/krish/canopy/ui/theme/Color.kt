package com.krish.canopy.ui.theme

import androidx.compose.ui.graphics.Color

// Canopy legacy tokens. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0.
//
// These names stay because screens import them directly, but every
// value is Editorial-correct: one warm neutral ramp (paper, ink)
// carries surfaces, borders and the three text roles. No teal, no
// green wash, no amber-tinted containers in the chrome — the tree's
// green and the one amber accent are the only colour, and they live
// in the moment. Raw tokens do NOT follow the in-app theme choice;
// anything that should switch Editorial / Midnight / Dawn reads
// MaterialTheme.colorScheme, or MaterialTheme.canopy for the hero,
// accent and tree. New code should not import from this file at all.
//
// Contrast, checked against Editorial paper #F7F4EE: Ink 15.6:1,
// Muted 6.7:1, Faint 5.2:1, AmberDeep 4.8:1. Amber itself is 2.2:1
// on paper — a fill with dark text on it, never text on paper.

/** Warm ink. Editorial primary fill and hero ground. */
val Forest = Color(0xFF1F1B16)
val ForestDeep = Color(0xFF12110F)

// The old teal ramp, long retuned to warm neutral steps. The names
// themselves are the tell now; they stay only so old call sites
// compile while screens migrate to scheme roles.
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal850 = Color(0xFF262421)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal800 = Color(0xFF33302A)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal700 = Color(0xFF5E554A)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal600 = Color(0xFF6E6558)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal500 = Color(0xFF9A9182)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal300 = Color(0xFFD8CFBC)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal200 = Color(0xFFE7DFCF)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal100 = Color(0xFFEFE9DF)
@Deprecated("Legacy ramp name; use MaterialTheme.colorScheme roles")
val Teal50 = Color(0xFFF7F4EE)

/**
 * The one accent, as a fill (SOS, selection, sun) with dark text on
 * it. For accent as text or ink on paper use [AmberDeep].
 */
val Amber = Color(0xFFD99A2B)
@Deprecated("Accent shades multiply; use Amber as fill, AmberDeep as ink")
val AmberLight = Color(0xFFE8B04C)
@Deprecated("Accent shades multiply; use Amber as fill, AmberDeep as ink")
val AmberStrong = Color(0xFFB97E1A)

/** Accent as text on paper. 4.8:1 on Editorial paper. */
val AmberDeep = Color(0xFF96600E)

// Former amber washes, now plain neutral container steps: a tinted
// container behind every selected thing was the template tell.
@Deprecated("Accent wash removed; use colorScheme.primaryContainer")
val AmberSoft = Color(0xFFF3EEE3)
@Deprecated("Accent wash removed; use colorScheme.surfaceContainerLow")
val AmberPale = Color(0xFFF7F4EE)

/** Warm ramp light: page, raised, card. */
val Cream = Color(0xFFF7F4EE)
val CreamDeep = Color(0xFFEFE9DF)
val SurfaceWarm = Color(0xFFFDFBF7)

// Legacy glass tokens, kept only because old call sites import them.
// Surfaces are plain and opaque, separated by hairlines.
@Deprecated("Glass is a slop sign; use a plain surface with a hairline")
val GlassOnDark = Color(0x17F7F4EE)
@Deprecated("Glass is a slop sign; use a plain surface with a hairline")
val GlassBorderOnDark = Color(0x2EF7F4EE)

// Three text roles from the ramp, and only three.
val Ink = Color(0xFF1F1B16) // primary
@Deprecated("Fourth text role; use Ink, Muted or Faint")
val Ink2 = Color(0xFF5E554A)
val Muted = Color(0xFF5E554A) // secondary, body-safe on paper
val Faint = Color(0xFF6E6558) // muted, meta and captions, 5.2:1 on paper
val OnDark = Color(0xFFEFE9DE)
val OnDarkMuted = Color(0xFFAAA398) // 6.9:1 on the hero ink

/** Hairline: primary text at about 8% over paper, pre-blended. */
val BorderWarm = Color(0xFFE7E0D2)
@Deprecated("Heavy border; hairlines sit at 6-10% opacity")
val BorderStrong = Color(0xFFD8CFBC)

// Leaf greens belong to the Life Tree moment, not the chrome. These
// match the Editorial palette; themed code reads MaterialTheme.canopy.
val Leaf = Color(0xFF4A7C4F)
val LeafLight = Color(0xFF86AC72)
val Success = Color(0xFF2F7A45) // semantic ink only, toned into the ramp
@Deprecated("Green wash removed; use a neutral container step")
val SuccessSoft = Color(0xFFEFE9DF)
val DangerSoft = Color(0xFFB3402A) // semantic ink, toned, never red-alert
@Deprecated("Tinted wash removed; use a neutral container step")
val DangerSoftBg = Color(0xFFF3EEE3)
val ResetWarm = Color(0xFF96600E)
val TrunkBrown = Color(0xFF6E4A2F)

// Warm ramp dark (Editorial after lights-out).
val NightBg = Color(0xFF161513)
val NightSurface = Color(0xFF1C1A18)
val NightSurfaceVariant = Color(0xFF262421)
val NightOutline = Color(0xFF3A372F)
val NightOutlineVariant = Color(0xFF2E2B27)
val OnNightMuted = Color(0xFFAAA398)
val NightError = Color(0xFFD96A5B)
val NightErrorContainer = Color(0xFF2A231D)
