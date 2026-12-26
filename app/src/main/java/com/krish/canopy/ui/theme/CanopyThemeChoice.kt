package com.krish.canopy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Theme choice + the moment palette. Design standard: unslop by Damir
// Sokolovsky (@heydamir), CC BY 4.0.
//
// Direction (five lines, night mode, no wait):
//   Product.   An offline companion that helps one person stay quit,
//              on their own phone, with no account and no server.
//   Character. Unhurried, exact about hours, plain-spoken.
//   World.     A tree kept on a windowsill, a paper journal beside it,
//              light moving across both through the day.
//   Moments.   The Life Tree under its day arc, and the streak figure
//              set large. Color and craft live there, nowhere else.
//   Signature. The day arc over the tree: sun position, danger window
//              and growth rings drawn on one hairline dial.
//
// All three themes obey the color pass: surfaces, borders and text come
// from one tinted neutral ramp (warm for Editorial and Dawn, ink for
// Midnight) and never read as a color wash. The themes differ in ramp
// tint, the one accent, type voice and the tree's leaf/fruit colors —
// the accent and the moment carry the world, the chrome stays quiet.

/**
 * The three switchable Canopy themes, for Krish's pick in-app.
 *
 * Persist [storageKey] (e.g. in AppState/settings) and restore with
 * [fromStorageKey]. Apply with `CanopyTheme(choice, dark) { ... }`.
 */
enum class CanopyThemeChoice(
    val storageKey: String,
    /** Sentence-case label for a settings row. */
    val label: String,
    /** One plain line under the label. No hype, no trailing period. */
    val description: String,
    /** True when the theme is dark-first (Midnight). */
    val prefersDark: Boolean,
) {
    /** Warm paper ramp, amber accent, serif display figures. */
    EDITORIAL("editorial", "Editorial", "Warm paper, amber accent, serif figures", false),

    /** Ink ramp, near-black ground, brass accent, mono meta. Dark-first. */
    MIDNIGHT("midnight", "Midnight", "Ink-dark ground, brass accent, quiet figures", true),

    /** Warm paper ramp, terracotta accent, serif headlines. */
    DAWN("dawn", "Dawn", "Paper at first light, terracotta accent", false),
    ;

    companion object {
        /** Unknown or missing keys fall back to [EDITORIAL]. */
        fun fromStorageKey(key: String?): CanopyThemeChoice =
            entries.firstOrNull { it.storageKey == key } ?: EDITORIAL
    }
}

/**
 * Colors MaterialTheme has no role for: the hero surface the tree sits
 * on, the accent, and the tree itself. Read via [LocalCanopyPalette]
 * or `MaterialTheme.canopy`. Everything else should use colorScheme.
 */
data class CanopyPalette(
    /** The one dark surface a screen may use, behind the tree. */
    val hero: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    /** The one accent. SOS, selection, one key figure. Used rarely. */
    val accent: Color,
    val onAccent: Color,
    /** Danger window and slip states. Semantic, toned into the ramp. */
    val danger: Color,
    // Life Tree moment colors. Rich here, quiet everywhere else.
    val leafDeep: Color,
    val leaf: Color,
    val leafLight: Color,
    val fruit: Color,
    val trunk: Color,
    /** Ground line, day arc and growth rings. */
    val groundLine: Color,
    // Light the leaves are seen by. The tree must not hardcode its
    // own weather: dawn/dusk warmth and night cool come from the
    // theme, so Midnight's tree is lit by its own sky, not Editorial's.
    /** Warm light at dawn and dusk, leaf colours move toward it. */
    val lightWarm: Color = Color(0xFFE8A33D),
    /** Cool light at night, leaf colours move toward it. */
    val lightCool: Color = Color(0xFF33415E),
    /** Sun disc on the day arc. Distinct from fruit on purpose. */
    val sun: Color = Color(0xFFD99A2B),
    /** Moon crescent on the day arc. */
    val moon: Color = Color(0xFFAAA398),
)

val LocalCanopyPalette = staticCompositionLocalOf { EditorialLightPalette }

/** `MaterialTheme.canopy.accent` — the moment palette for this theme. */
val MaterialTheme.canopy: CanopyPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalCanopyPalette.current

internal fun canopyPalette(choice: CanopyThemeChoice, dark: Boolean): CanopyPalette =
    when (choice) {
        CanopyThemeChoice.EDITORIAL -> if (dark) EditorialDarkPalette else EditorialLightPalette
        CanopyThemeChoice.MIDNIGHT -> if (dark) MidnightDarkPalette else MidnightLightPalette
        CanopyThemeChoice.DAWN -> if (dark) DawnDarkPalette else DawnLightPalette
    }

private val EditorialLightPalette = CanopyPalette(
    hero = Color(0xFF1F1B16),
    onHero = Color(0xFFEFE9DE),
    onHeroMuted = Color(0xFFAAA398),
    accent = Color(0xFFD99A2B),
    onAccent = Color(0xFF241A08),
    danger = Color(0xFFB3402A),
    leafDeep = Color(0xFF33523B),
    leaf = Color(0xFF4A7C4F),
    leafLight = Color(0xFF86AC72),
    fruit = Color(0xFFC05A28), // persimmon, not the amber sun
    lightWarm = Color(0xFFE8A33D),
    lightCool = Color(0xFF3A3F4A),
    sun = Color(0xFFD99A2B),
    moon = Color(0xFFAAA398),
    trunk = Color(0xFF6E4A2F),
    groundLine = Color(0xFF9A9182),
)

private val EditorialDarkPalette = CanopyPalette(
    hero = Color(0xFF262421),
    onHero = Color(0xFFEFE9DE),
    onHeroMuted = Color(0xFFAAA398),
    accent = Color(0xFFE8B04C),
    onAccent = Color(0xFF241A08),
    danger = Color(0xFFD96A5B),
    leafDeep = Color(0xFF2C4A34),
    leaf = Color(0xFF55855A),
    leafLight = Color(0xFF93B87E),
    fruit = Color(0xFFD97B3F),
    lightWarm = Color(0xFFE8A33D),
    lightCool = Color(0xFF2E3442),
    sun = Color(0xFFE8B04C),
    moon = Color(0xFFAAA398),
    trunk = Color(0xFF8A6238),
    groundLine = Color(0xFF6E675C),
)

private val MidnightDarkPalette = CanopyPalette(
    hero = Color(0xFF161B26),
    onHero = Color(0xFFE9DFC8), // sand, only inside the moment
    onHeroMuted = Color(0xFFA3A9B8),
    accent = Color(0xFFC9A227), // brass
    onAccent = Color(0xFF1A1405),
    danger = Color(0xFFE0655A),
    leafDeep = Color(0xFF2C4536),
    leaf = Color(0xFF4A7250),
    leafLight = Color(0xFF8AA87C),
    fruit = Color(0xFFC97B3D), // copper fruit, brass stays the accent
    lightWarm = Color(0xFFD9A04A),
    lightCool = Color(0xFF2A3550),
    sun = Color(0xFFC9A227),
    moon = Color(0xFFC7CDDB),
    trunk = Color(0xFF7A5C3E),
    groundLine = Color(0xFF4A5266),
)

private val MidnightLightPalette = CanopyPalette(
    hero = Color(0xFF111827),
    onHero = Color(0xFFE9DFC8),
    onHeroMuted = Color(0xFFA3A9B8),
    accent = Color(0xFFC9A227),
    onAccent = Color(0xFF1A1405),
    danger = Color(0xFFB3402A),
    leafDeep = Color(0xFF2C4536),
    leaf = Color(0xFF4A7250),
    leafLight = Color(0xFF8AA87C),
    fruit = Color(0xFFC97B3D), // copper fruit, brass stays the accent
    lightWarm = Color(0xFFD9A04A),
    lightCool = Color(0xFF2A3550),
    sun = Color(0xFFC9A227),
    moon = Color(0xFFC7CDDB),
    trunk = Color(0xFF7A5C3E),
    groundLine = Color(0xFF8A94A8),
)

private val DawnLightPalette = CanopyPalette(
    hero = Color(0xFF2A211B), // espresso, inside the moment only
    onHero = Color(0xFFF8EFE4),
    onHeroMuted = Color(0xFFB3A48F),
    accent = Color(0xFFA8431F), // terracotta, 4.5:1 with pale text
    onAccent = Color(0xFFFFF6EE),
    danger = Color(0xFFA63A24),
    leafDeep = Color(0xFF3D5230),
    leaf = Color(0xFF5F7F3E),
    leafLight = Color(0xFF9DB06B),
    fruit = Color(0xFFC85A32),
    lightWarm = Color(0xFFE08A4A),
    lightCool = Color(0xFF45404E),
    sun = Color(0xFFD97B3F),
    moon = Color(0xFFB3A48F),
    trunk = Color(0xFF6B3F28),
    groundLine = Color(0xFFA08B74),
)

private val DawnDarkPalette = CanopyPalette(
    hero = Color(0xFF2A231D),
    onHero = Color(0xFFF0E7DB),
    onHeroMuted = Color(0xFFB3A48F),
    accent = Color(0xFFD97B52),
    onAccent = Color(0xFF2A1509),
    danger = Color(0xFFDE7A5F),
    leafDeep = Color(0xFF33482A),
    leaf = Color(0xFF68884A),
    leafLight = Color(0xFFA8BC7A),
    fruit = Color(0xFFE08A5A),
    lightWarm = Color(0xFFE08A4A),
    lightCool = Color(0xFF3A3542),
    sun = Color(0xFFE09A52),
    moon = Color(0xFFB3A48F),
    trunk = Color(0xFF8A5A38),
    groundLine = Color(0xFF7A6A56),
)
