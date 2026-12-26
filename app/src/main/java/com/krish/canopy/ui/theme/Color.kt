package com.krish.canopy.ui.theme

import androidx.compose.ui.graphics.Color

// Canopy legacy tokens — v3 unslop retune.
// Design standard: unslop by Damir Sokolovsky (@heydamir), CC BY 4.0.
//
// These names stay because screens import them directly, but the values
// now follow the unslop color pass: one tinted neutral ramp (warm, for
// paper and wood) carries every surface, border and text role. The old
// forest/teal ramp is gone — a background that reads green is exactly
// the tell. Color lives in two places only: the amber accent, used
// rarely, and the Life Tree moment, where leaves and fruit can be rich.
//
// IMPORTANT for screen lanes: raw tokens are fixed to the Editorial
// warm ramp and do NOT follow the in-app theme choice. Anything that
// should switch between Editorial / Midnight / Dawn must read
// MaterialTheme.colorScheme (or LocalCanopyPalette for hero/tree
// colours). Migrating hardcoded Cream/Forest/Ink in screens to scheme
// colours is what makes the three themes real; see
// UNSLOP-AUDIT-lane-a.md.

/** Warm ink. Editorial primary fill and hero ground. */
val Forest = Color(0xFF1F1B16)
val ForestDeep = Color(0xFF12110F)

// Former teal ramp, retuned to warm neutral steps (dark -> pale).
// Kept compiling for screens; prefer scheme colours in new code.
val Teal850 = Color(0xFF262421)
val Teal800 = Color(0xFF33302A)
val Teal700 = Color(0xFF5E554A)
val Teal600 = Color(0xFF7B7266)
val Teal500 = Color(0xFF9A9182)
val Teal300 = Color(0xFFCFC6B4)
val Teal200 = Color(0xFFE7DFCF)
val Teal100 = Color(0xFFEFE9DF)
val Teal50 = Color(0xFFFAF7F0)

/** Amber accent. SOS, selection, the one figure that matters. Rarely. */
val Amber = Color(0xFFD99A2B)
val AmberLight = Color(0xFFE8B04C)
val AmberStrong = Color(0xFFB97E1A)
val AmberDeep = Color(0xFF96600E) // accent as text on paper, 4.5:1+
val AmberSoft = Color(0xFFF3E3BC)
val AmberPale = Color(0xFFFAF0D8)

/** Warm ramp light: page, raised, card. */
val Cream = Color(0xFFF7F4EE)
val CreamDeep = Color(0xFFEFE9DF)
val SurfaceWarm = Color(0xFFFDFBF7)

// Legacy glass tokens, kept only because CanopyApp still imports them.
// Do not use in new code: surfaces are plain and opaque, separated by
// hairlines. No glass cards, no translucent stacks.
@Deprecated("Glass is a slop sign; use a plain surface with a hairline")
val GlassOnDark = Color(0x17F7F4EE)
@Deprecated("Glass is a slop sign; use a plain surface with a hairline")
val GlassBorderOnDark = Color(0x2EF7F4EE)

// Three text roles from the ramp. No fourth lavender.
val Ink = Color(0xFF1F1B16) // primary
val Ink2 = Color(0xFF33302A)
val Muted = Color(0xFF5E554A) // secondary, body-safe on paper
val Faint = Color(0xFF7B7266) // muted, meta and captions only
val OnDark = Color(0xFFEFE9DE)
val OnDarkMuted = Color(0xFFAAA398)

val BorderWarm = Color(0xFFE7E0D2) // hairline, primary text at ~8%
val BorderStrong = Color(0xFFCFC6B4)

// Leaf greens belong to the Life Tree moment, not the chrome.
val Leaf = Color(0xFF4A7C4F)
val LeafLight = Color(0xFF86AC72)
val Success = Color(0xFF2F7A45) // semantic, toned into the ramp
val SuccessSoft = Color(0xFFDCE5D2)
val DangerSoft = Color(0xFFB3402A) // semantic, toned, never red-alert
val DangerSoftBg = Color(0xFFF6E0D4)
val ResetWarm = Color(0xFFB97E1A)
val TrunkBrown = Color(0xFF6E4A2F)

// Warm ramp dark (Editorial after lights-out).
val NightBg = Color(0xFF161513)
val NightSurface = Color(0xFF1C1A18)
val NightSurfaceVariant = Color(0xFF262421)
val NightOutline = Color(0xFF4A463F)
val NightOutlineVariant = Color(0xFF2E2B27)
val OnNightMuted = Color(0xFFAAA398)
val NightError = Color(0xFFD96A5B)
val NightErrorContainer = Color(0xFF4A2A1E)
