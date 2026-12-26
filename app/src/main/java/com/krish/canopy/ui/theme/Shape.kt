package com.krish.canopy.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

// Geometry tokens. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0 — spacing, radius and motion values adapted
// from tokens.md to dp.
//
// v4 second cycle: v3 was clean but templated — Dawn ran a second
// radius system (10/16) against Editorial/Midnight (8/12), panels
// collapsed into cards, and nothing encoded nested radius, so screens
// improvised 4/6/10/50dp. One geometry now serves all three themes;
// themes differ in ramp, accent and type voice, not in corner maths.

/** The 4dp spacing scale. No one-off values like 13dp or 18dp. */
object CanopySpace {
    val s2: Dp = 2.dp // optical nudge inside a small control only
    val s4: Dp = 4.dp // inside a control, icon to label nudges
    val s8: Dp = 8.dp // between related items, label to its list
    val s12: Dp = 12.dp // between groups
    val s16: Dp = 16.dp // compact panel padding
    val s20: Dp = 20.dp // card padding, page gutter on phone
    val s24: Dp = 24.dp // between groups, above a section label
    val s32: Dp = 32.dp // between sections
    val s40: Dp = 40.dp
    val s48: Dp = 48.dp // minimum touch target
    val s64: Dp = 64.dp

    /** Page edge padding on phone. */
    val gutter: Dp = s20

    /** Card padding. One padding for every sibling card. */
    val cardPadding: Dp = s20

    /** Minimum height of a ledger/list row. Same row, same height. */
    val rowMinHeight: Dp = 56.dp

    /** Height of the one bar-chart plot area. */
    val chartHeight: Dp = 80.dp
}

/**
 * Radius by size, one system: control 8, card 12, panel 16. A pill is
 * not a radius choice; [track] exists only where the shape truly is a
 * track or ring (progress track, day line, switch thumb path).
 * Nested radius: inner = outer - padding, never below 4 — a control
 * inside a card with 4dp between them takes [nested] of 8, not a
 * fresh guess.
 */
object CanopyRadius {
    val control: Dp = 8.dp
    val card: Dp = 12.dp
    val panel: Dp = 16.dp

    val controlShape: RoundedCornerShape = RoundedCornerShape(control)
    val cardShape: RoundedCornerShape = RoundedCornerShape(card)
    val panelShape: RoundedCornerShape = RoundedCornerShape(panel)

    /** Full-round, for tracks and rings only. Never buttons or cards. */
    val trackShape: Shape = RoundedCornerShape(percent = 50)

    /** Inner radius for an element [padding] inside an [outer] corner. */
    fun nested(outer: Dp, padding: Dp): Dp = max(4.dp, outer - padding)

    /** [nested] as a shape, ready to clip or border with. */
    fun nestedShape(outer: Dp, padding: Dp): Shape =
        RoundedCornerShape(nested(outer, padding))
}

/** Stroke weights. Hairlines carry separation; nothing thicker shouts. */
object CanopyStroke {
    /** Divider and card border. Pair with text colour at 8% opacity. */
    val hairline: Dp = 1.dp

    /** Marginal rule beside a note. The thickest line in the chrome. */
    val rule: Dp = 2.dp

    /** Progress/day-line track weight. */
    val track: Dp = 4.dp
}

/**
 * Pass 3, icons: one set (Material outlined), one size, muted color.
 * The icon box is the same width in every row and the gap to the label
 * is fixed, so labels align in one column.
 */
object CanopyIcon {
    /** The one icon size used across the app chrome. */
    val size: Dp = 18.dp

    /** Fixed gap between an icon and its label. */
    val gap: Dp = 8.dp
}

/**
 * Pass 9, motion: one easing curve for everything, a few durations.
 * Motion explains a change (tree growth, a number tweening, a press).
 * Nothing loops, pulses, floats or bounces.
 */
object CanopyMotion {
    /** cubic-bezier(0.22, 1, 0.36, 1) from tokens.md. */
    val easing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    const val pressMs: Int = 160 // hover, press, toggles
    const val menuMs: Int = 200 // menus, popovers, small reveals
    const val enterMs: Int = 400 // entrances, sheets, layout changes

    /** Stagger between entering items, at most six items. */
    const val staggerMs: Int = 48

    /** Life Tree growth. Longer because growth is the point. */
    const val growthMs: Int = 500
}

// Material shape roles mapped onto the one radius system, identical
// for Editorial, Midnight and Dawn. extraSmall/small are controls,
// medium is a card, large/extraLarge are panels (hero, sheet).
internal fun canopyShapes(choice: CanopyThemeChoice): Shapes = Shapes(
    extraSmall = CanopyRadius.controlShape,
    small = CanopyRadius.controlShape,
    medium = CanopyRadius.cardShape,
    large = CanopyRadius.panelShape,
    extraLarge = CanopyRadius.panelShape,
)

/** Editorial shapes, for call sites that read the token directly. */
val CanopyShapes: Shapes = canopyShapes(CanopyThemeChoice.EDITORIAL)

/** Card radius token. Prefer MaterialTheme.shapes.medium in new code. */
val CardShape = RoundedCornerShape(CanopyRadius.card)

/** Hero/panel radius token. Prefer MaterialTheme.shapes.large in new code. */
val HeroShape = RoundedCornerShape(CanopyRadius.panel)

/** Track/ring shape. The only full-round shape in the system. */
val TrackShape = RoundedCornerShape(percent = 50)

/**
 * Former pill radius. Pills everywhere were a slop sign, so this
 * resolves to the control radius and existing call sites quietly join
 * the system. A true track should read [TrackShape] and say so.
 */
@Deprecated("Pills are out; use MaterialTheme.shapes.small, or TrackShape for a real track")
val PillShape = RoundedCornerShape(CanopyRadius.control)
