package com.krish.canopy.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Pass 5, type. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0 — scale adapted from tokens.md to sp.
//
// Rules that shape this file:
//  - A few sizes, two weights (400 and 500, 600 at most for rare
//    emphasis). No 700 to 900 headings. Hierarchy comes from size and
//    color, not weight.
//  - Sentence case everywhere. No uppercase tracked labels.
//  - Letter spacing 0 under 16sp. Tight tracking only on display.
//  - Tabular figures everywhere numbers appear, one format.
//  - No italic for emphasis. No gradient text.
//  - One interface family (system sans, offline) plus at most one
//    partner: a serif for large figures/headlines, or mono for meta.
//    A display serif belongs to large headlines only, never labels.
//
// Sizes: display 40 (mobile hero range), page title 28, card figure 28,
// body 15, secondary 13, labels and meta 12. Every size is sp with a
// line height that survives 1.3x to 2x font scaling.
//
// v4 second cycle: v3 set nearly every role at Medium, so weight did
// the shouting SemiBold does elsewhere and hierarchy flattened.
// Display, headlines and row titles are now 400 — size and colour
// carry hierarchy, the serif figure reads printed rather than bold.
// 500 survives only where a control must read as pressable
// (labelLarge) and on the wordmark-scale title. Screens should not
// set inline fontSize or FontWeight.SemiBold; pick a role below, or
// a named size from CanopyTextSize when a figure truly sits between
// roles.

private fun canopyTypography(
    displayFamily: FontFamily,
    headlineFamily: FontFamily,
    metaFamily: FontFamily,
): Typography {
    fun style(
        family: FontFamily,
        weight: FontWeight,
        size: Float,
        lineHeight: Float,
        letterSpacing: Float = 0f,
    ) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
        fontFeatureSettings = "tnum",
    )
    return Typography(
        displayLarge = style(displayFamily, FontWeight.Normal, 40f, 44f, -0.8f),
        displayMedium = style(displayFamily, FontWeight.Normal, 32f, 36f, -0.6f),
        displaySmall = style(displayFamily, FontWeight.Normal, 28f, 32f, -0.4f),
        headlineLarge = style(headlineFamily, FontWeight.Normal, 28f, 34f),
        headlineMedium = style(headlineFamily, FontWeight.Normal, 24f, 30f),
        headlineSmall = style(headlineFamily, FontWeight.Normal, 20f, 26f),
        titleLarge = style(FontFamily.SansSerif, FontWeight.Medium, 18f, 24f),
        titleMedium = style(FontFamily.SansSerif, FontWeight.Normal, 15f, 20f),
        titleSmall = style(FontFamily.SansSerif, FontWeight.Normal, 14f, 20f),
        bodyLarge = style(FontFamily.SansSerif, FontWeight.Normal, 16f, 24f),
        bodyMedium = style(FontFamily.SansSerif, FontWeight.Normal, 15f, 22f),
        bodySmall = style(FontFamily.SansSerif, FontWeight.Normal, 13f, 20f),
        labelLarge = style(FontFamily.SansSerif, FontWeight.Medium, 14f, 20f),
        labelMedium = style(metaFamily, FontWeight.Normal, 12f, 16f, 0.12f),
        labelSmall = style(metaFamily, FontWeight.Normal, 12f, 16f),
    )
}

internal fun canopyTypography(choice: CanopyThemeChoice): Typography = when (choice) {
    // Serif figures over a sans interface. The streak reads like a
    // printed number in the journal beside the tree.
    CanopyThemeChoice.EDITORIAL -> canopyTypography(
        displayFamily = FontFamily.Serif,
        headlineFamily = FontFamily.SansSerif,
        metaFamily = FontFamily.SansSerif,
    )
    // Instrument voice: sans display, mono for figures and meta, the
    // way a night-shift log is kept.
    CanopyThemeChoice.MIDNIGHT -> canopyTypography(
        displayFamily = FontFamily.SansSerif,
        headlineFamily = FontFamily.SansSerif,
        metaFamily = FontFamily.Monospace,
    )
    // Serif carries headlines as well as figures. First light, softer.
    CanopyThemeChoice.DAWN -> canopyTypography(
        displayFamily = FontFamily.Serif,
        headlineFamily = FontFamily.Serif,
        metaFamily = FontFamily.SansSerif,
    )
}

/** Editorial type, for call sites that read the token directly. */
val CanopyTypography: Typography = canopyTypography(CanopyThemeChoice.EDITORIAL)

/**
 * The streak figure. One number per screen, tabular, read in under a
 * second. Prefer MaterialTheme.typography.displayLarge in new code so
 * the figure follows the theme choice; this token is Editorial serif.
 */
val CanopyDisplayNumeral = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = 40.sp,
    lineHeight = 44.sp,
    letterSpacing = (-0.8).sp,
    fontFeatureSettings = "tnum",
)

/**
 * Section label style. Sentence case at normal tracking — "Danger
 * time", not "DANGER TIME". The Eyebrow component applies this and
 * deliberately does not uppercase.
 */
val CanopyEyebrow = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.12.sp,
    fontFeatureSettings = "tnum",
)

/**
 * Named sizes for the rare figure that sits between type roles, so
 * screens stop inventing inline fontSize values. Prefer a
 * MaterialTheme.typography role; reach here only with a reason.
 * Values are sp numbers, applied as `size.sp` at the call site.
 */
object CanopyTextSize {
    const val meta: Float = 12f // labels, counts, times
    const val caption: Float = 13f // secondary text
    const val body: Float = 15f // body, row titles
    const val section: Float = 20f // section headline
    const val title: Float = 24f // screen title
    const val figure: Float = 32f // card figure
    const val streak: Float = 40f // the one streak figure
}
