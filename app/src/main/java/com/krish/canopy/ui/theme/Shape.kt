package com.krish.canopy.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Geometry tokens. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0 — spacing, radius and motion values adapted
// from tokens.md to dp.
//
// Pass 1, spacing: everything on a 4dp grid. Same thing, same size.
// Space inside a group is smaller than space between groups, so a list
// reads as one block and sections read as separate ones. A section
// label sits 24dp above its items' gap and 8dp below itself.

/** The 4dp spacing scale. No one-off values like 13dp or 18dp. */
object CanopySpace {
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

    /** Life Tree growth. Longer because growth is the point. */
    const val growthMs: Int = 500
}

// Pass 7, details: radius by size, two radii per theme. Controls 8 to
// 10, cards 12 to 16. Nested radius: inner = outer - padding, never
// below 4. Not everything is a pill — in fact nothing is, any more.
internal fun canopyShapes(choice: CanopyThemeChoice): Shapes = when (choice) {
    // Editorial and Midnight share the tighter print/instrument radii.
    CanopyThemeChoice.EDITORIAL, CanopyThemeChoice.MIDNIGHT -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(8.dp), // controls: buttons, chips, rows
        medium = RoundedCornerShape(12.dp), // cards
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(12.dp), // panels
    )
    // Dawn is the same system with a softer hand.
    CanopyThemeChoice.DAWN -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )
}

/** Editorial shapes, for call sites that read the token directly. */
val CanopyShapes: Shapes = canopyShapes(CanopyThemeChoice.EDITORIAL)

/** Card radius token. Prefer MaterialTheme.shapes.medium in new code. */
val CardShape = RoundedCornerShape(12.dp)

/** Hero radius token. Prefer MaterialTheme.shapes.medium in new code. */
val HeroShape = RoundedCornerShape(12.dp)

/**
 * Former pill radius. Pills everywhere were a slop sign, so this now
 * resolves to the control radius and existing call sites quietly join
 * the system. Prefer MaterialTheme.shapes.small in new code.
 */
@Deprecated("Pills are out; use MaterialTheme.shapes.small")
val PillShape = RoundedCornerShape(8.dp)
