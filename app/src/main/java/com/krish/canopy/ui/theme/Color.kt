package com.krish.canopy.ui.theme

import androidx.compose.ui.graphics.Color

// Canopy tokens — v2 de-slop palette (CANOPY-V2-FEATURES.md).
//
// Discipline:
//  - Flat cream / ink. One forest hero surface per screen, max.
//  - Forest #0B2E2A and cream #FAF6EE carry the identity.
//  - Amber is reserved for SOS / the one primary action on a screen.
//    It is not decoration, not a badge colour, not a chart fill.
//  - No gradients, no glass, no purple/blue anywhere.
//  - Amber always carries forest text, never white. No shame / red-alert.
//
// Existing token names and values are kept stable: screens and CanopyApp
// import them directly. Prefer MaterialTheme.colorScheme in new code so
// dark mode works; reach for these raw tokens only for hero surfaces and
// the Life Tree, which are intentionally theme-independent.

val Forest = Color(0xFF0B2E2A)
val ForestDeep = Color(0xFF061D1A)
val Teal850 = Color(0xFF0E3832)
val Teal800 = Color(0xFF12423B)
val Teal700 = Color(0xFF17544A)
val Teal600 = Color(0xFF1E6B5C)
val Teal500 = Color(0xFF2A8570)
val Teal300 = Color(0xFF7FB8A6)
val Teal200 = Color(0xFFB9D8CC)
val Teal100 = Color(0xFFDCEBE2)
val Teal50 = Color(0xFFEDF4EE)

val Amber = Color(0xFFE8A33D)
val AmberLight = Color(0xFFF2B95C)
val AmberStrong = Color(0xFFD98E26)
val AmberDeep = Color(0xFFB26F14)
val AmberSoft = Color(0xFFFBEED3)
val AmberPale = Color(0xFFFDF6E3)

val Cream = Color(0xFFFAF6EE)
val CreamDeep = Color(0xFFF3EBDB)
val SurfaceWarm = Color(0xFFFFFDF8)

// Legacy glass tokens, kept only because CanopyApp still imports them.
// Do not use in new code: v2 surfaces are flat and opaque. On a forest
// hero, use a solid Teal850 fill or a Cream hairline at low alpha for a
// border — never a translucent "glass card" stack.
val GlassOnDark = Color(0x17FAF6EE) // cream @ ~9%
val GlassBorderOnDark = Color(0x2EFAF6EE) // cream @ ~18%

val Ink = Color(0xFF14231F)
val Ink2 = Color(0xFF2C3E38)
val Muted = Color(0xFF4F615A) // ~5.9:1 on cream — safe for body text
val Faint = Color(0xFF71837B) // ~3.6:1 on cream — large/decorative only
val OnDark = Color(0xFFFAF6EE)
val OnDarkMuted = Color(0xFFC4D6CB)

val BorderWarm = Color(0xFFE4DCC9)
val BorderStrong = Color(0xFFD3C8AC)

val Leaf = Color(0xFF3E9B5F)
val LeafLight = Color(0xFF57B877)
val Success = Color(0xFF1E7A4C)
val SuccessSoft = Color(0xFFE2F2E7)
val DangerSoft = Color(0xFF9C3D2E) // soft, never red-alert
val DangerSoftBg = Color(0xFFFBEAE4)
val ResetWarm = Color(0xFFC77B3B) // supportive reset day
val TrunkBrown = Color(0xFF8A5A33)

// Dark-mode tokens. Dark Canopy is the same identity after lights-out:
// deep forest ground, cream ink, amber still only for action. Surfaces
// step up by solid fills, not translucency or tonal tint.
val NightBg = Color(0xFF0A1E1B)
val NightSurface = Color(0xFF102723)
val NightSurfaceVariant = Color(0xFF1B3831)
val NightOutline = Color(0xFF3D5C52)
val NightOutlineVariant = Color(0xFF24423B)
val OnNightMuted = Color(0xFFB9CFC4)
val NightError = Color(0xFFE8A08A)
val NightErrorContainer = Color(0xFF4A2A20)
